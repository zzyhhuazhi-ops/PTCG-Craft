package dev.hua.ptcglive.client;

import dev.hua.ptcglive.engine.field.EnergyType;
import dev.hua.ptcglive.view.MatchPresentation.Cue;
import dev.hua.ptcglive.view.MatchPresentation.Kind;
import java.nio.file.*;
import java.util.*;
import com.google.gson.JsonParser;

public final class BattleSoundPlanTest {
    static Cue cue(Kind kind,String text) {return new Cue(kind,null,null,20,text,null);}
    static void require(boolean value,String why) {if(!value)throw new AssertionError(why);}
    public static void main(String[] args) throws Exception {
        var manifest=JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/ptcglive_mc/sounds.json"))).getAsJsonObject();
        var names=new HashSet<String>();
        for(var type:EnergyType.values()) {
            var name=BattleSoundPlan.event(cue(Kind.DAMAGE,"招式伤害·"+type),type,false);
            require(names.add(name),"each type has a distinct original sound: "+type);
        }
        require(names.size()==11,"all eleven types");
        require(BattleSoundPlan.event(cue(Kind.DAMAGE,"伤害 +20"),EnergyType.FIRE,false).equals("counter"),"poison/counters must not use attacker sound");
        require(BattleSoundPlan.event(cue(Kind.ATTACK,"攻击失败"),null,false).equals("fail"),"failed attack must not play hit");
        require(BattleSoundPlan.event(cue(Kind.PLAY,"能量附着"),null,false).equals("energy"),"manual attachment uses energy sound");
        require(BattleSoundPlan.event(cue(Kind.KNOCKOUT,""),null,false)==null,"do not double-play leaving-stack KO");
        require(BattleSoundPlan.event(cue(Kind.STATUS,"中毒·解除"),null,false).equals("heal"),"cleared condition must not sound applied");
        for(var kind:Kind.values()) {
            String name=BattleSoundPlan.event(cue(kind,""),null,false);
            if(name!=null)names.add(name);
        }
        names.addAll(List.of("coin_land","win","lose","poison","burn","sleep","paralysis","confusion","hit_colorless"));
        names.addAll(TrainerPlayAnimation.sounds(false).stream().map(BattleAnimationEngine.Sound::name).toList());
        for(String name:List.of("draw","evolve","play","trainer_item","energy","prize","turn"))require(manifest.getAsJsonObject("battle."+name).getAsJsonArray("sounds")
            .get(0).getAsJsonObject().get("preload").getAsBoolean(),"evolution cue must not decode on its first visible frame: "+name);
        for(String name:names)require(manifest.has("battle."+name),"unregistered sound "+name);
        for(var entry:manifest.entrySet())if(entry.getKey().startsWith("battle.")) {
            var path=entry.getValue().getAsJsonObject().getAsJsonArray("sounds").get(0).getAsJsonObject().get("name").getAsString();
            byte[] bytes=Files.readAllBytes(Path.of("src/main/resources/assets/ptcglive_mc/sounds/"+path.split(":",2)[1]+".ogg"));
            require(bytes.length>100&&new String(bytes,0,4,java.nio.charset.StandardCharsets.US_ASCII).equals("OggS"),"invalid Ogg "+path);
        }
        require(BattleSoundPlan.compensatedOffsetNanos(267,61_000_000L)==206_000_000L,"device-reported latency must advance audio dispatch");
        require(BattleSoundPlan.compensatedOffsetNanos(83,120_000_000L)==0,"high latency must not schedule before confirmation");
        require(BattleSoundPlan.compensatedOffsetNanos(267,0)==267_000_000L,"unsupported device must preserve timeline");
        require(BattleSoundPlan.compensatedOffsetNanos(267,-1)==267_000_000L,"negative device latency must be ignored");
        require(BattleSoundPlan.compensatedOffsetNanos(267,Long.MAX_VALUE)==267_000_000L,"invalid device latency must not overflow or advance cue");
        long confirmed=5_000_000_000L,contact=confirmed+240_000_000L,latency=60_000_000L;
        require(BattleSoundPlan.deviceAdvanceNanos(false,latency+BattleSoundPlan.SOURCE_PREPARATION_NS,latency)==0,
            "source preparation must not move the first audible sample before the opening");
        require(BattleSoundPlan.deviceAdvanceNanos(true,latency+8_000_000L,latency)==4_000_000L,
            "later authored contacts retain mixer handoff compensation");
        require(BattleSoundPlan.deviceAdvanceNanos(true,latency+BattleSoundPlan.SOURCE_PREPARATION_NS,latency)==6_000_000L,
            "a profiled attack at zero uses the bounded mixer handoff rather than its entire preparation time");
        require(BattleSoundPlan.refreshLead(68_000_000L,latency,50_000_000L)==58_000_000L,"less device padding shortens queued lead");
        require(BattleSoundPlan.refreshLead(68_000_000L,latency,70_000_000L)==78_000_000L,"more device padding advances queued sound");
        require(BattleSoundPlan.refreshLead(68_000_000L,latency,0)==68_000_000L,"unavailable measurement preserves the deadline");
        require(BattleSoundPlan.dispatchAtSpeed(confirmed,contact,latency,2)==contact-2*latency,"2x keeps the real mixer lead");
        require(BattleSoundPlan.dispatchAtSpeed(confirmed,contact,latency,4)==confirmed,"4x still respects confirmation");
        require(BattleSoundPlan.queuedLeadNanos(latency,120)==latency+500_000_000L/120,"future cue uses nearest render boundary");
        require(BattleSoundPlan.queuedLeadNanos(latency,10)==latency+10_000_000L,"slow frames have bounded prediction");
        require(BattleSoundPlan.queuedLeadNanos(0,60)==0,"unavailable device must not advance sound");
        require(BattleSoundPlan.contactLeadNanos(latency,200)==latency+5_000_000L,"landing allows one native mix update");
        require(BattleSoundPlan.contactLeadNanos(latency,20)==latency+10_000_000L,"slow output has bounded handoff");
        require(BattleSoundPlan.contactLeadNanos(0,100)==0 && BattleSoundPlan.contactLeadNanos(latency,0)==latency,"unknown device preserves scheduling");
        var ticks=new java.util.concurrent.atomic.AtomicLong(100);
        var clock=new BattlePresentationClock(ticks::get);
        var frameTicks=new java.util.concurrent.atomic.AtomicLong(1);
        var frameClock=new BattlePresentationClock(frameTicks::get);
        for(long period:new long[]{8_333_333L,16_666_667L,33_333_333L}){
            for(int i=0;i<9;i++){frameTicks.addAndGet(period);frameClock.beginFrame();}
            long frame=frameTicks.get();
            require(frameClock.contactFrameAdjustment(frame+4*period+period/4)>0,"contact after a frame boundary waits for the next render");
            require(frameClock.contactFrameAdjustment(frame+5*period-period/4)<0,"contact before a frame boundary has a shorter wait");
        }
        frameTicks.addAndGet(120_000_000L);frameClock.beginFrame();
        require(frameClock.contactFrameAdjustment(frameTicks.get()+50_000_000L)==0,"irregular render cadence keeps authored timing");
        clock.commitSound(200);clock.toggle();
        require(clock.speed()==1 && clock.requestedSpeed()==2 && clock.realAt(240)==220,"keep the submitted contact on its original frame");
        clock.commitSound(220);clock.toggle();
        ticks.set(210);
        require(clock.now()==220 && clock.speed()==2 && clock.realAt(280)==230,"retain first commitment across two speed requests");
        ticks.set(230);
        require(clock.now()==280 && clock.speed()==4,"apply remainder of frame at the requested rate");
        clock.commitSound(290);clock.toggle();clock.releaseSounds();
        require(clock.speed()==1 && clock.realAt(300)==250,"closing drops the audio rate boundary");
        require(BattleSoundPlan.scheduledNanos(confirmed,contact,0,latency)==contact-latency,"queued impact must reach the device at visual contact");
        require(BattleSoundPlan.scheduledNanos(confirmed,confirmed,0,latency)==confirmed,"immediate damage may never play before confirmation");
        require(BattleSoundPlan.scheduledNanos(confirmed,contact,0,0)==contact,"unavailable latency must preserve the original contact");
        for(var kind:List.of(Kind.COIN,Kind.PRIZE,Kind.TURN,Kind.DRAW,Kind.CHECKUP,Kind.TOOL,Kind.DEVOLVE,
                              Kind.STADIUM,Kind.HEAL,Kind.STATUS,Kind.ABILITY,Kind.MOVE,Kind.LEAVE,Kind.LOST,
                              Kind.DISCARD,Kind.SHUFFLE,Kind.RESULT)){
            long ordinary=BattleSoundPlan.openingLeadNanos(cue(kind,""),latency,60,false);
            require(ordinary==latency+1_000_000_000L/60,"first frame reserves device output: "+kind);
            require(BattleSoundPlan.openingLeadNanos(cue(kind,""),latency,60,true)==ordinary+BattleSoundPlan.SOURCE_PREPARATION_NS,"source preparation precedes first visible frame: "+kind);
            require(BattleSoundPlan.openingLeadNanos(cue(kind,""),0,60,true)==0,"no wait without device latency: "+kind);
        }
        require(BattleSoundPlan.openingLeadNanos(cue(Kind.ATTACK,""),500_000_000L,30,true)==80_000_000L+BattleSoundPlan.SOURCE_PREPARATION_NS,"slow devices cannot stall a move");
        require(BattleSoundPlan.openingLeadNanos(cue(Kind.EVOLVE,""),latency,120,true)==0,"later audio marker needs no extra visual wait");
        require(BattleSoundPlan.openingLeadNanos(cue(Kind.ENERGY,"能量附着"),latency,60,true)>0,"direct effect attachment has an immediate contact");
        require(BattleSoundPlan.openingLeadNanos(cue(Kind.PLAY,"能量附着"),latency,60,true)==0,"hand attachment has time in flight");
        require(BattleSoundPlan.openingLeadNanos(cue(Kind.ENERGY,"能量转移·来源"),latency,60,true)==0,"transfer sound uses the destination contact");
        require(BattleSoundPlan.openingLeadNanos(cue(Kind.KNOCKOUT,""),latency,60,true)==0,"silent duplicate has no preparation hold");
        require(BattleSoundPlan.openingLeadNanos(cue(Kind.DAMAGE,"招式伤害·LIGHTNING"),latency,60,true)==0,"authored hit follows the attack");
        require(BattleSoundPlan.openingLeadNanos(cue(Kind.DAMAGE,"伤害指示物"),latency,60,true)>0,"standalone counter opens with its own sound");
        System.out.println("BattleSoundPlanTest passed: eleven types, non-attack isolation, failed attacks, condition clearing, KO deduplication, asset manifest and bounded latency compensation");
    }
}

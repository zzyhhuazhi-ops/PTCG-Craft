package dev.hua.ptcglive.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import java.util.*;

/** Screen-local playback: no packets, gameplay timers or shared sound cancellation. */
final class BattleAudio {
    /** Read the current output padding without changing device settings. */
    static long outputLatencyNanos() {
        try {
            long context=org.lwjgl.openal.ALC10.alcGetCurrentContext();
            if(context==0)return 0;
            long device=org.lwjgl.openal.ALC10.alcGetContextsDevice(context);
            if(device==0||!org.lwjgl.openal.ALC10.alcIsExtensionPresent(device,"ALC_SOFT_device_clock"))return 0;
            long latency=org.lwjgl.openal.SOFTDeviceClock.alcGetInteger64vSOFT(device,org.lwjgl.openal.SOFTDeviceClock.ALC_DEVICE_LATENCY_SOFT);
            return latency>=0&&latency<=1_000_000_000L?latency:0;
        } catch(RuntimeException|LinkageError unavailable) { return 0; }
    }
    static int mixerRefreshHz(){
        try{
            long context=org.lwjgl.openal.ALC10.alcGetCurrentContext();
            if(context==0)return 0;
            long device=org.lwjgl.openal.ALC10.alcGetContextsDevice(context);
            return device==0?0:org.lwjgl.openal.ALC10.alcGetInteger(device,org.lwjgl.openal.ALC10.ALC_REFRESH);
        }catch(RuntimeException|LinkageError unavailable){return 0;}
    }
    private final BattlePresentationClock clock;
    BattleAudio(BattlePresentationClock clock){this.clock=clock;}
    private record Pending(String name,long confirmed,long target,long lead,long deviceLatency,long deviceAdvance,float volume,boolean timed) { }
    private final List<Pending> pending=new ArrayList<>();
    private final List<PositionedSoundInstance> playing=new ArrayList<>();
    void enqueue(String name,long at,float volume) {
        enqueue(name,at,at,0,0,0,volume);
    }
    void enqueue(String name,long confirmed,long start,double offsetMs,long lead,long deviceLatency,float volume) {
        enqueue(name,confirmed,start,offsetMs,lead,deviceLatency,volume,false);
    }
    void enqueue(String name,long confirmed,long start,double offsetMs,long lead,long deviceLatency,float volume,boolean profiled) {
        if(name==null)return;
        long target=start+Math.max(0,(long)(offsetMs*1e6));
        // A bench-wide effect uses one sound per cue type at the same instant.
        if(pending.stream().anyMatch(p->p.name().equals(name)&&p.target()==target))return;
        if(pending.size()<256)pending.add(new Pending(name,confirmed,target,lead,deviceLatency,
            BattleSoundPlan.deviceAdvanceNanos(profiled||offsetMs>0,lead,deviceLatency),volume,
            target>confirmed && deviceLatency>0 && TimedBattleSound.supported()));
    }
    long tick() {
        if(pending.isEmpty() && playing.isEmpty())return Long.MAX_VALUE;
        var manager=MinecraftClient.getInstance().getSoundManager();
        playing.removeIf(s->!manager.isPlaying(s));
        int started=0;
        long real=clock.realNow();
        long next=Long.MAX_VALUE;
        long measured=-1;
        for(var iterator=pending.iterator();iterator.hasNext();) {
            var p=iterator.next();
            long target=clock.realAt(p.target());
            long confirmed=clock.realAt(p.confirmed());
            long due=Math.max(confirmed,target-p.lead());
            // A long queued sequence may reach a different mixer phase than the
            // snapshot that created it. Refresh near contact, once per pass.
            if(p.timed()){
                // Prepare the ordinary Minecraft source before its last device
                // update. The sound thread schedules the first sample itself.
                due=Math.max(confirmed,due-BattleSoundPlan.SOURCE_PREPARATION_NS);
            }else if(p.deviceLatency()>0 && due>confirmed && Math.abs(due-real)<=20_000_000L){
                if(measured<0)measured=outputLatencyNanos();
                long lead=BattleSoundPlan.refreshLead(p.lead(),p.deviceLatency(),measured);
                due=Math.max(confirmed,target-lead);
            }
            if(due>real){next=Math.min(next,due);continue;}
            iterator.remove();
            // Do not burst stale audio after window suspension or a long frame.
            if(real-due>350_000_000L||started>=6)continue;
            var id=Identifier.of("ptcglive_mc","battle."+p.name());
            PositionedSoundInstance sound;
            long scheduled=target;
            if(p.timed()){
                if(p.deviceAdvance()>0)scheduled+=clock.contactFrameAdjustment(target);
                sound=new TimedBattleSound(id,p.volume(),scheduled-p.deviceAdvance());
            }else sound=PositionedSoundInstance.master(SoundEvent.of(id),1f,p.volume());
            manager.play(sound);
            if(manager.isPlaying(sound)){
                if(p.timed())clock.commitSound(Math.max(target,scheduled));
                playing.add(sound);
            }
            started++;
        }
        return started==0?next:Long.MAX_VALUE;
    }
    void clear() {
        pending.clear();var manager=MinecraftClient.getInstance().getSoundManager();
        for(var sound:playing){
            if(sound instanceof TimedBattleSound timed)timed.cancel();
            manager.stop(sound);
        }
        playing.clear();clock.releaseSounds();
    }
}

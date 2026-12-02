package dev.hua.ptcglive.client;

import dev.hua.ptcglive.engine.field.EnergyType;
import dev.hua.ptcglive.view.MatchPresentation.Cue;
import java.util.Locale;

/** Names of our synthesized assets; never infer a hit from an attack declaration. */
final class BattleSoundPlan {
    static final long SOURCE_PREPARATION_NS=35_000_000L;
    static long deviceAdvanceNanos(boolean contact,long dispatchLead,long deviceLatency){
        // Card reveals and turn changes reserve preparation time. Profiled
        // attack sounds have an explicit contact beat, including at time zero.
        return contact?Math.clamp(dispatchLead-deviceLatency,0,12_000_000L)/2:0;
    }
    private BattleSoundPlan() { }
    static long openingLeadNanos(Cue first,long deviceLatencyNanos,int frameRate,boolean deviceScheduling){
        if(deviceLatencyNanos<=0||deviceLatencyNanos>1_000_000_000L)return 0;
        // Leave room for mixer latency and a render boundary on confirmed openings.
        long nextFrame=Math.min(20_000_000L,1_000_000_000L/(frameRate>0?frameRate:60));
        boolean immediate=switch(first.kind()){
            case EVOLVE,KNOCKOUT -> false; // Authored evolution beats or silent duplicate.
            case DAMAGE -> !first.text().startsWith("招式伤害·");
            case ENERGY -> !first.text().startsWith("能量转移·");
            case PLAY -> !first.text().equals("能量附着") && !PokemonEntryAnimation.applies(first)
                && !TrainerPlayAnimation.item(first.cardId());
            case DRAW,CHECKUP,COIN,ATTACK,PRIZE,TURN,TOOL,DEVOLVE,STADIUM,HEAL,STATUS,
                 ABILITY,MOVE,LEAVE,LOST,DISCARD,SHUFFLE,RESULT -> true;
        };
        if(!immediate)return 0;
        long preparation=deviceScheduling?SOURCE_PREPARATION_NS:0;
        return Math.min(deviceLatencyNanos+nextFrame,80_000_000L)+preparation;
    }
    static long queuedLeadNanos(long deviceLatencyNanos,int fps) {
        if(deviceLatencyNanos<=0 || deviceLatencyNanos>1_000_000_000L)return 0;
        // Dispatch on the nearer frame boundary; waiting only for a frame after
        // the deadline adds up to one full frame on top of the mixer delay.
        long halfFrame=Math.min(10_000_000L,500_000_000L/(fps>0?fps:60));
        return Math.min(1_000_000_000L,deviceLatencyNanos+halfFrame);
    }
    static long contactLeadNanos(long queuedLead,int mixerRefreshHz){
        if(queuedLead<=0 || mixerRefreshHz<=0)return queuedLead;
        // A newly submitted source is consumed on a mixer update. Device
        // padding describes samples already queued, before this last handoff.
        return Math.min(1_000_000_000L,queuedLead+Math.min(10_000_000L,1_000_000_000L/mixerRefreshHz));
    }
    static long compensatedOffsetNanos(double offsetMs,long deviceLatencyNanos) {
        return scheduledNanos(0,0,offsetMs,deviceLatencyNanos);
    }
    static long scheduledNanos(long confirmed,long start,double offsetMs,long deviceLatencyNanos){
        long target=start+Math.max(0,(long)(offsetMs*1e6));
        return dispatchAtSpeed(confirmed,target,deviceLatencyNanos,1);
    }
    static long dispatchAtSpeed(long confirmed,long target,long deviceLatencyNanos,int speed){
        long lead=deviceLatencyNanos>=0&&deviceLatencyNanos<=1_000_000_000L?deviceLatencyNanos:0;
        // A queued impact may already be confirmed while its wind-up is on screen.
        return Math.max(confirmed,target-lead*speed);
    }
    static long refreshLead(long plannedLead,long originalLatency,long currentLatency){
        if(originalLatency<=0 || currentLatency<=0)return plannedLead;
        long change=Math.clamp(currentLatency-originalLatency,-20_000_000L,20_000_000L);
        return Math.clamp(plannedLead+change,0,1_000_000_000L);
    }
    static String event(Cue cue,EnergyType type,boolean winner) {
        return switch(cue.kind()) {
            case DAMAGE -> cue.text().startsWith("招式伤害·")&&type!=null
                ? "hit_"+type.name().toLowerCase(Locale.ROOT) : "counter";
            case COIN -> "coin_spin";
            case DRAW -> "draw";
            case PLAY -> cue.text().equals("能量附着")?"energy":"play";
            case ENERGY, TOOL -> "energy";
            case EVOLVE -> "evolve";
            case DEVOLVE -> "devolve";
            case STADIUM -> "stadium";
            case HEAL -> "heal";
            case STATUS -> cue.text().endsWith("解除")?"heal":switch(cue.text().split("·",2)[0]) {
                case "中毒" -> "poison";case "灼伤" -> "burn";case "睡眠" -> "sleep";
                case "麻痹" -> "paralysis";case "混乱" -> "confusion";default -> "ability";
            };
            case ATTACK -> cue.text().contains("攻击失败")?"fail":"attack";
            case ABILITY -> "ability";
            case MOVE -> "move";
            case LEAVE -> cue.text().startsWith("击倒")?"knockout":cue.text().contains("放逐")?"lost":"discard";
            case KNOCKOUT -> null; // LEAVE already represents each knocked-out stack.
            case LOST -> "lost";
            case DISCARD -> "discard";
            case SHUFFLE -> "shuffle";
            case PRIZE -> "prize";
            case TURN -> "turn";
            case CHECKUP -> "checkup";
            case RESULT -> cue.seat()==null?"turn":winner?"win":"lose";
        };
    }
}

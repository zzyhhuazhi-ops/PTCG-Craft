package dev.hua.ptcglive.client;

import dev.hua.ptcglive.engine.field.EnergyType;
import java.util.Arrays;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Objects;
import dev.hua.ptcglive.engine.MatchClientView;
import dev.hua.ptcglive.engine.field.BattlefieldState.PokemonView;
import dev.hua.ptcglive.view.MatchPresentation;

/** Public active-card types only. Interrupted transitions continue from the visible mixture. */
final class BattleTableEnvironment {
    static final long TRANSITION_NS=650_000_000L;
    static final int TYPES=EnergyType.values().length;
    static final class Side {
        private EnergyType target=EnergyType.COLORLESS;
        private long started;
        private final float[] from=new float[TYPES];
        final float[] weights=new float[TYPES];
        Side(){weights[EnergyType.COLORLESS.ordinal()]=1;System.arraycopy(weights,0,from,0,TYPES);}
        void update(EnergyType type,long now){
            if(type==null)type=EnergyType.COLORLESS;
            sample(now);
            if(type!=target){System.arraycopy(weights,0,from,0,TYPES);target=type;started=now;}
        }
        private void sample(long now){
            double t=Math.clamp((now-started)/(double)TRANSITION_NS,0,1),smooth=t*t*(3-2*t);
            if(t>=1){Arrays.fill(weights,0);weights[target.ordinal()]=1;return;}
            for(int i=0;i<TYPES;i++)weights[i]=(float)(from[i]*(1-smooth)+(i==target.ordinal()?smooth:0));
        }
    }
    final Side own=new Side(),opponent=new Side();
    private record Change(EnergyType type,long at) {}
    private final ArrayDeque<Change> pending=new ArrayDeque<>();
    private long transitionEnd;
    private EnergyType selected=EnergyType.COLORLESS;
    private long waterStarted;
    private boolean waterArriving;
    private float waterArrival=-1;
    float waterArrival(){return waterArrival;}

    /** Whole-table theme; no hidden cards, bench updates or turn-only changes influence it. */
    static PokemonView changedActive(MatchClientView before,MatchClientView after,List<MatchPresentation.Cue> cues){
        PokemonView selected=null;
        for(var player:after.players()){
            var active=player.active();
            var old=before==null?null:before.players().stream().filter(p->p.id().equals(player.id())).findFirst().map(MatchClientView.Player::active).orElse(null);
            if(!changed(old,active))continue;
            if(selected==null||Objects.equals(player.id(),after.currentPlayer()))selected=active;
        }
        // Opening reveals are simultaneous: use the first turn's active, not list/seat order.
        for(var cue:cues){
            if(!activeChangeCue(cue)||PokemonEntryAnimation.setupReveal(cue))continue;
            for(var player:after.players()){
                var active=player.active();
                var old=before==null?null:before.players().stream().filter(p->p.id().equals(player.id())).findFirst().map(MatchClientView.Player::active).orElse(null);
                if(changed(old,active)&&Objects.equals(cue.seat(),player.id())&&Objects.equals(cue.pokemon(),active.pokemonId()))selected=active;
            }
        }
        return selected;
    }
    private static boolean changed(PokemonView old,PokemonView next){
        return next!=null&&(old==null||!Objects.equals(old.pokemonId(),next.pokemonId())
            ||!Objects.equals(old.topCardId(),next.topCardId())||old.pokemonType()!=next.pokemonType());
    }
    static boolean activeChangeCue(MatchPresentation.Cue cue){
        return switch(cue.kind()){
            case EVOLVE,DEVOLVE -> true;
            case MOVE -> cue.text().startsWith("备战区→战斗位");
            case PLAY -> PokemonEntryAnimation.applies(cue);
            default -> false;
        };
    }
    void reset(EnergyType type,long now){
        pending.clear();selected=type==null?EnergyType.COLORLESS:type;transitionEnd=0;
        waterArriving=false;waterArrival=-1;
        for(var side:new Side[]{own,opponent}){
            side.target=selected;side.started=now-TRANSITION_NS;
            Arrays.fill(side.weights,0);side.weights[selected.ordinal()]=1;
            System.arraycopy(side.weights,0,side.from,0,TYPES);
        }
    }
    void select(EnergyType type,long at){
        if(type==null)type=EnergyType.COLORLESS;
        if(type==selected)return;
        selected=type;
        if(!pending.isEmpty())at=Math.max(at,pending.getLast().at());
        // Same public-journal bound as the screen; a resync resets this queue.
        if(pending.size()>=dev.hua.ptcglive.engine.BattleEventJournal.LIMIT)pending.removeFirst();
        pending.addLast(new Change(type,at));
        transitionEnd=Math.max(transitionEnd,at+TRANSITION_NS);
    }
    void tick(long now){
        while(!pending.isEmpty()&&pending.getFirst().at()<=now){
            var change=pending.removeFirst();update(change.type(),change.type(),change.at());
            waterArriving=change.type()==EnergyType.WATER;waterStarted=change.at();
        }
        own.sample(now);opponent.sample(now);
        waterArrival=waterArriving&&now>=waterStarted&&now-waterStarted<TRANSITION_NS
            ?(float)((now-waterStarted)/(double)TRANSITION_NS):-1;
    }
    boolean locked(long now){return now<transitionEnd;}
    /** Explicit two-material fixture retained for renderer blend tests. Gameplay uses select/tick. */
    void update(EnergyType ownType,EnergyType opponentType,long now){own.update(ownType,now);opponent.update(opponentType,now);}
}

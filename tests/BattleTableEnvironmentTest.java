package dev.hua.ptcglive.client;

import dev.hua.ptcglive.engine.field.EnergyType;
import dev.hua.ptcglive.engine.field.BattlefieldState.PokemonView;
import dev.hua.ptcglive.engine.MatchClientView;
import dev.hua.ptcglive.engine.MatchPhase;
import dev.hua.ptcglive.view.MatchPresentation;
import java.util.List;
import java.util.UUID;

public final class BattleTableEnvironmentTest {
    static void check(boolean v,String s){if(!v)throw new AssertionError(s);}
    public static void main(String[] args){
        for(int fps:new int[]{30,60,120})for(var type:EnergyType.values()){
            var state=new BattleTableEnvironment();long start=2_000_000_000L;
            state.update(type,EnergyType.WATER,start);
            for(int i=0;i<=fps;i++){
                state.update(type,EnergyType.WATER,start+(long)(i*1e9/fps));float sum=0;
                for(float w:state.own.weights){check(w>=0&&w<=1,"invalid opacity");sum+=w;}
                check(Math.abs(sum-1)<1e-5,"transition loses/duplicates energy");
            }
            check(state.own.weights[type.ordinal()]==1,"wrong final theme");
            check(state.opponent.weights[EnergyType.WATER.ordinal()]==1,"opponent theme overwritten by own type");
        }
        var state=new BattleTableEnvironment();long now=3_000_000_000L;
        state.update(EnergyType.FIRE,EnergyType.GRASS,now);state.update(EnergyType.FIRE,EnergyType.GRASS,now+300_000_000L);
        var before=state.own.weights.clone();state.update(EnergyType.WATER,EnergyType.GRASS,now+300_000_000L);
        for(int i=0;i<before.length;i++)check(before[i]==state.own.weights[i],"rapid switch causes visible jump");
        state.update(null,null,now+1_000_000_000L);state.update(null,null,now+2_000_000_000L);
        check(state.own.weights[EnergyType.COLORLESS.ordinal()]==1,"empty active slot must return to neutral");
        themeSelection();timeline();
        System.out.println("Environment: 11 types, 30/60/120 Hz; whole-table active changes, turn/bench/damage negative controls, journal order, deferred contact, queued transitions and reset passed");
    }
    static final UUID A=new UUID(0,1),B=new UUID(0,2),MON_A=new UUID(0,3),MON_B=new UUID(0,4);
    static PokemonView mon(UUID id,String card,EnergyType type,int damage){
        return new PokemonView(id,card,130,damage,List.of(),List.of(),List.of(card),List.of(),List.of(),"",type);
    }
    static MatchClientView view(PokemonView a,PokemonView b,UUID turn,List<PokemonView> bench){
        return new MatchClientView(new UUID(0,99),A,MatchPhase.TURN,3,turn,null,null,List.of(
            new MatchClientView.Player(A,5,40,6,a,bench,List.of(),List.of()),
            new MatchClientView.Player(B,5,40,6,b,List.of(),List.of(),List.of())),List.of(),List.of());
    }
    static MatchPresentation.Cue evolve(UUID seat,PokemonView mon){
        return new MatchPresentation.Cue(MatchPresentation.Kind.EVOLVE,seat,mon.pokemonId(),0,"进化",mon.topCardId());
    }
    static void themeSelection(){
        var grass=mon(MON_A,"bounsweet",EnergyType.GRASS,0);
        var psychic=mon(MON_B,"munkidori",EnergyType.PSYCHIC,0);
        var water=mon(MON_A,"tsareena",EnergyType.WATER,0);
        var initial=view(grass,psychic,A,List.of());
        check(BattleTableEnvironment.changedActive(null,initial,List.of())==grass,"opening must prefer turn seat");
        check(BattleTableEnvironment.changedActive(initial,view(grass,psychic,B,List.of()),List.of())==null,"turn-only change recolors table");
        check(BattleTableEnvironment.changedActive(initial,view(grass,psychic,A,List.of(water)),List.of(evolve(A,water)))==null,"bench change recolors table");
        check(BattleTableEnvironment.changedActive(initial,view(mon(MON_A,"bounsweet",EnergyType.GRASS,50),psychic,A,List.of()),List.of())==null,"damage recolors table");
        check(BattleTableEnvironment.changedActive(initial,view(water,psychic,A,List.of()),List.of(evolve(A,water)))==water,"active evolution must recolor whole table");
        var fire=mon(MON_B,"fire",EnergyType.FIRE,0);var both=view(water,fire,A,List.of());
        check(BattleTableEnvironment.changedActive(initial,both,List.of(evolve(A,water),evolve(B,fire)))==fire,"latest public active event must win");
        check(BattleTableEnvironment.changedActive(initial,both,List.of(evolve(B,fire),evolve(A,water)))==water,"reversed event order must reverse winner");
        var replacement=mon(new UUID(0,5),"bounsweet",EnergyType.GRASS,0);
        check(BattleTableEnvironment.changedActive(initial,view(replacement,psychic,A,List.of()),List.of())==replacement,"same-type replacement must claim theme");
        check(BattleTableEnvironment.changedActive(initial,view(null,psychic,A,List.of()),List.of())==null,"empty KO slot must preserve theme until promotion");
        check(BattleTableEnvironment.changedActive(view(null,psychic,A,List.of()),view(water,psychic,A,List.of()),List.of())==water,"promotion must select new theme");
    }
    static void timeline(){
        long start=10_000_000_000L;
        for(int fps:new int[]{30,60,120}){
            var state=new BattleTableEnvironment();state.reset(EnergyType.GRASS,start);
            state.select(EnergyType.WATER,start+1_850_000_000L);
            state.tick(start+1_849_000_000L);
            check(state.own.weights[EnergyType.GRASS.ordinal()]==1,"theme starts before card contact");
            check(state.waterArrival()<0,"water sheet starts before card contact");
            check(state.locked(start+2_499_000_000L),"presentation unlocks before theme finishes");
            for(int i=0;i<=fps;i++){
                state.tick(start+1_850_000_000L+(long)(i*1e9/fps));
                double age=i/(double)fps;
                check(age<.65?Math.abs(state.waterArrival()-age/.65)<1e-5:state.waterArrival()<0,"water arrival clock depends on frame rate");
                check(java.util.Arrays.equals(state.own.weights,state.opponent.weights),"table split into two themes");
            }
            check(state.own.weights[EnergyType.WATER.ordinal()]==1&&!state.locked(start+2_500_000_000L),"theme completion or lock incorrect");
        }
        var state=new BattleTableEnvironment();state.reset(EnergyType.GRASS,start);
        state.select(EnergyType.WATER,start+1_000_000_000L);state.select(EnergyType.FIRE,start+2_000_000_000L);
        state.tick(start+1_700_000_000L);check(state.own.weights[EnergyType.WATER.ordinal()]==1,"later queued action erased earlier theme");
        state.tick(start+2_300_000_000L);var before=state.own.weights.clone();
        state.select(EnergyType.PSYCHIC,start+2_300_000_000L);state.tick(start+2_300_000_000L);
        check(java.util.Arrays.equals(before,state.own.weights),"interrupted transition jumps");
        state.reset(EnergyType.PSYCHIC,start+2_400_000_000L);state.tick(start+5_000_000_000L);
        check(state.own.weights[EnergyType.PSYCHIC.ordinal()]==1&&!state.locked(start+2_400_000_000L),"resync leaves queued transition or partial blend");
        check(state.waterArrival()<0,"reset leaves water arrival running");
        state.select(EnergyType.WATER,start+6_000_000_000L);state.tick(start+6_200_000_000L);
        check(state.waterArrival()>0,"water arrival positive control missing");
        state.select(EnergyType.FIRE,start+6_200_000_000L);state.tick(start+6_200_000_000L);
        check(state.waterArrival()<0,"non-water transition retains water sheet");
    }
}

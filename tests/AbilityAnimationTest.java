package dev.hua.ptcglive.client;
import dev.hua.ptcglive.view.MatchPresentation.*;
import java.util.List;
public final class AbilityAnimationTest {
    static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
    public static void main(String[] args){
        for(int fps:new int[]{30,60,120})for(int frame=0;frame<=fps*2;frame++){
            double ms=frame*1000./fps,d=AbilityAnimation.dim(ms),a=AbilityAnimation.bannerOpacity(ms);
            check(d>=0&&d<=.4&&a>=0&&a<=1,"bounded board and banner opacity");
            if(ms>=AbilityAnimation.SOURCE_END_MS)check(d==0&&a==0,"source handoff occurs while overlay is still active");
        }
        check(AbilityAnimation.bannerOpacity(67)==1&&AbilityAnimation.bannerOpacity(1400)==1,"reading hold too short");
        check(AbilityAnimation.faceLight(0)==0&&AbilityAnimation.faceLight(100)>.5&&AbilityAnimation.faceLight(200)>.97,"ability face must brighten before 200ms");
        check(AbilityAnimation.faceLight(300)<.5&&AbilityAnimation.rimLight(300)>.95&&AbilityAnimation.rimLight(167)<.3,"printed face must emerge before the outer halo fades");
        check(AbilityAnimation.faceLight(1000)==0&&AbilityAnimation.rimLight(1000)==0,"light obscures the reading hold");
        var cue=new Cue(Kind.ABILITY,null,null,0,"特性",null);
        for(Kind kind:List.of(Kind.DAMAGE,Kind.HEAL,Kind.ENERGY,Kind.DRAW)){
            var result=new Cue(kind,null,null,1,"结果",null);
            check(BattleAnimationTiming.offset(result,List.of(cue,result))>=AbilityAnimation.DURATION_NS,"ability result overlaps reveal");
        }
        check(BattleAnimationTiming.duration(cue)==AbilityAnimation.DURATION_NS,"ability duration mismatch");
        System.out.println("Ability reveal:30/60/120 timestamp geometry, exact return, reading hold and result staging passed");
    }
}

package dev.hua.ptcglive.client;

import dev.hua.ptcglive.view.MatchPresentation.*;
import java.util.List;

public final class CoinAnimationTest {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    public static void main(String[] args){
        check(CoinAnimation.openingAngle(-1)==0,"opening rotation starts before its event");
        check(Math.abs(Math.cos(CoinAnimation.openingAngle(50)))<.0001,"sampled opening edge-on pose was lost");
        check(Math.cos(CoinAnimation.openingAngle(100))<-.9999,"sampled opening back face was lost");
        check(CoinAnimation.openingReveal(1500)==0&&CoinAnimation.openingReveal(1750)==1,"opening reveal left its sampled 1.5–1.75 s window");
        check(CoinAnimation.openingTextAlpha(1600)==0&&CoinAnimation.openingTextAlpha(1750)==1,"text must follow the empty reveal capsule");
        check(CoinAnimation.openingTextAlpha(2450)==0&&CoinAnimation.openingLabelAlpha(2500)>0,"text must leave before the capsule");
        check(CoinAnimation.openingLabelAlpha(2600)==0&&CoinAnimation.opacity(2650,1)==1,"coin/backdrop must hold after the label exits");
        check(CoinAnimation.openingOpacity(2650)==1&&CoinAnimation.openingOpacity(2850)==0,"opening backdrop must clear in sampled 2.65–2.85 s exit");
        check(CoinAnimation.openingExitScale(2700)>.9&&CoinAnimation.openingExitScale(2750)>.4&&CoinAnimation.openingExitScale(2750)<.6,"opening coin must contract through the sampled half-size exit pose");
        check(CoinAnimation.openingExitScale(2800)<.15&&CoinAnimation.openingExitScale(2850)==0,"opening coin must disappear before turn choice");
        check(CoinAnimation.duration(1)==3_000_000_000L,"visual exit must not shorten the confirmed input/AI gate");
        check(CoinAnimation.firstGridTravel(1550)==0&&CoinAnimation.firstGridTravel(1833)==1,"premature first grid move");
        check(CoinAnimation.firstHeight(0)>1.9&&CoinAnimation.firstHeight(300)>.9&&CoinAnimation.firstHeight(600)<.1&&CoinAnimation.firstHeight(1000)==0,"first toss must rise from the lower table and settle into its center");
        check(CoinAnimation.bearing(2)>180&&CoinAnimation.bearing(1)!=CoinAnimation.bearing(3),"grouped coin stamps must be free to occupy the full turn");
        int[] gridLandingMs={2567,3200,3867,4500,5167,5800,6433};
        for(int i=0;i<gridLandingMs.length;i++)
            check(Math.abs(CoinAnimation.landing(i+1)-gridLandingMs[i])<=1000./30,"grouped coin landing outside source sample");
        check(CoinAnimation.duration(8)/1e6>7900&&CoinAnimation.duration(8)/1e6<=7967,"grouped result dismissed outside observed interval");
        for(int fps:new int[]{30,60,120}){
            double previous=0;
            for(int frame=0;frame<=fps*3;frame++){
                double ms=frame*1000./fps,angle=CoinAnimation.openingAngle(ms);
                check(Double.isFinite(angle)&&angle>=previous&&angle<=6*Math.PI,"opening spin reversed or exceeded three turns");
                if(ms>=700)check(Math.cos(angle)>.9999,"opening result remained edge-on after landing");
                for(double alpha:new double[]{CoinAnimation.openingReveal(ms),CoinAnimation.openingTextAlpha(ms),CoinAnimation.openingLabelAlpha(ms),CoinAnimation.openingOpacity(ms),CoinAnimation.openingExitScale(ms)})
                    check(Double.isFinite(alpha)&&alpha>=0&&alpha<=1,"invalid opening layer opacity at "+fps+" FPS");
                previous=angle;
            }
        }
        for(int[] size:new int[][]{{640,360},{320,480},{320,640},{640,240}}){
            double step=CoinAnimation.spacing(size[0],size[1]);
            check(step*1.4<size[0]/2.,"outer coin crosses narrow viewport edge");
            check(step<=size[1]*.20,"rows exceed vertical layout");
        }
        check(CoinAnimation.spacing(640,360)==72,"landscape layout changed");
        var coin=new Cue(Kind.COIN,null,null,0,"硬币·测试：正面",null);
        var effect=new Cue(Kind.DAMAGE,null,null,40,"特性伤害",null);
        var cues=List.of(coin,coin,effect,coin);
        check(CoinAnimation.groupSize(cues,0)==2&&CoinAnimation.groupSize(cues,3)==1,"separate effects merged coin groups");
        for(int count:new int[]{1,2,8,10,64}){
            double end=CoinAnimation.duration(count)/1e6;
            check(end>CoinAnimation.landing(count-1)+1500,"last result has no reading hold");
            check(CoinAnimation.opacity(end,count)==0,"coin overlay retained");
            for(int i=0;i<count;i++){
                check(!CoinAnimation.landed(CoinAnimation.landing(i)-.01,i),"future result disclosed");
                check(CoinAnimation.landed(CoinAnimation.landing(i),i),"confirmed result did not settle");
                check(CoinAnimation.visiblePage(CoinAnimation.start(i),count)==i/9,"page does not follow active coin");
            }
            for(int fps:new int[]{30,60,120})for(int i=0;i<Math.ceil(end*fps/1000);i++){
                double ms=i*1000./fps,a=CoinAnimation.opacity(ms,count);
                check(Double.isFinite(a)&&a>=0&&a<=1,"invalid real-time opacity");
            }
        }
        check(BattleAnimationTiming.offset(effect,List.of(coin,coin,effect))>=CoinAnimation.duration(2),"legacy result before toss sequence completes");
        System.out.println("CoinAnimationTest passed: distinct groups, no future results, last-result hold, pages,30/60/120 timeline and legacy staging");
    }
}

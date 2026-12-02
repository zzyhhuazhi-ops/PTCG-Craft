package dev.hua.ptcglive.client;
import dev.hua.ptcglive.view.MatchPresentation.*;
import java.util.List;
public final class ShuffleAnimationTest {
    private static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    public static void main(String[] args){
        var deck=new PocketTableCamera.Pose(3,.025,-2,1.3,1.8,0,0);
        var cam=new PocketTableCamera(1280,720,new PtcgLiveTableLayout.Rect(0,0,1280,720),PocketTableCamera.Settings.defaults());
        var opponentDeck=deck.angles(0,180);
        var center=cam.project(opponentDeck);
        for(int fps:new int[]{30,60,120})for(int frame=0;frame<=fps;frame++){
            double ms=frame*1000./fps;
            for(int layer=0;layer<ShuffleAnimation.LAYERS;layer++){
                double lift=ShuffleAnimation.lift(ms,layer);
                check(lift>=0&&lift<=1.64,"invalid packet envelope");
                var pose=ShuffleAnimation.pose(cam,opponentDeck,lift,1,90);
                check(pose.width()==deck.width()&&pose.height()==deck.height(),"deck changed card dimensions");
                check(Math.abs(cam.project(pose).y()-center.y()-lift*90)<.02,"world packet diverged from screen path");
                check(Math.abs(pose.yaw()-180-lift*2.5)<1e-9,"opponent sleeve lost its orientation");
                if(layer==0||ms>=650)check(pose.equals(opponentDeck),"deck did not settle");
            }
        }
        for(int layer=1;layer<5;layer++){
            double peak=66+(layer-1)*100;
            check(ShuffleAnimation.lift(peak,layer)>1.5,"missing packet lift");
            check(ShuffleAnimation.lift(peak+50,layer)<1.1,"packet failed to fall");
            if(layer>1)check(ShuffleAnimation.lift(peak,layer-1)>.3,"previous packet disappeared early");
            check(ShuffleAnimation.lift(-1,layer)==0,"queued shuffle rendered early");
        }
        var shuffle=new Cue(Kind.SHUFFLE,null,null,0,"洗牌",null);
        var draw=new Cue(Kind.DRAW,null,null,1,"抽牌 1 张",null);
        check(BattleAnimationTiming.offset(draw,List.of(shuffle,draw))>=BattleAnimationTiming.duration(shuffle),"legacy draw starts before shuffle settled");
        System.out.println("ShuffleAnimationTest passed: four packet lifts, settled deck, wall-clock 30/60/120 samples and draw-after-shuffle");
    }
}

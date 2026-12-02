package dev.hua.ptcglive.client;
import dev.hua.ptcglive.view.MatchPresentation.*;
import dev.hua.ptcglive.client.PtcgLiveTableLayout.Rect;
import java.util.List;
public final class LostZoneAnimationTest {
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    public static void main(String[] args){
        var from=new Rect(500,600,80,110);var to=new Rect(100,400,50,70);
        var start=LostZoneAnimation.pose(from,to,1280,720,0);check(start.width()==80&&start.height()==110,"origin resized before flight");
        for(int fps:new int[]{30,60,120})for(int frame=0;frame<=fps*2;frame++){
            double ms=frame*1000./fps;var p=LostZoneAnimation.pose(from,to,1280,720,ms);
            check(Double.isFinite(p.x())&&Double.isFinite(p.y())&&p.width()>0&&p.height()>0,"invalid card pose");
            check(p.front(),"public cost showed a card back while orbiting");
            if(ms>=LostZoneAnimation.LAND_MS)check(Math.abs(p.x()-125)<.001&&Math.abs(p.y()-435)<.001&&p.width()<3,"card missed portal");
        }
        check(LostZoneAnimation.pose(from,to,1280,720,400).x()<125
            &&LostZoneAnimation.pose(from,to,1280,720,533).x()>125,"orbit missed its return across the portal");
        check(flare(to,100)==0&&flare(to,133)>220&&flare(to,200)<100&&flare(to,240)==0,
            "opening flare failed to crest and collapse before the orbit");
        for(var quality:BattleAnimationEngine.Quality.values()){
            for(int frame=0;frame<=145;frame++){
                double ms=frame*1000./120;
                int[] count={0};
                LostZoneAnimation.portal((x,y,c)->{
                    check(Double.isFinite(x)&&Double.isFinite(y),"invalid portal geometry");
                    count[0]++;
                },to,720,ms,quality);
                check(count[0]<=16000,"unbounded geometry in hand-cost portal");
                if(ms>=LostZoneAnimation.END_MS||quality==BattleAnimationEngine.Quality.OFF)
                    check(count[0]==0,"inactive portal still draws");
            }
        }
        var lost=new Cue(Kind.LOST,null,null,1,"放逐区","card");var draw=new Cue(Kind.DRAW,null,null,1,"抽牌",null);
        check(BattleAnimationTiming.offset(draw,List.of(lost,draw))>=BattleAnimationTiming.duration(lost),"draw before portal closes");
        var tool=new Cue(Kind.TOOL,null,null,-1,"工具放逐","card");
        var returned=new Cue(Kind.TOOL,null,null,-1,"工具回手","card");
        check(BattleAnimationTiming.offset(draw,List.of(tool,draw))>=BattleAnimationTiming.duration(tool),"draw overlaps lost Tool");
        check(BattleAnimationTiming.offset(draw,List.of(returned,draw))<BattleAnimationTiming.duration(tool),"ordinary return acquired Lost Zone delay");
        System.out.println("LostZoneAnimationTest passed: visible origin, shrinking portal arrival, FPS sampling, draw waits for portal");
    }
    private static int flare(Rect zone,double ms){
        int[] alpha={0};
        LostZoneAnimation.portal((x,y,c)->{
            if((c&0xffffff)==0xcafffc)alpha[0]=Math.max(alpha[0],c>>>24);
        },zone,720,ms,BattleAnimationEngine.Quality.HIGH);
        return alpha[0];
    }
}

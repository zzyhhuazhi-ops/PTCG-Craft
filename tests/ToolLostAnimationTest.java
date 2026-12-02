package dev.hua.ptcglive.client;

import dev.hua.ptcglive.client.PtcgLiveTableLayout.Rect;
import dev.hua.ptcglive.view.MatchPresentation.Cue;
import dev.hua.ptcglive.view.MatchPresentation.Kind;

public final class ToolLostAnimationTest {
    public static void main(String[] args){
        var source=new Rect(500,300,90,126);var destination=new Rect(30,600,65,91);
        double[] vx=new double[4],vy=new double[4];
        int[] verticesInRibbon={0};
        ToolLostAnimation.smokeRibbon((x,y,color)->{
            int index=verticesInRibbon[0]++%4;vx[index]=x;vy[index]=y;
            if(index==3){
                double area=0;
                for(int j=0;j<4;j++)area+=vx[j]*vy[(j+1)%4]-vx[(j+1)%4]*vy[j];
                if(area>=0)throw new AssertionError("smoke ribbon culled by GUI winding");
            }
        },0,0,48,.6,1,0xFFEA46DF);
        for(int fps:new int[]{30,60,120})for(var quality:BattleAnimationEngine.Quality.values()){
            for(double ms=-20;ms<=ToolLostAnimation.END_MS+100;ms+=1000.0/fps){
                int[] vertices={0};
                ToolLostAnimation.mesh((x,y,color)->{
                    if(!Double.isFinite(x)||!Double.isFinite(y)||Math.abs(x)>2000||Math.abs(y)>2000)throw new AssertionError("invalid portal geometry");
                    vertices[0]++;
                },destination,ms,quality);
                if(vertices[0]>14000)throw new AssertionError("unbounded portal mesh");
                if((ms<ToolLostAnimation.START_MS||ms>=ToolLostAnimation.END_MS||quality==BattleAnimationEngine.Quality.OFF)&&vertices[0]!=0)
                    throw new AssertionError("expired or disabled portal emitted vertices");
                var pose=ToolLostAnimation.pose(source,destination,ms);
                if(!Double.isFinite(pose.x())||!Double.isFinite(pose.y())||pose.width()<=0||pose.height()<=0)throw new AssertionError("invalid flight");
            }
        }
        var end=ToolLostAnimation.pose(source,destination,ToolLostAnimation.LAND_MS);
        if(Math.abs(end.x()-(destination.x()+destination.width()*.5))>.001||Math.abs(end.y()-(destination.y()+destination.height()*.5))>.001)
            throw new AssertionError("flight misses pile at landing");
        var first=ToolLostAnimation.pose(source,destination,500);
        ToolLostAnimation.pose(source,destination,1000);
        if(!first.equals(ToolLostAnimation.pose(source,destination,500)))throw new AssertionError("seeking changes flight");
        var lost = new Cue(Kind.TOOL,null,null,-1,"工具放逐·00000000-0000-0000-0000-000000000002","tool");
        if(BattleAnimationTiming.duration(lost)!=Math.round(ToolLostAnimation.END_MS*1e6))
            throw new AssertionError("tool input gate does not cover the complete vortex");
        if(whiteArcOpacity(destination,833)<whiteArcOpacity(destination,733)+100)
            throw new AssertionError("missing white ribbon flare after card landing");
        if(whiteArcOpacity(destination,1233)>=whiteArcOpacity(destination,833)/3)
            throw new AssertionError("white flare outlasted the smoke");
        System.out.println("ToolLostAnimationTest passed: 30/60/120 FPS, bounded mesh, expiry, landing, deterministic seeking, second white flare and full Tool input gate");
    }
    private static int whiteArcOpacity(Rect pile,double ms){
        int[] brightest={0};
        ToolLostAnimation.mesh((x,y,rgba)->{
            if((rgba&0xFFFFFF)==0xFAF5FF)brightest[0]=Math.max(brightest[0],rgba>>>24);
        },pile,ms,BattleAnimationEngine.Quality.HIGH);
        return brightest[0];
    }
}

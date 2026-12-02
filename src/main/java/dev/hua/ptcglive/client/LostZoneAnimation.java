package dev.hua.ptcglive.client;

import dev.hua.ptcglive.client.PtcgLiveTableLayout.Rect;

/** Face-up cost of Lost Vacuum. The screen-space orbit is centered on the owner's public zone. */
final class LostZoneAnimation {
    static final double LAND_MS=767, END_MS=1200;
    static final long DURATION_NS=(long)(END_MS*1e6);
    // Source center in a 640x360 frame, relative size, roll, pitch. The printed
    // face stays visible even when the orbit briefly presents a narrow edge.
    private static final double[][] ORBIT={
        {133,250,165.5,1,0,0},{167,253.5,161.5,.94,0,0},
        {200,262,149.5,.85,0,0},{233,268.5,133.5,.74,0,0},
        {267,264.5,116.5,.64,0,0},{300,241.5,103.5,.56,0,0},
        {333,191.5,97.5,.49,0,0},{367,152.5,103,.44,-30,0},
        {400,143.5,125,.40,-66,38},{433,160.5,142,.33,-97,70},
        {467,182.5,142,.31,-124,62},{500,192.5,129.5,.28,-148,22},
        {533,192.5,119.5,.24,-195,5},{567,182.5,113.5,.22,-240,0},
        {600,170,116.5,.18,-278,14},{633,160.5,123,.15,-317,20},
        {667,156.5,133,.12,-345,12},{700,159,142,.09,-374,10},
        {733,165,146,.05,-400,38},{767,172,126,.015,-430,65}
    };

    static EvolutionAnimation.Pose pose(Rect from,Rect to,int viewportWidth,int viewportHeight,double ms){
        double cx=to.x()+to.width()*.5,cy=to.y()+to.height()*.5;
        double height=Math.min(viewportHeight*.342,viewportWidth*.42);
        double width=height*63/88,scale=height/123;
        // Bound the initial read and the outward swing on a narrow viewport.
        scale=Math.max(0,Math.min(scale,(viewportWidth-cx-width*.5)/97));
        double x=cx+(250-172)*scale,y=cy+(165.5-126)*scale;
        if(ms<133){
            double t=BattleMotion.out(Math.clamp(ms/100,0,1));
            return new EvolutionAnimation.Pose(lerp(from.x()+from.width()*.5,x,t),lerp(from.y()+from.height()*.5,y,t),
                lerp(from.width(),width,t),lerp(from.height(),height,t),1,0,0,0);
        }
        int i=1;
        while(i<ORBIT.length-1&&ms>ORBIT[i][0])i++;
        double[] a=ORBIT[i-1],b=ORBIT[i];
        double t=Math.clamp((ms-a[0])/(b[0]-a[0]),0,1);
        double size=lerp(a[3],b[3],t);
        return new EvolutionAnimation.Pose(cx+(lerp(a[1],b[1],t)-172)*scale,
            cy+(lerp(a[2],b[2],t)-126)*scale,width*size,height*size,1,
            lerp(a[4],b[4],t),0,lerp(a[5],b[5],t));
    }

    static void portal(BattleEffectMesh.Sink out,Rect zone,int viewportHeight,double ms,BattleAnimationEngine.Quality quality){
        if(quality==BattleAnimationEngine.Quality.OFF||ms<0||ms>=END_MS)return;
        int width=Math.max(zone.width(),(int)Math.round(viewportHeight*.125));
        var area=new Rect(zone.x()+(zone.width()-width)/2,zone.y()+(zone.height()-width)/2,width,width);
        double x=area.x()+width*.5,y=area.y()+width*.5;
        double core=Math.min(1,ms/65)*Math.min(1,(END_MS-ms)/140);
        BattleEffectMesh.glow(out,x,y,width*.35,width*.24,BattleEffects.alpha(0xFF26135B,core));
        if(ms>=165){
            double t=(ms-165)/(END_MS-165);
            double fog=Math.clamp((ms-220)/85,0,1)*(1-BattleMotion.smooth((ms-460)/265));
            double light=Math.clamp((ms-165)/34,0,1)*(1-BattleMotion.smooth((ms-1050)/150))
                *(.52+1.2*bump(ms,223,120)+1.5*bump(ms,705,125)+1.15*bump(ms,950,110));
            ToolLostAnimation.vortex(out,area,lerp(ToolLostAnimation.START_MS,ToolLostAnimation.END_MS,t),quality,
                fog*.45,0);
            if(fog>0){
                for(int arm=0;arm<4;arm++)
                    vapor(out,x,y,width,fog,arm,ms);
            }
            filaments(out,x,y,width,ms,light,quality);
        }
        double flare=ms<=133?Math.clamp((ms-108)/25,0,1):Math.clamp((228-ms)/95,0,1);
        if(flare<=0)return;
        y-=width*.16;
        BattleEffectMesh.glow(out,x,y,width*1.4,width*1.15,BattleEffects.alpha(0xFFF35EFF,flare*flare));
        BattleEffectMesh.band(out,x,y,width*1.1,width*1.06,.59,.86,0x00F55BF2,BattleEffects.alpha(0xFFF55BF2,flare*.47));
        BattleEffectMesh.band(out,x,y,width*1.1,width*1.06,.86,1.08,BattleEffects.alpha(0xFFF55BF2,flare*.47),0x00F55BF2);
        int light=BattleEffects.alpha(0xFFCAFFFC,flare);
        BattleEffectMesh.glow(out,x,y,width*1.05,width*.023,light);
        for(int axis=0;axis<4;axis++){
            double ux=axis==0?1:axis==2?-1:0,uy=axis==1?1:axis==3?-1:0;
            double length=width*(ux==0?.37:.46)*(.4+.6*flare),base=width*.082;
            out.vertex(x-uy*base,y+ux*base,light);
            out.vertex(x+ux*length,y+uy*length,light&0xFFFFFF);
            out.vertex(x+uy*base,y-ux*base,light);
            out.vertex(x,y,light);
        }
    }

    private static double lerp(double a,double b,double t){return a+(b-a)*t;}
    private static void vapor(BattleEffectMesh.Sink out,double x,double y,double width,double fog,int arm,double ms){
        double phase=arm*Math.PI*.5-ms*.0062;
        double oldX=0,oldY=0,oldDx=0,oldDy=0;
        int hue=arm%2==0?0x00FA24CA:0x00AB24DD,oldColor=hue;
        for(int i=0;i<=24;i++){
            double t=i/24.,angle=phase+t*(2.0+.3*Math.sin(arm))+.07*Math.sin(4*t+phase);
            double radius=width*(.42+.65*t+.045*Math.sin(3*angle+arm));
            double extent=width*(.024+.106*Math.sin(Math.PI*t))*(.85+.15*Math.sin(7*t+phase));
            double cos=Math.cos(angle),sin=.80*Math.sin(angle);
            double px=x+radius*cos,py=y+radius*sin,dx=extent*cos,dy=extent*sin;
            int color=BattleEffects.alpha(0xFF000000|hue,fog*Math.pow(Math.sin(t*Math.PI),.65));
            if(i>0){
                out.vertex(oldX-oldDx,oldY-oldDy,hue);out.vertex(px-dx,py-dy,hue);
                out.vertex(px,py,color);out.vertex(oldX,oldY,oldColor);
                out.vertex(oldX,oldY,oldColor);out.vertex(px,py,color);
                out.vertex(px+2*dx,py+2*dy,hue);out.vertex(oldX+2*oldDx,oldY+2*oldDy,hue);
            }
            oldX=px;oldY=py;oldDx=dx;oldDy=dy;oldColor=color;
        }
    }
    private static void filaments(BattleEffectMesh.Sink out,double x,double y,double width,double ms,
                                  double light,BattleAnimationEngine.Quality quality){
        if(light<=0)return;
        double t=Math.clamp((ms-200)/900,0,1),phase=ms*.016;
        double radius=width*(.94-.61*t+.16*bump(ms,705,115));
        double axis=-.08-1.25*BattleMotion.smooth((ms-265)/440)+2.03*BattleMotion.smooth((ms-715)/260);
        double ct=Math.cos(axis),st=Math.sin(axis);
        int segments=quality==BattleAnimationEngine.Quality.LOW?18:30;
        for(int strand=0;strand<2;strand++){
            double lastX=0,lastY=0;
            for(int i=0;i<=segments;i++){
                double p=i/(double)segments,u=2*Math.PI*p+phase+strand*.88;
                double dx=radius*(.79*Math.cos(u)+.17*Math.cos(2*u-phase+strand*.46));
                double dy=radius*(.35*Math.sin(2*u+phase*.22+strand*.58)+.17*Math.sin(3*u+.7*phase)
                    +.085*Math.sin(7*u-phase+strand)+.034*Math.sin(11*u+.7*phase));
                double xx=x+dx*ct-dy*st,yy=y+dx*st+dy*ct;
                if(i>0){
                    double crest=.5+.5*Math.sin(u+phase*.3);
                    double opacity=light*(.3+.7*crest)*Math.sin(Math.PI*p)* (strand==0?1:.65);
                    double thick=width*(.013+.047*crest);
                    BattleEffectMesh.line(out,lastX,lastY,xx,yy,thick*3.9,BattleEffects.alpha(0xFFBDA0FF,opacity*.23));
                    BattleEffectMesh.line(out,lastX,lastY,xx,yy,thick*1.9,BattleEffects.alpha(0xFFEBDBFF,opacity*.55));
                    BattleEffectMesh.line(out,lastX,lastY,xx,yy,thick,BattleEffects.alpha(0xFFFFFAFF,opacity));
                }
                lastX=xx;lastY=yy;
            }
        }
    }
    private static double bump(double ms,double peak,double radius){
        return BattleMotion.smooth(1-Math.abs(ms-peak)/radius);
    }
}

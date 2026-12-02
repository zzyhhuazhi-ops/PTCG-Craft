package dev.hua.ptcglive.client;

import dev.hua.ptcglive.client.PtcgLiveTableLayout.Rect;
import static dev.hua.ptcglive.client.BattleEffects.alpha;

/** Live Lost Vacuum zone transport, adapted to our visible Lost Zone pile. Millisecond sampling only. */
final class ToolLostAnimation {
    static final double START_MS=300,LAND_MS=700,END_MS=1400;
    private ToolLostAnimation() { }
    static EvolutionAnimation.Pose pose(Rect from,Rect to,double ms){
        double p=Math.clamp((ms-START_MS)/(LAND_MS-START_MS),0,1),ease=1-Math.pow(1-p,2);
        double size=1-Math.pow(p,3)*.96;
        double x=from.x()+from.width()*.5+(to.x()+to.width()*.5-from.x()-from.width()*.5)*ease;
        double dy=to.y()+to.height()*.5-from.y()-from.height()*.5;
        // Bend toward the destination row, away from the near-side avatar HUD.
        double y=from.y()+from.height()*.5+dy*ease+Math.signum(dy)*Math.sin(p*Math.PI)*to.height()*.5;
        return new EvolutionAnimation.Pose(x,y,to.width()*size,to.height()*size,1+2*p,110*p,0,25*Math.sin(p*Math.PI));
    }
    static void mesh(BattleEffectMesh.Sink out,Rect pile,double ms,BattleAnimationEngine.Quality quality){
        if(quality==BattleAnimationEngine.Quality.OFF||ms<START_MS||ms>=END_MS)return;
        double age=ms-START_MS;
        double tail=Math.clamp((age-640)/(END_MS-START_MS-640),0,1);
        double a=Math.min(1,age/90)*(1-tail*tail*(3-2*tail));
        double ribbonFade=1-Math.clamp((age-730)/310,0,1);
        double pulse=BattleAnimationEngine.tool().sample("lost.arc.light",ms,1);
        vortex(out,pile,ms,quality,a,a*ribbonFade*pulse);
    }
    static void vortex(BattleEffectMesh.Sink out,Rect pile,double ms,BattleAnimationEngine.Quality quality,double a,double strandLight){
        double age=ms-START_MS,t=age/(END_MS-START_MS);
        double x=pile.x()+pile.width()*.5,y=pile.y()+pile.height()*.5,r=pile.width()*.8;
        // A dark opening with broad, broken violet clouds, not a solid ring or screen flash.
        BattleEffectMesh.glow(out,x,y,r*.9,r*.8,alpha(0xFF17154C,a));
        BattleEffectMesh.ellipse(out,x,y,r*.32,r*.23,alpha(0xFF20174D,a*.65));
        int clouds=quality==BattleAnimationEngine.Quality.LOW?5:9;
        for(int i=0;i<clouds;i++){
            double angle=i*Math.PI*2/clouds-age*.006,scale=.62+.17*Math.sin(i*2.4+age*.004);
            BattleEffectMesh.glow(out,x+Math.cos(angle)*r*scale,y+Math.sin(angle)*r*scale*.83,r*.65,r*.48,
                alpha(i%2==0?0xFFE23CEF:0xFF763ADD,a*(.55+.24*Math.sin(i+age*.007))));
        }
        smokeRibbon(out,x,y,r,age*.0046,a*.64,0xFF231A57);
        smokeRibbon(out,x,y,r*.89,age*.0046+2.8,a*.55,0xFFB748E4);
        // The white ribbons fold in depth, then collapse while the violet mist is still visible.
        int loops=quality==BattleAnimationEngine.Quality.LOW?2:3;
        if(strandLight<=0)return;
        double axis=Math.toRadians(BattleAnimationEngine.tool().sample("lost.arc.tilt",ms,0));
        for(int i=0;i<loops;i++){
            double phase=age*.011+i*2.1,rad=r*(.48+.09*Math.sin(phase*.7))*(1-t*.65);
            double tilt=axis+.24*Math.sin(phase*.46),ct=Math.cos(tilt),st=Math.sin(tilt);
            for(int j=0;j<20;j++){
                if((j+i*3)%11==0)continue;
                double u=j*Math.PI*2/20,v=(j+1)*Math.PI*2/20;
                double r0=rad*(1+.36*Math.sin(u*2+phase)+.2*Math.cos(u*5-phase*1.4));
                double r1=rad*(1+.36*Math.sin(v*2+phase)+.2*Math.cos(v*5-phase*1.4));
                double ux=Math.cos(u+phase)*r0,uy=(Math.sin(u+phase)*.68+.26*Math.sin(2*u-phase))*r0;
                double vx=Math.cos(v+phase)*r1,vy=(Math.sin(v+phase)*.68+.26*Math.sin(2*v-phase))*r1;
                double x0=x+ct*ux-st*uy,y0=y+st*ux+ct*uy;
                double x1=x+ct*vx-st*vy,y1=y+st*vx+ct*vy;
                double front=.5+.5*Math.cos((u+v)*.5-phase);
                double light=strandLight*(.28+.72*front);
                BattleEffectMesh.line(out,x0,y0,x1,y1,Math.max(.7,pile.width()*(.04+.055*front)),alpha(0xFFD0ACFF,light*.38));
                BattleEffectMesh.line(out,x0,y0,x1,y1,Math.max(.4,pile.width()*(.009+.024*front)),alpha(0xFFFAF5FF,light));
            }
        }
    }

    static void smokeRibbon(BattleEffectMesh.Sink out,double x,double y,double r,double phase,double opacity,int hue){
        double px=0,py=0,pdx=0,pdy=0;
        int previous=hue&0xFFFFFF,clear=previous;
        for(int i=0;i<=18;i++){
            double t=i/18.,angle=phase+t*3.9,cos=Math.cos(angle),sin=Math.sin(angle);
            double radius=r*(.97-.51*t+.06*Math.sin(3*angle));
            double width=r*(.09+.085*Math.sin(Math.PI*t));
            double cx=x+cos*radius,cy=y+.78*sin*radius,dx=cos*width,dy=.78*sin*width;
            int color=alpha(hue,opacity*Math.sin(Math.PI*t));
            if(i>0){
                // Match the GUI's front face around the spiral's increasing angle.
                out.vertex(px-pdx,py-pdy,clear);out.vertex(cx-dx,cy-dy,clear);
                out.vertex(cx,cy,color);out.vertex(px,py,previous);
                out.vertex(px,py,previous);out.vertex(cx,cy,color);
                out.vertex(cx+dx,cy+dy,clear);out.vertex(px+pdx,py+pdy,clear);
            }
            px=cx;py=cy;pdx=dx;pdy=dy;previous=color;
        }
    }
}

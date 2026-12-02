package dev.hua.ptcglive.client;

import dev.hua.ptcglive.engine.field.EnergyType;

/** Rebuilt water shell and fire vortex, authored from observed silhouettes rather than extracted assets. */
final class ElementalImpactRenderer {
    private static int tint(int rgb,double a){return ((int)(Math.clamp(a,0,1)*255)<<24)|(rgb&0xFFFFFF);}
    static void draw(net.minecraft.client.gui.DrawContext c,BattleAnimationEngine.Definition d,EnergyType type,
                     double x,double y,double size,double seconds,BattleAnimationEngine.Quality quality){
        if(quality==BattleAnimationEngine.Quality.OFF||seconds<0||seconds*1000>d.timeline().durationMs-d.timeline().impactMs)return;
        double ms=d.timeline().impactMs+seconds*1000;
        boolean reduced=quality!=BattleAnimationEngine.Quality.HIGH;
        if(ElementalImpactShader.draw(c,type,x,y,size,seconds,
            Math.clamp(d.timeline().sample("burst.core",ms,0),0,1),Math.clamp(d.timeline().sample("burst.shell",ms,0),0,1),
            Math.clamp(d.timeline().sample("fragment.spread",ms,0),0,2),reduced)){
            if(type==EnergyType.WATER)waterFragments(BattleEffects.mesh(c),x,y,size,seconds,
                Math.clamp(d.timeline().sample("burst.shell",ms,0),0,1),Math.clamp(d.timeline().sample("fragment.spread",ms,0),0,2),quality);
            return;
        }
        draw(BattleEffects.mesh(c),d,type,x,y,size,seconds,quality);
    }
    static void draw(BattleEffectMesh.Sink sink,BattleAnimationEngine.Definition d,EnergyType type,
                     double x,double y,double size,double seconds,BattleAnimationEngine.Quality quality) {
        if(quality==BattleAnimationEngine.Quality.OFF||seconds<0||seconds*1000>d.timeline().durationMs-d.timeline().impactMs)return;
        double ms=d.timeline().impactMs+seconds*1000;
        double core=Math.clamp(d.timeline().sample("burst.core",ms,0),0,1);
        double shell=Math.clamp(d.timeline().sample("burst.shell",ms,0),0,1);
        double spread=Math.clamp(d.timeline().sample("fragment.spread",ms,0),0,2);
        if(core<=0&&shell<=0)return;
        if(type==EnergyType.WATER)water(sink,x,y,size,seconds,core,shell,spread,quality);
        else if(type==EnergyType.FIRE)fire(sink,x,y,size,seconds,core,shell,spread,quality);
    }
    private static void water(BattleEffectMesh.Sink sink,double x,double y,double s,double t,double core,double shell,double spread,BattleAnimationEngine.Quality q) {
        BattleEffectMesh.glow(sink,x,y,s*1.15,tint(0xFF46D6FF,Math.max(core,shell)*.85));
        BattleEffectMesh.glow(sink,x,y,s*.8,tint(0xFFB8FFFF,shell*.9));
        BattleEffectMesh.ellipse(sink,x,y,s*.92,s*.92,tint(0xFFEFFFFF,core));
        int segments=q.branches*4;
        double radius=s*(.65+.12*spread);
        for(int i=0;i<segments;i++) {
            double a=i*Math.PI*2/segments,b=(i+1)*Math.PI*2/segments;
            double ra=radius*(1+.065*Math.sin(a*5+t*10)),rb=radius*(1+.065*Math.sin(b*5+t*10));
            double px=x+Math.cos(a)*ra,py=y+Math.sin(a)*ra,tx=x+Math.cos(b)*rb,ty=y+Math.sin(b)*rb;
            BattleEffectMesh.line(sink,px,py,tx,ty,s*.14,tint(0xFF59E7FF,shell*.7));
            BattleEffectMesh.line(sink,px,py,tx,ty,Math.max(1,s*.035),tint(0xFFE5FFFF,shell*.9));
        }
        waterFragments(sink,x,y,s,t,shell,spread,q);
    }
    private static void waterFragments(BattleEffectMesh.Sink sink,double x,double y,double s,double t,double shell,double spread,BattleAnimationEngine.Quality q){
        if(shell<=0)return;
        for(int i=0;i<6+q.branches/2;i++) {
            double age=t-.13-(i%4)*.043;
            if(age<=0)continue;
            double phase=Math.min(1,age/(.36+.11*(i%3)));
            double opacity=shell*Math.sin(Math.PI*phase);
            if(opacity<.015)continue;
            double angle=(i/2)*2.399+(i%2)*.22+.09*Math.sin(i*5);
            double dx=Math.cos(angle),dy=Math.sin(angle);
            double travel=s*(.61+.12*spread+(.40+.09*(i%3))*phase);
            double cx=x+dx*travel,cy=y+dy*travel+s*.19*phase*phase;
            double width=s*(.030+.012*(i%3))*Math.sqrt(opacity),length=width*(1.5+.65*(1-phase));
            double prevX=0,prevY=0;
            for(int j=0;j<=10;j++){
                double arc=2*Math.PI*j/10,along=Math.cos(arc);
                double across=Math.sin(arc)*width*(1-.34*along);
                double px=cx+dx*along*length-dy*across,py=cy+dy*along*length+dx*across;
                if(j>0){
                    int lit=tint(0xFFCAFFFF,opacity*.94),edge=tint(0xFF39BBF5,opacity*.61);
                    sink.vertex(cx-width*.22,cy-width*.28,lit);sink.vertex(px,py,edge);
                    sink.vertex(prevX,prevY,edge);sink.vertex(cx-width*.22,cy-width*.28,lit);
                }
                prevX=px;prevY=py;
            }
        }
    }
    private static void fire(BattleEffectMesh.Sink sink,double x,double y,double s,double t,double core,double shell,double spread,BattleAnimationEngine.Quality q) {
        double late=BattleMotion.smooth((t-.32)/.38);
        BattleEffectMesh.glow(sink,x,y,s*1.35,tint(0xFFFFAC24,Math.max(core,shell)*.8));
        BattleEffectMesh.glow(sink,x,y,s*.9,tint(0xFFFFE259,shell*.6));
        // Curved tongues break into separate sheets as they rotate out of the flash.
        int lobes=Math.min(8,q.branches+3);
        for(int i=0;i<lobes;i++) {
            double start=i*2.399+t*(2.4+.22*(i%3)),sweep=1.45+.48*Math.sin(i*3.8-t*5);
            double previousX=0,previousY=0,previousOuterX=0,previousOuterY=0;
            int hot=tint(late>.5?0xFFFF9D17:0xFFFFEE79,shell*(.72+.17*Math.sin(i+t*4)));
            int rim=tint(late>.5?0xFFFF6304:0xFFFFBD2F,shell*.36);
            for(int j=0;j<=8;j++){
                double u=j/8.,a=start+sweep*u,r=s*(.32+.38*u+.07*Math.sin(6*u+i+t*3));
                double thick=s*Math.sin(Math.PI*u)*(.14+.065*Math.sin(i-t*6));
                double dx=Math.cos(a),dy=Math.sin(a);
                double innerX=x+dx*(r-thick),innerY=y+dy*(r-thick);
                double outerX=x+dx*(r+thick),outerY=y+dy*(r+thick);
                if(j>0){
                    sink.vertex(previousX,previousY,hot);sink.vertex(innerX,innerY,hot);
                    sink.vertex(outerX,outerY,rim);sink.vertex(previousOuterX,previousOuterY,rim);
                }
                previousX=innerX;previousY=innerY;previousOuterX=outerX;previousOuterY=outerY;
            }
        }
        int segments=Math.max(32,q.branches*8);
        for(int i=0;i<segments;i++) {
            double a=i*Math.PI*2/segments,b=(i+1)*Math.PI*2/segments;
            double r=s*(.70+.065*Math.sin(a*3-t*8)),rr=s*(.70+.065*Math.sin(b*3-t*8));
            BattleEffectMesh.line(sink,x+Math.cos(a)*r,y+Math.sin(a)*r,x+Math.cos(b)*rr,y+Math.sin(b)*rr,
                Math.max(.7,s*.035),tint(0xFFFFFFB2,shell*(1-late)*(.46+.40*Math.sin(a*2-t*9))));
        }
        for(int i=0;i<15;i++) {
            double a=i*2.399+.14*Math.sin(t*19+i),reach=s*(.7+.55*(.5+.5*Math.sin(i*7.3)))*(.84+.16*Math.sin(t*24+i)),w=s*(.025+.04*(.5+.5*Math.sin(i*4.1)));
            double dx=Math.cos(a),dy=Math.sin(a);int color=tint(0xFFFFFFC2,core);
            sink.vertex(x-dy*w,y+dx*w,color);sink.vertex(x+dx*reach,y+dy*reach,color);
            sink.vertex(x+dy*w,y-dx*w,color);sink.vertex(x,y,color);
        }
        BattleEffectMesh.ellipse(sink,x,y,s*.49,s*.52,tint(0xFFFFFFF6,Math.min(1,core*1.55)));
    }
}

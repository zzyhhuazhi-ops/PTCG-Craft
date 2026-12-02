package dev.hua.ptcglive.client;

import dev.hua.ptcglive.client.PtcgLiveTableLayout.Rect;
import dev.hua.ptcglive.view.MatchPresentation.Cue;
import dev.hua.ptcglive.view.MatchPresentation.Kind;
import java.util.Objects;

/** Shared front-facing reveal for effect exchange and a single KO replacement.
 * References: wQEQlaFtchA129.3..130.9s and idmdbTxFvFQ181.45..183.05s. */
final class SwitchAnimation {
    static final double RETURN_MS=1000, OUT_START_MS=1100, OUT_END_MS=1500, LAND_MS=1600;
    static final long DURATION_NS=1_800_000_000L;
    static boolean replacement(Cue c){return c.kind()==Kind.MOVE&&c.text().equals("备战区→战斗位·替补");}
    static boolean applies(Cue c){return c.kind()==Kind.MOVE&&(c.text().endsWith("·效果")||replacement(c));}
    static boolean incoming(Cue c){return c.text().startsWith("备战区→战斗位");}
    static boolean pair(Cue a,Cue b){
        return applies(a)&&applies(b)&&!replacement(a)&&!replacement(b)&&a.seat()!=null&&a.pokemon()!=null&&b.pokemon()!=null
            &&Objects.equals(a.seat(),b.seat())&&!a.pokemon().equals(b.pokemon())&&incoming(a)!=incoming(b);
    }
    static double outgoingTime(double ms){return Math.clamp((ms-OUT_START_MS)/(OUT_END_MS-OUT_START_MS),0,1)*700;}
    static EvolutionAnimation.Pose reveal(Rect from,Rect stage,double ms){
        double p=smooth((ms-65)/255);
        // Two turns: back at 150 and 250 ms, edge on at 300 ms, face on at 350 ms.
        double flip=1+smooth((ms-88)/64)+smooth((ms-152)/53)+smooth((ms-205)/53)+smooth((ms-258)/84);
        return new EvolutionAnimation.Pose(mix(cx(from),cx(stage),p),mix(cy(from),cy(stage),p),
            mix(from.width(),stage.width(),p),mix(from.height(),stage.height(),p),flip,
            -8*Math.sin(Math.PI*p),0,0);
    }
    static Rect heldFace(Rect stage){
        int w=(int)Math.round(stage.width()*.74),h=(int)Math.round(stage.height()*.74);
        return new Rect((int)Math.round(cx(stage)-w*.5),(int)Math.round(cy(stage)-stage.height()*.07-h*.5),w,h);
    }
    static double effectDrop(double ms){return smooth((ms-1390)/165);}
    static EvolutionAnimation.Pose shrinkToHold(Rect stage,Rect hold,double ms){
        return faceBetween(stage,hold,smooth((ms-1050)/155));
    }
    static EvolutionAnimation.Pose faceBetween(Rect stage,Rect target,double p){
        return new EvolutionAnimation.Pose(mix(cx(stage),cx(target),p),mix(cy(stage),cy(target),p),
            mix(stage.width(),target.width(),p),mix(stage.height(),target.height(),p),1,0,0,0);
    }
    static EvolutionAnimation.Pose replacementReveal(Rect from,Rect stage,double ms){
        // The reference shows the public back twice, with the final edge-on frame inside the flash.
        double p=smooth((ms-43)/235);
        double flip=1+smooth((ms-72)/62)+smooth((ms-134)/36)+smooth((ms-170)/62)+smooth((ms-232)/70);
        double scale=.91+.09*smooth((ms-310)/380);
        return new EvolutionAnimation.Pose(mix(cx(from),cx(stage),p),mix(cy(from),cy(stage),p),
            mix(from.width(),stage.width()*scale,p),mix(from.height(),stage.height()*scale,p),flip,
            -5*Math.sin(Math.PI*p)-3*p*(1-smooth((ms-302)/380)),0,0);
    }
    static Rect replacementHold(Rect target,Rect stage,int screenHeight){
        int h=(int)Math.round(Math.max(target.height(),Math.min(target.height()*1.5,stage.height()*.64)));
        int w=(int)Math.round(h*stage.width()/(double)stage.height());
        double y=cy(target)-Math.min(target.height(),screenHeight*.17)-h*.5;
        return new Rect((int)Math.round(cx(target)-w*.5),(int)Math.round(Math.max(screenHeight*.07,y)),w,h);
    }
    static double replacementRise(double ms){return smooth((ms-1020)/193);}
    static double replacementDrop(double ms){
        return .96*smooth((ms-1300)/158)+.04*smooth((ms-1458)/92);
    }
    static double landingLight(double ms){return smooth((ms-1405)/90)*(1-smooth((ms-1530)/230));}
    static void replacementGlow(BattleEffectMesh.Sink out,Rect stage,double ms,boolean low){
        if(ms<=234||ms>=445)return;
        double pulse=smooth((ms-234)/30)*(1-smooth((ms-284)/85));
        double r=stage.height()*(.44+.39*smooth((ms-234)/62));
        double x=cx(stage),y=cy(stage);
        if(pulse>0){
            int white=alpha(0xFFFFFFFF,pulse),cyan=alpha(0xFFE7FFFF,pulse*.97);
            double core=1-.28*smooth((ms-267)/55);
            BattleEffectMesh.band(out,x,y,r,r,0,.48*core,white,white);
            BattleEffectMesh.band(out,x,y,r,r,.48*core,.72*core,white,cyan);
            BattleEffectMesh.band(out,x,y,r,r,.72*core,1,cyan,0x0066CFFF);
        }
        double tail=smooth((ms-257)/40)*(1-smooth((ms-305)/140));
        if(tail>0){
            BattleEffectMesh.ring(out,x,y,r*.88,1,r*.03,alpha(0xFFBCFBFF,tail*.55));
            int count=low?4:8;
            for(int i=0;i<count;i++){
                double angle=i*Math.PI*2/count+i*.13,radius=r*(.86+.1*Math.sin(i*4.1));
                BattleEffectMesh.glow(out,x+Math.cos(angle)*radius,y+Math.sin(angle)*radius,r*.09,
                    alpha(0xFFD7FAFF,tail*.7));
            }
        }
    }
    // A white ridge with blue light bleeding into both sides. The smoky outer
    // edge rolls around the card independently of the nearly circular core.
    private static final double[] DISTANCE={-.22,-.104,-.025,.020,.068,.15,.22};
    private static final int[] COLOR={0x00638FFF,0xAA91B5FF,0xFFF1FFFF,0xFFF8FFFF,0xDFACDFFF,0x725998FF,0x004E88FF};
    static void glow(BattleEffectMesh.Sink out,Rect stage,double ms,boolean low){
        if(ms<=302||ms>=900)return;
        double power=smooth((ms-302)/59)*(1-.72*smooth((ms-550)/270)-.28*smooth((ms-710)/190));
        double radius=.56+.15*smooth((ms-315)/205);
        double rim=1-smooth((ms-555)/290)*.75;
        int segments=low?32:64;
        double x=cx(stage),y=cy(stage),h=stage.height();
        double vapor=power*(1-smooth((ms-510)/200));
        int wisps=low?5:9;
        for(int k=0;k<wisps&&vapor>.005;k++){
            double a=-Math.PI+(k+.35)*Math.PI*1.95/wisps+.09*Math.sin(k*3.7+ms*.008);
            double r=radius-.14+.055*Math.cos(k*1.7);
            double size=h*(.25+.07*Math.sin(k*2.4));
            BattleEffectMesh.glow(out,x+Math.cos(a)*r*h,y+Math.sin(a)*r*h,size,size*.83,alpha(0xFFDEF4FF,.9*vapor));
        }
        if(vapor>.005)mist(out,x,y,h,radius,ms,vapor,low);
        for(int i=0;i<segments;i++){
            double a=i*(Math.PI*2/segments),b=(i+1)*(Math.PI*2/segments);
            double ax=Math.cos(a)*h,ay=Math.sin(a)*h,bx=Math.cos(b)*h,by=Math.sin(b)*h;
            double spreadA=wispSpread(a,ms),spreadB=wispSpread(b,ms);
            double ra=radius+DISTANCE[0]*rim*spreadA,rb=radius+DISTANCE[0]*rim*spreadB;
            for(int k=1;k<DISTANCE.length;k++){
                // The spread affects the soft edges, while the white ridge holds its shape.
                double d=DISTANCE[k]*rim;
                double nextA=radius+d*(Math.abs(d)<.022?1:spreadA);
                double nextB=radius+d*(Math.abs(d)<.022?1:spreadB);
                int inner=alpha(COLOR[k-1],(COLOR[k-1]>>>24)/255.*power);
                int outer=alpha(COLOR[k],(COLOR[k]>>>24)/255.*power);
                out.vertex(x+ax*ra,y+ay*ra,inner);out.vertex(x+bx*rb,y+by*rb,inner);
                out.vertex(x+bx*nextB,y+by*nextB,outer);out.vertex(x+ax*nextA,y+ay*nextA,outer);
                ra=nextA;rb=nextB;
            }
        }
    }
    private static void mist(BattleEffectMesh.Sink out,double x,double y,double h,double radius,double ms,double opacity,boolean low){
        int steps=low?6:12, count=low?4:7;
        for(int j=0;j<count;j++){
            double angle=-2.75+j*.86+.14*Math.sin(j*2.4);
            double light=opacity*(.7-.28*Math.cos(angle-.8))*(1-smooth((ms-475)/145));
            double prevX=0,prevY=0,prevDx=0,prevDy=0;int prevColor=0;
            for(int i=0;i<=steps;i++){
                double t=(double)i/steps,bulge=Math.sin(Math.PI*t);
                double a=angle+t*(.56+.15*Math.cos(j))+(ms-400)*.0018;
                double r=radius-.18+.31*t+.11*Math.sin(2*Math.PI*t+j)*bulge;
                double cs=Math.cos(a),sn=Math.sin(a);
                double cx=x+h*r*cs,cy=y+h*r*sn,wide=h*(.012+.105*bulge);
                double dx=wide*cs,dy=wide*sn;
                int core=alpha(0xFFE0F8FF,light*bulge);
                if(i>0){
                    out.vertex(prevX-prevDx,prevY-prevDy,0x007798FF);out.vertex(cx-dx,cy-dy,0x007798FF);
                    out.vertex(cx,cy,core);out.vertex(prevX,prevY,prevColor);
                    out.vertex(prevX,prevY,prevColor);out.vertex(cx,cy,core);
                    out.vertex(cx+dx,cy+dy,0x0099BDFF);out.vertex(prevX+prevDx,prevY+prevDy,0x0099BDFF);
                }
                prevX=cx;prevY=cy;prevDx=dx;prevDy=dy;prevColor=core;
            }
        }
    }
    private static double wispSpread(double angle,double ms){
        double crest=Math.max(0,Math.sin(7*angle-ms*.007)+.55*Math.sin(13*angle+ms*.004));
        return .87+crest*(.35-.24*Math.sin(angle));
    }
    private static int alpha(int c,double a){return ((int)(255*Math.clamp(a,0,1))<<24)|(c&0xFFFFFF);}
    private static double cx(Rect r){return r.x()+r.width()/2.;}
    private static double cy(Rect r){return r.y()+r.height()/2.;}
    private static double mix(double a,double b,double p){return a+(b-a)*p;}
    private static double smooth(double p){p=Math.clamp(p,0,1);return p*p*(3-2*p);}
}

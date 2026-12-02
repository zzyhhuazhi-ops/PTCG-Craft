package dev.hua.ptcglive.client;

import dev.hua.ptcglive.engine.field.EnergyType;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.util.math.RotationAxis;

/** Bounded, deterministic screen-space geometry; no world particles or gameplay randomness. */
final class BattleEffects {
    // Leafy Cyclone sweeps mostly up and right, with a shorter counter-sweep to the left.
    private static final double[] GRASS_BLADES={-1.65,-1.04,-.08,.04,1.32,2.91,-2.08,-.29,1.77,3.12,-1.34};
    // Silvally / Brave Buddies: white contact to the first visible numeral, in the sampled clip.
    static final int COLORLESS_POPUP_MS = 150;
    private static final double[] COLORLESS_FACET_OFFSETS={-.21,.09,-.12,.18,-.05,.24,-.17,.13,-.08};
    private BattleEffects() { }
    static void cardLightQuad(DrawContext c,PtcgLiveTableLayout.Rect center){
        float x=center.x()-center.width()*.4f,y=center.y()-center.height()*.4f,w=center.width()*1.8f,h=center.height()*1.8f;
        var m=c.getMatrices().peek().getPositionMatrix();var b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
        b.vertex(m,x,y,0).texture(0,0).color(-1);b.vertex(m,x,y+h,0).texture(0,1).color(-1);
        b.vertex(m,x+w,y+h,0).texture(1,1).color(-1);b.vertex(m,x+w,y,0).texture(1,0).color(-1);
        BufferRenderer.drawWithGlobalProgram(b.end());
    }
    static int alpha(int color,double opacity) {
        return ((int)(Math.clamp(opacity,0,1)*255)<<24)|(color&0xFFFFFF);
    }
    static int color(EnergyType type) {
        if(type==null)return 0xFFFFD66C;
        return switch(type) {
            case GRASS -> 0xFF83DF70; case FIRE -> 0xFFFF8C4E; case WATER -> 0xFF73CEFF;
            case LIGHTNING -> 0xFFFFE352; case PSYCHIC -> 0xFFD9A4FF; case FIGHTING -> 0xFFDF9F63;
            case DARKNESS -> 0xFF9B76DB; case METAL -> 0xFFCEE6EB; case DRAGON -> 0xFFDCD573;
            case FAIRY -> 0xFFFFACE4; case COLORLESS -> 0xFFF5F4EA;
        };
    }
    static BattleEffectMesh.Sink mesh(DrawContext c){
        var matrix=c.getMatrices().peek().getPositionMatrix();
        var vertices=c.getVertexConsumers().getBuffer(RenderLayer.getGui());
        return (x,y,color)->vertices.vertex(matrix,(float)x,(float)y,0).color(color);
    }
    static void line(DrawContext c,double x,double y,double toX,double toY,double width,int color) {
        BattleEffectMesh.line(mesh(c),x,y,toX,toY,width,color);
    }
    static void disc(DrawContext c,int x,int y,int radius,int color) {
        BattleEffectMesh.ellipse(mesh(c),x,y,Math.clamp(radius,1,240),Math.clamp(radius,1,240),color);
    }
    static void ring(DrawContext c,int x,int y,double radius,double squash,int color) {
        BattleEffectMesh.ring(mesh(c),x,y,radius,squash,1.5,color);
    }
    static void arc(DrawContext c,int x,int y,double radius,double start,double sweep,double thickness,int color) {
        BattleEffectMesh.arc(mesh(c),x,y,radius,start,sweep,thickness,color);
    }
    static void glow(DrawContext c,int x,int y,double radius,int color,double strength) {
        BattleEffectMesh.glow(mesh(c),x,y,Math.min(512,radius),alpha(color,strength*.65));
    }
    static void shadow(DrawContext c,int x,int y,int width,int height,double strength){
        BattleEffectMesh.ellipse(mesh(c),x,y,Math.max(1,width*.62),Math.max(1,height*.075),alpha(0xFF15243B,strength*.22));
    }
    static void star(DrawContext c,int x,int y,double radius,int color) {
        line(c,x-radius,y,x+radius,y,2,color);line(c,x,y-radius,x,y+radius,2,color);
        line(c,x-radius*.45,y-radius*.45,x+radius*.45,y+radius*.45,1,color);
        line(c,x-radius*.45,y+radius*.45,x+radius*.45,y-radius*.45,1,color);
    }
    static void impact(DrawContext c,int x,int y,int size,double time,int color,boolean knockout) {
        double p=Math.clamp(time/(knockout?.85:.65),0,1);if(p>=1)return;
        double r=size*(.20+p*(knockout?1.35:.75));
        glow(c,x,y,r,color,(1-p)*(knockout?.9:.6));
        ring(c,x,y,r,knockout?.62:.8,alpha(color,(1-p)*.8));
        for(int i=0;i<12;i++) {
            double a=i*Math.PI/6+.2,inner=r*(.35+.45*p),outer=r*(1+(i%3)*.18);
            line(c,x+Math.cos(a)*inner,y+Math.sin(a)*inner,
                x+Math.cos(a)*outer,y+Math.sin(a)*outer,Math.max(1,size*.045*(1-p)),alpha(i%2==0?0xFFFFFFFF:color,1-p));
            if(knockout&&i%2==0)star(c,(int)(x+Math.cos(a)*r),(int)(y+Math.sin(a)*r),size*.07*(1-p),alpha(0xFFFFE766,1-p));
        }
    }
    /** Original soft gradients and typed impact shapes; no downloaded game textures. */
    static void attackImpact(DrawContext c,int x,int y,int size,double time,EnergyType type,BattleAnimationEngine.Quality quality,boolean spread) {
        if(type==EnergyType.FIGHTING){
            if(time<=0||time>=1.08||quality==BattleAnimationEngine.Quality.OFF)return;
            double contact=BattleMotion.envelope(time,.14,.012,.12);
            double shell=BattleMotion.envelope(time-.137,.785,.042,.19);
            if(ElementalImpactShader.draw(c,type,x,y,size*1.22,time,contact,shell,0,
                quality!=BattleAnimationEngine.Quality.HIGH))
                fightingRubble(mesh(c),x,y,size,time,quality);
            else fightingImpact(mesh(c),x,y,size,time,quality);
            return;
        }
        if(type==EnergyType.DRAGON) {
            if(time>=0&&time<(spread?.68:.92)){
                if(spread&&quality!=BattleAnimationEngine.Quality.OFF){
                    double flash=spreadFlash(time);
                    double haze=BattleMotion.envelope(time-.052,.62,.10,.31);
                    if(!ElementalImpactShader.draw(c,type,x,y,size,time,flash,haze,1,quality!=BattleAnimationEngine.Quality.HIGH))
                        dragonSpreadImpact(mesh(c),x,y,size,time,quality);
                }
                else if(quality!=BattleAnimationEngine.Quality.OFF){
                    double flash=dragonContactFlash(time);
                    double shell=BattleMotion.envelope(time-.060,.66,.045,.35);
                    if(!ElementalImpactShader.draw(c,type,x,y,size*1.22,time,flash,shell,0,
                        quality!=BattleAnimationEngine.Quality.HIGH))dragonImpact(mesh(c),x,y,size,time,quality);
                }
            }
            return;
        }
        double p=Math.clamp(time/(type==EnergyType.PSYCHIC||type==EnergyType.FAIRY?1.05:.65),0,1);if(p>=1||time<0)return;
        if(type==EnergyType.FIRE) {
            double bloom=Math.sin(Math.PI*Math.min(1,p*2.4));
            glow(c,x,y,size*(.40+.55*BattleMotion.out(p)),0xFFFF9B37,(1-p)*1.5);
            glow(c,x,y,size*.35,0xFFFFF2BA,bloom*1.7);
            ring(c,x,y,size*(.12+.63*BattleMotion.out(p)),.70,alpha(0xFFFFE3A0,(1-p)*.65));
            for(int i=0;i<8;i++){
                double a=i*Math.PI/4,r=size*(.10+.42*BattleMotion.out(p));
                double px=x+Math.cos(a)*r,py=y+Math.sin(a)*r*.65-size*p*.28;
                BattleEffectMesh.glow(mesh(c),px,py,size*.22,size*.32,alpha(0xFFFF8B29,(1-p)*.6));
                var m=c.getMatrices();m.push();m.translate(px,py,0);
                m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float)(Math.cos(a)*24)));
                BattleEffectMesh.flame(mesh(c),size*.22*(1-p),size*(.28+.14*(i%3))*(1-p),Math.sin(i+p*5)*.3,alpha(i%2==0?0xFFFFAD37:0xFFFF762F,(1-p)*.85));
                m.pop();
            }
            for(int i=0;i<7;i++){
                double a=i*Math.PI*2/7,r=size*(.15+p*.68);
                disc(c,x+(int)(Math.cos(a)*r),y+(int)(Math.sin(a)*r*.7-size*p*.18),Math.max(1,(int)(size*.025*(1-p))),alpha(0xFFFFED9C,1-p));
            }
        } else if(type==EnergyType.GRASS) {
            double spray=BattleMotion.envelope(time-.045,.437,.15,.152);
            if(quality!=BattleAnimationEngine.Quality.OFF&&spray>.008)
                ElementalImpactShader.draw(c,type,x,y,size,time,0,spray,quality==BattleAnimationEngine.Quality.LOW?1:0);
            grassImpact(mesh(c),x,y,size,time,quality);
        } else if(type==EnergyType.WATER) {
            // Blue-white shell and outward facets, based on the official Pocket battle trailer.
            double r=size*(.26+.39*BattleMotion.out(p));
            glow(c,x,y,r*1.5,0xFF65DFFF,(1-p)*1.5);
            glow(c,x,y,r*.8,0xFFE5FFFF,(1-p)*1.4);
            ring(c,x,y,r,.86,alpha(0xFFBBF7FF,(1-p)*.75));
            for(int i=0;i<9;i++) {
                double a=i*Math.PI*2/9+p*.3,px=x+Math.cos(a)*r,py=y+Math.sin(a)*r*.86;
                BattleEffectMesh.glow(mesh(c),px,py,size*.28,size*.22,alpha(0xFF80E5FF,(1-p)*.65));
                var m=c.getMatrices();m.push();m.translate(px,py,0);
                m.multiply(RotationAxis.POSITIVE_Z.rotation((float)(a+Math.PI/2)));
                BattleEffectMesh.crystal(mesh(c),size*.045*(1-p),size*(.13+(i%3)*.035)*(1-p),alpha(0xFF78D9FF,1-p));m.pop();
                if(i%3==0)star(c,(int)px,(int)py,size*.045*(1-p),alpha(0xFFFFFFFF,1-p));
            }
        } else if(type==EnergyType.PSYCHIC||type==EnergyType.FAIRY) {
            if(quality==BattleAnimationEngine.Quality.OFF)return;
            if(type==EnergyType.PSYCHIC){
                if(time<=0||time>=.98)return;
                double flash=BattleMotion.envelope(time,.083,.012,.060)
                    +.96*BattleMotion.envelope(time-.047,.190,.071,.085);
                double shell=BattleMotion.envelope(time-.088,.88,.13,.32);
                if(ElementalImpactShader.draw(c,type,x,y,size*1.24,time,flash,shell,0,
                    quality!=BattleAnimationEngine.Quality.HIGH))return;
            }else{
                if(time>=.96)return;
                double flash=fairyFlash(time);
                double shell=BattleMotion.envelope(time-.046,.89,.090,.32);
                if(ElementalImpactShader.draw(c,type,x,y,size*1.13,time,flash,shell,0,
                    quality!=BattleAnimationEngine.Quality.HIGH))return;
            }
            psychicImpact(mesh(c),x,y,size,time,quality,type==EnergyType.FAIRY);
        } else if(type==EnergyType.METAL) {
            if(time<=0||time>=.64||quality==BattleAnimationEngine.Quality.OFF)return;
            double flash=BattleMotion.envelope(time,.106,.010,.077);
            double silver=BattleMotion.envelope(time-.058,.55,.037,.19);
            if(ElementalImpactShader.draw(c,type,x,y,size*1.22,time,flash,silver,0,
                quality!=BattleAnimationEngine.Quality.HIGH))return;
            metalImpact(mesh(c),x,y,size,time,quality);
        } else if(type==EnergyType.LIGHTNING) {
            glow(c,x,y,size*.6,0xFFFFDF48,(1-p)*.8);
            for(int arm=0;arm<5;arm++) {
                double a=arm*Math.PI*2/5+p*.3,px=x,py=y;
                for(int j=1;j<=5;j++) {
                    double r=size*(.12+j*.12)*(1+p*.4),bend=(j%2==0?1:-1)*.17;
                    double nx=x+Math.cos(a+bend)*r,ny=y+Math.sin(a+bend)*r;
                    line(c,px,py,nx,ny,Math.max(1,size*.04*(1-p)),alpha(0xFFFFF5B0,1-p));px=nx;py=ny;
                }
            }
        } else if(type==EnergyType.DARKNESS) {
            if(time<=0||time>=.55||quality==BattleAnimationEngine.Quality.OFF)return;
            double charge=BattleMotion.envelope(time,.095,.011,.040);
            double shade=BattleMotion.envelope(time,.51,.023,.21);
            if(ElementalImpactShader.draw(c,type,x,y,size*1.12,time,charge,shade,0,
                quality!=BattleAnimationEngine.Quality.HIGH))return;
            darknessImpact(mesh(c),x,y,size,time,quality);
        } else if(type==EnergyType.COLORLESS) {
            if(quality==BattleAnimationEngine.Quality.OFF)return;
            double flash=1.-BattleMotion.smooth((time-.024)/.087);
            double shell=BattleMotion.envelope(time-.042,.50,.047,.22);
            if(!ElementalImpactShader.draw(c,type,x,y,size*1.12,time,flash,shell,0,
                quality!=BattleAnimationEngine.Quality.HIGH))colorlessImpact(mesh(c),x,y,size,time,quality);
        } else impact(c,x,y,size,time,0xFFFFCF55,false);
    }

    private static void grassImpact(BattleEffectMesh.Sink out,int x,int y,int size,double time,BattleAnimationEngine.Quality quality){
        // Leafy Cyclone reference: white contact, irregular lime burst, mint ring and drifting leaves.
        if(time<=0||time>=.66)return;
        double flash=BattleMotion.envelope(time,.220,.045,.100),spread=BattleMotion.out(time/.16);
        double spikes=BattleMotion.envelope(time-.045,.36,.075,.16);
        BattleEffectMesh.glow(out,x,y,size*.94,size*.98,alpha(0xFF99F32A,flash*.85));
        double ring=BattleMotion.envelope(time-.10,.52,.09,.23);
        double expansion=BattleMotion.out((time-.10)/.39);
        double radius=size*(.39+.35*expansion);
        BattleEffectMesh.glow(out,x,y,radius*1.3,alpha(0xFFB5FFE0,ring*.3));
        grassWake(out,x,y,size,quality,time,ring,expansion,radius);
        grassCloud(out,x,y,size,quality,time,expansion);
        grassBlades(out,x,y,size,quality,time,spikes);
        BattleEffectMesh.glow(out,x,y,size*.48,alpha(0xFFFFFFD6,flash));
        if(flash>.001){
            for(int i=0;i<32;i++){
                double a=i*Math.TAU/32,b=(i+1)*Math.TAU/32;
                double ra=size*spread*(.305+.049*Math.sin(5*a+time*16)+.038*Math.sin(9*a-.8));
                double rb=size*spread*(.305+.049*Math.sin(5*b+time*16)+.038*Math.sin(9*b-.8));
                double ax=Math.cos(a)*ra,ay=Math.sin(a)*ra,bx=Math.cos(b)*rb,by=Math.sin(b)*rb;
                int solid=alpha(0xFFFFFFF2,flash);
                out.vertex(x,y,solid);out.vertex(x+bx,y+by,solid);out.vertex(x+ax,y+ay,solid);out.vertex(x,y,solid);
                out.vertex(x+ax,y+ay,solid);out.vertex(x+bx,y+by,solid);
                out.vertex(x+bx*1.36,y+by*1.36,0xE9FF4B);out.vertex(x+ax*1.36,y+ay*1.36,0xE9FF4B);
            }
        }
        for(int i=0;i<7;i++){
            double a=i*2.39996;
            spike(out,x,y,Math.cos(a),Math.sin(a),size*.10,size*(.29+.052*(i%3))*spread,size*.065*flash,
                alpha(0xFFFFFFFF,flash),alpha(0xFFFFFED1,flash));
        }
        double leaves=BattleMotion.envelope(time-.08,.57,.065,.27);
        for(int i=0;i<quality.branches+5;i++){
            double drift=BattleMotion.out((time-.08-.012*(i%4))/.42);
            double a=i*2.4+drift*(.32+.18*(i%3)),r=size*(.16+(.38+.085*(i%5))*drift);
            double px=x+r*Math.cos(a),py=y+r*Math.sin(a)*.91+size*.25*time*time;
            double heading=a+time*(i%2==0?6:-5),dx=Math.cos(heading),dy=Math.sin(heading);
            double length=size*(.061+.014*(i%4)),half=length*(.18+.38*Math.abs(Math.sin(i*1.8+time*16)));
            double life=leaves*(1-BattleMotion.smooth((time-.30-i%4*.04)/.16));
            int rib=alpha(0xFFC1F939,life*.92),shade=alpha(0xFF359800,life*.64);
            for(int j=0;j<4;j++){
                double u=j*.25,v=u+.25;
                double fu=Math.sin(Math.PI*u),fv=Math.sin(Math.PI*v);
                double ux=px+dx*length*(2*u-1)-dy*fu*half*.44,uy=py+dy*length*(2*u-1)+dx*fu*half*.44;
                double vx=px+dx*length*(2*v-1)-dy*fv*half*.44,vy=py+dy*length*(2*v-1)+dx*fv*half*.44;
                out.vertex(ux-dy*fu*half,uy+dx*fu*half,shade);out.vertex(vx-dy*fv*half,vy+dx*fv*half,shade);
                out.vertex(vx,vy,rib);out.vertex(ux,uy,rib);
                out.vertex(ux,uy,rib);out.vertex(vx,vy,rib);
                out.vertex(vx+dy*fv*half*.62,vy-dx*fv*half*.62,shade);out.vertex(ux+dy*fu*half*.62,uy-dx*fu*half*.62,shade);
            }
        }
    }

    private static void grassWake(BattleEffectMesh.Sink out,int x,int y,int size,BattleAnimationEngine.Quality quality,
                                  double time,double ring,double expansion,double radius){
        double ringX=x+size*.08*expansion,ringY=y-size*.19*expansion;
        if(ring>.002){
            int pieces=quality==BattleAnimationEngine.Quality.LOW?32:56;
            for(int i=0;i<pieces;i++){
                double a=i*Math.TAU/pieces,b=(i+1)*Math.TAU/pieces;
                double wa=.48+.52*Math.cos(a+.36-time*.65),wb=.48+.52*Math.cos(b+.36-time*.65);
                double ra=radius*(1+.024*Math.sin(3*a+time*4)),rb=radius*(1+.024*Math.sin(3*b+time*4));
                double ha=size*(.016+.066*wa*wa),hb=size*(.016+.066*wb*wb);
                int ca=grassRim(ring,wa),cb=grassRim(ring,wb);
                double ax=Math.cos(a),ay=Math.sin(a)*.94,bx=Math.cos(b),by=Math.sin(b)*.94;
                out.vertex(ringX+(ra-ha)*ax,ringY+(ra-ha)*ay,0x7FFFC9);
                out.vertex(ringX+(rb-hb)*bx,ringY+(rb-hb)*by,0x7FFFC9);
                out.vertex(ringX+rb*bx,ringY+rb*by,cb);out.vertex(ringX+ra*ax,ringY+ra*ay,ca);
                out.vertex(ringX+ra*ax,ringY+ra*ay,ca);out.vertex(ringX+rb*bx,ringY+rb*by,cb);
                out.vertex(ringX+(rb+hb)*bx,ringY+(rb+hb)*by,0x7FFFC9);
                out.vertex(ringX+(ra+ha)*ax,ringY+(ra+ha)*ay,0x7FFFC9);
            }
        }
    }

    private static int grassRim(double opacity,double facing){
        double facingLight=facing*facing;
        int mint=((int)(155+53*facingLight)<<16)|0xFF00|(int)(186+43*facingLight);
        return alpha(mint,opacity*(.46+.52*facingLight));
    }

    private static void grassCloud(BattleEffectMesh.Sink out,int x,int y,int size,BattleAnimationEngine.Quality quality,
                                  double time,double expansion){
        // Two feathered edges form a broken, turning green cloud around the burst.
        double cloud=BattleMotion.envelope(time-.06,.33,.075,.11);
        if(cloud>.002){
            int sectors=quality==BattleAnimationEngine.Quality.LOW?24:40;
            for(int i=0;i<sectors;i++){
                double a=i*Math.TAU/sectors,b=(i+1)*Math.TAU/sectors;
                double fa=.54+.29*Math.sin(4*a-time*16)+.17*Math.sin(9*a+.7);
                double fb=.54+.29*Math.sin(4*b-time*16)+.17*Math.sin(9*b+.7);
                double ra=size*(.22+.09*expansion+.11*fa),rb=size*(.22+.09*expansion+.11*fb);
                double ax=Math.cos(a),ay=Math.sin(a)*.87,bx=Math.cos(b),by=Math.sin(b)*.87;
                double cx=x+size*.085,cy=y+size*.035;
                int ca=alpha(0xFFACFF18,cloud*Math.sqrt(fa)),cb=alpha(0xFFACFF18,cloud*Math.sqrt(fb));
                out.vertex(cx+ax*ra*.22,cy+ay*ra*.22,alpha(0xFFC8FF41,cloud*.18));out.vertex(cx+bx*rb*.22,cy+by*rb*.22,alpha(0xFFC8FF41,cloud*.18));
                out.vertex(cx+bx*rb,cy+by*rb,cb);out.vertex(cx+ax*ra,cy+ay*ra,ca);
                out.vertex(cx+ax*ra,cy+ay*ra,ca);out.vertex(cx+bx*rb,cy+by*rb,cb);
                out.vertex(cx+bx*rb*1.46,cy+by*rb*1.46,0x68F223);out.vertex(cx+ax*ra*1.46,cy+ay*ra*1.46,0x68F223);
            }
        }
    }

    private static void grassBlades(BattleEffectMesh.Sink out,int x,int y,int size,BattleAnimationEngine.Quality quality,
                                  double time,double spikes){
        int count=quality==BattleAnimationEngine.Quality.LOW?7:GRASS_BLADES.length;
        for(int i=0;i<count;i++){
            double angle=GRASS_BLADES[i]+.11*Math.sin(time*15+i)*spikes;
            double dx=Math.cos(angle),dy=Math.sin(angle);
            double growth=BattleMotion.out((time-.03-i%3*.014)/(.13+.025*(i%4)));
            double reach=.46+.09*(i%4)+.32*Math.abs(dx)+.17*Math.max(0,-dy);
            double blade=spikes*(1-BattleMotion.smooth((time-.24-(i%3)*.031)/.12));
            double retreat=BattleMotion.smooth((time-.145)/.14),start=.04+retreat*(.12+.055*(i%4));
            if(blade<.001||reach*growth<=start)continue;
            double bend=size*(i%2==0?.095:-.075)*growth;
            for(int j=0;j<7;j++){
                double u=j/7.,v=(j+1)/7.,ru=size*(start+(reach*growth-start)*u),rv=size*(start+(reach*growth-start)*v);
                double bu=bend*Math.sin(Math.PI*u),bv=bend*Math.sin(Math.PI*v);
                double wu=size*(.10+.015*(i%3))*Math.sin(Math.PI*u)*(1-.70*u)*(.8+.2*Math.sin(i+14*u));
                double wv=size*(.10+.015*(i%3))*Math.sin(Math.PI*v)*(1-.70*v)*(.8+.2*Math.sin(i+14*v));
                int hue=dy<-.45?0xFFDFFF0B:(i%2==0?0xFF83F20D:0xFF50ED08);
                int cu=alpha(hue,blade*(.4+.6*u)),cv=alpha(hue,blade*(.4+.6*v));
                double ux=x+dx*ru-dy*bu,uy=y+dy*ru+dx*bu,vx=x+dx*rv-dy*bv,vy=y+dy*rv+dx*bv;
                out.vertex(ux-dy*wu,uy+dx*wu,cu);out.vertex(vx-dy*wv,vy+dx*wv,cv);
                out.vertex(vx+dy*wv,vy-dx*wv,cv);out.vertex(ux+dy*wu,uy-dx*wu,cu);
            }
        }
    }

    private static double fairyFlash(double time){
        return 1.-BattleMotion.smooth((time-.013)/.056)+BattleMotion.envelope(time-.031,.120,.050,.047);
    }
    private static void psychicImpact(BattleEffectMesh.Sink out,int x,int y,int size,double time,BattleAnimationEngine.Quality quality,boolean fairy){
        if(!fairy){psychicBurst(out,x,y,size,time,quality);return;}
        // Pocket has no Fairy type.  This legacy adaptation keeps the brisk Psychic/floral contact
        // language, but uses the physical-TCG pink palette and never turns into an opaque badge.
        if(time<0||time>=.96)return;
        double spread=BattleMotion.out(time/.24),flash=fairyFlash(time);
        double shell=BattleMotion.envelope(time-.046,.89,.09,.32),petals=BattleMotion.envelope(time-.036,.60,.07,.25);
        double orbit=BattleMotion.envelope(time-.06,.80,.07,.23),r=size*(.29+.39*spread);
        BattleEffectMesh.glow(out,x,y,r*1.46,r*1.23,alpha(0xFFE878CE,shell*.53));
        // A transparent inner blush keeps the Pokémon card readable while the contact is bright.
        BattleEffectMesh.ellipse(out,x,y,r*.66,r*.61,alpha(0xFFB246A6,shell*.48));
        BattleEffectMesh.ring(out,x,y,r*.67,.90,size*.026*shell,alpha(0xFFFFE0F7,shell*.92));
        BattleEffectMesh.ring(out,x,y,r*.98,.82,size*.020*orbit,alpha(0xFFE989CE,orbit*.76));
        int count=5+quality.branches;
        for(int i=0;i<count;i++){
            double angle=i*2*Math.PI/count+.19*Math.sin(i*2.1)+time*(i%2==0?.33:-.24);
            double dx=Math.cos(angle),dy=Math.sin(angle),grow=BattleMotion.out((time-.01*(i%3))/(.075+.014*(i%3)));
            spike(out,x,y,dx,dy,r*.16,r*(.56+.09*(i%3))*grow,size*(.034+.010*(i%3))*petals,
                alpha(i%2==0?0xFFFFE6F8:0xFFFFB9E5,petals),alpha(i%2==0?0xFFE873C2:0xFFC94B9A,petals*.84));
        }
        BattleEffectMesh.glow(out,x,y,r*.76,r*.64,alpha(0xFFFFFFFF,flash));
        BattleEffectMesh.ellipse(out,x,y,r*.25,r*.21,alpha(0xFFFFFFFF,flash*.94));
    }

    /** Mewtwo Psydrive: two contact pulses, irregular flares, bright rings and a fading violet shell. */
    private static void psychicBurst(BattleEffectMesh.Sink out,int x,int y,int size,double time,BattleAnimationEngine.Quality quality){
        if(time<=0||time>=.90)return;
        double spread=BattleMotion.out(time/.18),r=size*(.18+.47*spread);
        double shell=BattleMotion.envelope(time,.88,.10,.35);
        double flare=BattleMotion.envelope(time,.53,.065,.25);
        BattleEffectMesh.glow(out,x,y,r*1.65,alpha(0xFFED37FF,shell*.85));
        // Interpolated center/rim colors avoid a flat disc or opaque badge over the card.
        int center=alpha(0xFF532086,shell*.80),edge=alpha(0xFFCC37EF,shell*.52);
        for(int i=0;i<48;i++){
            double a=i*Math.PI/24,b=(i+1)*Math.PI/24;
            out.vertex(x,y,center);out.vertex(x+Math.cos(b)*r*.82,y+Math.sin(b)*r*.82,edge);
            out.vertex(x+Math.cos(a)*r*.82,y+Math.sin(a)*r*.82,edge);out.vertex(x,y,center);
        }
        int count=9+quality.branches;
        for(int i=0;i<count;i++){
            double a=i*2.39996+.10*Math.sin(i*3)+time*(i%2==0?.32:-.27),dx=Math.cos(a),dy=Math.sin(a);
            double grow=BattleMotion.out((time-.02*(i%3))/(.09+.02*(i%4)));
            double px=x+dx*r*.64,py=y+dy*r*.64;
            spike(out,px,py,dx,dy,r*.24,r*(.46+.16*(i%4))*grow,size*(.047+.012*(i%3))*flare,
                alpha(0xFFFFF0FF,flare),alpha(i%2==0?0xFFED70FF:0xFFD62DF2,flare*.75));
        }
        for(int i=0;i<2;i++){
            double radius=r*(i==0?.67:.88);
            BattleEffectMesh.ring(out,x,y,radius,.98,size*.065*shell,alpha(0xFFE860FF,shell*.65));
            BattleEffectMesh.ring(out,x,y,radius,.98,size*.020*shell,alpha(0xFFFFE8FF,shell));
        }
        // Unsynchronised narrow orbital streaks sweep over the shell without covering the numeral layer.
        for(int i=0;i<quality.branches;i++){
            double age=time-.045*(i%3),a=i*2.4+age*(i%2==0?3.8:-2.7);
            double streak=BattleMotion.envelope(age,.70,.12,.24),radius=r*(.78+.05*(i%3));
            for(int j=0;j<12;j++){
                double u=a+j*.09,v=u+.09;
                double rr=radius*(1+.09*Math.sin(u*3+i));
                double next=radius*(1+.09*Math.sin(v*3+i));
                BattleEffectMesh.line(out,x+Math.cos(u)*rr,y+Math.sin(u)*rr*.93,
                    x+Math.cos(v)*next,y+Math.sin(v)*next*.93,Math.max(.4,size*.008),
                    alpha(0xFFFFC8FF,streak*Math.sin((j+1)*Math.PI/13)*.75));
            }
        }
        double flash=Math.max(BattleMotion.envelope(time,.13,.014,.07),.75*BattleMotion.envelope(time-.10,.12,.035,.06));
        double flashRadius=size*(.25+.48*BattleMotion.out(time/.035));
        BattleEffectMesh.glow(out,x,y,flashRadius*1.65,alpha(0xFFFFEAFF,flash));
        BattleEffectMesh.ellipse(out,x,y,flashRadius*.60,flashRadius*.55,alpha(0xFFFFFFFF,flash));
        for(int i=0;i<7;i++){
            double a=i*2.39996;
            spike(out,x,y,Math.cos(a),Math.sin(a),size*.13,flashRadius*(.75+.15*(i%3)),size*.10*flash,
                alpha(0xFFFFFFFF,flash),alpha(0xFFFFC7FF,flash));
        }
    }

    private static void metalImpact(BattleEffectMesh.Sink out,int x,int y,int size,double time,BattleAnimationEngine.Quality quality){
        if(time<=0||time>=.64)return;
        double contact=BattleMotion.envelope(time,.115,.016,.055);
        double extent=size*BattleMotion.out(time/.035);
        BattleEffectMesh.glow(out,x,y,extent*.95,alpha(0xFFEFFFFF,contact));
        BattleEffectMesh.ellipse(out,x,y,extent*.56,extent*.70,alpha(0xFFFFFFFF,contact));
        for(int i=0;i<6;i++){
            double a=i*2.39996+.14;
            spike(out,x,y,Math.cos(a),Math.sin(a),extent*.18,extent*(.62+.12*(i%3)),extent*.06*contact,
                alpha(0xFFFFFFFF,contact),alpha(0xFFEFFFFF,contact));
        }
        double streak=BattleMotion.envelope(time-.065,.10,.012,.06);
        spike(out,x,y,.95,-.31,extent*.25,extent*1.25,extent*.055*streak,alpha(0xFFFFFFFF,streak),alpha(0xFFE3F8FF,streak));
        spike(out,x,y,-.95,.31,extent*.25,extent*1.25,extent*.055*streak,alpha(0xFFFFFFFF,streak),alpha(0xFFE3F8FF,streak));
        double age=time-.10;
        if(age<=0)return;
        double haze=BattleMotion.envelope(age,.46,.09,.22);
        BattleEffectMesh.glow(out,x,y,size*.63,size*.73,alpha(0xFF788489,haze*.62));
        int count=10+quality.branches/2;
        for(int i=0;i<count;i++){
            double flight=age-i%3*.008;
            if(flight<=0)continue;
            double shell=BattleMotion.envelope(flight,.33+.018*(i%3),.04,.20);
            double spread=BattleMotion.out(flight/(.10+.025*(i%3)));
            double angle=i*2.39996+.15*Math.sin(i*5)+flight*(i%2==0?.30:-.23);
            double dx=Math.cos(angle),dy=Math.sin(angle);
            double radius=size*(.25+.25*spread);
            double px=x+dx*radius,py=y+dy*radius;
            double inner=size*(.035+.12*BattleMotion.out(flight/.24));
            double rootX=x+dx*inner,rootY=y+dy*inner;
            double half=size*(.105+.025*(i%3))*shell;
            double tip=size*(.34+.075*(i%4))*spread;
            double glint=.74+.26*Math.sin(i*3+flight*17);
            int ridge=alpha(0xFFF2FFFF,shell*glint);
            double lx=px-dy*half,ly=py+dx*half,rx=px+dy*half,ry=py-dx*half;
            double tx=px+dx*tip,ty=py+dy*tip;
            out.vertex(rootX,rootY,alpha(0xFFBDC8CA,shell));out.vertex(lx,ly,alpha(0xFFA9B6BA,shell));out.vertex(tx,ty,ridge);out.vertex(px,py,ridge);
            out.vertex(rootX,rootY,alpha(0xFF849195,shell));out.vertex(px,py,ridge);out.vertex(tx,ty,ridge);out.vertex(rx,ry,alpha(0xFF4C595E,shell));
            BattleEffectMesh.line(out,lx,ly,tx,ty,size*.010*shell,alpha(0xFFFFFFFF,shell*glint));
        }
        double core=BattleMotion.envelope(age,.17,.025,.11);
        BattleEffectMesh.glow(out,x,y,size*.48,alpha(0xFFF2FFFF,core));
        for(int i=0;i<6;i++){
            double angle=i*2.39996+.35;
            spike(out,x,y,Math.cos(angle),Math.sin(angle),size*.08,size*(.24+.06*(i%3)),size*.065*core,
                alpha(0xFFFFFFFF,core),alpha(0xFFD7EFF1,core));
        }
        for(int i=0;i<4+quality.branches/2;i++){
            double flight=age-.11-i%3*.008;
            if(flight<=0)continue;
            double life=BattleMotion.envelope(flight,.37,.04,.22),a=i*2.39996+.2;
            double radius=size*(.43+.52*BattleMotion.out(flight/.28));
            double px=x+Math.cos(a)*radius,py=y+Math.sin(a)*radius-size*.20*flight;
            double turn=a+flight*(i%2==0?4:-3),length=size*(.08+.02*(i%3))*life;
            spike(out,px,py,Math.cos(turn),Math.sin(turn),length*.4,length,size*.035*life,
                alpha(0xFF84959A,life),alpha(0xFFF0FFFF,life));
        }
    }

    /** Donphan contact: short white flash, delayed amber burst, broken rings and tumbling rubble. */
    private static void fightingImpact(BattleEffectMesh.Sink out,int x,int y,int size,double time,BattleAnimationEngine.Quality quality){
        if(time<=0||time>=1.08)return;
        double contact=BattleMotion.envelope(time,.16,.018,.09);
        double reach=BattleMotion.out(time/.045);
        BattleEffectMesh.glow(out,x,y,size*1.25,size*1.08,alpha(0xFFFFF8D2,contact));
        for(int i=0;i<24;i++){
            double a=i*Math.PI/12,b=(i+1)*Math.PI/12;
            double ra=size*.76*reach*(1+.13*Math.sin(i*2.4)),rb=size*.76*reach*(1+.13*Math.sin(((i+1)%24)*2.4));
            out.vertex(x,y,alpha(0xFFFFFFFF,contact));
            out.vertex(x+Math.cos(b)*rb,y+Math.sin(b)*rb,alpha(0xFFFFFEE9,contact));
            out.vertex(x+Math.cos(a)*ra,y+Math.sin(a)*ra,alpha(0xFFFFFEE9,contact));
            out.vertex(x,y,alpha(0xFFFFFFFF,contact));
        }
        BattleEffectMesh.ring(out,x,y,size*(.60+.45*reach),.97,size*.028*contact,alpha(0xFFFFF5B0,contact));
        for(int i=0;i<9;i++){
            double a=i*2.39996+.20;
            spike(out,x,y,Math.cos(a),Math.sin(a),size*.12,size*(.66+.21*(i%3))*reach,
                size*(.022+.012*(i%2))*contact,alpha(0xFFFFFFFF,contact),alpha(0xFFFFF4CD,contact*.8));
        }
        double age=time-.17;
        if(age<=0)return;
        double spread=BattleMotion.out(age/.12),burst=BattleMotion.envelope(age,.38,.06,.22);
        double shell=BattleMotion.envelope(age-.07,.88,.13,.21);
        double radius=size*(.36+.30*BattleMotion.out((age-.07)/.22));
        BattleEffectMesh.glow(out,x,y,radius*1.24,alpha(0xFFFFB51F,shell*.65));
        // Discontinuous concentric strokes rotate at different speeds; the center stays transparent.
        int segments=quality==BattleAnimationEngine.Quality.LOW?32:48;
        for(int ring=0;ring<2;ring++)for(int i=0;i<segments;i++){
            double a=i*Math.PI*2/segments,b=(i+1)*Math.PI*2/segments;
            double turn=ring*.87+age*(ring==0?1.7:-1.1);
            if(Math.sin(a*3+ring*2)>.90)continue;
            double ra=radius*(1-ring*.17+.023*Math.sin(a*5+age*4));
            double rb=radius*(1-ring*.17+.023*Math.sin(b*5+age*4));
            double ax=x+Math.cos(a+turn)*ra,ay=y+Math.sin(a+turn)*ra*.96;
            double bx=x+Math.cos(b+turn)*rb,by=y+Math.sin(b+turn)*rb*.96;
            double thickness=size*(.047+.023*(.5+.5*Math.sin(a*4-ring)))*shell;
            BattleEffectMesh.line(out,ax,ay,bx,by,thickness*2.8,alpha(0xFFFFB322,shell*.25));
            BattleEffectMesh.line(out,ax,ay,bx,by,thickness,alpha(0xFFFFA400,shell));
            BattleEffectMesh.line(out,ax,ay,bx,by,thickness*.32,alpha(0xFFFFF4AA,shell*.92));
        }
        for(int i=0;i<10+quality.branches;i++){
            double a=i*2.39996+.17*Math.sin(i*3);
            double length=size*(.52+.13*(i%4))*BattleMotion.out((age-i%3*.008)/(.07+.02*(i%3)));
            spike(out,x,y,Math.cos(a),Math.sin(a),size*.16*spread,length,size*(.045+.014*(i%3))*burst,
                alpha(0xFFFFE761,burst),alpha(0xFFFFA809,burst));
        }
        BattleEffectMesh.glow(out,x,y,size*.48,alpha(0xFFFFFFBC,burst));
        for(int i=0;i<7;i++){
            double a=i*2.39996+.41;
            spike(out,x,y,Math.cos(a),Math.sin(a),size*.07,size*(.40+.08*(i%3))*spread,size*.048*burst,
                alpha(0xFFFFFFFF,burst),alpha(0xFFFFFAC9,burst));
        }
        fightingRubble(out,x,y,size,time,quality);
    }
    private static void fightingRubble(BattleEffectMesh.Sink out,int x,int y,int size,double time,BattleAnimationEngine.Quality quality){
        for(int i=0;i<5+quality.branches/3;i++){
            double flight=time-.223-i%3*.017;
            if(flight<=0)continue;
            double life=BattleMotion.envelope(flight,.62,.095,.14),a=i*2.39996+.35+flight*(i%2==0?.55:-.32);
            if(life<=0)continue;
            double distance=size*(.40+(.51+.13*(i%3))*BattleMotion.out(flight/.35));
            double px=x+Math.cos(a)*distance,py=y+Math.sin(a)*distance*.92+size*(.85*flight*flight-.30*flight);
            double rock=size*(.135+.043*(i%3))*life,turn=a+flight*(i%2==0?4.8:-3.9);
            for(int edge=0;edge<5;edge++){
                double u=turn+edge*Math.PI*2/5,v=turn+(edge+1)*Math.PI*2/5;
                double ru=rock*(.83+.15*Math.sin(edge*3+i)),rv=rock*(.83+.15*Math.sin(((edge+1)%5)*3+i));
                int shade=alpha(Math.sin((u+v)*.5-.8)>.1?0xFF58331D:0xFFA57135,life);
                out.vertex(px,py,alpha(0xFF75502C,life));
                out.vertex(px+Math.cos(v)*rv,py+Math.sin(v)*rv,shade);
                out.vertex(px+Math.cos(u)*ru,py+Math.sin(u)*ru,shade);
                out.vertex(px,py,alpha(0xFF75502C,life));
            }
        }
    }

    private static double dragonContactFlash(double time){
        return 1.-BattleMotion.smooth((time-.073)/.050);
    }
    /** Dragonite Giga Impact: white-gold contact, broken orbital trails and a warm fading halo. */
    private static void dragonImpact(BattleEffectMesh.Sink out,int x,int y,int size,double time,BattleAnimationEngine.Quality quality){
        if(time<0||time>=.72)return;
        double flash=dragonContactFlash(time);
        double grow=1.-.25*BattleMotion.smooth(time/.034);
        BattleEffectMesh.glow(out,x,y,size*1.15,size*1.02,alpha(0xFFFFDC49,flash*.75));
        BattleEffectMesh.ellipse(out,x,y,size*.43*grow,size*.39*grow,alpha(0xFFFFFFFF,flash));
        for(int i=0;i<5;i++){
            double a=i*Math.PI*2/5-.13;
            double length=size*(.60+.18*(i%4))*grow;
            spike(out,x,y,Math.cos(a),Math.sin(a),size*.10,length,size*(.045+.018*(i%3))*flash,
                alpha(0xFFFFFFFF,flash),alpha(0xFFFFDE58,flash*.88));
        }
        double age=time-.068;
        if(age<=0)return;
        double shell=BattleMotion.envelope(age,.652,.09,.34);
        double expand=BattleMotion.out(age/.23);
        double r=size*(.30+.48*expand);
        BattleEffectMesh.glow(out,x,y,r*1.20,alpha(0xFFFFB91E,shell*.28));
        int spans=quality==BattleAnimationEngine.Quality.LOW?18:28;
        for(int ring=0;ring<3;ring++)for(int i=0;i<spans;i++){
            double a=i*Math.PI*2/spans,b=(i+1)*Math.PI*2/spans;
            if(Math.sin(a*3.0+ring*1.71)>.77)continue;
            double tilt=ring*Math.PI/3+age*(ring==0?1.65:ring==1?-1.20:.84);
            double squash=ring==0?.96:.37;
            double ra=r*(1-ring*.10+.022*Math.sin(a*5+ring));
            double rb=r*(1-ring*.10+.022*Math.sin(b*5+ring));
            double ct=Math.cos(tilt),st=Math.sin(tilt);
            double u=Math.cos(a)*ra,v=Math.sin(a)*ra*squash;
            double ax=x+u*ct-v*st,ay=y+u*st+v*ct;
            u=Math.cos(b)*rb;v=Math.sin(b)*rb*squash;
            double bx=x+u*ct-v*st,by=y+u*st+v*ct;
            double width=size*(.022+.010*(i%3))*shell;
            BattleEffectMesh.line(out,ax,ay,bx,by,width*3.0,alpha(0xFFFFBA1F,shell*.25));
            BattleEffectMesh.line(out,ax,ay,bx,by,width,alpha(0xFFFFD242,shell));
            BattleEffectMesh.line(out,ax,ay,bx,by,width*.28,alpha(0xFFFFFFFF,shell*.92));
        }
        double core=BattleMotion.envelope(age,.187,.038,.105);
        BattleEffectMesh.glow(out,x,y,size*.48,alpha(0xFFFFFFD7,core));
        for(int i=0;i<7;i++){
            double a=i*2.39996+.35;
            spike(out,x,y,Math.cos(a),Math.sin(a),size*.08,size*(.28+.06*(i%3)),size*.058*core,
                alpha(0xFFFFFFFF,core),alpha(0xFFFFEB8C,core));
        }
        for(int i=0;i<5+quality.branches/2;i++){
            double flight=age-.15-i%3*.010;
            if(flight<=0)continue;
            double life=BattleMotion.envelope(flight,.52,.045,.22),a=i*2.39996+.26;
            double radius=size*(.46+.52*BattleMotion.out(flight/.36));
            double px=x+Math.cos(a)*radius,py=y+Math.sin(a)*radius*.78+size*.16*flight*flight;
            double heading=a+flight*(i%2==0?2.5:-2.2),length=size*(.075+.018*(i%3))*life;
            spike(out,px,py,Math.cos(heading),Math.sin(heading),length*.3,length,size*.025*life,
                alpha(0xFFFFE681,life),alpha(0xFFFFA816,life*.68));
        }
    }

    /** Draco Meteor-style burst when one attack strikes several distinct cards at once. */
    private static double spreadFlash(double time){
        return Math.max(1-BattleMotion.smooth(time/.070),BattleMotion.envelope(time-.045,.245,.10,.13));
    }
    private static void dragonSpreadImpact(BattleEffectMesh.Sink out,int x,int y,int size,double time,BattleAnimationEngine.Quality quality){
        if(time<0||time>=.68)return;
        double flash=spreadFlash(time);
        double spread=.55+.45*BattleMotion.out(time/.14);
        BattleEffectMesh.glow(out,x,y,size*.9,size*.85,alpha(0xFFFFD858,flash*.55));
        for(int i=0;i<16+quality.branches/2;i++){
            double a=i*2.39996+.14*Math.sin(i*4);
            double length=size*(.45+.055*(i%5))*spread;
            double width=size*(.066+.014*(i%3))*flash;
            spike(out,x,y,Math.cos(a),Math.sin(a),size*.08,length,width,
                alpha(0xFFFFFFFF,flash),alpha(i%3==0?0xFFFFEFA0:0xFFFFCF4B,flash*.76));
        }
        BattleEffectMesh.glow(out,x,y,size*.64,alpha(0xFFFFFFDC,flash));
        BattleEffectMesh.ellipse(out,x,y,size*.33*spread,size*.30*spread,alpha(0xFFFFFFFF,flash));
        double tail=BattleMotion.envelope(time-.20,.48,.035,.22);
        for(int i=0;i<7+quality.branches/2;i++){
            double a=i*2.39996+.23;
            double r=size*(.32+.54*BattleMotion.out((time-.20)/.34));
            double px=x+Math.cos(a)*r,py=y+Math.sin(a)*r*.82;
            spike(out,px,py,Math.cos(a),Math.sin(a),size*.015,size*.09*tail,size*.024*tail,
                alpha(0xFFFFFFE6,tail),alpha(0xFFFFC847,tail*.65));
        }
    }

    private static void heavyImpact(BattleEffectMesh.Sink out,int x,int y,int size,double time,boolean fighting,BattleAnimationEngine.Quality quality) {
        double flash=BattleMotion.envelope(time,.17,.028,.09);
        double radius=size*(.14+.80*BattleMotion.out(time/.14));
        BattleEffectMesh.glow(out,x,y,radius,radius*.88,alpha(0xFFFFCC56,flash));
        BattleEffectMesh.ellipse(out,x,y,radius*.65,radius*.64,alpha(0xFFFFF8CE,flash));
        int rays=6+quality.branches;
        for(int i=0;i<rays;i++){
            double angle=i*2*Math.PI/rays+.21;
            spike(out,x,y,Math.cos(angle),Math.sin(angle),radius*.27,radius*(.83+.16*(i%3)),
                size*.085*flash,alpha(0xFFFFFFFF,flash),alpha(0xFFFFEBAC,flash*.78));
        }
        double shellStart=fighting?.17:.08;
        double age=time-shellStart;
        if(age<=0)return;
        double expansion=BattleMotion.out(age/.30);
        double shell=BattleMotion.envelope(age,.86-shellStart,.08,.32);
        int rim=fighting?0xFFFF9829:0xFFEAC74E;
        double r=size*(.30+.42*expansion);
        BattleEffectMesh.glow(out,x,y,r*1.18,alpha(rim,shell*.75));
        for(int i=0;i<(fighting?2:3);i++){
            double tilt=fighting?.18*Math.sin(i*3+age*8):i*Math.PI/3+age*1.2;
            orbit(out,x,y,r*(1-i*.075),fighting?.78:.54,tilt,size*.034*shell,alpha(rim,shell),alpha(0xFFFFF1A7,shell));
        }
        if(fighting)for(int i=0;i<quality.branches+2;i++){
            double angle=i*2.40+.31,dx=Math.cos(angle),dy=Math.sin(angle);
            double dist=size*(.32+.56*expansion);
            double px=x+dx*dist,py=y+dy*dist*.77+size*.20*age*age;
            spike(out,px,py,Math.cos(angle+age*4),Math.sin(angle+age*4),size*.055,size*.14,
                size*.044*shell,alpha(0xFF805231,shell),alpha(0xFF4A3830,shell));
        }
    }

    private static void orbit(BattleEffectMesh.Sink out,double x,double y,double r,double squash,double tilt,double half,int edge,int light) {
        double cos=Math.cos(tilt),sin=Math.sin(tilt),px=r*cos,py=r*sin;
        double inner=1-half/r,outer=1+half/r;
        for(int i=1;i<=32;i++){
            double angle=i*Math.PI/16,u=r*Math.cos(angle),v=r*squash*Math.sin(angle);
            double nx=u*cos-v*sin,ny=u*sin+v*cos;
            out.vertex(x+px*inner,y+py*inner,light);out.vertex(x+nx*inner,y+ny*inner,light);
            out.vertex(x+nx*outer,y+ny*outer,edge);out.vertex(x+px*outer,y+py*outer,edge);
            px=nx;py=ny;
        }
    }

    private static void darknessImpact(BattleEffectMesh.Sink out,int x,int y,int size,double time,BattleAnimationEngine.Quality quality) {
        if(time<=0||time>=.60)return;
        double charge=BattleMotion.envelope(time,.10,.020,.040);
        double shade=BattleMotion.envelope(time,.47,.045,.23);
        BattleEffectMesh.glow(out,x,y,size*.82,size*.95,alpha(0xFF102623,shade));
        BattleEffectMesh.glow(out,x,y,size*(.60-.30*BattleMotion.out(time/.10)),alpha(0xFFFFB6EC,charge));
        double pinch=size*(.30-.20*BattleMotion.out(time/.10));
        for(int i=0;i<4;i++){
            double a=i*Math.PI/2+.16;
            spike(out,x,y,Math.cos(a),Math.sin(a),pinch*.22,pinch,size*.018*charge,
                alpha(0xFFFFF2FF,charge*.9),alpha(0xFFEAB5EB,charge*.2));
        }
        double age=time-.045;
        if(age<0)return;
        double spread=BattleMotion.out(age/.065),core=BattleMotion.envelope(age,.17,.020,.12);
        double ink=BattleMotion.envelope(age,.35,.035,.24);
        for(int i=0;i<4;i++){
            double a=i*2.39996+.4,r=size*(.12+.30*BattleMotion.out(age/.20));
            BattleEffectMesh.glow(out,x+Math.cos(a)*r,y+Math.sin(a)*r,size*.34,size*.41,
                alpha(0xFF639990,ink*.28));
        }
        int count=6+quality.branches;
        for(int i=0;i<count;i++){
            double angle=i*2.39996+.16*Math.sin(7*i)+age*(i%2==0?.15:-.12);
            double dx=Math.cos(angle),dy=Math.sin(angle);
            double reach=size*(.56+.105*(i%4))*BattleMotion.out((age-i%3*.006)/(.06+.025*(i%3)));
            double inner=size*(.10+.26*BattleMotion.out(age/.22));
            double px=x+dx*inner,py=y+dy*inner;
            double base=size*.11;
            double width=size*(.044+.020*(i%3))*ink;
            spike(out,px,py,dx,dy,base,Math.max(0,reach*1.035-inner),width*1.18,alpha(0xFF4E8F84,ink*.8),alpha(0xFF9DCBC1,ink*.25));
            spike(out,px,py,dx,dy,base,Math.max(0,reach-inner),width,alpha(0xFF0C2423,ink*.9),alpha(0xFF172F2C,ink*.8));
        }
        BattleEffectMesh.glow(out,x,y,size*.67,alpha(0xFF86F5D9,core));
        BattleEffectMesh.ellipse(out,x,y,size*.19*spread,size*.17*spread,alpha(0xFFFFFFFF,core));
        for(int i=0;i<7;i++){
            double a=i*2.39996+.26;
            spike(out,x,y,Math.cos(a),Math.sin(a),size*.16*spread,size*(.35+.075*(i%3))*spread,size*.095*core,
                alpha(0xFFFFFFFF,core),alpha(0xFFB7FFF0,core*.92));
        }
        for(int i=0;i<5+quality.branches/2;i++){
            double flight=age-.055-i%3*.01;
            if(flight<=0)continue;
            double life=BattleMotion.envelope(flight,.37,.035,.20),a=i*2.39996+.23;
            double radius=size*(.32+.59*BattleMotion.out(flight/.33)),bend=Math.sin(flight*7+i)*size*.10;
            double px=x+Math.cos(a)*radius-Math.sin(a)*bend,py=y+Math.sin(a)*radius+Math.cos(a)*bend;
            double turn=a+flight*(i%2==0?2.2:-2.8),length=size*(.11+.025*(i%3))*life;
            spike(out,px,py,Math.cos(turn),Math.sin(turn),length*.4,length,size*.030*life,
                alpha(0xFF12312B,life),alpha(0xFF4B8A7E,life*.65));
        }
    }

    static void repeatedStrikeShell(DrawContext context,int x,int y,int size,double time) {
        if(time<=.12||time>=.72)return;
        double opacity=BattleMotion.smooth((time-.12)/.11)*(1-BattleMotion.smooth((time-.36)/.36));
        double radius=size*(.45+.37*BattleMotion.out((time-.12)/.60));
        var out=mesh(context);
        BattleEffectMesh.band(out,x,y,radius,radius,0,.78,alpha(0xFF354650,.21*opacity),alpha(0xFF8E9CA4,.34*opacity));
        BattleEffectMesh.band(out,x,y,radius,radius,.78,1,alpha(0xFFC8D4DD,.28*opacity),alpha(0xFFF6FAFF,.53*opacity));
        BattleEffectMesh.ring(out,x,y,radius,1,size*.019,alpha(0xFFFAFCFF,.84*opacity));
        for(int i=0;i<4;i++){
            double angle=i*Math.PI*.5+time*1.9;
            BattleEffectMesh.arc(out,x,y,radius*.93,angle,.57,size*.028,alpha(0xFFFFFFFF,.62*opacity));
        }
    }

    private static void colorlessImpact(BattleEffectMesh.Sink out,int x,int y,int size,double time,BattleAnimationEngine.Quality quality) {
        // Silvally's contact is a broad white burst with dark facets around its edge.
        if(time<0||time>=.55)return;
        double flash=1.-BattleMotion.smooth((time-.024)/.087);
        BattleEffectMesh.glow(out,x,y,size*.96,size*.88,alpha(0xFFFFF7B8,flash));
        BattleEffectMesh.ellipse(out,x,y,size*.47*flash,size*.42*flash,alpha(0xFFFFFFDE,flash));
        double age=time-.040;
        if(age<0)return;
        double spread=BattleMotion.out(age/.19);
        double core=BattleMotion.envelope(age,.25,.035,.13);
        BattleEffectMesh.glow(out,x,y,size*(.27+.48*spread),size*.53,alpha(0xFFFFFFFF,core));
        int shards=quality==BattleAnimationEngine.Quality.LOW?6:9;
        double facets=BattleMotion.envelope(age,.34,.050,.16);
        for(int i=0;i<shards;i++){
            // Fixed asymmetry keeps the silhouettes faceted and reproducible at every frame rate.
            double angle=Math.PI*2*i/shards+COLORLESS_FACET_OFFSETS[i%COLORLESS_FACET_OFFSETS.length];
            double dx=Math.cos(angle),dy=Math.sin(angle);
            double length=size*(.44+.075*((i*5+2)%4))*spread;
            double base=size*(.055+.026*(i%3))*spread;
            double outer=size*(.042+.006*(i%4))*facets;
            spike(out,x,y,dx,dy,base,length,outer,alpha(0xFF172039,facets*.92),alpha(0xFF7286AA,facets*.72));
            spike(out,x,y,dx,dy,base+size*.018,length*.79,outer*.38,
                alpha(0xFFFFFFFF,facets*.92),alpha(0xFFCFDEEF,facets*.55));
        }
        double burst=BattleMotion.envelope(age,.28,.025,.13);
        for(int i=0;i<7;i++){
            double angle=i*2.39996+.24,dx=Math.cos(angle),dy=Math.sin(angle);
            double length=size*(1.05+.10*((i*3+1)%4))*spread;
            spike(out,x,y,dx,dy,size*.035,length,size*(.16+.020*(i%3))*burst,
                alpha(0xFFFFFFFF,burst),alpha(0xFFE6F5FF,burst*.55));
        }
        BattleEffectMesh.ellipse(out,x,y,size*.22*spread,size*.18*spread,alpha(0xFFFFFFFF,burst));
        double fragments=BattleMotion.envelope(age,.60,.12,.32);
        int count=quality==BattleAnimationEngine.Quality.LOW?5:9;
        for(int i=0;i<count;i++){
            double angle=i*Math.PI*2/count+.31,travel=BattleMotion.out(age/.48);
            double distance=size*(.24+.48*travel+.035*(i%3));
            double px=x+Math.cos(angle)*distance,py=y+Math.sin(angle)*distance*.74;
            BattleEffectMesh.line(out,px,py,px+Math.cos(angle)*size*.065,py+Math.sin(angle)*size*.065,
                size*.018,alpha(i%2==0?0xFFEAF5FF:0xFF7890B8,fragments*(i%3==0?.75:1)));
        }
    }

    private static void spike(BattleEffectMesh.Sink out,double x,double y,double dx,double dy,
                              double base,double length,double half,int root,int tip) {
        if(half<=0||length<=0)return;
        double bx=x+dx*base,by=y+dy*base;
        out.vertex(x,y,root);
        out.vertex(bx-dy*half,by+dx*half,root);
        out.vertex(x+dx*length,y+dy*length,tip);
        out.vertex(bx+dy*half,by-dx*half,root);
    }

    static void counterImpact(DrawContext c,int x,int y,int size,double time) {
        double p=Math.clamp(time/.7,0,1);if(time<0||p>=1)return;
        int r=Math.max(2,(int)(size*.13*(1+p*.3)));
        disc(c,x,y,r,alpha(0xFFC37D23,1-p));
        ring(c,x,y,r,1,alpha(0xFFFFDB79,1-p));
        for(int i=0;i<3;i++) {
            double a=i*Math.PI*2/3+p;
            star(c,x+(int)(Math.cos(a)*size*p*.5),y+(int)(Math.sin(a)*size*p*.5),size*.04*(1-p),alpha(0xFFFFD76A,1-p));
        }
    }
}

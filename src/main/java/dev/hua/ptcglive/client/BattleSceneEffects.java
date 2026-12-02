package dev.hua.ptcglive.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.RotationAxis;
import dev.hua.ptcglive.client.PtcgLiveTableLayout.Rect;
import dev.hua.ptcglive.engine.field.SpecialCondition;
import static dev.hua.ptcglive.client.BattleEffects.*;

/** Public-event presentation only. All particles have fixed counts and analytic lifetimes. */
final class BattleSceneEffects {
    static final int CYAN=0xFF83E9F4, WHITE=0xFFF5FFFF, GOLD=0xFFFFDEA0;
    private static final net.minecraft.util.Identifier TITLE_FONT=net.minecraft.util.Identifier.of("ptcglive_mc","battle_title");
    private static final net.minecraft.util.Identifier OWN_TITLE=net.minecraft.util.Identifier.of("ptcglive_mc","textures/gui/battle/turn_own_title.png");
    private static final net.minecraft.util.Identifier OPPONENT_TITLE=net.minecraft.util.Identifier.of("ptcglive_mc","textures/gui/battle/turn_opponent_title.png");
    private BattleSceneEffects(){}
    private static double fade(double t,double duration){return BattleMotion.envelope(t,duration,.08,.28);}
    static void glint(DrawContext c,double x,double y,double radius,int color){
        var m=c.getMatrices();m.push();m.translate(x,y,0);
        BattleEffectMesh.crystal(mesh(c),radius*.16,radius,color);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(90));
        BattleEffectMesh.crystal(mesh(c),radius*.16,radius*.72,color);m.pop();
    }
    static void focus(DrawContext c,int x,int y,int w,int h,int color,double seconds){
        double a=.65+.12*Math.sin(seconds*2.4);
        for(int i=4;i>=1;i--){
            int tint=alpha(color,a*(5-i)*.035);
            c.drawBorder(x-i,y-i,w+2*i,h+2*i,tint);
        }
        c.drawBorder(x-2,y-2,w+4,h+4,alpha(0xFF19525B,.78));
        c.drawBorder(x-1,y-1,w+2,h+2,alpha(color,.9));
        line(c,x,y,x+w,y,1,alpha(WHITE,a));
    }
    /** Card selection only; keep unrelated action and zone highlights unchanged. */
    static void cardFocus(DrawContext c,int x,int y,int w,int h,int color,double seconds){
        cardFocus(c,x,y,w,h,color,seconds,1);
    }
    static void cardFocus(DrawContext c,int x,int y,int w,int h,int color,double seconds,double strength){
        int spread=Math.clamp(Math.min(w,h)/10,2,6);
        double pulse=.88+.07*Math.sin(seconds*2.4);
        for(int i=spread;i>=1;i--){
            double opacity=(.08+.07*(1-i/(double)spread))*pulse;
            BattleUi.round(c,x-i,y-i,w+2*i,h+2*i,3+i,alpha(color,opacity*strength));
        }
        BattleUi.round(c,x-1,y-1,w+2,h+2,4,alpha(WHITE,.94*strength));
    }
    static void focusCorners(DrawContext c,int x,int y,int w,int h,int color,double seconds){
        int thick=Math.max(2,Math.min(w,h)/40),arm=Math.max(9,Math.min(w,h)/5),gap=thick+2;
        int left=x-gap,right=x+w+gap,top=y-gap,bottom=y+h+gap;
        int tint=alpha(color,.82+.12*Math.sin(seconds*4));
        c.fill(left,top,left+arm,top+thick,tint);c.fill(left,top,left+thick,top+arm,tint);
        c.fill(right-arm,top,right,top+thick,tint);c.fill(right-thick,top,right,top+arm,tint);
        c.fill(left,bottom-thick,left+arm,bottom,tint);c.fill(left,bottom-arm,left+thick,bottom,tint);
        c.fill(right-arm,bottom-thick,right,bottom,tint);c.fill(right-thick,bottom-arm,right,bottom,tint);
    }
    static void turnEdge(DrawContext c,Rect bounds,boolean bottom,double seconds){
        int h=Math.max(3,bounds.height()/36),y=bottom?bounds.bottom()-h:bounds.y();
        int color=alpha(CYAN,.13+.025*Math.sin(seconds*1.8));
        c.fillGradient(bounds.x()+3,y,bounds.right()-3,y+h,bottom?0:color,bottom?color:0);
    }
    static void turnBanner(DrawContext c,net.minecraft.client.font.TextRenderer font,Rect arena,int cy,
                           String label,int turn,boolean own,double seconds,double duration){
        if(seconds<0||seconds>=duration)return;
        double w=Math.min(arena.width()*.70,arena.height()*1.375),h=w*.16;
        double direction=own?-1:1;
        double slide=(BattleMotion.turnSlide(seconds,duration,own)*(arena.width()+w)*.55
            +BattleMotion.turnDrift(seconds,duration)*w)*direction;
        c.draw();c.enableScissor(arena.x(),arena.y(),arena.right(),arena.bottom());
        var m=c.getMatrices();m.push();m.translate(arena.x()+arena.width()*.5+slide,cy,0);
        BattleEffectMesh.ribbon(mesh(c),-w*.5+w*(own?.18:.13)*direction,-h*.5-h*.25*direction,w*(own?1.11:1.06),h,own?0xFF4D86F6:0xFFFF744F,own?0xFF7478F9:0xFFFF3996,own);
        BattleEffectMesh.ribbon(mesh(c),-w*.5,-h*.5,w,h,own?0xFF00E8FF:0xFFFEA26C,own?0xFF3E84FE:0xFFFE4057,own);
        c.draw();m.push();m.translate(0,0,1);
        double titleOpacity=BattleMotion.turnTitleOpacity(seconds,duration);
        if(titleOpacity>=4/255.0){
            if(label.equals(own?"你的回合":"对手的回合")){
                var texture=own?OWN_TITLE:OPPONENT_TITLE;int tw=own?512:640,th=128;
                int dh=(int)Math.round(h*.62),dw=(int)Math.round(dh*tw/(double)th);
                net.minecraft.client.MinecraftClient.getInstance().getTextureManager().getTexture(texture).setFilter(true,false);
                com.mojang.blaze3d.systems.RenderSystem.enableBlend();com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
                c.setShaderColor(1,1,1,(float)titleOpacity);
                try{c.drawTexture(texture,-dw/2,-dh/2,dw,dh,0,0,tw,th,tw,th);}
                finally{c.setShaderColor(1,1,1,1);com.mojang.blaze3d.systems.RenderSystem.disableBlend();}
            }else{
                m.scale((float)(h/18),(float)(h/18),1);
                var text=net.minecraft.text.Text.literal(label).styled(s->s.withFont(TITLE_FONT));
                c.drawText(font,text,-font.getWidth(text)/2,-5,alpha(WHITE,titleOpacity),false);
            }
        }
        m.pop();m.pop();
        double subtitleOpacity=BattleMotion.turnSubtitleOpacity(seconds,duration);
        int sw=(int)(w*.60),sh=(int)(h*.43),x=arena.x()+arena.width()/2,subY=cy+(int)(h*.85);
        BattleUi.round(c,x-sw/2,subY,sw,sh,sh/2,alpha(0xFF3C4A60,subtitleOpacity*.88));
        c.draw();m.push();m.translate(x,subY+sh*.5,1);m.scale((float)(h/32),(float)(h/32),1);
        var subtitle=BattleUi.label("当前回合： ").copy().append(net.minecraft.text.Text.literal(Integer.toString(turn))
            .styled(s->s.withFont(net.minecraft.util.Identifier.of("ptcglive_mc","battle_numbers"))));
        if(subtitleOpacity>=4/255.0)c.drawText(font,subtitle,-font.getWidth(subtitle)/2,-5,alpha(WHITE,subtitleOpacity),false);m.pop();
        c.draw();c.disableScissor();
    }
    static void sweep(DrawContext c,Rect bounds,double seconds,double duration,int color){
        double a=fade(seconds,duration);if(a==0)return;
        int cy=bounds.y()+bounds.height()/2,h=Math.max(10,bounds.height()/10);
        c.fillGradient(bounds.x(),cy-h,bounds.right(),cy,alpha(color,0),alpha(color,a*.13));
        c.fillGradient(bounds.x(),cy,bounds.right(),cy+h,alpha(color,a*.13),alpha(color,0));
        double p=BattleMotion.out(seconds/Math.min(.65,duration));
        int x=bounds.x()+(int)(p*bounds.width());
        glow(c,x,cy,h*1.2,color,a*.35);
        line(c,bounds.x(),cy,bounds.x()+bounds.width()*p,cy,1,alpha(WHITE,a*.45));
    }
    static void shine(DrawContext c,Rect card,double seconds,double duration){
        double a=fade(seconds,duration);if(a==0)return;
        int y=card.bottom()-(int)(BattleMotion.smooth(seconds/duration)*card.height());
        int h=Math.max(3,card.height()/8);
        c.enableScissor(card.x(),card.y(),card.right(),card.bottom());
        c.fillGradient(card.x(),y-h,card.right(),y,0,alpha(WHITE,a*.42));
        c.fillGradient(card.x(),y,card.right(),y+h,alpha(WHITE,a*.42),0);
        c.disableScissor();
    }
    static void landing(DrawContext c,Rect card,double seconds,int color){
        double p=BattleMotion.unit(seconds/.58),a=fade(seconds,.58);if(a==0)return;
        int x=card.x()+card.width()/2,y=card.bottom();
        glow(c,x,y,card.width()*(.3+.25*p),color,a*.6);
        ring(c,x,y,card.width()*(.24+.38*BattleMotion.out(p)),.22,alpha(WHITE,a*.65));
        for(int i=0;i<4;i++)glint(c,x+(i-1.5)*card.width()*.28,y-p*card.height()*.3-(i%2)*5,
            card.width()*.065*(1-p),alpha(WHITE,a));
    }
    static void evolution(DrawContext c,Rect card,double seconds,boolean reverse){
        double a=fade(seconds,1.6),p=BattleMotion.unit(seconds/1.6);if(a==0)return;
        int x=card.x()+card.width()/2,y=card.y()+card.height()/2;
        BattleEffectMesh.glow(mesh(c),x,y,card.width()*.85,card.height()*.95,alpha(CYAN,a*.35));
        for(int i=0;i<9;i++){
            double q=(p*1.6+i/9.0)%1,angle=i*2.4+p*7;
            double px=x+Math.cos(angle)*card.width()*.65,py=card.bottom()-q*card.height()*1.15;
            if(reverse)py=card.y()+q*card.height()*1.15;
            glint(c,px,py,card.width()*.075*Math.sin(q*Math.PI),alpha(WHITE,a*.85));
        }
        for(int i=0;i<2;i++){
            double q=BattleMotion.unit((seconds-i*.18)/1.05);
            int cy=card.bottom()-(int)(q*card.height());
            ring(c,x,reverse?card.y()+card.bottom()-cy:cy,card.width()*(.38+.18*Math.sin(Math.PI*q)),.24,alpha(WHITE,a*Math.sin(Math.PI*q)*.9));
        }
        shine(c,card,seconds-.25,.75);
    }
    static void ability(DrawContext c,Rect card,double seconds){
        double a=fade(seconds,1.1);if(a==0)return;
        int x=card.x()+card.width()/2,y=card.y()+card.height()/2;
        glow(c,x,y,card.width()*.85,CYAN,a*.6);
        ring(c,x,y,card.width()*(.2+.5*BattleMotion.out(seconds/.65)),.8,alpha(WHITE,a*.7));
        shine(c,card,seconds,.75);
        for(int i=0;i<4;i++)glint(c,card.x()+(i%2)*card.width(),card.y()+(i/2)*card.height(),card.width()*.10*a,alpha(WHITE,a));
    }
    static final long HEAL_DURATION_NS=1_450_000_000L;
    static double healNumberOpacity(double seconds){return BattleMotion.envelope(seconds,.71,.045,.075);}
    static double healHpProgress(double seconds){return BattleMotion.smooth((seconds-.79)/.24);}
    static void heal(DrawContext c,int x,int y,int size,double seconds){
        if(seconds<0||seconds>=HEAL_DURATION_NS/1e9)return;
        var out=mesh(c);
        double bloom=BattleMotion.envelope(seconds-.16,.80,.26,.31);
        double radius=size*(.31+.28*BattleMotion.smooth((seconds-.23)/.56));
        BattleEffectMesh.glow(out,x,y-size*.13,radius*1.60,radius*1.64,alpha(0xFFE5FFAF,bloom));
        BattleEffectMesh.glow(out,x-size*.07,y-size*.20,radius*1.28,alpha(0xFFFFFFD8,bloom));
        double orbit=BattleMotion.envelope(seconds-.38,.72,.22,.35);
        for(int i=0;i<3;i++)
            BattleEffectMesh.arc(out,x,y,radius,i*2.09+seconds*3.8,1.65,size*.023,alpha(0xFFFFFFD5,orbit));
        for(int i=0;i<9;i++){
            double q=BattleMotion.unit((seconds-.55-(i%4)*.09)/.59);
            if(q<=0||q>=1)continue;
            double angle=i*2.40,px=x+Math.cos(angle)*size*(.40+.21*q);
            double py=y+size*(Math.sin(angle)*.53+.18-.41*q);
            double pulse=Math.sin(Math.PI*q);
            glint(c,px,py,size*(.075+.055*(i%3))*pulse,alpha(i%3==0?0xFFFFFF9D:WHITE,pulse));
        }
    }
    static final double POISON_WASH_SECONDS=1.46;
    static final double BURN_WASH_SECONDS=1.20;
    static final double SLEEP_WASH_SECONDS=1.58;
    static final double PARALYSIS_WASH_SECONDS=1.18;
    static final double CONFUSION_WASH_SECONDS=1.38;
    static final double CLEAR_SECONDS=.92;
    private static final double[][] CONFUSION_SPIRALS={{.025,.74,-.045,-.14},{.88,.63,.11,-.10},{.44,.98,-.09,-.16},{.32,.34,-.08,-.36}};
    private static final double[][] SPIRAL_POINTS=new double[33][2];
    static {
        for(int i=0;i<SPIRAL_POINTS.length;i++){
            double fraction=i/(double)(SPIRAL_POINTS.length-1),angle=4*Math.PI*fraction;
            SPIRAL_POINTS[i][0]=fraction*Math.cos(angle);SPIRAL_POINTS[i][1]=fraction*Math.sin(angle);
        }
    }
    private static void spiral(BattleEffectMesh.Sink out,double x,double y,double r,double angle,double stroke,int color){
        double cos=r*Math.cos(angle),sin=r*Math.sin(angle),ax=x,ay=y;
        for(int i=1;i<SPIRAL_POINTS.length;i++){
            var p=SPIRAL_POINTS[i];
            double bx=x+cos*p[0]-sin*p[1],by=y+sin*p[0]+cos*p[1];
            BattleEffectMesh.line(out,ax,ay,bx,by,stroke,color);
            ax=bx;ay=by;
        }
    }
    private static final double[][] SLEEP_MARKS={{.21,.27,.115},{.69,.76,.108},{.16,.89,.099}};

    private static void sleepZ(BattleEffectMesh.Sink out,double x,double y,double r,double stroke,int tint){
        BattleEffectMesh.line(out,x-r,y-r*.83,x+r,y-r*.83,stroke,tint);
        BattleEffectMesh.line(out,x+r,y-r*.83,x-r,y+r*.83,stroke,tint);
        BattleEffectMesh.line(out,x-r,y+r*.83,x+r,y+r*.83,stroke,tint);
    }
    private static double positionalX(Rect card,SpecialCondition condition){
        return card.x()+card.width()*(condition==SpecialCondition.CONFUSED?.91:.97);
    }
    private static double positionalY(Rect card,int otherMarks,SpecialCondition condition){
        return card.y()+card.height()*((condition==SpecialCondition.CONFUSED?.265:.30)+.22*otherMarks);
    }
    static void positionalBadge(DrawContext c,Rect card,double scale,double flash,int otherMarks,SpecialCondition condition){
        double r=card.width()*.18*scale;if(r<.4)return;
        double x=positionalX(card,condition),y=positionalY(card,otherMarks,condition);
        var out=mesh(c);
        BattleEffectMesh.ellipse(out,x,y,r,r,0xFFF2FFFF);
        int fill=switch(condition){case CONFUSED -> 0xFFB0DD9C;case ASLEEP -> 0xFF71D4E3;default -> 0xFFFFE643;};
        BattleEffectMesh.ellipse(out,x,y,r*.86,r*.86,fill);
        if(condition==SpecialCondition.CONFUSED){
            spiral(out,x,y+r*.13,r*.71,.42,r*.12,0xFF46984F);
        }else if(condition==SpecialCondition.ASLEEP){
            sleepZ(out,x-r*.24,y+r*.20,r*.19,r*.17,0xFF265F92);
            sleepZ(out,x+r*.22,y-r*.04,r*.25,r*.18,0xFF265F92);
        }else{
            for(int band=0;band<2;band++){
                double span=r*(.66-.14*band),base=y+r*(.25+.27*band);
                double ax=x-span,ay=base+r*.18;
                for(int i=1;i<=12;i++){
                    double u=i/6.-1,bx=x+span*u,by=base+r*(.30*u*u-.12+(i%2)*.08);
                    BattleEffectMesh.line(out,ax,ay,bx,by,r*.13,0xFFD39D17);ax=bx;ay=by;
                }
            }
        }
        if(flash>0)BattleEffectMesh.ellipse(out,x,y,r,r,alpha(WHITE,flash));
    }
    private static final double[][] BURN_PATCHES={{-.09,.46,.24},{-.37,.44,.12},{-.40,-.28,.09},{.39,.02,.09}};
    // Fire has a rounded base and a folded tip in the Flareon application frames.
    private static final double[][] BURN_CONTOUR={{-.69,.10},{-.88,-.02},{-.95,-.19},{-.93,-.37},{-.82,-.61},{-.72,-.48},
        {-.63,-.44},{-.59,-.61},{-.60,-.86},{-.42,-.76},{-.27,-.59},{-.22,-.73},{-.21,-.92},{-.15,-1.07},
        {.04,-.94},{.25,-.78},{.41,-.60},{.48,-.41},{.63,-.51},{.73,-.68},{.85,-.49},{.92,-.31},
        {.89,-.15},{.77,-.01},{.57,.10},{.28,.16},{-.18,.18},{-.49,.16}};
    private static void burnFlame(BattleEffectMesh.Sink out,double x,double y,double w,double h,double lean,int color){
        for(int i=0;i<BURN_CONTOUR.length;i++){
            var a=BURN_CONTOUR[i];var b=BURN_CONTOUR[(i+1)%BURN_CONTOUR.length];
            out.vertex(x,y-h*.24,color);out.vertex(x+w*(b[0]+lean*b[1]*b[1]),y+h*b[1],color);
            out.vertex(x+w*(a[0]+lean*a[1]*a[1]),y+h*a[1],color);out.vertex(x,y-h*.24,color);
        }
    }
    static void burnBadge(DrawContext c,Rect card,double scale,boolean belowPoison){
        double r=card.width()*.20*scale;
        if(r<.4)return;
        double x=card.x()+card.width()*.89,y=card.y()+card.height()*(belowPoison?.52:.28);
        var out=mesh(c);
        BattleEffectMesh.ellipse(out,x,y,r,r,0xFFFFF3CF);
        BattleEffectMesh.ellipse(out,x,y,r*.86,r*.86,0xFFFFBF46);
        burnFlame(out,x,y+r*.38,r*.64,r*.85,.24,0xFFDF351D);
    }
    static void burnLabel(DrawContext c,int half,int top,int height,double opacity){
        BattleUi.round(c,-half,top,half*2,height,4,alpha(0xFFBC3622,opacity));
        var out=mesh(c);
        for(int i=-1;i<=1;i++)burnFlame(out,half*i*.55,top+1,half*.24,2.8-Math.abs(i)*.7,.25,alpha(0xFFF59440,opacity));
    }
    static void poisonBadge(DrawContext context,Rect card,double scale){
        double r=card.width()*.20*scale;
        if(r<.4)return;
        double x=card.x()+card.width()*.89,y=card.y()+card.height()*.28;
        var out=mesh(context);
        BattleEffectMesh.ellipse(out,x,y,r,r,0xFFFAEEFF);
        BattleEffectMesh.ellipse(out,x,y,r*.86,r*.86,0xFFCA91D9);
        BattleEffectMesh.ellipse(out,x,y+r*.18,r*.62,r*.45,0xFF854998);
        for(int i=-1;i<=1;i++)BattleEffectMesh.ellipse(out,x+i*r*.36,y-r*(i==0?.14:.03),r*.19,r*.36,0xFF854998);
    }
    // Registered to card width and height. Each row gives the cloud centre and lobe radius.
    private static final double[][] POISON_CLOUDS={{-.44,-.28,.15},{-.47,.16,.15},{.22,.47,.188},{.32,-.06,.088},{-.17,.37,.088}};
    static void status(DrawContext c,Rect card,String condition,boolean clear,double seconds){
        double length=clear?CLEAR_SECONDS:switch(condition){case "中毒" -> POISON_WASH_SECONDS;case "灼伤" -> BURN_WASH_SECONDS;case "睡眠" -> SLEEP_WASH_SECONDS;case "麻痹" -> PARALYSIS_WASH_SECONDS;case "混乱" -> CONFUSION_WASH_SECONDS;default -> 1;};
        if(seconds<0||seconds>length)return;
        int x=card.x()+card.width()/2,y=card.y()+card.height()/2,s=card.width();
        if(clear){
            var out=mesh(c);
            double progress=BattleMotion.smooth(seconds/.55);
            double halo=BattleMotion.envelope(seconds,.79,.045,.32);
            double core=BattleMotion.envelope(seconds,.51,.045,.28);
            double cy=y-card.height()*(.13-.07*progress);
            BattleEffectMesh.glow(out,x,cy,s*(.87+.20*progress),card.height()*.68,alpha(0xFF75E8EA,halo*.98));
            BattleEffectMesh.glow(out,x,cy,s*.68,s*.71,alpha(0xFFBAFFFA,halo));
            BattleEffectMesh.glow(out,x,cy,s*.50,s*.54,alpha(0xFFFFFFFF,core));
            double shell=BattleMotion.envelope(seconds-.15,.45,.16,.18);
            if(shell>0){
                double radius=s*(.30+.36*progress);
                int crest=alpha(0xFFAAFFF2,shell*.85);
                BattleEffectMesh.band(out,x,cy,radius,radius,.32,.68,alpha(0xFF70F5EE,shell*.10),crest);
                BattleEffectMesh.band(out,x,cy,radius,radius,.68,1,crest,alpha(0xFF70F5EE,0));
            }
            for(int i=0;i<11;i++){
                double t=seconds-.30-i%3*.035;
                if(t<=0)continue;
                double q=BattleMotion.unit(t/.54),angle=i*2.39996+.19*q;
                double px=x+Math.cos(angle)*s*(.24+.29*q),py=cy+Math.sin(angle)*card.height()*(.14+.25*q)-s*.035*q;
                double spark=BattleMotion.envelope(t,.52,.13,.23);
                double radius=s*(.10+.055*(i%3));
                BattleEffectMesh.glow(out,px,py,radius*1.5,radius,alpha(0xFFAEFFEF,spark));
                BattleEffectMesh.glow(out,px,py,radius*.61,radius*.78,alpha(0xFFFCFFF3,spark));
            }
            return;
        }
        switch(condition){
            case "中毒" -> {
                double haze=BattleMotion.envelope(seconds,POISON_WASH_SECONDS,.12,.44);
                BattleUi.round(c,card.x(),card.y(),card.width(),card.height(),Math.max(2,s/24),alpha(0xFF8548E8,haze*.40));
                var out=mesh(c);
                for(int i=0;i<POISON_CLOUDS.length;i++){
                    double q=BattleMotion.unit((seconds-i*.027)/1.12);
                    double strength=BattleMotion.envelope(seconds-i*.027,1.34,.13,.26);
                    if(strength<=0)continue;
                    var cloud=POISON_CLOUDS[i];
                    double px=x+s*(cloud[0]+.035*Math.sin(q*5+i));
                    double py=y+card.height()*(cloud[1]-.09*q);
                    double radius=s*cloud[2]*Math.sqrt(strength);
                    int tint=net.minecraft.util.math.ColorHelper.Argb.lerp((float)BattleMotion.smooth(q),0xFFEF46DA,0xFF6623A1);
                    int ink=alpha(tint,strength*.94);
                    BattleEffectMesh.ellipse(out,px,py,radius,radius*.84,ink);
                    BattleEffectMesh.ellipse(out,px-radius*.56,py-radius*.29,radius*.65,radius*.60,ink);
                    BattleEffectMesh.ellipse(out,px+radius*.35,py-radius*.44,radius*.64,radius*.68,ink);
                }
            }
            case "灼伤" -> {
                double wash=BattleMotion.envelope(seconds,BURN_WASH_SECONDS,.07,.30);
                BattleUi.round(c,card.x(),card.y(),s,card.height(),Math.max(2,s/24),alpha(0xFFEF651F,wash*.41));
                var out=mesh(c);
                double flare=BattleMotion.envelope(seconds+.035,1.16,.215,.45);
                double taper=1-.68*BattleMotion.smooth((seconds-.22)/.46);
                int fire=net.minecraft.util.math.ColorHelper.Argb.lerp((float)BattleMotion.smooth((seconds-.43)/.48),0xFFFFF345,0xFFF2421D);
                for(int i=0;i<BURN_PATCHES.length;i++){
                    double px=x+s*BURN_PATCHES[i][0],py=y+card.height()*BURN_PATCHES[i][1];
                    double flicker=.88+.12*Math.sin(seconds*23+i*2.1),w=s*BURN_PATCHES[i][2]*flare*taper;
                    BattleEffectMesh.glow(out,px,py-w*.35,w*1.8,w*1.5,alpha(0xFFFF9C0E,flare*.45));
                    burnFlame(out,px,py,w,w*1.72*flicker,.24*Math.sin(seconds*13+i),alpha(fire,flare));
                }
            }
            case "麻痹" -> {
                double haze=BattleMotion.envelope(seconds,PARALYSIS_WASH_SECONDS,.15,.76);
                BattleUi.round(c,card.x(),card.y(),s,card.height(),Math.max(2,s/24),alpha(0xFFFFBF26,haze*.39));
                var out=mesh(c);
                double flare=BattleMotion.envelope(seconds,.82,.22,.46);
                for(int side=-1;side<=1;side+=2){
                    double px=x+side*s*.46,py=card.y()+card.height()*(side<0?.81:.91);
                    BattleEffectMesh.glow(out,px,py,s*.31,s*.31,alpha(0xFFFFCF24,flare*.92));
                    for(int j=0;j<3;j++){
                        double bx=px-side*s*.036*j,by=py-s*.06*j;
                        BattleEffectMesh.line(out,bx,by,bx+side*s*.055,by-s*.052,s*.028,alpha(0xFFFFF569,flare));
                        BattleEffectMesh.line(out,bx+side*s*.055,by-s*.052,bx-side*s*.036,by-s*.06,s*.022,alpha(0xFFFFEF4D,flare));
                    }
                }
                for(int i=0;i<3;i++){
                    double pulse=BattleMotion.envelope(seconds-.04-i*.31,.32,.065,.12);
                    if(pulse<=0)continue;
                    double ax=x+s*(-.31+.12*i),ay=y+card.height()*(i==1?.31:.15);
                    for(int j=1;j<=9;j++){
                        double bx=ax+s*.056,by=ay+card.height()*((i==1?.014:-.029)+.036*Math.cos(j*2.6+i));
                        BattleEffectMesh.glow(out,bx,by,s*.105,s*.095,alpha(0xFFFFD341,pulse*.60));
                        BattleEffectMesh.line(out,ax,ay,bx,by,s*.051,alpha(0xFFFFDD38,pulse));
                        BattleEffectMesh.line(out,ax,ay,bx,by,s*.022,alpha(0xFFFFFFB5,pulse));
                        ax=bx;ay=by;
                    }
                }
            }
            case "睡眠" -> {
                double wash=BattleMotion.envelope(seconds,1.38,.22,.63);
                BattleUi.round(c,card.x(),card.y(),s,card.height(),Math.max(2,s/25),alpha(0xFF528BCB,wash*.27));
                var out=mesh(c);
                for(int i=0;i<SLEEP_MARKS.length;i++){
                    var mark=SLEEP_MARKS[i];
                    double phase=seconds-.055-i*.045;
                    double travel=BattleMotion.unit(phase/1.40);
                    double light=BattleMotion.envelope(phase,1.58-.055-i*.045,.31,.45);
                    double px=card.x()+s*(mark[0]+.16*travel),py=card.y()+card.height()*(mark[1]-.25*travel);
                    double r=s*mark[2]*(.32+.64*travel);
                    BattleEffectMesh.glow(out,px,py,s*.43,s*.38,alpha(0xFF70CBF7,light*.92));
                    sleepZ(out,px,py,r,s*.044,alpha(0xFF9DDCF5,.44*light));
                    sleepZ(out,px,py,r,s*.023,alpha(0xFFF1FFFF,.91*light));
                }
            }
            case "混乱" -> {
                double haze=BattleMotion.envelope(seconds,1.22,.20,.73);
                BattleUi.round(c,card.x(),card.y(),s,card.height(),Math.max(2,s/24),alpha(0xFF52A866,haze*.39));
                var out=mesh(c);
                BattleEffectMesh.glow(out,x,y+card.height()*.32,s*.74,card.height()*.54,alpha(0xFF33CA4C,haze*.88));
                for(int i=0;i<CONFUSION_SPIRALS.length;i++){
                    var mark=CONFUSION_SPIRALS[i];
                    double delay=i<2?.025+i*.02:.28+(i-2)*.16;
                    double phase=seconds-delay;
                    if(phase<=0)continue;
                    double travel=BattleMotion.unit(phase/.93),r=s*(.035+.14*travel);
                    double light=BattleMotion.envelope(phase,Math.min(.97,CONFUSION_WASH_SECONDS-delay),.10,.23);
                    double px=card.x()+s*(mark[0]+mark[2]*travel),py=card.y()+card.height()*(mark[1]+mark[3]*travel);
                    int green=net.minecraft.util.math.ColorHelper.Argb.lerp((float)travel,0xFFB1DF87,0xFF4BAB52);
                    spiral(out,px,py,r,-.4+travel*1.1,r*.21,alpha(green,light));
                }
            }
        }
    }
    static void trail(DrawContext c,Rect from,Rect to,double seconds,double duration,int color){
        double a=fade(seconds,duration),p=BattleMotion.unit(seconds/duration);if(a==0)return;
        for(int i=1;i<=5;i++){
            double q=BattleMotion.smooth(Math.max(0,p-i*.035));
            double x=from.x()+from.width()/2.0+(to.x()+to.width()/2.0-from.x()-from.width()/2.0)*q;
            double y=from.y()+from.height()/2.0+(to.y()+to.height()/2.0-from.y()-from.height()/2.0)*q;
            glint(c,x,y-Math.sin(q*Math.PI)*8,Math.max(1,from.width()*.045)*(1-i*.12),alpha(color,a*(1-i*.13)));
        }
    }
    static void result(DrawContext c,Rect bounds,double seconds,boolean won){
        double a=fade(seconds,2.4);if(a==0)return;
        int x=bounds.x()+bounds.width()/2,y=bounds.y()+bounds.height()/2;
        glow(c,x,y,bounds.width()*.46,won?GOLD:CYAN,a*(won?.5:.25));
        if(won)for(int i=0;i<18;i++){
            double q=BattleMotion.unit((seconds-i*.015)/2.4),side=i%2==0?-1:1;
            glint(c,x+side*bounds.width()*(.12+q*.35),y+Math.sin(i*2.4)*bounds.height()*.22-q*bounds.height()*.18,
                Math.max(2,bounds.width()*.012)*(1-q),alpha(i%3==0?GOLD:WHITE,a));
        }
    }
}

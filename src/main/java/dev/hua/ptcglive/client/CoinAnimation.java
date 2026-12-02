package dev.hua.ptcglive.client;

import dev.hua.ptcglive.view.MatchPresentation;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.RotationAxis;
import java.util.List;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.render.*;
import net.minecraft.util.Identifier;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import static dev.hua.ptcglive.client.BattleEffects.*;

/** Confirmed effect tosses only. Pocket iRKxcQ3DWo0 10.2..18.55s; no random outcomes. */
final class CoinAnimation {
    // The first result holds at center, then joins the grid before the next toss.
    static final double FIRST_STEP_MS=1967, STEP_MS=645, FLIGHT_MS=600, HOLD_MS=1517;
    static double firstGridTravel(double ms){return smooth((ms-1580)/253);}
    // Ratios use a settled coin diameter. The 30 Hz sample starts during the first toss.
    private static final double[] FIRST_HEIGHT={1.97,1.89,1.82,1.74,1.64,1.53,1.46,1.27,1.12,.95,.79,.64,.47,.37,.29,.23,.19,.13,.07,.05,.05,.06,.06,.04,.04,.03,.04,.03,.02,.02,0};
    private static final double[] FIRST_TURN={.81,1,1.37,1.72,2,2.39,2.57,3,3.35,3.71,4,4.38,4.72,5,5.34,5.70,6};
    // Unwrapped screen bearing and separate in-plane stamp turn keep tilted edges and printing aligned.
    private record Tumble(double onset,double reverseStart,double reverseEnd,double stampTurn,
                          double[] flatten,double[] turn,double[] size,double[] drop){}
    private static final Tumble HEADS_ROLL=new Tumble(66,.65,7.2,0,
        new double[]{.29,.10,.07,.17,.19,.20,.15,.10,.45,.75,.85,.84,.68,.60,.88,.98,1},
        new double[]{869,793,717,643,572,504,471,409,351,291,249,223,186,161,149,149,149},
        new double[]{1.13,1.32,1.45,1.38,1.33,1.27,1.28,1.17,1.06,1.07,1.07,1.06,1.06,1.04,.99,1,1},new double[]{0});
    private static final Tumble TAILS_ROLL=new Tumble(95,2.6,5.55,58,
        new double[]{.81,.38,.17,.34,.50,.17,.36,.55,.51,.50,.26,.28,.62,.68,.86,.97,1},
        new double[]{770,753,663,598,521,458,407,352,299,233,152,83,20,-33,-73,-104,-104},
        new double[]{.58,1.37,1.44,1.34,1.22,1.27,1.16,1.08,1.16,1.16,1.15,1.18,1.09,1.08,1.07,1.04,1},
        new double[]{0,.55,.68,.65,.55,.38,.22,.14,.22,.22,.21,.19,.16,.13,.06,.01,0});
    private static final double[] RESULT_BEARINGS={-5,149,210,90,62,130,5,-46};
    private static ShaderProgram coinMaterial;
    private static final Text REVERSE_STAMP=Text.literal("Pokémon").formatted(Formatting.BOLD);
    static void register(){CoreShaderRegistrationCallback.EVENT.register(c->c.register(Identifier.of("ptcglive","battle_coin"),VertexFormats.POSITION_TEXTURE_COLOR,p->coinMaterial=p));}
    private static double sampled(double[] values,double frame){
        frame=Math.clamp(frame,0,values.length-1);
        int n=(int)frame;
        return values[n]+(values[Math.min(n+1,values.length-1)]-values[n])*(frame-n);
    }
    static double firstHeight(double ms){return sampled(FIRST_HEIGHT,ms*.03);}
    static double bearing(int index){return index<RESULT_BEARINGS.length?RESULT_BEARINGS[index]:(index*137.508)%360;}
    // Opening toss: alternating face/edge landmarks sampled from fighting-full, 3.15-3.85 s.
    private static final double[] OPENING_TURN_MS={0,50,100,150,200,250,300,350,400,450,500,550,600,700};
    private static final double[] OPENING_HALF_TURNS={0,.5,1,1.5,2,2.5,3,3.75,4,4.7,5,5.5,6,6};
    // fighting-full: blue reveal at 4.65..4.70 s, text gone at 5.60 s, capsule gone at 5.70 s (t0=3.15 s).
    private static final double OPENING_REVEAL_MS=1525, OPENING_TEXT_MS=1625, OPENING_TEXT_OUT_MS=2375, OPENING_LABEL_OUT_MS=2475;
    // Source 5.80..6.00 s: coin contracts after the label; backdrop clears before the turn-choice gate opens.
    static double openingOpacity(double ms){return smooth(ms/100)*(1-smooth((ms-2650)/200));}
    static double openingExitScale(double ms){return 1-smooth((ms-2680)/150);}
    static double openingReveal(double ms){return smooth((ms-OPENING_REVEAL_MS)/175);}
    static double openingTextAlpha(double ms){return smooth((ms-OPENING_TEXT_MS)/100)*(1-smooth((ms-OPENING_TEXT_OUT_MS)/75));}
    static double openingLabelAlpha(double ms){return smooth((ms-OPENING_REVEAL_MS-25)/80)*(1-smooth((ms-OPENING_LABEL_OUT_MS)/100));}
    static double openingAngle(double ms){
        if(ms<=0)return 0;
        for(int i=1;i<OPENING_TURN_MS.length;i++)if(ms<OPENING_TURN_MS[i]){
            double p=(ms-OPENING_TURN_MS[i-1])/(OPENING_TURN_MS[i]-OPENING_TURN_MS[i-1]);
            return Math.PI*(OPENING_HALF_TURNS[i-1]+p*(OPENING_HALF_TURNS[i]-OPENING_HALF_TURNS[i-1]));
        }
        return 6*Math.PI;
    }
    static long duration(int count){return (long)((count<=1?3000:start(count-1)+FLIGHT_MS+HOLD_MS)*1e6);}
    static double start(int index){return index==0?0:FIRST_STEP_MS+(index-1)*STEP_MS;}
    static double landing(int index){return start(index)+(index==0?700:FLIGHT_MS);}
    static int groupSize(List<MatchPresentation.Cue> cues,int first){
        int end=first;
        while(end<cues.size()&&cues.get(end).kind()==MatchPresentation.Kind.COIN)end++;
        return end-first;
    }
    static int visiblePage(double ms,int count){
        int current=0;
        for(int i=1;i<count&&ms>=start(i);i++)current=i;
        return current/9;
    }
    static double opacity(double ms,int count){
        if(ms<0)return 0;
        double fade=count>1?100:300;
        return (.78+.22*smooth(ms/66))*(1-smooth((ms-duration(count)/1e6+fade)/fade));
    }
    static boolean landed(double ms,int index){return ms>=landing(index);}
    static void background(DrawContext c,int width,int height,double ms,int count,BattleAnimationEngine.Quality quality){
        if(quality==BattleAnimationEngine.Quality.OFF)return;
        double a=opacity(ms,count);
        if(a<=0)return;
        if(quality==BattleAnimationEngine.Quality.HIGH&&a>.15){
            var client=MinecraftClient.getInstance();
            c.draw();client.gameRenderer.renderBlur(client.getRenderTickCounter().getTickDelta(false));
            client.getFramebuffer().beginWrite(false);
        }
        double settled=smooth((ms-landing(count-1))/66);
        c.fill(0,0,width,height,alpha(0xFF344663,a*.64));
        if(settled>0){
            var wash=mesh(c);double strength=a*.75*settled;
            wash.vertex(0,0,alpha(0xFF08F5EF,strength));
            wash.vertex(0,height,alpha(0xFF12D5FF,strength));
            wash.vertex(width,height,alpha(0xFF598DFF,strength));
            wash.vertex(width,0,alpha(0xFF71DCFF,strength));
        }
        c.draw();com.mojang.blaze3d.systems.RenderSystem.clear(256,false);
    }
    static double spacing(int width,int height){return Math.min(height*.20,width*.26);}
    static void opening(DrawContext c,net.minecraft.client.font.TextRenderer font,int width,int height,int k,
                        double ms,int result,BattleAnimationEngine.Quality quality){
        double a=openingOpacity(ms),settled=openingReveal(ms);
        if(a<=0)return;
        int cx=width/2,cy=(int)(height*.48);
        int panelWidth=Math.min(width/3,124*k);
        double spread=Math.min(width*.19,height*.29)*settled;
        if(quality!=BattleAnimationEngine.Quality.OFF){
            c.fill(0,0,width,height,alpha(0xFFD9E5FA,.87*a));
            c.fillGradient(0,0,width,height,alpha(0xFF12D4E9,.92*a*settled),alpha(0xFF299CEF,.90*a*settled));
            double reveal=smooth((ms-OPENING_REVEAL_MS)/70)*(1-smooth((ms-OPENING_REVEAL_MS-250)/700))*a;
            double coinX=cx-spread;
            var light=mesh(c);
            // Keep the coloured lobes outside the opaque coin, as in the sampled reveal bloom.
            double drift=Math.sin((ms-OPENING_REVEAL_MS)/350)*height*.018;
            BattleEffectMesh.glow(light,coinX,cy,height*.43,height*.36,alpha(0xFFB9F7FF,reveal*.58));
            BattleEffectMesh.glow(light,coinX-height*.14,cy-height*.11+drift,height*.25,height*.21,alpha(0xFFFFFFD8,reveal*.88));
            BattleEffectMesh.glow(light,coinX+height*.13,cy+height*.10-drift,height*.25,height*.24,alpha(0xFF91FFE1,reveal*.88));
            BattleEffectMesh.glow(light,coinX-height*.02,cy+height*.18,height*.16,height*.21,alpha(0xFFFFE4C6,reveal*.38));
            BattleEffectMesh.glow(light,coinX,cy,width*.44,height*.009,alpha(0xFFE1FFFF,reveal*.65));
            int beam=alpha(0xFFF0FFFF,reveal*.75),clear=0x00E1FFFF;
            double half=Math.max(k*.5,height*.0016);
            light.vertex(width*.08,cy-half,clear);light.vertex(width*.08,cy+half,clear);
            light.vertex(coinX,cy+half,beam);light.vertex(coinX,cy-half,beam);
            light.vertex(coinX,cy-half,beam);light.vertex(coinX,cy+half,beam);
            light.vertex(width*.92,cy+half,clear);light.vertex(width*.92,cy-half,clear);
            c.draw();
        }
        var matrices=c.getMatrices();
        float scale=(float)((1.45+.85*smooth(ms/150)-1.1*smooth((ms-430)/270)+.9*settled)*openingExitScale(ms));
        if(scale>0){
            matrices.push();matrices.translate(cx-spread,cy,0);
            matrices.scale(scale,scale,1);matrices.translate(-cx,-cy,0);
            coin(c,cx,width,height,ms,0,1,result,quality,true);
            matrices.pop();
        }
        double labelAlpha=openingLabelAlpha(ms)*a;
        if(labelAlpha>0){
            double exit=smooth((ms-OPENING_LABEL_OUT_MS+25)/100);
            double coinRadius=Math.max(2,(int)(spacing(width,height)*.40))*scale;
            double labelCenter=Math.max(cx+Math.min(width*.19,height*.29),cx-spread+coinRadius+panelWidth/2.+8*k);
            labelCenter=Math.min(width-panelWidth/2.-8*k,labelCenter);
            int labelX=(int)(labelCenter+Math.min(width*.10,32*k)*exit),y=cy-8*k;
            BattleUi.round(c,labelX-panelWidth/2,y,panelWidth,17*k,8*k,alpha(0xFF328EEE,labelAlpha));
            String label=result<0?"决定先后手":(result==1?"正面":"反面")+" · 决定先后手";
            double textAlpha=openingTextAlpha(ms)*a;
            // Minecraft treats near-zero text alpha as an opaque RGB colour.
            if(textAlpha>=4/255.)BattleUi.centeredText(c,font,label,labelX,y+4*k,alpha(0xFFFFFFFF,textAlpha),true,k);
        }
    }
    static void coin(DrawContext c,int cx,int width,int height,double ms,int index,int count,int result,BattleAnimationEngine.Quality quality){
        coin(c,cx,width,height,ms,index,count,result,quality,false);
    }
    private static void coin(DrawContext c,int cx,int width,int height,double ms,int index,int count,int result,BattleAnimationEngine.Quality quality,boolean opening){
        double age=ms-start(index);if(age<0||visiblePage(ms,count)!=index/9)return;
        double a=opening?openingOpacity(ms):opacity(ms,count);if(a<=0)return;
        double step=spacing(width,height),r=step*(opening?.40:.423);
        int local=index%9,columns=Math.min(3,count),rows=Math.min(3,(count+2)/3);
        double gridX=cx+(local%3-(columns-1)/2.)*step;
        double gridY=height*.48+(local/3-(rows-1)/2.)*step;
        double x=gridX,y=gridY;
        if(index==0){double p=count==1?0:firstGridTravel(ms);x=cx+(gridX-cx)*p;y=height*.48+(gridY-height*.48)*p;}
        double flight=index==0?700:FLIGHT_MS,p=Math.clamp(age/flight,0,1);
        boolean repeat=!opening&&index>0;
        var roll=result==0?TAILS_ROLL:HEADS_ROLL;
        double flipFrame=age>=FLIGHT_MS?roll.turn.length-1:(age-roll.onset)*.03;
        if(repeat&&flipFrame<0)return;
        if(!opening&&index==0){
            double rise=firstHeight(age);
            y+=r*2*rise;
            x+=r*.21*rise;
        }else if(repeat)y+=2*r*sampled(roll.drop,flipFrame);
        double angle=opening?openingAngle(age):Math.PI*sampled(FIRST_TURN,age*.03);
        double narrow=repeat?sampled(roll.flatten,flipFrame):Math.max(.055,Math.abs(Math.cos(angle)));
        boolean shownResult=repeat?(flipFrame<roll.reverseStart||flipFrame>=roll.reverseEnd):Math.cos(angle)>=0;
        boolean heads=shownResult==(result!=0);
        double rotation=opening?18*Math.sin(p*7)*(1-p):repeat?
            bearing(index)+sampled(roll.turn,flipFrame)-roll.turn[roll.turn.length-1]-roll.stampTurn:bearing(0)*firstGridTravel(age);
        double scale=opening?.82+.18*smooth(p):repeat?sampled(roll.size,flipFrame):
            1+(.12+.11*smooth(age/220))*(1-smooth((age-250)/330));
        int radius=Math.max(2,opening?(int)(r*scale):(int)Math.round(r*scale));
        var matrices=c.getMatrices();matrices.push();matrices.translate(x,y,0);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float)rotation));
        double thickness=opening?radius*.07*Math.abs(Math.sin(angle)):radius*.09*Math.sqrt(Math.max(0,1-narrow*narrow));
        BattleEffectMesh.ellipse(mesh(c),0,thickness*.5,radius,radius*narrow+thickness*.5,alpha(opening?0xFF6E7887:0xFF383A40,a));
        matrices.scale(1,(float)narrow,1);
        if(repeat&&roll.stampTurn!=0)matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float)roll.stampTurn));
        var art=result<0?null:BattleCosmetics.coin(heads);
        if(art!=null){
            // Cosmetics remain replaceable through the existing resource-pack manifest.
            c.draw();
            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1,1,1,(float)a);
            try{BattleCosmetics.draw(c,art,-radius,-radius,2*radius,2*radius);c.draw();}
            finally{com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1,1,1,1);}
        }else if(result>=0){
            double reflection=repeat?1-smooth(p):count==1?1:1-firstGridTravel(age);
            if(opening||!enamel(c,radius,heads,a,rotation+(repeat?roll.stampTurn:0),narrow,reflection)){
                face(c,radius,heads,a,opening,angle);
                if(opening)metalFinish(c,radius,heads,a,angle);
            }
        }
        else {disc(c,0,0,radius,alpha(0xFF48556A,a));ring(c,0,0,radius*.78,1,alpha(0xFFC3D0DF,a));}
        matrices.pop();
        if(quality!=BattleAnimationEngine.Quality.OFF&&age>=flight&&age<flight+200){
            double flash=1-(age-flight)/200;
            BattleSceneEffects.glint(c,x-r*.8,y-r*.55,r*.14*flash,alpha(0xFFFFFFFF,a*flash));
        }
    }
    private static boolean enamel(DrawContext c,int radius,boolean heads,double opacity,double bearing,double flatten,double reflection){
        if(coinMaterial==null)return false;
        c.draw();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableCull();RenderSystem.disableDepthTest();
        try{
            RenderSystem.setShader(()->coinMaterial);
            coinMaterial.getUniformOrDefault("Coin").set(heads?1f:0f,(float)opacity,(float)Math.toRadians(bearing),(float)flatten);
            coinMaterial.getUniformOrDefault("Reflection").set((float)reflection);
            var matrix=c.getMatrices().peek().getPositionMatrix();
            var b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
            float extent=radius*1.025f;
            b.vertex(matrix,-extent,-extent,0).texture(0,0).color(-1);b.vertex(matrix,-extent,extent,0).texture(0,1).color(-1);
            b.vertex(matrix,extent,extent,0).texture(1,1).color(-1);b.vertex(matrix,extent,-extent,0).texture(1,0).color(-1);
            BufferRenderer.drawWithGlobalProgram(b.end());
        }finally{RenderSystem.enableCull();RenderSystem.enableDepthTest();RenderSystem.defaultBlendFunc();RenderSystem.disableBlend();RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);}
        if(!heads&&flatten>.18&&opacity>=4/255.){
            var font=MinecraftClient.getInstance().textRenderer;
            var m=c.getMatrices();m.push();
            float scale=radius*1.65f/font.getWidth(REVERSE_STAMP);m.scale(scale,scale,1);
            int x=-font.getWidth(REVERSE_STAMP)/2,y=-font.fontHeight-1;
            c.drawText(font,REVERSE_STAMP,x-1,y-1,alpha(0xFF29262B,opacity),false);
            c.drawText(font,REVERSE_STAMP,x+1,y+1,alpha(0xFF050408,opacity),false);
            c.drawText(font,REVERSE_STAMP,x,y,alpha(0xFF19161C,opacity),false);
            m.pop();
        }
        return true;
    }
    private static void metalFinish(DrawContext c,int radius,boolean heads,double a,double turn){
        var out=mesh(c);
        for(int i=0;i<48;i++){
            double from=i*Math.PI/24,to=(i+1)*Math.PI/24;
            int ca=metalTint(from,heads,a,turn),cb=metalTint(to,heads,a,turn);
            double outer=Math.max(radius*.94,radius-1);
            out.vertex(Math.cos(from)*radius*.94,Math.sin(from)*radius*.94,ca);
            out.vertex(Math.cos(to)*radius*.94,Math.sin(to)*radius*.94,cb);
            out.vertex(Math.cos(to)*outer,Math.sin(to)*outer,cb);
            out.vertex(Math.cos(from)*outer,Math.sin(from)*outer,ca);
            out.vertex(Math.cos(from)*outer,Math.sin(from)*outer,ca);
            out.vertex(Math.cos(to)*outer,Math.sin(to)*outer,cb);
            out.vertex(Math.cos(to)*radius,Math.sin(to)*radius,alpha(cb,0));
            out.vertex(Math.cos(from)*radius,Math.sin(from)*radius,alpha(ca,0));
        }
        BattleEffectMesh.glow(out,-radius*.35,-radius*.4,radius*.65,radius*.38,alpha(0xFFFFFFFF,a*(heads?.20:.08)));
        BattleEffectMesh.arc(out,0,0,radius*.91,-2.9,1.6,Math.max(.7,radius*.018),alpha(0xFFF3FAFF,a*.6));
    }
    private static int metalTint(double angle,boolean heads,double a,double turn){
        double light=Math.pow(Math.max(0,Math.cos(angle+.9+Math.sin(turn)*.4)),2);
        int v=(int)((heads?110:65)+(heads?135:110)*light);
        return alpha(0xFF000000|(v<<16)|((v+3)<<8)|(v+10),a);
    }
    private static void face(DrawContext c,int r,boolean heads,double a,boolean opening,double turn){
        disc(c,0,0,r,alpha(0xFF090D13,a));
        disc(c,0,0,Math.max(1,r-2),alpha(heads?0xFFF4F7F8:0xFF171D28,a));
        if(opening){
            // A stamped silver face with a directional reflection; keep the replaceable art path above intact.
            var surface=mesh(c);double edge=r*.92;
            for(int i=0;i<48;i++){
                double t=i*Math.PI/24,u=t+Math.PI/24;
                int center=faceMetal(0,0,heads,a,turn);
                surface.vertex(0,0,center);
                surface.vertex(Math.cos(u)*edge,Math.sin(u)*edge,faceMetal(Math.cos(u),Math.sin(u),heads,a,turn));
                surface.vertex(Math.cos(t)*edge,Math.sin(t)*edge,faceMetal(Math.cos(t),Math.sin(t),heads,a,turn));
                surface.vertex(0,0,center);
            }
        }
        if(heads){
            // Original stamped Pokeball motif; ordinary effect tosses retain their existing red face.
            var sink=mesh(c);double radius=r*.86;
            for(int i=0;i<24;i++){
                double t=Math.PI+i*Math.PI/24,u=t+Math.PI/24;
                int color=alpha(opening?0xFF27303B:0xFFE52236,a);
                sink.vertex(0,0,color);sink.vertex(Math.cos(u)*radius,Math.sin(u)*radius,color);
                sink.vertex(Math.cos(t)*radius,Math.sin(t)*radius,color);sink.vertex(0,0,color);
            }
            line(c,-r*.88,0,r*.88,0,Math.max(2,r*.13),alpha(0xFF090D13,a));
            disc(c,0,0,Math.max(2,(int)(r*.29)),alpha(0xFF090D13,a));
            disc(c,0,0,Math.max(1,(int)(r*.18)),alpha(0xFFFFFFFF,a));
        }else{
            ring(c,0,0,r*.76,1,alpha(0xFF343E50,a));ring(c,0,0,r*.61,1,alpha(0xFF252F40,a));
            line(c,-r*.54,0,r*.54,0,Math.max(1,r*.06),alpha(0xFF394358,a));
            disc(c,0,0,Math.max(2,(int)(r*.21)),alpha(0xFF394358,a));
            disc(c,0,0,Math.max(1,(int)(r*.13)),alpha(0xFF171D28,a));
        }
    }
    private static int faceMetal(double x,double y,boolean heads,double a,double turn){
        double direction=(x-y)*.5,reflection=Math.exp(-Math.pow((direction+.15-Math.sin(turn)*.35)/.24,2));
        int v=Math.min(247,(int)(heads?176+28*(1-direction)+35*reflection:20+12*(1-direction)+24*reflection));
        return alpha(0xFF000000|(v<<16)|((v+3)<<8)|(v+8),a);
    }
    private static double smooth(double p){p=Math.clamp(p,0,1);return p*p*(3-2*p);}
}

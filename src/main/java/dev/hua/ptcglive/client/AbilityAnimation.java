package dev.hua.ptcglive.client;

import dev.hua.ptcglive.client.PtcgLiveTableLayout.Rect;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.font.TextRenderer;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.platform.GlStateManager;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.render.*;
import net.minecraft.util.Identifier;
import static dev.hua.ptcglive.client.BattleEffects.*;

/** Public ability reveal, sampled against Pocket259.075..260.650s. No effect settlement. */
final class AbilityAnimation {
    static final long DURATION_NS=1_600_000_000L;
    static final double SOURCE_END_MS=1500;
    static double dim(double ms){
        double rise=1-Math.pow(1-Math.clamp((ms-28)/200,0,1),2.2);
        return .40*rise*(1-smooth((ms-1365)/125));
    }
    static double bannerOpacity(double ms){return smooth((ms-31)/30)*(1-smooth((ms-1425)/44));}
    private static ShaderProgram light;
    static void register(){CoreShaderRegistrationCallback.EVENT.register(c->c.register(Identifier.of("ptcglive","battle_ability"),VertexFormats.POSITION_TEXTURE_COLOR,p->light=p));}
    static double faceLight(double ms){
        if(ms<200)return .99*(1-Math.pow(1-Math.clamp((ms-25)/175,0,1),1.75));
        if(ms<300)return .99-.56*(ms-200)/100;
        return .43*Math.pow(1-Math.clamp((ms-300)/615,0,1),1.45);
    }
    static double rimLight(double ms){
        return (.26*smooth((ms-40)/130)+.74*smooth((ms-193)/116))*(1-smooth((ms-340)/620));
    }
    static void foreground(DrawContext c,Rect card,PocketTableCamera camera,PocketTableCamera.Pose origin,double ms,BattleAnimationEngine.Quality quality){
        if(quality==BattleAnimationEngine.Quality.OFF)return;
        double face=faceLight(ms),rim=rimLight(ms);
        if(face+rim>0){
            if(light!=null){
                c.draw();RenderSystem.enableBlend();RenderSystem.blendFunc(GlStateManager.SrcFactor.ONE,GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA);
                RenderSystem.disableDepthTest();RenderSystem.disableCull();
                try{
                    RenderSystem.setShader(()->light);
                    light.getUniformOrDefault("Phase").set((float)face,(float)rim,(float)(ms/1000),quality==BattleAnimationEngine.Quality.LOW?.58f:1f);
                    light.getUniformOrDefault("OnTable").set(origin==null?0f:1f);
                    if(origin==null)BattleEffects.cardLightQuad(c,card);
                    else{
                        light.getUniformOrDefault("CameraMatrix").set(camera.clip);
                        var b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
                        for(int i=0;i<4;i++){
                            float u=i<2?0:1,v=i==0||i==3?0:1;
                            var point=origin.vertex(1.8*u-.4,1.8*v-.4);
                            b.vertex((float)point.x(),(float)point.y(),(float)point.z()).texture(u,v).color(-1);
                        }
                        BufferRenderer.drawWithGlobalProgram(b.end());
                    }
                }finally{
                    RenderSystem.enableCull();RenderSystem.enableDepthTest();RenderSystem.defaultBlendFunc();RenderSystem.disableBlend();RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
                }
            }else BattleUi.round(c,card.x(),card.y(),card.width(),card.height(),2,alpha(0xFFFFFFEF,face));
        }
        double a=smooth((ms-170)/90)*(1-smooth((ms-630)/650));
        int count=quality==BattleAnimationEngine.Quality.LOW?6:18;
        for(int i=0;i<count;i++){
            double age=ms-100-i*11;if(age<0)continue;
            double angle=i*2.399963,spread=.52+Math.min(1,age/700)*(.19+.20*(i%5)/4.);
            double x=card.x()+card.width()*(.5+Math.cos(angle)*spread),y=card.y()+card.height()*(.5+Math.sin(angle)*spread);
            double blink=Math.pow(Math.max(0,Math.sin(age/83+i*1.7)),4);
            if(i%3==0&&age<690){
                double spark=a*blink*(1-smooth((age-270)/420));
                glow(c,(int)x,(int)y,card.width()*(.05+.045*blink),0xFFFFEF63,spark);
            }
            BattleSceneEffects.glint(c,x,y,card.width()*(.018+.038*blink),alpha(i%3==0?0xFFFFFF94:0xFFFFFFFF,a*(.25+.75*blink)));
        }
    }
    static void banner(DrawContext c,TextRenderer font,Rect card,String name,double ms,int screenWidth){
        double a=bannerOpacity(ms);if(a<.04)return;
        String label=name.equals("特性发动")?"发动":name;
        int tag=Math.clamp(card.width()/2,30,54);
        label=font.trimToWidth(label,Math.max(1,Math.min(230,screenWidth-tag-26)));
        int w=Math.max((int)(card.width()*1.94),font.getWidth(label)+tag+14),h=Math.clamp((int)(card.height()*.16),14,23);
        w=Math.min(screenWidth-12,w);
        int x=Math.clamp(card.x()+card.width()/2-w/2,6,Math.max(6,screenWidth-w-6)),y=Math.max(5,card.y()-h-7);
        BattleUi.round(c,x,y,w,h,2,alpha(0xFFFFDD22,a));
        c.fill(x+2,y+1,x+w-2,y+2,alpha(0xFFFFF78A,a*.8));
        BattleUi.round(c,x+5,y+(h-10)/2,tag,10,3,alpha(0xFFAB1734,a));
        c.drawText(font,"特性",x+5+(tag-font.getWidth("特性"))/2,y+(h-8)/2,alpha(0xFFFFFFFF,a),false);
        c.drawText(font,label,x+tag+8+(w-tag-13-font.getWidth(label))/2,y+(h-8)/2,alpha(0xFF382F15,a),false);
    }
    private static double smooth(double p){p=Math.clamp(p,0,1);return p*p*(3-2*p);}
}

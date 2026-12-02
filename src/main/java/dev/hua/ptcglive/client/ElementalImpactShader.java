package dev.hua.ptcglive.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.util.Identifier;
import dev.hua.ptcglive.engine.field.EnergyType;

/** Fire, water and leaf-spray materials sampled in seconds on a target-sized GUI quad. */
final class ElementalImpactShader {
    private static ShaderProgram shader;
    static void register(){CoreShaderRegistrationCallback.EVENT.register(c->c.register(Identifier.of("ptcglive","battle_elemental"),VertexFormats.POSITION_TEXTURE_COLOR,p->shader=p));}
    static boolean draw(DrawContext c,EnergyType type,double x,double y,double size,double seconds,double core,double shell,double spread){
        return draw(c,type,x,y,size,seconds,core,shell,spread,false);
    }
    static boolean draw(DrawContext c,EnergyType type,double x,double y,double size,double seconds,double core,double shell,double spread,boolean reduced){
        if(shader==null||size<=0)return false;
        if(core<=0&&shell<=0)return true;
        c.draw();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableDepthTest();RenderSystem.disableCull();
        try{
            RenderSystem.setShader(()->shader);
            shader.getUniformOrDefault("Phase").set((float)seconds,(float)core,(float)shell,(float)spread);
            float material=switch(type){
                case GRASS -> 2f;
                case WATER -> reduced?3f:1f;
                case PSYCHIC -> reduced?5f:4f;
                case FIGHTING -> reduced?7f:6f;
                case DARKNESS -> reduced?9f:8f;
                case METAL -> reduced?11f:10f;
                case DRAGON -> spread>.5?(reduced?19f:18f):(reduced?13f:12f);
                case COLORLESS -> reduced?15f:14f;
                case FAIRY -> reduced?17f:16f;
                case null, default -> reduced?-1f:0f;
            };
            shader.getUniformOrDefault("Element").set(material);
            var m=c.getMatrices().peek().getPositionMatrix();float r=(float)(size*1.5);
            var b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
            b.vertex(m,(float)x-r,(float)y-r,0).texture(0,0).color(-1);
            b.vertex(m,(float)x-r,(float)y+r,0).texture(0,1).color(-1);
            b.vertex(m,(float)x+r,(float)y+r,0).texture(1,1).color(-1);
            b.vertex(m,(float)x+r,(float)y-r,0).texture(1,0).color(-1);
            BufferRenderer.drawWithGlobalProgram(b.end());
        }finally{
            RenderSystem.enableCull();RenderSystem.enableDepthTest();RenderSystem.defaultBlendFunc();RenderSystem.disableBlend();RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
        }
        return true;
    }
}

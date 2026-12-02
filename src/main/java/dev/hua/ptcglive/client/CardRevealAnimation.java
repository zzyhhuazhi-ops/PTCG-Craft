package dev.hua.ptcglive.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.hua.ptcglive.client.PtcgLiveTableLayout.Rect;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;

/** Face-only presentation; all identities and confirmation choices remain server-owned. */
final class CardRevealAnimation {
    static final long READ_NS=1_000_000_000L;
    static final long EXIT_NS=350_000_000L;
    // Milliseconds and four vertical-edge endpoints, in settled card widths/heights
    // about its center. Pocket's right edge turns into view before the left.
    private static final double[][] ENTRY={
        {40,-.015,.015,.35,.32,1.10,1.28},
        {67,-.11,.13,.17,.12,1.00,1.16},
        {100,-.29,.31,-.06,-.13,.90,1.06},
        {133,-.38,.44,-.345,-.410,.593,.709},
        {167,-.41,.47,-.39,-.45,.55,.64},
        {200,-.47,.50,-.435,-.47,.535,.577},
        {300,-.50,.50,-.472,-.477,.528,.533},
        {500,-.50,.50,-.50,-.50,.50,.50}
    };
    static double progress(double ms,int index){return Math.clamp((ms-index*18-40)/460,0,1);}
    record Face(double left,double right,double topLeft,double topRight,double bottomLeft,double bottomRight){}
    static Face entry(double ms,int index){
        ms-=index*18;
        int i=1;
        while(i<ENTRY.length-1&&ms>ENTRY[i][0])i++;
        var a=ENTRY[i-1];var b=ENTRY[i];
        double t=Math.clamp((ms-a[0])/(b[0]-a[0]),0,1);
        return new Face(lerp(a[1],b[1],t),lerp(a[2],b[2],t),lerp(a[3],b[3],t),lerp(a[4],b[4],t),lerp(a[5],b[5],t),lerp(a[6],b[6],t));
    }
    private static double lerp(double from,double to,double p){return from+(to-from)*p;}

    // Subdivide along the turning axis; a single affine texture would stretch
    // the artwork toward the near edge even if the outside corners were correct.
    static void drawFace(DrawContext c,CardArt art,Rect r,Face face){
        c.draw();
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
        RenderSystem.setShaderTexture(0,art.texture());
        try{
            var m=c.getMatrices().peek().getPositionMatrix();
            var buf=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
            double lh=face.bottomLeft-face.topLeft,rh=face.bottomRight-face.topRight;
            float lastX=0,lastTop=0,lastBottom=0;
            for(int column=0;column<=8;column++){
                float u=column/8f;
                double q=u*lh/((1-u)*rh+u*lh);
                float x=(float)(r.x()+r.width()*(.5+lerp(face.left,face.right,q)));
                float top=(float)(r.y()+r.height()*(.5+lerp(face.topLeft,face.topRight,q)));
                float bottom=(float)(r.y()+r.height()*(.5+lerp(face.bottomLeft,face.bottomRight,q)));
                if(column>0){
                    buf.vertex(m,lastX,lastTop,0).texture(u-.125f,0).color(-1);
                    buf.vertex(m,lastX,lastBottom,0).texture(u-.125f,1).color(-1);
                    buf.vertex(m,x,bottom,0).texture(u,1).color(-1);
                    buf.vertex(m,x,top,0).texture(u,0).color(-1);
                }
                lastX=x;lastTop=top;lastBottom=bottom;
            }
            BufferRenderer.drawWithGlobalProgram(buf.end());
        }finally{RenderSystem.disableBlend();}
    }
    static Rect area(int width,int height,int ui){
        int margin=Math.max(8*ui,width/16),top=Math.max(8*ui,height/20);
        return new Rect(margin,top,width-2*margin,height-2*top);
    }
}

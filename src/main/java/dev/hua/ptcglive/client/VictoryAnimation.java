package dev.hua.ptcglive.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.Identifier;
import com.mojang.blaze3d.systems.RenderSystem;

/** White wipe and winner's showcase, measured from the first white streak in the Pocket replay. */
final class VictoryAnimation {
    static final long ENTER_NS=2_000_000_000L;
    private static final Identifier TITLE=Identifier.of("ptcglive_mc","textures/gui/battle/victory_title.png");
    private VictoryAnimation(){}

    private static int pearl(double x,double y,double t){
        double tint=.5+.5*Math.sin(x*6.2+y*2.8+t*1.2);
        int aqua=ColorHelper.Argb.lerp((float)tint,0xFFB0CCED,0xFFC3EFE2);
        int lilac=ColorHelper.Argb.lerp((float)tint,0xFFBAAFE7,0xFFF0BFD9);
        return ColorHelper.Argb.lerp((float)BattleMotion.smooth(y+.18*Math.sin(x*5+t)),aqua,lilac);
    }

    static void background(DrawContext c,int w,int h,double t,double focusX,double light){
        if(t<.73)return;
        c.fillGradient(0,0,w,h,0xFF535D6F,0xFF444D60);
        var mesh=BattleEffects.mesh(c);
        BattleEffectMesh.glow(mesh,w*.5,h*.49,w*.75,h*.61,0xAE9DABC0);
        double phase=t-1.48;
        if(light>0){
            for(int i=0;i<8;i++)for(int j=0;j<4;j++){
                double x=i/8.,xx=(i+1)/8.,y=j/4.,yy=(j+1)/4.;
                mesh.vertex(x*w,y*h,BattleEffects.alpha(pearl(x,y,t),light));
                mesh.vertex(x*w,yy*h,BattleEffects.alpha(pearl(x,yy,t),light));
                mesh.vertex(xx*w,yy*h,BattleEffects.alpha(pearl(xx,yy,t),light));
                mesh.vertex(xx*w,y*h,BattleEffects.alpha(pearl(xx,y,t),light));
            }
            double flash=BattleMotion.envelope(phase,.61,.035,.49);
            BattleEffectMesh.glow(mesh,focusX,.52*h,w*.7,h*.88,BattleEffects.alpha(0xFFFFFBEE,light*(.55+.4*flash)));
            for(int i=0;i<56;i++){
                double a=i*2.399963+.018*Math.sin(i+t);
                double pulse=.5+.5*Math.sin(t*(1.8+i%4*.25)+i*1.6);
                double len=h*(.42+.84*pulse),inner=h*(.11+.2*(1-pulse));
                double dx=Math.cos(a),dy=Math.sin(a),wide=h*(.003+.015*flash)*(1+i%3);
                int ink=BattleEffects.alpha(i%3==0?0xFFE4FDF9:0xFFFFFFFF,light*pulse*(.43+.48*flash));
                double peak=len*.78;
                double ax=focusX+dx*inner,ay=h*.5+dy*inner;
                double bx=focusX+dx*peak,by=h*.5+dy*peak;
                double cx=focusX+dx*len,cy=h*.5+dy*len;
                for(int side=-1;side<=1;side+=2){
                    double ex=bx+side*dy*wide,ey=by-side*dx*wide;
                    // Each half has two triangles sharing the bright crest-to-shoulder edge.
                    mesh.vertex(ex,ey,0x00FFFFFF);
                    mesh.vertex(side<0?cx:ax,side<0?cy:ay,0x00FFFFFF);
                    mesh.vertex(bx,by,ink);
                    mesh.vertex(side<0?ax:cx,side<0?ay:cy,0x00FFFFFF);
                }
            }
        }
        for(int i=0;i<35;i++){
            double x=w*((.113+i*.61803398875)%1),y=h*((.041+i*.41421356237)%1);
            double p=Math.pow(.5+.5*Math.sin(i*2.13+t*(1.9+i%5*.17)),4);
            if(p>.18)BattleSceneEffects.glint(c,x,y,h*(.0017+(i%4==0?.039:.018)*light*p),BattleEffects.alpha(0xFFFFFFFF,p*(.42+.58*light)));
        }
    }

    static void wipe(DrawContext c,int w,int h,double t){
        if(t<.017||t>=.814)return;
        if(t>=.090&&t<.73){c.fill(0,0,w,h,0xFFFEFEFE);return;}
        boolean exit=t>=.73;
        double p=Math.clamp(exit?(t-.73)/.084:(t-.017)/.073,0,1);
        var mesh=BattleEffects.mesh(c);
        // The high-velocity white streaks have long feathered tips and irregular vertical spacing.
        double last=edge(0,w,p);
        for(int i=1;i<=96;i++){
            double y0=h*(i-1)/96.,y1=h*i/96.,next=edge(i/96.,w,p);
            double base=exit?w:0,feather=w*(exit?-.27:.27);
            if(exit){
                mesh.vertex(last,y0,-1);mesh.vertex(next,y1,-1);mesh.vertex(base,y1,-1);mesh.vertex(base,y0,-1);
                mesh.vertex(last+feather,y0,0x00FFFFFF);mesh.vertex(next+feather,y1,0x00FFFFFF);
                mesh.vertex(next,y1,-1);mesh.vertex(last,y0,-1);
            }else{
                mesh.vertex(base,y0,-1);mesh.vertex(base,y1,-1);mesh.vertex(next,y1,-1);mesh.vertex(last,y0,-1);
                mesh.vertex(last,y0,-1);mesh.vertex(next,y1,-1);
                mesh.vertex(next+feather,y1,0x00FFFFFF);mesh.vertex(last+feather,y0,0x00FFFFFF);
            }
            last=next;
        }
    }
    private static double edge(double y,int w,double p){
        double peak=Math.pow(.5+.5*Math.cos(y*55+1.8*Math.sin(y*13)),8);
        return w*(-.29+1.6*p+Math.sin(p*Math.PI)*(.66*peak+.05*Math.sin(y*31)));
    }
    static void title(DrawContext c,int height,double opacity){
        int width=height*2;
        MinecraftClient.getInstance().getTextureManager().getTexture(TITLE).setFilter(true,false);
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        c.setShaderColor(1,1,1,(float)opacity);
        try{c.drawTexture(TITLE,-width/2,-height/2,width,height,0,0,320,160,320,160);}
        finally{c.setShaderColor(1,1,1,1);RenderSystem.disableBlend();}
    }
}

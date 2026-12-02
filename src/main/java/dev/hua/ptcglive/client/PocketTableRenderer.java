package dev.hua.ptcglive.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import static dev.hua.ptcglive.client.PocketTableCamera.*;

/** Dedicated world-to-clip pass. Card UVs use the GPU's perspective interpolation. */
final class PocketTableRenderer {
    private static ShaderProgram shader;
    private static final Identifier WHITE=Identifier.of("minecraft","textures/block/white_concrete.png");
    private static final Identifier BASALT=Identifier.of("ptcglive","textures/gui/battle/basalt_detail.png");
    static void register(){CoreShaderRegistrationCallback.EVENT.register(c->c.register(Identifier.of("ptcglive","pocket_table"),VertexFormats.POSITION_TEXTURE_COLOR,p->shader=p));}
    static boolean ready(){return shader!=null;}
    static void begin(DrawContext c,PocketTableCamera camera,BattleTableEnvironment environment,double seconds,BattleAnimationEngine.Quality quality){
        begin(c,camera,environment,seconds,quality,0);
    }
    static void begin(DrawContext c,PocketTableCamera camera,BattleTableEnvironment environment,double seconds,BattleAnimationEngine.Quality quality,float selectionDim){
        c.draw();RenderSystem.clear(256,false);RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();RenderSystem.depthFunc(515);RenderSystem.depthMask(true);RenderSystem.disableCull();
        RenderSystem.setShader(()->shader);
        shader.getUniformOrDefault("SelectionDim").set(selectionDim);
        upload("Own",environment.own.weights);upload("Opponent",environment.opponent.weights);
        shader.getUniformOrDefault("WaterArrival").set(environment.waterArrival());
        var frame=camera.surfaceFrame();
        shader.getUniformOrDefault("SurfaceFrame").set(frame.x(),frame.z(),frame.inverseWidth(),frame.inverseDepth());
        shader.getUniformOrDefault("LayoutMatrix").set(camera.layoutCamera().clip);
        shader.getUniformOrDefault("Environment").set((float)(quality==BattleAnimationEngine.Quality.OFF?0:seconds%3600),
            (float)camera.screenWidth/camera.screenHeight,quality==BattleAnimationEngine.Quality.HIGH?1f:quality==BattleAnimationEngine.Quality.MEDIUM?.6f:quality==BattleAnimationEngine.Quality.LOW?.25f:0f,(float)camera.tableDepth);
        shader.getUniformOrDefault("CameraMatrix").set(new Matrix4f());shader.getUniformOrDefault("Material").set(6f);
        RenderSystem.setShaderTexture(0,WHITE);
        RenderSystem.setShaderTexture(1,BASALT);
        var b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
        b.vertex(-1,1,0).texture(0,0).color(-1);b.vertex(-1,-1,0).texture(0,1).color(-1);
        b.vertex(1,-1,0).texture(1,1).color(-1);b.vertex(1,1,0).texture(1,0).color(-1);
        BufferRenderer.drawWithGlobalProgram(b.end());
        RenderSystem.enableDepthTest();shader.getUniformOrDefault("CameraMatrix").set(camera.clip);
    }
    private static void upload(String side,float[] w){
        shader.getUniformOrDefault(side+"A").set(w[0],w[1],w[2],w[3]);
        shader.getUniformOrDefault(side+"B").set(w[4],w[5],w[6],w[7]);
        shader.getUniformOrDefault(side+"C").set(w[8],w[9],w[10]);
    }
    /** The flat fallback shares the same surface and public type mixture as the perspective table. */
    static boolean flatTable(DrawContext c,PtcgLiveTableLayout l,BattleTableEnvironment environment,double seconds,BattleAnimationEngine.Quality quality){
        return flatTable(c,l,environment,seconds,quality,0);
    }
    static boolean flatTable(DrawContext c,PtcgLiveTableLayout l,BattleTableEnvironment environment,double seconds,BattleAnimationEngine.Quality quality,float selectionDim){
        if(!ready())return false;
        int tableHeight=l.live()?l.screenHeight():l.handY()-10*l.ui();
        c.draw();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableDepthTest();RenderSystem.disableCull();
        try{
            RenderSystem.setShader(()->shader);shader.getUniformOrDefault("CameraMatrix").set(new Matrix4f());
            shader.getUniformOrDefault("SelectionDim").set(selectionDim);
            upload("Own",environment.own.weights);upload("Opponent",environment.opponent.weights);
            shader.getUniformOrDefault("WaterArrival").set(environment.waterArrival());
            shader.getUniformOrDefault("Environment").set((float)(quality==BattleAnimationEngine.Quality.OFF?0:seconds%3600),
                (float)l.screenWidth()/l.screenHeight(),quality==BattleAnimationEngine.Quality.HIGH?1f:quality==BattleAnimationEngine.Quality.MEDIUM?.6f:quality==BattleAnimationEngine.Quality.LOW?.25f:0f,
                18f*tableHeight/l.screenWidth());
            RenderSystem.setShaderTexture(0,WHITE);
            RenderSystem.setShaderTexture(1,BASALT);
            screenQuad(new PtcgLiveTableLayout.Rect(0,0,l.screenWidth(),l.screenHeight()),l,6,-1);
            playmat(null,l,tableHeight);
            for(boolean opponent:new boolean[]{true,false}){
                int color=opponent?0xFFE76C70:0xFF6695E8;
                screenQuad(l.benchTray(opponent),l,9,color);screenQuad(l.prizeTray(opponent),l,9,color);
                screenQuad(l.pileTray(opponent),l,9,color);
                if(!l.live())screenQuad(l.lostTray(opponent),l,9,color);
            }
        }finally{shader.getUniformOrDefault("SelectionDim").set(0f);RenderSystem.enableCull();RenderSystem.enableDepthTest();RenderSystem.disableBlend();RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);}
        return true;
    }
    private static void screenQuad(PtcgLiveTableLayout.Rect r,PtcgLiveTableLayout l,int material,int color){
        shader.getUniformOrDefault("Material").set((float)material);
        float left=2f*r.x()/l.screenWidth()-1,right=2f*r.right()/l.screenWidth()-1;
        float top=1-2f*r.y()/l.screenHeight(),bottom=1-2f*r.bottom()/l.screenHeight();
        var b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
        b.vertex(left,top,0).texture(0,0).color(color);b.vertex(left,bottom,0).texture(0,1).color(color);
        b.vertex(right,bottom,0).texture(1,1).color(color);b.vertex(right,top,0).texture(1,0).color(color);
        BufferRenderer.drawWithGlobalProgram(b.end());
    }
    static void end(){
        shader.getUniformOrDefault("SelectionDim").set(0f);
        RenderSystem.depthMask(true);RenderSystem.clear(256,false);RenderSystem.enableCull();RenderSystem.enableDepthTest();
        RenderSystem.defaultBlendFunc();RenderSystem.disableBlend();RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
    }
    static void table(PocketTableCamera c){
        if(c.live){playmat(c,null,0);return;}
        quad(new Pose(0,-.10,.025,TABLE_WIDTH+.10,c.tableDepth+.10,0,0),null,0xFF9CAFBF,0);
        var mat=BattleCosmetics.playmat();
        quad(new Pose(0,0,0,TABLE_WIDTH,c.tableDepth,0,0),mat,-1,mat==null?2:0);
    }
    private static void playmat(PocketTableCamera camera,PtcgLiveTableLayout flat,int height){
        var mat=BattleCosmetics.playmat();
        boolean live=camera!=null||flat.live();
        if(!live)matTurn(1,true);
        var opponent=live?BattleCosmetics.opponentPlaymat():null;
        int previous=RenderSystem.getShaderTexture(2);
        shader.getUniformOrDefault("HasOpponentMat").set(opponent==null?0f:1f);
        if(opponent!=null)RenderSystem.setShaderTexture(2,opponent.texture());
        try{
            int material=mat==null?2:10;
            if(camera!=null)surface(camera,mat,-1,material);
            else{
                if(mat!=null)RenderSystem.setShaderTexture(0,mat.texture());
                screenQuad(new PtcgLiveTableLayout.Rect(0,0,flat.screenWidth(),height),flat,material,-1);
            }
        }finally{
            if(opponent!=null)RenderSystem.setShaderTexture(2,previous);
        }
    }
    static void slot(Pose p,int tint){quad(p.move(0,-.012,0).scale(1.05),null,tint,3);}
    static void tray(Pose p,int tint){quad(p.move(0,-.020,0),null,tint,9);}
    static void lostPortal(Pose p,boolean occupied){quad(p,null,occupied?0xFFFFFFFF:0x70FFFFFF,11);}
    static void flatLostPortal(DrawContext c,PtcgLiveTableLayout l,boolean opponent,boolean occupied){
        c.draw();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableDepthTest();
        try{
            RenderSystem.setShader(()->shader);shader.getUniformOrDefault("CameraMatrix").set(new Matrix4f());
            screenQuad(l.pileSlot(l.lostX(),opponent),l,11,occupied?0xFFFFFFFF:0x70FFFFFF);
        }finally{RenderSystem.enableDepthTest();RenderSystem.disableBlend();RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);}
    }
    static void focus(Pose pose,int tint){
        RenderSystem.depthMask(false);
        try{
            quad(pose.scale(1.24),null,tint,8);
        }finally{
            RenderSystem.depthMask(true);
        }
    }
    /** Empty legal slot only; shares its exact table pose and does not change picking. */
    static void dropTarget(Pose pose,boolean hovered,double strength){
        RenderSystem.depthMask(false);
        try{quad(pose.scale(1.24),null,BattleEffects.alpha(0xFF64F5EC,strength*(hovered?1:.55)),13);}
        finally{RenderSystem.depthMask(true);}
    }
    static void flatDropTarget(DrawContext c,PtcgLiveTableLayout l,PtcgLiveTableLayout.Rect slot,boolean hovered,double strength){
        c.draw();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableDepthTest();
        int dx=(int)Math.ceil(slot.width()*.12),dy=(int)Math.ceil(slot.height()*.12);
        var expanded=new PtcgLiveTableLayout.Rect(slot.x()-dx,slot.y()-dy,slot.width()+2*dx,slot.height()+2*dy);
        try{
            RenderSystem.setShader(()->shader);shader.getUniformOrDefault("CameraMatrix").set(new Matrix4f());
            screenQuad(expanded,l,13,BattleEffects.alpha(0xFF64F5EC,strength*(hovered?1:.55)));
        }finally{RenderSystem.enableDepthTest();RenderSystem.disableBlend();RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);}
    }
    static void matTurn(double progress,boolean own){
        shader.getUniformOrDefault("TurnTiles").set((float)progress,own?1f:0f);
    }
    static void turnTiles(PocketTableCamera camera,double progress,boolean own){
        matTurn(progress,own);
        RenderSystem.depthMask(false);
        try {
            quad(new Pose(0,.001,0,TABLE_WIDTH,camera.tableDepth,0,0),null,-1,7);
        } finally {
            RenderSystem.depthMask(true);
        }
    }
    static void flatTurnTiles(DrawContext context,PtcgLiveTableLayout layout,double progress,boolean own,BattleAnimationEngine.Quality quality){
        context.draw();
        var area=layout.turnMatBounds();
        float strength=quality==BattleAnimationEngine.Quality.HIGH?1f:quality==BattleAnimationEngine.Quality.MEDIUM?.6f:.25f;
        float left=2f*area.x()/layout.screenWidth()-1,right=2f*area.right()/layout.screenWidth()-1;
        float top=1-2f*area.y()/layout.screenHeight(),bottom=1-2f*area.bottom()/layout.screenHeight();
        var previous=RenderSystem.getShader();
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.depthMask(false);
        try {
            RenderSystem.setShader(()->shader);
            shader.getUniformOrDefault("CameraMatrix").set(new Matrix4f());
            shader.getUniformOrDefault("Material").set(7f);
            shader.getUniformOrDefault("Environment").set(0f,1f,strength,18f*area.height()/area.width());
            shader.getUniformOrDefault("TurnTiles").set((float)progress,own?1f:0f);
            var b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
            b.vertex(left,top,-.99f).texture(0,0).color(-1);b.vertex(left,bottom,-.99f).texture(0,1).color(-1);
            b.vertex(right,bottom,-.99f).texture(1,1).color(-1);b.vertex(right,top,-.99f).texture(1,0).color(-1);
            BufferRenderer.drawWithGlobalProgram(b.end());
        } finally {
            RenderSystem.depthMask(true);RenderSystem.disableBlend();RenderSystem.setShader(()->previous);
        }
    }
    static void card(Pose p,CardArt art,int border,double alpha){
        card(p,art,border,alpha,0xFFFFFF);
    }
    static void card(Pose p,CardArt art,int border,double alpha,int faceTint){
        if(alpha<=0)return;
        int opacity=(int)(Math.clamp(alpha,0,1)*255);
        RenderSystem.depthMask(false);
        cardShadow(p,alpha);
        RenderSystem.depthMask(true);
        quad(p.scale(1.025),null,(opacity<<24)|(border&0xFFFFFF),0);
        quad(p.move(0,.004,0),art==null?BattleCosmetics.cardBack():art,(opacity<<24)|(faceTint&0xFFFFFF),0);
    }
    /** Project the tilted card's footprint along one fixed light direction onto the table. */
    static Vec shadowVertex(Pose footprint,double u,double v){
        var point=footprint.vertex(u,v);
        double height=Math.max(0,point.y()-.008);
        return new Vec(point.x()+height*.22,.008,point.z()+height*.35);
    }
    private static void cardShadow(Pose p,double alpha){
        double lift=Math.clamp(p.y()-.025,0,2);
        var footprint=p.scale(1.10+lift*.10);
        int color=((int)(78*alpha/(1+lift*1.2))<<24)|0x151B25;
        RenderSystem.setShaderTexture(0,WHITE);shader.getUniformOrDefault("Material").set(4f);
        var b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
        for(int i=0;i<4;i++){
            float u=i<2?0:1,v=i==0||i==3?0:1;var point=shadowVertex(footprint,u,v);
            b.vertex((float)point.x(),(float)point.y(),(float)point.z()).texture(u,v).color(color);
        }
        BufferRenderer.drawWithGlobalProgram(b.end());
    }
    private static void surface(PocketTableCamera camera,CardArt art,int color,int material){
        RenderSystem.setShaderTexture(0,art==null?WHITE:art.texture());shader.getUniformOrDefault("Material").set((float)material);
        var b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
        for(int i=0;i<4;i++){
            float u=i<2?0:1,v=i==0||i==3?0:1;
            var p=camera.layoutCamera().plane(u*camera.screenWidth,v*camera.screenHeight,material==7?.001:0);
            b.vertex((float)p.x(),(float)p.y(),(float)p.z()).texture(u,v).color(color);
        }
        BufferRenderer.drawWithGlobalProgram(b.end());
    }
    private static void quad(Pose p,CardArt art,int color,int material){
        quad(p,art,color,material,0,1);
    }
    private static void quad(Pose p,CardArt art,int color,int material,float top,float bottom){
        RenderSystem.setShaderTexture(0,art==null?WHITE:art.texture());
        shader.getUniformOrDefault("Material").set((float)(art==null&&material==0?5:material));
        var b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
        for(int i=0;i<4;i++){
            float u=i<2?0:1,v=i==0||i==3?0:1;var point=p.vertex(u,v);
            b.vertex((float)point.x(),(float)point.y(),(float)point.z()).texture(u,top+(bottom-top)*v).color(color);
        }
        BufferRenderer.drawWithGlobalProgram(b.end());
    }
    /** Public opening reveal uses the same world projection as the resting card. */
    static void openingFlip(DrawContext c,PocketTableCamera camera,Pose origin,CardArt art,double ms){
        boolean back=PokemonEntryAnimation.landing(false,ms)<.5;
        if(back||art==null)art=BattleCosmetics.cardBack();
        c.draw();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableDepthTest();RenderSystem.disableCull();
        try{
            RenderSystem.setShader(()->shader);shader.getUniformOrDefault("CameraMatrix").set(camera.clip);
            shader.getUniformOrDefault("Material").set(0f);RenderSystem.setShaderTexture(0,art.texture());
            var b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
            for(int i=0;i<4;i++){
                float u=i<2?0:1,v=i==0||i==3?0:1;
                var point=PokemonEntryAnimation.setupVertex(origin,u,v,ms);
                b.vertex((float)point.x(),(float)point.y(),(float)point.z()).texture(back?1-u:u,v).color(-1);
            }
            BufferRenderer.drawWithGlobalProgram(b.end());
        }finally{RenderSystem.enableCull();RenderSystem.enableDepthTest();RenderSystem.disableBlend();RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);}
    }

    private static final double HUD_DEPTH_RATIO=.68;

    /** Set the projected center's progress while retaining the pile's perspective at contact. */
    static void landDiscard(DrawContext c,PocketTableCamera camera,Pose pile,CardArt face,PtcgLiveTableLayout.Rect from,double travel){
        double worldWeight=HUD_DEPTH_RATIO*travel/(1-(1-HUD_DEPTH_RATIO)*travel);
        inspect(c,camera,pile,face,from,1-worldWeight,false);
    }

    /** Lift a world plane into the HUD: both endpoints retain homogeneous perspective. */
    static void inspect(DrawContext c,PocketTableCamera camera,Pose origin,CardArt art,PtcgLiveTableLayout.Rect target,double progress){
        inspect(c,camera,origin,art,target,progress,true);
    }
    static void inspect(DrawContext c,PocketTableCamera camera,Pose origin,CardArt art,PtcgLiveTableLayout.Rect target,double progress,boolean haloVisible){
        c.draw();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableDepthTest();RenderSystem.disableCull();
        RenderSystem.setShader(()->shader);shader.getUniformOrDefault("CameraMatrix").set(new Matrix4f());
        // Interpolate in view space, then project. A common target W turns the card face-on.
        double targetDepth=camera.project(origin).depth()*HUD_DEPTH_RATIO;
        var projection=new Matrix4f().zero();projection.m00(1).m11(1).m22(-1).m23(-1);
        shader.getUniformOrDefault("CameraMatrix").set(projection);
        try{
        for(int layer=haloVisible?0:1;layer<2;layer++){
        boolean halo=layer==0;double extent=halo?1.24:1;
        RenderSystem.setShaderTexture(0,halo?WHITE:(art==null?BattleCosmetics.cardBack():art).texture());
        shader.getUniformOrDefault("Material").set(halo?8f:0f);
        int color=halo?((int)(255*Math.clamp(progress,0,1))<<24)|0x9CEFF7:-1;
        var b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
        for(int i=0;i<4;i++){
            float u=i<2?0:1,v=i==0||i==3?0:1;
            double pu=(u-.5)*extent+.5,pv=(v-.5)*extent+.5;var p=origin.vertex(pu,pv);
            var q=new Vector4f((float)p.x(),(float)p.y(),(float)p.z(),1).mul(camera.clip);
            double tx=((target.x()+pu*target.width())*2/camera.screenWidth-1)*targetDepth;
            double ty=(1-(target.y()+pv*target.height())*2/camera.screenHeight)*targetDepth;
            double w=q.w+(targetDepth-q.w)*progress;
            // Preserve W in a dedicated uniform per vertex encoded through the normal-free Color input is unsuitable;
            // use camera-space Z with a small perspective matrix instead.
            double x=q.x+(tx-q.x)*progress,y=q.y+(ty-q.y)*progress;
            b.vertex((float)x,(float)y,(float)-w).texture(u,v).color(color);
        }
        BufferRenderer.drawWithGlobalProgram(b.end());
        }
        }finally{RenderSystem.enableCull();RenderSystem.enableDepthTest();RenderSystem.disableBlend();RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);}
    }
}

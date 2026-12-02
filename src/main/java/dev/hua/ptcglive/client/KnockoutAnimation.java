package dev.hua.ptcglive.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.hua.ptcglive.client.PtcgLiveTableLayout.Rect;
import dev.hua.ptcglive.engine.MatchClientView;
import dev.hua.ptcglive.engine.field.BattlefieldState.PokemonView;
import dev.hua.ptcglive.rules.CardInstance;
import dev.hua.ptcglive.view.MatchPresentation.Cue;
import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.util.Identifier;

/** Public departing stack only. This renderer cannot move or remove a game card. */
final class KnockoutAnimation {
    private static ShaderProgram shader;
    record Landing(UUID seat,boolean lost,CardInstance card){}
    static double pileStart(int index,int count){
        return 800+index*Math.min(133.,200./Math.max(1,count-1));
    }
    static double pileEnd(int index,int count){return pileStart(index,count)+150;}
    static List<Landing> arrivals(MatchClientView before,MatchClientView after,Cue cue,PokemonView mon,Set<UUID> claimed){
        var arrivals=new ArrayList<Landing>();
        var attached=new HashSet<>(mon.attachedEnergyIds());
        mon.attachedTools().forEach(card->attached.add(card.instanceId()));
        var stack=mon.evolutionCardIds().isEmpty()?List.of(mon.topCardId()):mon.evolutionCardIds();
        for(var seat:after.players()){
            var prior=before.players().stream().filter(p->seat.id().equals(p.id())).findFirst().orElse(null);
            if(prior==null)continue;
            for(boolean lost:new boolean[]{false,true}){
                var pile=lost?seat.lostZone():seat.discard();
                var previous=lost?prior.lostZone():prior.discard();
                boolean hostPile=seat.id().equals(cue.seat())&&cue.text().endsWith(lost?"放逐区":"弃牌区");
                var added=pile.stream().filter(c->!claimed.contains(c.instanceId())&&!previous.contains(c)).toList();
                for(var c:added){
                    boolean member=attached.contains(c.instanceId());
                    // The public view has definition IDs for evolution layers. Only associate
                    // copies when all new candidates of that name fit this departing stack.
                    if(!member&&hostPile&&stack.contains(c.definitionId())){
                        long copies=added.stream().filter(x->x.definitionId().equals(c.definitionId())&&!attached.contains(x.instanceId())).count();
                        member=copies<=Collections.frequency(stack,c.definitionId());
                    }
                    if(member&&claimed.add(c.instanceId()))arrivals.add(new Landing(seat.id(),lost,c));
                }
            }
        }
        return List.copyOf(arrivals);
    }
    record Pose(double cardAlpha,double flash,double ring,double radius,double fragments){}
    static Pose sample(double ms){
        var t=BattleAnimationEngine.knockout();
        if(ms<0)return new Pose(1,0,0,0,0);
        if(ms>=t.durationMs)return new Pose(0,0,0,0,1);
        return new Pose(Math.clamp(t.sample("card.alpha",ms,0),0,1),Math.clamp(t.sample("flash",ms,0),0,1),
            Math.clamp(t.sample("ring.alpha",ms,0),0,1),Math.clamp(t.sample("ring.radius",ms,0),0,2),Math.clamp(t.sample("fragments",ms,0),0,1));
    }
    static void register(){CoreShaderRegistrationCallback.EVENT.register(c->c.register(
        Identifier.of("ptcglive","battle_knockout"),VertexFormats.POSITION_TEXTURE_COLOR,p->shader=p));}
    static void draw(DrawContext c,CardArt art,Rect card,double ms,BattleAnimationEngine.Quality quality){
        if(quality==BattleAnimationEngine.Quality.OFF)return;
        var p=sample(ms);double x=card.x()+card.width()/2.,y=card.y()+card.height()/2.,s=card.width();
        if(art!=null&&p.cardAlpha()>0){
            c.draw();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableCull();
            try{
                RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);RenderSystem.setShaderTexture(0,art.texture());
                quad(c,card.x(),card.y(),card.width(),card.height(),((int)(255*p.cardAlpha())<<24)|0xFFFFFF);
            }finally{RenderSystem.enableCull();RenderSystem.disableBlend();}
        }
        // Debris is behind the flash: it must not cut opaque gray holes into the peak.
        fragments(BattleEffects.mesh(c),x,y,s,p.fragments(),quality);
        if(p.flash()>0||p.ring()>0||quality==BattleAnimationEngine.Quality.HIGH&&ms>=300&&ms<700){
            if(shader!=null&&quality==BattleAnimationEngine.Quality.HIGH){
                c.draw();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableCull();RenderSystem.disableDepthTest();
                try{
                    RenderSystem.setShader(()->shader);
                    shader.getUniformOrDefault("Phase").set((float)p.flash(),(float)p.ring(),(float)p.radius(),(float)(ms/1000));
                    quad(c,x-s*2.2,y-s*2.2,s*4.4,s*4.4,-1);
                }finally{RenderSystem.enableCull();RenderSystem.enableDepthTest();RenderSystem.disableBlend();RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);}
            }else{
                var mesh=BattleEffects.mesh(c);
                BattleEffectMesh.glow(mesh,x,y,s*(.55+p.flash()),tint(0x77FFFF,p.flash()));
                BattleEffectMesh.ellipse(mesh,x,y,s*p.radius(),s*p.radius()*.92,tint(0xFFFFFF,p.flash()));
                if(ms<433)BattleEffectMesh.ring(mesh,x,y,s*p.radius(),.92,s*.025,tint(0x65F8FF,p.ring()));
                if(ms>=266){
                    double second=.18+2.75*Math.clamp((ms-254)/1000.,0,.123)+1.23*Math.max(0,(ms-377)/1000.);
                    BattleEffectMesh.ring(mesh,x,y,s*second,.92,s*.022,tint(0xA4FFFF,p.ring()));
                }
            }
        }
    }
    private static void quad(DrawContext c,double x,double y,double w,double h,int color){
        var m=c.getMatrices().peek().getPositionMatrix();
        var b=Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_TEXTURE_COLOR);
        b.vertex(m,(float)x,(float)y,0).texture(0,0).color(color);
        b.vertex(m,(float)x,(float)(y+h),0).texture(0,1).color(color);
        b.vertex(m,(float)(x+w),(float)(y+h),0).texture(1,1).color(color);
        b.vertex(m,(float)(x+w),(float)y,0).texture(1,0).color(color);
        BufferRenderer.drawWithGlobalProgram(b.end());
    }
    private static int tint(int rgb,double a){return ((int)(255*Math.clamp(a,0,1))<<24)|rgb;}
    static void fragments(BattleEffectMesh.Sink out,double x,double y,double size,double progress,BattleAnimationEngine.Quality quality){
        if(progress<=0||progress>=1||quality==BattleAnimationEngine.Quality.OFF)return;
        int count=quality==BattleAnimationEngine.Quality.HIGH?28:quality==BattleAnimationEngine.Quality.MEDIUM?16:8;
        for(int i=0;i<count;i++){
            double seed=(i*.61803398875)%1,scatter=(i*.41421356237+.19)%1,angle=i*2.39996323;
            double p=Math.clamp((progress-seed*.15)/(1-seed*.15),0,1);
            // Uneven clusters: a broad lower-left group and a smaller upper-right group.
            // Independent distances avoid the former perfectly circular debris necklace.
            boolean debris=i%3!=0;
            double orbit=Math.PI-(progress-.35)*2.25+(i%4==0?Math.PI:0);
            double cx=Math.cos(orbit)*(.76+.27*p),cy=Math.sin(orbit)*(.66+.29*p);
            double distance=.095+scatter*.22;
            double px=x+size*(cx+Math.cos(angle)*distance+(.10-scatter*.25)*p);
            double py=y+size*(cy+Math.sin(angle)*distance+(seed-.30)*p*.45);
            double a=debris?BattleMotion.smooth(Math.clamp((p-.12)/.16,0,1))*(1-BattleMotion.smooth(Math.clamp((p-.54)/.25,0,1)))
                :BattleMotion.smooth(Math.min(1,p/.10))*(1-BattleMotion.smooth(Math.clamp((p-.55)/.30,0,1)));
            double w=size*(debris?.102+seed*.082:.022+seed*.018)*(1-p*.18);
            int color=tint(debris?0x8CB5C0:0x83FFFF,a*(debris?.76:.95));
            // Concave eight-point chips form clusters, not a necklace of identical hexagons.
            for(int j=0;j<8;j++){
                double a0=angle-j*Math.PI/4,a1=angle-(j+1)*Math.PI/4;
                double r0=w*(.4+((i*7+j*3)%11)/12.),r1=w*(.4+((i*7+(j+1)%8*3)%11)/12.);
                out.vertex(px,py,color);out.vertex(px+Math.cos(a0)*r0,py+Math.sin(a0)*r0,color);
                out.vertex(px+Math.cos(a1)*r1,py+Math.sin(a1)*r1,color);out.vertex(px,py,color);
            }
        }
    }
}

package dev.hua.ptcglive.client;

import dev.hua.ptcglive.client.PtcgLiveTableLayout.Rect;
import dev.hua.ptcglive.view.MatchPresentation.*;
import java.util.UUID;
import java.util.List;
import dev.hua.ptcglive.rules.CardInstance;

public final class PokemonEntryAnimationTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    public static void main(String[] args){
        var id=new UUID(0,1);
        var entry=new Cue(Kind.PLAY,id,id,0,"从手牌上场","sv1_en_1");
        check(PokemonEntryAnimation.applies(entry),"field entry");
        check(!PokemonEntryAnimation.applies(new Cue(Kind.PLAY,id,id,0,"能量附着","energy")),"energy excluded");
        check(!PokemonEntryAnimation.applies(new Cue(Kind.PLAY,id,null,0,"训练家出牌","trainer")),"trainer excluded");
        check(!PokemonEntryAnimation.reveal(entry,false)&&PokemonEntryAnimation.reveal(entry,true),"own placement/opponent reveal");
        check(!PokemonEntryAnimation.reveal(new Cue(Kind.PLAY,id,id,0,"宝可梦登场","sv1_en_1"),true),"unknown zone must not invent a hand reveal");
        var left=new CardInstance(new UUID(0,2),id,"same");
        var right=new CardInstance(new UUID(0,3),id,"same");
        check(right.instanceId().equals(PokemonEntryAnimation.departedHandCard(List.of(left,right),List.of(left),"same")),
            "button play of a duplicate print uses the physical card's former slot");
        check(PokemonEntryAnimation.departedHandCard(List.of(left,right),List.of(left),"different")==null
            &&PokemonEntryAnimation.departedHandCard(List.of(left,right),List.of(new CardInstance(new UUID(0,4),id,"same")),"same")==null,
            "unrelated departure or replacement cannot claim a hand origin");
        var hand=new Rect(500,650,80,110);var stage=new Rect(400,160,210,300);var target=new Rect(200,180,70,100);
        var lifted=PokemonEntryAnimation.lifted(target);
        var far=PokemonEntryAnimation.lifted(new Rect(450,2,70,100));
        for(int ms=946;ms<=1200;ms++){
            var visible=PokemonEntryAnimation.revealPose(hand,stage,far,ms);
            check(visible.y()>=.3*visible.height()-1e-7,"far Bench toss must keep at least 80 percent of its height on screen");
        }
        var world=new PocketTableCamera.Pose(2,.025,-3,1.3,1.82,0,0);
        for(int fps:new int[]{30,60,120})for(int frame=0;frame<=fps;frame++)for(double u:new double[]{0,1})for(double v:new double[]{0,1}){
            var vertex=PokemonEntryAnimation.setupVertex(world,u,v,frame*1000./fps);
            check(Double.isFinite(vertex.x()+vertex.y()+vertex.z())&&vertex.y()>=world.y()-1e-10,"opening flip must stay above table and finite");
        }
        for(double u:new double[]{0,1})for(double v:new double[]{0,1}){
            var end=PokemonEntryAnimation.setupVertex(world,u,v,350);var resting=world.vertex(u,v);
            check(Math.abs(end.x()-resting.x())+Math.abs(end.y()-resting.y())+Math.abs(end.z()-resting.z())<1e-10,"opening flip must meet all resting perspective corners without a HUD snap");
            var start=PokemonEntryAnimation.setupVertex(world,1-u,v,0);
            check(Math.abs(start.x()-resting.x())+Math.abs(start.z()-resting.z())<1e-10,"back UV must not mirror the opening card");
        }
        check(!PokemonEntryAnimation.revealPose(hand,stage,lifted,0).front(),"opponent starts hidden");
        var edge=PokemonEntryAnimation.revealPose(hand,stage,lifted,100);
        var sleeve=PokemonEntryAnimation.revealPose(hand,stage,lifted,200);
        check(!edge.front()&&edge.drawnWidth()<edge.width()*.13&&!sleeve.front()&&sleeve.drawnWidth()>sleeve.width()*.9,
            "opponent sleeve swings edge-on then broadside before revealing");
        for(int fps:new int[]{30,60,120}){
            for(int i=0;i<fps*2;i++){
                double ms=i*1000./fps;var p=PokemonEntryAnimation.revealPose(hand,stage,lifted,ms);
                check(Double.isFinite(p.x())&&Double.isFinite(p.y())&&p.width()>0&&p.height()>0,"finite bounded geometry");
                if(ms>=300)check(p.front(),"confirmed public face remains visible");
                if(ms>=315&&ms<=945)check(Math.abs(p.x()-505)<1e-7&&Math.abs(p.height()-300)<1e-7,"readable central hold");
            }
        }
        var toss=PokemonEntryAnimation.revealPose(hand,stage,lifted,1200);
        var start=PokemonEntryAnimation.flatPose(lifted,target,true,1200);
        check(Math.abs(toss.x()-start.x())<1e-7&&Math.abs(toss.y()-start.y())<1e-7&&toss.width()==start.width(),"continuous toss/landing join");
        for(boolean reveal:new boolean[]{false,true}){
            var p=PokemonEntryAnimation.flatPose(reveal?lifted:hand,target,reveal,PokemonEntryAnimation.contact(reveal));
            check(p.x()==235&&p.y()==230&&p.width()==70&&p.height()==100,"exact landing position");
            check(PokemonEntryAnimation.duration(reveal)/1e6==PokemonEntryAnimation.contact(reveal)+200,"queue includes complete landing tail");
        }
        System.out.println("PokemonEntryAnimationTest passed: public-only reveal, zone distinction, phase joins, 30/60/120 sampling, exact contact, tail gate");
    }
}

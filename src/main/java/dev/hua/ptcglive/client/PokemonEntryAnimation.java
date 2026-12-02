package dev.hua.ptcglive.client;

import dev.hua.ptcglive.client.PtcgLiveTableLayout.Rect;
import dev.hua.ptcglive.view.MatchPresentation;
import dev.hua.ptcglive.rules.CardInstance;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

/** Confirmed entry only: inspection/dragging is not replayed as an automatic reveal. */
final class PokemonEntryAnimation {
    static final double OWN_CONTACT_MS=350, OPPONENT_CONTACT_MS=1500, TAIL_MS=200;
    static boolean applies(MatchPresentation.Cue cue){
        return cue.kind()==MatchPresentation.Kind.PLAY&&cue.pokemon()!=null&&!cue.text().equals("能量附着");
    }
    static boolean reveal(MatchPresentation.Cue cue,boolean opponent){
        return opponent&&cue.text().equals("从手牌上场");
    }
    static boolean setupReveal(MatchPresentation.Cue cue){
        return applies(cue)&&cue.text().equals("开局亮牌");
    }
    static double contact(boolean reveal){return reveal?OPPONENT_CONTACT_MS:OWN_CONTACT_MS;}
    static UUID departedHandCard(List<CardInstance> before,List<CardInstance> after,String publicCardId){
        if(before.size()!=after.size()+1)return null;
        var retained=new HashSet<UUID>();
        for(var card:after)retained.add(card.instanceId());
        UUID departed=null;
        for(var card:before)if(!retained.remove(card.instanceId())){
            if(departed!=null||!card.definitionId().equals(publicCardId))return null;
            departed=card.instanceId();
        }
        return retained.isEmpty()?departed:null;
    }
    static long duration(boolean reveal){return (long)((contact(reveal)+TAIL_MS)*1e6);}
    static double landing(boolean reveal,double ms){return smooth((ms-(reveal?1200:0))/(reveal?300:OWN_CONTACT_MS));}
    /** Rotate the opening card around its long edge in table space; both endpoints lie on the same plane. */
    static PocketTableCamera.Vec setupVertex(PocketTableCamera.Pose origin,double u,double v,double ms){
        double p=landing(false,ms),angle=(1-p)*Math.PI;
        var point=origin.vertex(.5+(u-.5)*Math.cos(angle),v);
        return new PocketTableCamera.Vec(point.x(),point.y()+Math.sin(angle)*origin.width()*(u-.5+.52),point.z());
    }
    static Rect lifted(Rect target){
        int h=(int)(target.height()*1.35),w=(int)(target.width()*1.35);
        // A distant Bench can touch the top of a wide viewport. Keep the tossed face visible there.
        int y=Math.max(-h/5,target.y()-target.height()-h/2);
        return new Rect(target.x()+target.width()/2-w/2,y,w,h);
    }
    static EvolutionAnimation.Pose revealPose(Rect hand,Rect stage,Rect lifted,double ms){
        double launch=smooth(ms/255);
        double remaining=1-Math.clamp(ms/240,0,1);
        double travel=1-remaining*remaining;
        // The first edge at 100 ms is still the sleeve. It swings broadside before the public face turns up.
        double swing=smooth(ms/100)*(1-smooth((ms-100)/100));
        double flip=smooth((ms-190)/125)-.47*swing;
        double toss=smooth((ms-945)/255);
        double flightY=mix(mix(cy(hand),cy(stage),travel),cy(lifted),toss);
        double h=mix(mix(stage.height()*.25,stage.height(),launch),lifted.height(),toss);
        if(toss>0)flightY=Math.max(.3*h,flightY-Math.sin(Math.PI*toss)*stage.height()*.12);
        double bank=(-8*(1-launch)-2.5*launch)*(1-toss);
        return new EvolutionAnimation.Pose(mix(mix(cx(hand),cx(stage),travel),cx(lifted),toss),
            flightY,
            mix(mix(stage.width()*.25,stage.width(),launch),lifted.width(),toss),
            h,
            flip,bank,4*launch*(1-toss),0);
    }
    static EvolutionAnimation.Pose flatPose(Rect origin,Rect target,boolean reveal,double ms){
        double p=landing(reveal,ms);
        return new EvolutionAnimation.Pose(mix(cx(origin),cx(target),p),mix(cy(origin),cy(target),p),
            mix(origin.width(),target.width(),p),mix(origin.height(),target.height(),p),1,0,0,0);
    }
    private static double cx(Rect r){return r.x()+r.width()/2.;}
    private static double cy(Rect r){return r.y()+r.height()/2.;}
    private static double mix(double a,double b,double p){return a+(b-a)*p;}
    private static double smooth(double p){p=Math.clamp(p,0,1);return p*p*(3-2*p);}
}

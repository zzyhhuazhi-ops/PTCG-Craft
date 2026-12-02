package dev.hua.ptcglive.client;
import dev.hua.ptcglive.rules.CardInstance;
import dev.hua.ptcglive.client.PtcgLiveTableLayout.Rect;
import java.util.*;

/** A public discard arrival; the origin is retained only when this client actually saw it. */
final class DiscardAnimation {
    static final long DURATION_NS=270_000_000L;
    static final double LAND_MS=1000.0/6;
    record Arrival(CardInstance card,Rect origin){}
    static Arrival claim(List<CardInstance> before,List<CardInstance> after,String definition,
                         Map<UUID,Rect> visibleOrigins,Set<UUID> claimed){
        for(var card:after)if(Objects.equals(definition,card.definitionId())&&!claimed.contains(card.instanceId())
            &&before.stream().noneMatch(old->old.instanceId().equals(card.instanceId()))){
            claimed.add(card.instanceId());return new Arrival(card,visibleOrigins.get(card.instanceId()));
        }
        return null;
    }
    // The tracked sleeve covers about 64% of its visible travel in the first
    // 33ms, then seats on the pile with a two-pixel rebound on a 54px card.
    static double progress(double ms){
        double t=Math.clamp(ms/100.,0,1);
        return 1-Math.pow(1-t,2.65);
    }
    static double travel(Rect from,Rect to,double ms){
        if(ms<=100||ms>=LAND_MS)return progress(ms);
        double distance=Math.hypot(to.x()-from.x()+(to.width()-from.width())*.5,
            to.y()-from.y()+(to.height()-from.height())*.5);
        double wave=Math.sin(Math.PI*(ms-100)/(LAND_MS-100));
        return 1+Math.min(.035,.035*to.height()/Math.max(1,distance))*wave*wave;
    }
    static Rect flat(Rect from,Rect to,double ms){
        double p=travel(from,to,ms);
        return new Rect((int)Math.round(from.x()+(to.x()-from.x())*p),
            (int)Math.round(from.y()+(to.y()-from.y())*p),
            (int)Math.round(from.width()+(to.width()-from.width())*p),
            (int)Math.round(from.height()+(to.height()-from.height())*p));
    }
}

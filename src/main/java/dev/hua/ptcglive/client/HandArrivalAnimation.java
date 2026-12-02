package dev.hua.ptcglive.client;

import dev.hua.ptcglive.engine.MatchSession;
import dev.hua.ptcglive.engine.ServerMatch;
import dev.hua.ptcglive.engine.ServerMatch.HandArrival;
import dev.hua.ptcglive.view.MatchPresentation.Cue;
import dev.hua.ptcglive.view.MatchPresentation.Kind;
import java.util.*;

/** Private hand arrivals are bound only after the server actually places a card in this seat's hand. */
final class HandArrivalAnimation {
    record Batch(List<Cue> cues, Map<Cue,List<HandArrival>> cards) {}

    static Batch bind(MatchSession.Snapshot before,MatchSession.Snapshot after,List<Cue> cues) {
        UUID seat=after.game().viewingSeat();
        if(seat==null || before.arrivals()==null || after.arrivals()==null
            || !seat.equals(before.game().viewingSeat()) || !before.game().matchId().equals(after.game().matchId()))
            return new Batch(cues,Map.of());
        var hand=new HashMap<UUID,String>();
        for(var card:after.game().hand())hand.put(card.instanceId(),card.definitionId());
        var draws=new ArrayDeque<HandArrival>();
        var prizes=new ArrayDeque<HandArrival>();
        for(var arrival:after.arrivals().cards()){
            if(arrival.sequence()<=before.arrivals().sequence())continue;
            String face=arrival.definitionId()!=null?arrival.definitionId():hand.get(arrival.instanceId());
            if(face==null)continue;
            var visible=new HandArrival(arrival.sequence(),arrival.instanceId(),arrival.kind(),face);
            (arrival.kind()==ServerMatch.ArrivalKind.DRAW?draws:prizes).add(visible);
        }
        var bindings=new IdentityHashMap<Cue,List<HandArrival>>();
        var result=new ArrayList<Cue>();
        for(var cue:cues){
            if(seat.equals(cue.seat()) && (cue.kind()==Kind.DRAW || cue.kind()==Kind.PRIZE)){
                append(result,bindings,cue.kind()==Kind.DRAW?draws:prizes,cue,cue.amount());
            } else result.add(cue);
        }
        var extra=new ArrayList<Cue>();
        String drawLabel=DrawCardAnimation.firstDeal(before.game(),after.game())?"开局发牌":"抽牌";
        append(extra,bindings,draws,new Cue(Kind.DRAW,seat,null,0,drawLabel,null),draws.size());
        append(extra,bindings,prizes,new Cue(Kind.PRIZE,seat,null,0,"拿取奖赏",null),prizes.size());
        int end=0;
        while(end<result.size() && result.get(end).kind()!=Kind.RESULT)end++;
        result.addAll(end,extra);
        return new Batch(List.copyOf(result),bindings);
    }
    private static void append(List<Cue> result,Map<Cue,List<HandArrival>> bindings,Deque<HandArrival> pending,Cue source,int limit){
        int count=Math.min(limit,pending.size());
        if(count==0)return;
        if(source.kind()==Kind.PRIZE){
            for(int i=0;i<count;i++){
                var card=pending.removeFirst();
                var cue=new Cue(Kind.PRIZE,source.seat(),null,1,"拿取奖赏 1 张",card.definitionId());
                result.add(cue);bindings.put(cue,List.of(card));
            }
        } else {
            var cards=new ArrayList<HandArrival>(count);
            for(int i=0;i<count;i++)cards.add(pending.removeFirst());
            var cue=new Cue(Kind.DRAW,source.seat(),null,count,source.text(),null);
            result.add(cue);bindings.put(cue,List.copyOf(cards));
        }
    }
}

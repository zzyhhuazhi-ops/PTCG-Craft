package dev.hua.ptcglive.client;

import com.google.gson.*;
import dev.hua.ptcglive.engine.MatchClientView;
import dev.hua.ptcglive.view.MatchPresentation.*;
import dev.hua.ptcglive.client.PtcgLiveTableLayout.Rect;
import java.util.*;

public final class DrawCardAnimationTest {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        var gson=new Gson();
        // Minimal private DTO fixture; the test must not depend on exported preview files.
        var before=JsonParser.parseString("""
            {"revision":0,"game":{
              "matchId":"00000000-0000-0000-0000-000000000001",
              "viewingSeat":"00000000-0000-0000-0000-000000000002",
              "prizeSlots":[],"setupPlayers":[],"mulliganReveals":[],
              "players":[{"id":"00000000-0000-0000-0000-000000000002","handSize":1,"deckSize":49,
                "bench":[],"discard":[],"lostZone":[],"faceUpPrizes":[]}],
              "hand":[{"instanceId":"00000000-0000-0000-0000-000000000003",
                "ownerId":"00000000-0000-0000-0000-000000000002","definitionId":"sv1_en_1"}]
            }}
            """).getAsJsonObject();
        var after=before.deepCopy();var game=after.getAsJsonObject("game");
        var seat=UUID.fromString(game.get("viewingSeat").getAsString());
        var card=game.getAsJsonArray("hand").get(0).deepCopy().getAsJsonObject();
        card.addProperty("instanceId",new UUID(0,0xd0a1).toString());game.getAsJsonArray("hand").add(card);
        for(var raw:game.getAsJsonArray("players"))if(raw.getAsJsonObject().get("id").getAsString().equals(seat.toString())){
            var p=raw.getAsJsonObject();p.addProperty("handSize",p.get("handSize").getAsInt()+1);p.addProperty("deckSize",p.get("deckSize").getAsInt()-1);
        }
        var b=gson.fromJson(before.getAsJsonObject("game"),MatchClientView.class);var a=gson.fromJson(game,MatchClientView.class);
        var cue=new Cue(Kind.DRAW,seat,null,1,"抽牌 1 张",null);
        check(DrawCardAnimation.revealedCard(b,a,List.of(cue)).instanceId().equals(new UUID(0,0xd0a1)),"same definition uses physical UUID");
        var multi=game.deepCopy();var second=card.deepCopy();second.addProperty("instanceId",new UUID(0,0xd0a2).toString());multi.getAsJsonArray("hand").add(second);
        var multiPlayer=multi.getAsJsonArray("players").get(0).getAsJsonObject();multiPlayer.addProperty("handSize",3);multiPlayer.addProperty("deckSize",47);
        var two=new Cue(Kind.DRAW,seat,null,2,"抽牌 2 张",null);
        var twoCards=DrawCardAnimation.revealedCards(b,gson.fromJson(multi,MatchClientView.class),List.of(two));
        var setup=before.getAsJsonObject("game").deepCopy();
        setup.addProperty("phase","TURN_ORDER");setup.add("hand",new JsonArray());
        var setupPlayer=setup.getAsJsonArray("players").get(0).getAsJsonObject();
        setupPlayer.addProperty("handSize",0);setupPlayer.addProperty("deckSize",50);
        var dealt=game.deepCopy();dealt.addProperty("phase","OPENING_POKEMON");
        var otherDraw=new Cue(Kind.DRAW,new UUID(0,99),null,2,"开局发牌",null);
        var ownDeal=new Cue(Kind.DRAW,seat,null,2,"开局发牌",null);
        check(DrawCardAnimation.revealedCards(gson.fromJson(setup,MatchClientView.class),
            gson.fromJson(dealt,MatchClientView.class),List.of(otherDraw,ownDeal)).equals(a.hand()),
            "simultaneous opening binds exactly the viewing seat's hand");
        var seven=new Cue(Kind.DRAW,seat,null,7,"开局发牌",null);
        check(DrawCardAnimation.arrival(seven,true,6)==960_000_000L
            && DrawCardAnimation.arrival(seven,false,6)==960_000_000L,"both opening hands finish together");
        check(twoCards.size()==2&&twoCards.get(0).instanceId().equals(new UUID(0,0xd0a1))&&twoCards.get(1).instanceId().equals(new UUID(0,0xd0a2)),"multi physical IDs in confirmed hand order");
        multi.getAsJsonArray("hand").remove(0);multiPlayer.addProperty("handSize",2);
        check(DrawCardAnimation.revealedCards(b,gson.fromJson(multi,MatchClientView.class),List.of(two)).isEmpty(),"unexplained removed hand must not bind");
        var played=new Cue(Kind.PLAY,seat,null,0,"训练家",b.hand().getFirst().definitionId());
        check(DrawCardAnimation.revealedCards(b,gson.fromJson(multi,MatchClientView.class),List.of(played,two)).size()==2,"public played source can leave before drawn cards arrive");
        check(DrawCardAnimation.revealedCards(b,gson.fromJson(multi,MatchClientView.class),List.of(played,two,new Cue(Kind.SHUFFLE,seat,null,0,"",null))).isEmpty(),"reset/shuffle batch stays conservative");
        check(DrawCardAnimation.revealedCard(a,a,List.of(cue))==null,"duplicate snapshot must not bind");
        check(DrawCardAnimation.revealedCard(b,a,List.of(cue,new Cue(Kind.MOVE,seat,null,1,"return",null)))==null,"mixed hand gains ambiguous");
        check(DrawCardAnimation.revealedCard(b,a,List.of(new Cue(Kind.DRAW,UUID.randomUUID(),null,1,"",null)))==null,"opponent draw private");
        check(DrawCardAnimation.revealedCard(b,a,List.of(new Cue(Kind.DRAW,seat,null,2,"",null)))==null,"multi draw cannot reveal guessed card");
        game.add("viewingSeat",JsonNull.INSTANCE);check(DrawCardAnimation.revealedCard(b,gson.fromJson(game,MatchClientView.class),List.of(cue))==null,"spectator private");
        game.addProperty("viewingSeat",UUID.randomUUID().toString());check(DrawCardAnimation.revealedCard(b,gson.fromJson(game,MatchClientView.class),List.of(cue))==null,"seat switch private");
        var deck=new Rect(800,300,80,112);var stage=new Rect(400,200,200,280);var hand=new Rect(600,600,100,140);
        for(int[] size:new int[][]{{640,480},{1280,720},{1920,1080},{3840,2160}}){
            var layout=PtcgLiveTableLayout.forScreen(size[0],size[1]);var avatar=layout.avatar(true);
            for(int i=0;i<60;i++){
                var slot=DrawCardAnimation.opponentHandSlot(avatar,layout.ui(),i);
                check(slot.x()>=avatar.x()+38*layout.ui()&&slot.right()<avatar.right()
                    &&slot.y()>=avatar.y()&&slot.bottom()<avatar.bottom(),"public back stack must leave room for count and stay inside avatar");
                var landing=DrawCardAnimation.dealPose(deck,slot,false,450);
                check(!landing.front()&&landing.x()==slot.x()+slot.width()/2.&&landing.y()==slot.y()+slot.height()/2.,"opponent deal must land exactly on a retained back");
            }
        }
        check(!DrawCardAnimation.dealPose(deck,hand,true,0).front(),"opening card must leave deck face down");
        check(DrawCardAnimation.dealPose(deck,hand,true,250).front(),"opening private card must flip during flight instead of popping face-up on arrival");
        var openingLanding=DrawCardAnimation.dealPose(deck,hand,true,450);
        check(openingLanding.front()&&openingLanding.x()==650&&openingLanding.y()==670&&openingLanding.width()==100&&openingLanding.height()==140,"opening face must meet the final hand slot exactly");
        for(int fps:new int[]{30,60,120})for(int frame=0;frame<=fps*2;frame++){
            double ms=frame*1000./fps;var pose=DrawCardAnimation.pose(deck,stage,hand,false,ms);
            check(!pose.front(),"opponent never reveals");check(Double.isFinite(pose.x()+pose.y()+pose.width()),"finite pose");
            check(!DrawCardAnimation.dealPose(deck,hand,false,ms).front(),"opponent opening hand must stay face down at every sampled time");
        }
        var hold=DrawCardAnimation.pose(deck,stage,hand,true,700);
        check(Math.abs(DrawCardAnimation.pose(deck,stage,hand,true,200).flip()-.5)<.001,"single draw edge at 200ms");
        check(DrawCardAnimation.insertion(900)==0&&DrawCardAnimation.insertion(1100)>.25
            &&DrawCardAnimation.insertion(1400)==1,"single draw returns after reading hold");
        check(DrawCardAnimation.pose(deck,stage,hand,true,1000,false).x()==500,"multi draw retains its independent hold");
        var rising=DrawCardAnimation.pose(deck,stage,hand,true,300,false);
        check(rising.front()&&rising.y()>520&&rising.y()<620,"multi reveal remains near the lower hand at 300 ms");
        check(DrawCardAnimation.insertion(1300,2)>.95&&DrawCardAnimation.insertion(1400,2)==1,"multi arrival settles into the newly spaced row");
        var upperDeck=new Rect(800,15,80,112);var tucked=new Rect(710,-95,80,112);
        var passing=DrawCardAnimation.pose(upperDeck,stage,tucked,false,225,false);
        check(!passing.front()&&passing.y()>passing.height()*.5,"opponent back stays in the viewport at the midpoint");
        var hiddenEnd=DrawCardAnimation.pose(upperDeck,stage,tucked,false,450,false);
        check(Math.abs(hiddenEnd.y()-(tucked.y()+tucked.height()*.5))<.001,"opponent back tucks into its retained position");
        check(hold.front()&&hold.x()==500&&hold.y()==340&&hold.height()==280,"center readable hold");
        var end=DrawCardAnimation.pose(deck,stage,hand,true,1400);
        check(end.x()==650&&end.y()==670&&end.width()==100&&end.height()==140,"exact hand landing");
        check(DrawCardAnimation.duration(true)==1400000000L&&DrawCardAnimation.duration(false)==450000000L,"real time endpoints");
        check(DrawCardAnimation.duration(true,2)==2400000000L&&DrawCardAnimation.duration(false,2)==700000000L,"two-card sequence");
        for(int count=1;count<=60;count++){
            check(DrawCardAnimation.duration(true,count)<=3800000000L&&DrawCardAnimation.duration(false,count)<=1650000000L,"bounded bulk duration");
            for(int i=0;i<count;i++)check(DrawCardAnimation.offsetMs(true,count,i)+1400<=DrawCardAnimation.duration(true,count)/1e6+.001,"last card must finish before unlock");
        }
        System.out.println("DrawCardAnimationTest passed: private UUID binding, public trainer source, duplicate/mixed/multi/spectator/seat-switch safety, 30/60/120 sampling, exact landing, 1..60 bounded sequence");
    }
}

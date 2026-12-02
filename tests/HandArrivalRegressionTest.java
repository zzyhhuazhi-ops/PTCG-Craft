import dev.hua.ptcglive.engine.*;
import dev.hua.ptcglive.rules.CardInstance;
import dev.hua.ptcglive.view.MatchPresentation;
import java.util.*;

/** Crosses the real option and private snapshot boundaries; no prize slot carries a hidden identity. */
public final class HandArrivalRegressionTest {
    static void check(boolean ok,String detail) {if(!ok)throw new AssertionError(detail);}
    static Object bind(MatchSession.Snapshot before,MatchSession.Snapshot after,List<MatchPresentation.Cue> cues)throws Exception {
        var method=Class.forName("dev.hua.ptcglive.client.HandArrivalAnimation").getDeclaredMethod("bind",MatchSession.Snapshot.class,MatchSession.Snapshot.class,List.class);
        method.setAccessible(true);return method.invoke(null,before,after,cues);
    }
    @SuppressWarnings("unchecked")
    static Map<MatchPresentation.Cue,List<CardInstance>> bindings(Object batch)throws Exception{
        var m=batch.getClass().getDeclaredMethod("cards");m.setAccessible(true);return (Map<MatchPresentation.Cue,List<CardInstance>>)m.invoke(batch);
    }
    public static void main(String[] args)throws Exception {
        var a=GeneratedRuleBatch28Test.A;var b=GeneratedRuleBatch28Test.B;
        var cfg=new GeneratedRuleBatch28Test.Config();cfg.defenderPrizes=2;
        var game=GeneratedRuleBatch28Test.fixture(cfg);var session=MatchSession.multiplayer(game,a,b);
        var spectator=UUID.randomUUID();session.addSpectator(spectator);
        var before=session.view(a,a);
        game.drawCardsByEffect(a,a,3);
        var after=session.view(a,a);
        var draw=bindings(bind(before,after,List.of(new MatchPresentation.Cue(MatchPresentation.Kind.ABILITY,a,null,0,"",null))));
        check(draw.size()==1&&draw.values().iterator().next().size()==3,"Mixed-cue draw did not bind three real private hand cards");
        check(bindings(bind(after,after,List.of())).isEmpty(),"Replayed snapshot duplicated a draw");
        game.knockOutPokemonByEffect(a,b,game.benchPokemonView(b).getFirst().pokemonId());
        var selection=session.view(a,a);
        var choices=selection.options().stream().filter(o->o.type()==ActionType.PRIZE_PICK&&o.cardKeys().size()==2).toList();
        check(choices.size()==15,"Expected all 15 pairs when taking two of six prizes");
        var option=choices.getLast();
        int first=Integer.parseInt(option.cardKeys().getFirst().substring("prize-slot:".length())),second=Integer.parseInt(option.cardKeys().getLast().substring("prize-slot:".length()));
        var oldCount=selection.game().prizeSlots().size();
        for(var invalid:List.of(List.of(first,first),List.of(first,99))) {
            try{game.takePrizesAt(a,invalid);throw new AssertionError("Bad slots accepted");}
            catch(IllegalArgumentException|IllegalStateException expected){}
            check(session.view(a,a).game().prizeSlots().size()==oldCount,"Rejected batch spent a prize");
        }
        var opponentBefore=session.view(b,b);
        session.submit(a,a,selection.revision(),option.index());
        var claimed=session.view(a,a);
        var prize=bindings(bind(selection,claimed,MatchPresentation.changes(selection,claimed)));
        check(claimed.game().prizeSlots().size()==oldCount-2,"Batch did not spend two prizes");
        var faces=prize.entrySet().stream().filter(e->e.getKey().kind()==MatchPresentation.Kind.PRIZE).toList();
        check(faces.size()==2,"Missing private prize faces");
        for(var e:faces)check(e.getValue().size()==1&&e.getValue().getFirst().definitionId().equals(e.getKey().cardId())&&claimed.game().hand().contains(e.getValue().getFirst()),"Revealed face differs from hand card");
        check(session.view(spectator,null).arrivals()==null,"Spectator received private arrivals");
        var opponentAfter=session.view(b,b);
        check(bindings(bind(opponentBefore,opponentAfter,MatchPresentation.changes(opponentBefore,opponentAfter))).isEmpty(),"Other seat received private faces");
        System.out.println("PASS: mixed three-card draw, no repeated arrival, 15 legal prize pairs, duplicate/invalid slots atomic, two private face reveals, opponent and spectator privacy");
    }
}

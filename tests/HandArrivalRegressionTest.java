import dev.hua.ptcglive.engine.*;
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
    static Map<MatchPresentation.Cue,List<ServerMatch.HandArrival>> bindings(Object batch)throws Exception{
        var m=batch.getClass().getDeclaredMethod("cards");m.setAccessible(true);return (Map<MatchPresentation.Cue,List<ServerMatch.HandArrival>>)m.invoke(batch);
    }
    static void effectPrizes(int remaining)throws Exception {
        var a=GeneratedRuleBatch47Test.A;var b=GeneratedRuleBatch47Test.B;
        var game=GeneratedRuleBatch47Test.fixture(GeneratedRuleBatch47Test.attack(),30);
        GeneratedRuleBatch47Test.remainingPrizes(game,remaining);
        var session=MatchSession.multiplayer(game,a,b);
        game.attack(a,GeneratedRuleBatch47Test.attack().id());
        var before=session.view(a,a);var other=session.view(b,b);
        var choices=before.options().stream().filter(o->o.type()==ActionType.PRIZE_PICK&&o.cardKeys().size()==2).toList();
        check(choices.size()==remaining*(remaining-1)/2,"Wrong number of effect-prize combinations");
        var choice=choices.getLast();var prizes=game.privateView(a).prizes();
        var cards=choice.cardKeys().stream().map(k->prizes.get(Integer.parseInt(k.substring("prize-slot:".length())))).toList();
        var prompt=game.prizeTakePrompt(a);
        GeneratedRuleBatch47Test.atomic(game,()->game.takeEffectPrizesAt(a,prompt.resolutionId(),prompt.step(),prompt.selection(),List.of(0,remaining)));
        session.submit(a,a,before.revision(),choice.index());
        var after=session.view(a,a);var otherAfter=session.view(b,b);
        var batch=bind(before,after,MatchPresentation.changes(before,after));
        var accessor=batch.getClass().getDeclaredMethod("cues");accessor.setAccessible(true);
        @SuppressWarnings("unchecked") var cues=(List<MatchPresentation.Cue>)accessor.invoke(batch);
        var faces=cues.stream().filter(c->c.kind()==MatchPresentation.Kind.PRIZE).toList();
        check(faces.stream().map(MatchPresentation.Cue::cardId).toList().equals(cards.stream().map(c->c.definitionId()).toList()),"Effect prize faces lost or out of order: "+cues);
        if(remaining>2){
            check(after.game().hand().isEmpty(),"The following shuffle did not resolve");
            check(bindings(batch).entrySet().stream().filter(e->e.getKey().kind()==MatchPresentation.Kind.PRIZE)
                .allMatch(e->e.getValue().getFirst().instanceId()==null),"Shuffled prize retained a network-trackable identity");
            int shuffle=java.util.stream.IntStream.range(0,cues.size()).filter(i->cues.get(i).kind()==MatchPresentation.Kind.SHUFFLE).findFirst().orElseThrow();
            check(cues.indexOf(faces.getLast())<shuffle,"Prize reveal must precede the shuffle: "+cues);
        } else {
            check(after.game().result()!=null&&game.privateView(a).hand().containsAll(cards),"Both last prizes must arrive before the result");
            check(cues.getLast().kind()==MatchPresentation.Kind.RESULT,"Premature result");
        }
        check(MatchPresentation.changes(other,otherAfter).stream().filter(c->c.kind()==MatchPresentation.Kind.PRIZE)
            .allMatch(c->c.cardId()==null),"Opponent saw a prize face");
    }
    public static void main(String[] args)throws Exception {
        effectPrizes(6);effectPrizes(2);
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
        for(var e:faces)check(e.getValue().size()==1&&e.getValue().getFirst().definitionId().equals(e.getKey().cardId())&&claimed.game().hand().stream().anyMatch(c->c.instanceId().equals(e.getValue().getFirst().instanceId())),"Revealed face differs from hand card");
        check(session.view(spectator,null).arrivals()==null,"Spectator received private arrivals");
        var opponentAfter=session.view(b,b);
        check(bindings(bind(opponentBefore,opponentAfter,MatchPresentation.changes(opponentBefore,opponentAfter))).isEmpty(),"Other seat received private faces");
        System.out.println("PASS: mixed three-card draw, no repeated arrival, 15 legal prize pairs, duplicate/invalid slots atomic, two private face reveals, opponent and spectator privacy");
    }
}

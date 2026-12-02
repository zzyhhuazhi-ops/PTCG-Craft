import dev.hua.ptcglive.engine.*;
import dev.hua.ptcglive.rules.CardInstance;
import java.util.*;

/** Full permitted search windows remain distinct from authoritative selectable cards. */
public final class SearchVisibleCardsTest {
    static final UUID A=GeneratedRuleBatch8Test.A,B=GeneratedRuleBatch8Test.B;
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static void reject(Runnable action){try{action.run();}catch(IllegalArgumentException|IllegalStateException expected){return;}throw new AssertionError("Ineligible choice accepted");}
    public static void main(String[] args){
        for(boolean discard:List.of(false,true))for(boolean limited:List.of(false,true)){
            if(discard&&limited)continue;
            String effect="{\"type\":\""+(discard?"search_discard_pile":"search_deck")+"\",\"target\":\""+(discard?"DISCARD":"DECK")+"\",\"amount\":1,\"minimum\":0,\"card_category\":\"POKEMON\""+(discard?",\"destination\":\"HAND\"":"")+(limited?",\"top_count\":7":"")+"}";
            var config=new GeneratedRuleBatch28Test.Config();config.trainer=ComposedTrainerIntegrationTest.item(effect);
            var match=GeneratedRuleBatch28Test.fixture(config);
            var trainer=match.privateView(A).hand().stream().filter(c->c.definitionId().equals("trainer")).findFirst().orElseThrow();
            if(discard){var cards=new ArrayList<CardInstance>();for(String id:List.of("attacker","energy","trainer"))cards.add(match.privateView(A).hand().stream().filter(c->c.definitionId().equals(id)&&!c.equals(trainer)).findFirst().orElseThrow());match.discardHandCardsByEffect(A,A,cards.stream().map(CardInstance::instanceId).toList());}
            var source=List.copyOf(discard?PairedTrainerPlayTest.zone(match,A,"discard"):match.privateView(A).deck());
            var window=limited?source.subList(Math.max(0,source.size()-7),source.size()):source;
            match.playTrainer(A,trainer.instanceId(),null);
            var prompt=match.effectCardPrompt(A);
            check(new HashSet<>(prompt.visibleCards()).equals(new HashSet<>(window)),"Search omits visible cards or leaks cards outside inspected window");
            check(prompt.visibleCards().size()>prompt.candidates().size(),"Fixture needs ineligible visible cards");
            check(match.clientView(B).effectSelection()==null&&match.clientView(null).effectSelection()==null,"Private search leaked to opponent/spectator");
            reject(()->match.effectCardPrompt(B));
            var invalid=prompt.visibleCards().stream().filter(c->!prompt.candidates().contains(c)).findFirst().orElseThrow();
            reject(()->match.toggleEffectCard(A,prompt.resolutionId(),prompt.step(),invalid.instanceId()));
            reject(()->match.submitEffectCards(A,prompt.resolutionId(),prompt.step(),List.of(invalid.instanceId())));
            check(match.effectCardPrompt(A).selected().isEmpty(),"Rejected selection mutated state");
            var sorted=window.stream().sorted(Comparator.comparing(CardInstance::definitionId).thenComparing(c->c.instanceId().toString())).toList();
            check(prompt.visibleCards().equals(sorted),"Search reveals deck order");
            var valid=prompt.candidates().getFirst();
            match.submitEffectCards(A,prompt.resolutionId(),prompt.step(),List.of(valid.instanceId()));
            while(match.effectCardReveal()!=null){var reveal=match.effectCardReveal();match.acknowledgeEffectReveal(reveal.confirmingPlayer(),reveal.id());}
            check(match.privateView(A).hand().contains(valid),"Legal card did not reach hand");
            check(!match.hasPendingCardSelection(),"Search did not complete");
        }
        for(String effect:List.of("{\"type\":\"search_deck\",\"target\":\"DECK\",\"amount\":1,\"minimum\":0,\"card_category\":\"POKEMON\"}","{\"type\":\"split_basic_energy_search\",\"target\":\"DECK\",\"amount\":2,\"different_types\":true,\"destinations\":\"HAND|ATTACHED_OWN_FIELD\"}")){
            var config=new GeneratedRuleBatch28Test.Config();config.trainer=ComposedTrainerIntegrationTest.item(effect);
            var match=GeneratedRuleBatch28Test.fixture(config);var deck=PairedTrainerPlayTest.zone(match,A,"deck");
            var excluded=deck.stream().filter(c->!c.definitionId().equals("trainer")).toList();
            deck.removeAll(excluded);PairedTrainerPlayTest.zone(match,A,"hand").addAll(excluded);
            check(!deck.isEmpty(),"Empty deck fixture");
            var trainer=match.privateView(A).hand().stream().filter(c->c.definitionId().equals("trainer")).findFirst().orElseThrow();
            match.playTrainer(A,trainer.instanceId(),null);var prompt=match.effectCardPrompt(A);
            check(prompt.candidates().isEmpty()&&prompt.visibleCards().size()==deck.size()&&match.canConfirmEffectCards(A),"Zero eligible cards skipped permitted deck inspection");
            match.submitEffectCards(A,prompt.resolutionId(),prompt.step(),List.of());
            check(!match.hasPendingCardSelection(),"Failed search cannot finish");
        }
        System.out.println("SearchVisibleCardsTest passed: full deck/discard, top-seven boundary, private wire view, sorting, rejected invalid choices, zero eligible inspection and legal completion");
    }
}

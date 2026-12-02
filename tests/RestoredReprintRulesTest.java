import com.google.gson.*;
import dev.hua.ptcglive.ai.*;
import dev.hua.ptcglive.engine.*;
import dev.hua.ptcglive.engine.effect.*;
import dev.hua.ptcglive.rules.*;
import java.nio.file.*;
import java.util.*;

/** Printing registration/preflight for the whole import; focused real-program operation checks. */
public final class RestoredReprintRulesTest {
    static final CardDatabase DB=BundledRules.loadCardDefinitions();
    static final CombatCatalog DATA=BundledCombatData.load();
    static final UUID A=GeneratedRuleBatch28Test.A,B=GeneratedRuleBatch28Test.B;
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception {
        var input=JsonParser.parseString(Files.readString(Path.of("outputs/restored-card-localization-20261122/exact-reprint-programs.json"))).getAsJsonObject();
        int count=0;
        for(var element:input.getAsJsonArray("cards")){
            var row=element.getAsJsonObject();String id=row.get("id").getAsString(),donor=row.get("source").getAsString();
            var definition=DB.find(id).orElseThrow();
            check(definition.effectSupport()==EffectSupport.SUPPORTED,"Missing approved definition: "+id);
            check(definition.regulationMark().toString().equals(row.getAsJsonObject("definition").get("regulationMark").getAsString()),"Copied source printing mark: "+id);
            switch(row.getAsJsonObject("combat").get("kind").getAsString()){
                case "POKEMON" -> {
                    var p=DATA.pokemon(id).orElseThrow();var original=DATA.pokemon(donor).orElseThrow();
                    check(p.attacks().equals(original.attacks())&&p.abilities().equals(original.abilities()),"Lost reprint program: "+id);
                    p.attacks().forEach(AttackProgramRules::validate);
                    p.abilities().forEach(a->{if(a.activated())ActivatedAbilityRules.validate(a);});
                }
                case "TRAINER" -> check(DATA.trainer(id).orElseThrow().equals(DATA.trainer(donor).orElseThrow()),"Trainer load mismatch: "+id);
                case "ENERGY" -> check(DATA.energyType(id).equals(DATA.energyType(donor)),"Energy load mismatch: "+id);
                default -> throw new AssertionError("Unknown kind: "+id);
            }
            var deck=List.of(new CardInstance(new UUID(0,1),A,id));
            check(AiSupport.matchProblems(deck,deck,DB,DATA).isEmpty(),"AI preflight rejected "+id);
            count++;
        }
        check(count==206,"Unexpected import size");
        quickBall();giantBomb();shrine();mixedPrintings();
        System.out.println("RestoredReprintRulesTest passed: 206 bundled printings, printing marks, program loading and AI preflight; Quick Ball cost/search on four difficulties, Giant Bomb threshold, Shrine GX family positive/negative controls. This is not full gameplay coverage of every imported effect.");
    }
    static ServerMatch game(String id){
        var c=new GeneratedRuleBatch28Test.Config();c.trainer=DATA.trainer(id).orElseThrow();
        return GeneratedRuleBatch28Test.fixture(c);
    }
    static void quickBall(){for(var difficulty:AiDifficulty.values()){
        var m=game("swsh1_en_216");var trainer=GeneratedRuleBatch28Test.hand(m,A,"trainer");
        int hand=m.privateView(A).hand().size();
        m.playTrainer(A,trainer.instanceId(),null);
        var cost=m.effectCardPrompt(A);check(cost!=null&&cost.minimum()==1&&cost.maximum()==1,"Quick Ball missing discard cost");
        var paid=cost.candidates().stream().filter(c->!c.definitionId().equals("trainer")).findFirst().orElseThrow();
        m.submitEffectCards(A,cost.resolutionId(),cost.step(),List.of(paid.instanceId()));
        var search=m.effectCardPrompt(A);
        check(search!=null&&search.candidates().stream().allMatch(c->m.cardDefinition(c.definitionId()).basicPokemon()),"Quick Ball search admitted non-Basic");
        check(m.privateView(A).discard().contains(paid),"Cost not paid before search");
        AiCardOperationTest.settle(MatchSession.multiplayer(m,A,B),difficulty);
        check(!m.hasPendingEffectChoice()&&m.privateView(A).hand().size()<=hand-1,"AI failed to settle Quick Ball "+difficulty);
        var unaffordable=game("swsh1_en_216");var only=GeneratedRuleBatch28Test.hand(unaffordable,A,"trainer");
        NonPokemonBatch2Test.trim(unaffordable,A,1,only);
        check(!unaffordable.canPlayTrainer(A,only.instanceId(),null),"Quick Ball accepted unpaid cost");
    }}
    static void giantBomb(){for(int damage:List.of(170,180)){
        var c=new GeneratedRuleBatch28Test.Config();c.trainer=DATA.trainer("sm11_en_251").orElseThrow();
        c.defenderAttack=GeneratedRuleBatch8Test.hit(damage,false);
        var m=GeneratedRuleBatch28Test.fixture(c);GeneratedRuleBatch28Test.play(m);m.endTurn(A);m.attack(B,"hit");
        check(m.activePokemonView(B).damage()==(damage>=180?100:0),"Giant Bomb threshold "+damage);
    }}
    static void shrine(){for(boolean gx:List.of(false,true)){
        var c=new GeneratedRuleBatch28Test.Config();c.trainer=DATA.trainer("sm11-5_en_159").orElseThrow();
        c.ownFamilies=gx?Set.of(PokemonFamily.GX,PokemonFamily.RULE_BOX):Set.of();
        var m=GeneratedRuleBatch28Test.fixture(c);GeneratedRuleBatch28Test.play(m);m.endTurn(A);NonPokemonBatch2Test.settle(m);
        check(m.activePokemonView(A).damage()==(gx?10:0),"Shrine family filter "+gx);
    }}
    static ServerMatch installedGame(String id)throws Exception {
        var m=game(id);var definitions=new ArrayList<>(DB.all());definitions.addAll(CedricQuizTest.database(m).all());
        CedricQuizTest.replace(m,new CardDatabase(definitions));
        var field=ServerMatch.class.getDeclaredField("combat");field.setAccessible(true);var old=(CombatCatalog)field.get(m);
        var trainers=new HashMap<>(old.trainerProfiles());trainers.putAll(DATA.trainerProfiles());
        field.set(m,new CombatCatalog(old.pokemonProfiles(),Map.of("energy",dev.hua.ptcglive.engine.field.EnergyType.COLORLESS),trainers));
        return m;
    }
    static CardInstance add(ServerMatch m,String id,String zone){
        var card=new CardInstance(UUID.randomUUID(),A,id);PairedTrainerPlayTest.zone(m,A,zone).add(card);return card;
    }
    static void mixedPrintings()throws Exception {
        for(String id:List.of("sm8_en_171","sm8_en_231")){
            var m=installedGame(id);var one=add(m,"sm8_en_171","hand");var two=add(m,"sm8_en_231","hand");
            var ids=List.of(one.instanceId(),two.instanceId());
            check(m.canPlayTrainerPair(A,ids),"Mixed Custom Catcher pair rejected");
            m.playTrainerPair(A,ids);AiCardOperationTest.settle(MatchSession.multiplayer(m,A,B),AiDifficulty.NORMAL);
            check(m.privateView(A).discard().containsAll(List.of(one,two)),"Mixed pair did not discard both sources");
        }
        var clover=installedGame("sm5_en_168");var cards=new ArrayList<CardInstance>();
        for(String id:List.of("sm5_en_129","sm5_en_168","sm5_en_129","sm5_en_168"))cards.add(add(clover,id,"hand"));
        var ids=cards.stream().map(CardInstance::instanceId).toList();
        check(clover.canPlayTrainerPair(A,ids),"Mixed four-card clover rejected");
        int prizes=clover.privateView(A).prizes().size();clover.playTrainerPair(A,ids);
        AiCardOperationTest.settle(MatchSession.multiplayer(clover,A,B),AiDifficulty.NORMAL);
        check(clover.privateView(A).prizes().size()==prizes-1&&clover.privateView(A).discard().containsAll(cards),"Clover prize/source result");
        for(String id:List.of("sm8_en_193","sm8_en_214")){
            var m=installedGame(id);add(m,"sm8_en_193","discard");add(m,"sm8_en_214","discard");
            var trainer=add(m,id,"hand");int before=m.privateView(A).hand().size();
            m.playTrainer(A,trainer.instanceId(),null);
            check(m.privateView(A).hand().size()==before-1+5,"Whitney ignored other printing in discard");
        }
        for(String id:List.of("xy4_en_099","xy4_en_118")){
            var m=installedGame(id);var first=add(m,"xy4_en_099","discard");var second=add(m,"xy4_en_118","discard");
            var ordinary=add(m,"sm8_en_193","discard");var trainer=add(m,id,"hand");
            m.playTrainer(A,trainer.instanceId(),null);
            check(m.privateView(A).discard().containsAll(List.of(first,second,trainer))&&!m.privateView(A).discard().contains(ordinary),"Lysandre recovered excluded reprint");
        }
    }
}

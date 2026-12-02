import com.google.gson.*;
import dev.hua.ptcglive.ai.*;
import dev.hua.ptcglive.engine.*;
import dev.hua.ptcglive.engine.effect.*;
import dev.hua.ptcglive.engine.field.*;
import dev.hua.ptcglive.rules.*;
import java.util.*;

/** Actual restored Trainer: cost, Item timing, live name filter and post-resistance damage. */
public final class RestoredMistyRulesTest {
    static final UUID A=GeneratedRuleBatch28Test.A,B=GeneratedRuleBatch28Test.B;
    static final String ID="me5-5c_en_003";
    static final TrainerProfile TRAINER=BundledCombatData.load().trainer(ID).orElseThrow();
    static void check(boolean ok,String message){GeneratedRuleBatch8Test.check(ok,message);}
    static void reject(Runnable action){GeneratedRuleBatch8Test.reject(action);}
    static ServerMatch game(String name,int damage,boolean weak,int resistance,boolean bench,boolean later){
        var c=new GeneratedRuleBatch28Test.Config();c.trainer=TRAINER;c.ownName=name;c.later=later;
        c.names=Map.of("new","Misty's Staryu");c.attack=GeneratedRuleBatch8Test.hit(damage,bench);c.weakness=weak;
        if(resistance>0)c.restoredProfiles=Map.of("defender",new PokemonProfile(1000,1,null,null,0,
            EnergyType.COLORLESS,resistance,1,List.of(c.defenderAttack),List.of(),EnergyType.WATER,"Defender",null));
        return GeneratedRuleBatch28Test.fixture(c);
    }
    static void play(ServerMatch m,AiDifficulty level){
        var card=GeneratedRuleBatch28Test.hand(m,A,"trainer");int before=m.privateView(A).hand().size();
        m.playTrainer(A,card.instanceId(),null);var q=m.effectCardPrompt(A);
        check(q!=null&&q.minimum()==2&&q.maximum()==2,"Misty must discard exactly two other cards");
        check(q.candidates().stream().noneMatch(x->x.instanceId().equals(card.instanceId())),"Misty paid its own cost");
        var paid=q.candidates().stream().filter(x->!x.definitionId().equals("trainer")&&!x.definitionId().equals("new")).limit(2).map(CardInstance::instanceId).toList();
        reject(()->m.submitEffectCards(B,q.resolutionId(),q.step(),paid));
        reject(()->m.submitEffectCards(A,q.resolutionId(),q.step(),paid.subList(0,1)));
        if(level==null)m.submitEffectCards(A,q.resolutionId(),q.step(),paid);
        else AiCardOperationTest.settle(MatchSession.multiplayer(m,A,B),level);
        reject(()->m.submitEffectCards(A,q.resolutionId(),q.step(),paid));
        check(!m.hasPendingEffectChoice()&&m.privateView(A).hand().size()==before-3,"Cost did not settle exactly once");
    }
    static int strike(ServerMatch m){m.attack(A,"hit");return m.lastAttack().finalDamage();}
    public static void main(String[] args){
        var db=BundledRules.loadCardDefinitions();var definition=db.find(ID).orElseThrow();
        check(definition.trainerCategory()==TrainerCategory.ITEM&&TRAINER.category()==TrainerCategory.ITEM,"Old Trainer became a Supporter");
        var deck=List.of(new CardInstance(new UUID(0,1),A,ID));
        check(AiSupport.matchProblems(deck,deck,db,BundledCombatData.load()).isEmpty(),"Misty AI preflight");
        for(String name:List.of("Misty's Staryu","Staryu"))for(boolean weak:List.of(false,true)){
            var m=game(name,100,weak,0,false,true);play(m,null);
            check(strike(m)==100*(weak?2:1)+(name.contains("Misty")?20:0),"Name/Weakness order");
        }
        for(int base:List.of(0,20,30,40,100)){
            var m=game("Misty's Staryu",base,false,30,false,true);play(m,null);
            check(strike(m)==(base<=30?0:base-30+20),"Resistance must reach positive damage before bonus: "+base);
        }
        var bench=game("Misty's Staryu",100,false,0,true,true);play(bench,null);strike(bench);
        check(bench.benchPokemonView(B).getFirst().damage()==100,"Misty boosted Bench damage");
        var stacking=game("Misty's Staryu",100,false,0,false,true);play(stacking,null);play(stacking,null);
        check(strike(stacking)==140,"Old Trainer must stack and not consume Supporter limit");
        var first=game("Misty's Staryu",100,false,0,false,false);play(first,null);
        check(first.currentPlayer().equals(A),"Item cannot end first turn");
        var expired=game("Misty's Staryu",100,false,0,false,true);play(expired,null);expired.endTurn(A);expired.endTurn(B);
        GeneratedRuleBatch28Test.finishIncidentalTurnDraw(expired);check(strike(expired)==100,"Misty bonus survived turn");
        var changed=game("Staryu",100,false,0,false,true);play(changed,null);
        var next=GeneratedRuleBatch28Test.hand(changed,A,"new");changed.playBasicPokemonToBench(A,next.instanceId());
        var target=changed.benchPokemonView(A).stream().filter(p->p.topCardId().equals("new")).findFirst().orElseThrow();
        changed.switchActiveByEffect(A,A,target.pokemonId());check(strike(changed)==120,"Name captured at Trainer play rather than attack");
        var shortHand=game("Misty's Staryu",100,false,0,false,true);var only=GeneratedRuleBatch28Test.hand(shortHand,A,"trainer");
        NonPokemonBatch2Test.trim(shortHand,A,2,only);check(!shortHand.canPlayTrainer(A,only.instanceId(),null),"Unpayable cost offered");
        reject(()->shortHand.playTrainer(A,only.instanceId(),null));
        for(var level:AiDifficulty.values()){var m=game("Misty's Staryu",100,false,0,false,true);play(m,level);check(strike(m)==120,"AI cost "+level);}
        for(String suffix:List.of("\"name_contains\":\"Misty\"","\"after_weakness_resistance\":true",
            "\"name_contains\":\"Misty\",\"after_weakness_resistance\":false","\"name_contains\":\"Staryu\",\"after_weakness_resistance\":true"))
            reject(()->TurnAttackBonus.from(EffectRegistry.standard().parse(JsonParser.parseString("{\"type\":\"turn_attack_bonus\",\"target\":\"SELF\",\"amount\":20,"+suffix+"}").getAsJsonObject())));
        System.out.println("RestoredMistyRulesTest passed: Item category, exact discard cost, foreign/stale/short-hand rejection, live name, Weakness/Resistance/zero/Bench/stacking/expiry/first turn and four AI difficulties.");
    }
}

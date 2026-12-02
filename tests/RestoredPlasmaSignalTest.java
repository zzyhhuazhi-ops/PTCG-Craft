import dev.hua.ptcglive.ai.*;
import dev.hua.ptcglive.engine.*;
import dev.hua.ptcglive.engine.effect.*;
import dev.hua.ptcglive.engine.field.*;
import dev.hua.ptcglive.rules.*;
import java.util.*;

/** The actual incoming printing and source zone decide Red Signal, not an existing attachment. */
public final class RestoredPlasmaSignalTest {
    static final UUID A=GeneratedRuleBatch8Test.A,B=GeneratedRuleBatch8Test.B;
    static final List<String> PLASMA=List.of("bw8_en_127","bw9_en_106","bw10_en_091");
    static final CardDatabase DB=BundledRules.loadCardDefinitions();
    static final CombatCatalog DATA=BundledCombatData.load();
    static final PokemonProfile HOST=DATA.pokemon("me5-5c_en_020").orElseThrow();
    static void check(boolean ok,String why){GeneratedRuleBatch8Test.check(ok,why);}
    static void reject(Runnable r){GeneratedRuleBatch8Test.reject(r);}
    static UUID active(ServerMatch m,UUID p){return m.activePokemonView(p).pokemonId();}
    static CardInstance hand(ServerMatch m,UUID p,String id){return m.privateView(p).hand().stream().filter(c->c.definitionId().equals(id)).findFirst().orElseThrow();}
    static List<CardInstance> zone(ServerMatch m,UUID p,String zone){return PairedTrainerPlayTest.zone(m,p,zone);}
    static ServerMatch game(){
        var defs=new ArrayList<CardDefinition>();
        for(String id:List.of("host","plain","grass","rainbow"))defs.add(new CardDefinition(id,id,Set.of("host","plain").contains(id)?CardCategory.POKEMON:CardCategory.ENERGY,TrainerCategory.NONE,"J",Set.of("international"),Set.of("host","plain").contains(id),id.equals("grass"),60,Map.of(),EffectSupport.SUPPORTED,null));
        for(String id:PLASMA)defs.add(DB.find(id).orElseThrow());
        var energy=new HashMap<String,EnergyProfile>();for(String id:PLASMA)energy.put(id,DATA.energyProfile(id).orElseThrow());energy.put("rainbow",AiCardOperationTest.rainbow());
        var profiles=Map.of("host",HOST,"plain",new PokemonProfile(1000,0,null,null,0,null,0,1,List.of(GeneratedRuleBatch8Test.hit(10,false)),List.of(),EnergyType.COLORLESS));
        var catalog=new CombatCatalog(profiles,Map.of("grass",EnergyType.GRASS),Map.of(),energy);
        for(int seed=0;seed<1000;seed++){
            var decks=new ArrayList<List<CardInstance>>();for(UUID owner:List.of(A,B)){
                String[] ids={"host","plain","plain","plain","grass","grass","bw8_en_127","bw9_en_106","bw10_en_091","rainbow"};
                var cards=new ArrayList<CardInstance>();for(int i=0;i<60;i++)cards.add(new CardInstance(new UUID(owner.getLeastSignificantBits(),i+1),owner,ids[i%ids.length]));decks.add(cards);
            }
            var m=new ServerMatch(A,B,decks.get(0),decks.get(1),GeneratedRuleBatch8Test.RULES,new CardDatabase(defs),catalog,new ServerRandom(seed));OpeningTestSupport.decideOrder(m,A,B);
            if(m.privateView(A).hand().stream().noneMatch(c->c.definitionId().equals("host"))||List.of(A,B).stream().anyMatch(p->m.privateView(p).hand().stream().filter(c->c.definitionId().equals("plain")).count()<2))continue;
            for(UUID p:List.of(A,B)){m.chooseOpeningActive(p,hand(m,p,p.equals(A)?"host":"plain").instanceId());m.placeOpeningBench(p,hand(m,p,"plain").instanceId());m.startAfterOpening(p);}
            OpeningTestSupport.complete(m,A,B,0);m.drawCardsByEffect(A,A,25);m.drawCardsByEffect(A,B,25);m.endTurn(A);m.endTurn(B);
            if(List.of(A,B).stream().allMatch(p->PLASMA.stream().allMatch(id->m.privateView(p).hand().stream().filter(c->c.definitionId().equals(id)).count()>=2)))return m;
        }throw new AssertionError("No Plasma fixture");
    }
    static void attach(ServerMatch m,String id,EffectSourceZone from,UUID sourceOwner,UUID host,boolean manual){
        var c=hand(m,sourceOwner,id);
        if(from!=EffectSourceZone.HAND){zone(m,sourceOwner,"hand").remove(c);zone(m,sourceOwner,from==EffectSourceZone.DECK?"deck":"discard").add(c);}
        if(manual)m.attachEnergy(A,c.instanceId(),host);else m.attachEnergyByEffect(A,sourceOwner,from,c.instanceId(),A,host);
    }
    static void decision(ServerMatch m,boolean accept){var q=m.triggerOrderPrompt();check(q!=null&&q.optionalDecision()&&q.choosingPlayer().equals(A),"Red Signal missing optional owner decision");reject(()->m.decideTriggeredEffect(B,q.id(),accept));m.decideTriggeredEffect(A,q.id(),accept);reject(()->m.decideTriggeredEffect(A,q.id(),accept));}
    static void gust(ServerMatch m){UUID target=m.benchPokemonView(B).getFirst().pokemonId();decision(m,true);var q=m.effectPokemonPrompt(A);reject(()->m.chooseEffectPokemon(B,q.resolutionId(),q.step(),target));m.chooseEffectPokemon(A,q.resolutionId(),q.step(),target);check(active(m,B).equals(target)&&m.currentPlayer().equals(A),"Red Signal failed gust or ended turn");}
    public static void main(String[] args){
        schema();
        TriggeredAbilityRules.validate(HOST.abilities().getFirst());
        for(String id:PLASMA)for(boolean manual:List.of(false,true)){var m=game();attach(m,id,EffectSourceZone.HAND,A,active(m,A),manual);gust(m);}
        for(String id:List.of("grass","rainbow")){var m=game();attach(m,id,EffectSourceZone.HAND,A,active(m,A),false);check(m.triggerOrderPrompt()==null,"Wrong incoming Energy triggered Red Signal");}
        for(var from:List.of(EffectSourceZone.DECK,EffectSourceZone.DISCARD)){var m=game();attach(m,PLASMA.getFirst(),from,A,active(m,A),false);check(m.triggerOrderPrompt()==null,"Non-hand Plasma triggered Red Signal");}
        var foreign=game();attach(foreign,PLASMA.getFirst(),EffectSourceZone.HAND,B,active(foreign,A),false);check(foreign.triggerOrderPrompt()==null,"Opponent hand triggered own-hand Ability");
        var wrongHost=game();attach(wrongHost,PLASMA.getFirst(),EffectSourceZone.HAND,A,wrongHost.benchPokemonView(A).getFirst().pokemonId(),false);check(wrongHost.triggerOrderPrompt()==null,"Another host triggered SELF Ability");
        var repeated=game();UUID old=active(repeated,B);attach(repeated,PLASMA.getFirst(),EffectSourceZone.HAND,A,active(repeated,A),false);decision(repeated,false);check(active(repeated,B).equals(old),"Decline changed defender");attach(repeated,"grass",EffectSourceZone.HAND,A,active(repeated,A),false);check(repeated.triggerOrderPrompt()==null,"Existing Plasma incorrectly matched later Grass");attach(repeated,PLASMA.getFirst(),EffectSourceZone.HAND,A,active(repeated,A),false);gust(repeated);
        var benched=game();var h=hand(benched,A,"host");benched.playBasicPokemonToBench(A,h.instanceId());UUID host=benched.benchPokemonView(A).stream().filter(p->p.topCardId().equals("host")).findFirst().orElseThrow().pokemonId();attach(benched,PLASMA.getFirst(),EffectSourceZone.HAND,A,host,false);gust(benched);
        for(var level:AiDifficulty.values()){var m=game();attach(m,PLASMA.getFirst(),EffectSourceZone.HAND,A,active(m,A),false);AiCardOperationTest.settle(MatchSession.multiplayer(m,A,B),level);check(m.triggerOrderPrompt()==null&&!m.hasPendingEffectChoice()&&m.currentPlayer().equals(A),"AI stranded Red Signal "+level);}
        var attack=game();for(int i=0;i<3;i++)attach(attack,"grass",EffectSourceZone.HAND,A,active(attack,A),false);attack.attack(A,"megalo-cannon");AiCardOperationTest.settle(MatchSession.multiplayer(attack,A,B),AiDifficulty.NORMAL);check(attack.activePokemonView(B).damage()==100&&attack.benchPokemonView(B).getFirst().damage()==20,"Megalo Cannon wrong target/damage");
        System.out.println("RestoredPlasmaSignalTest passed: three actual printings/manual+effect HAND, DECK/DISCARD/opponent-hand/other-host negatives, repeated/declined triggers, Bench host, four AI difficulties and Megalo Cannon.");
    }
    static void schema(){
        String base="{\"target\":\"SELF\",\"source\":\"HAND\",\"cause\":\"ANY\",\"optional\":true,\"usage\":\"NONE\"";
        for(String ids:List.of("[]","null","\"bw8_en_127\"","[1]","[null]","[\"\"]","[\"BW8\"]","[\"bw8_en_127\",\"bw8_en_127\"]"))
            reject(()->EnergyTriggerPolicy.parse(com.google.gson.JsonParser.parseString(base+",\"energyDefinitionIds\":"+ids+"}").getAsJsonObject()));
        var named=EnergyTriggerPolicy.parse(com.google.gson.JsonParser.parseString(base+",\"energyDefinitionIds\":[\"bw8_en_127\"]}").getAsJsonObject());
        check(!named.matches(A,A,A,A,EnergyTriggerPolicy.Source.HAND,EnergyTriggerPolicy.Cause.EFFECT,false),"Missing incoming identity must fail closed");
        check(named.matches(A,A,A,A,EnergyTriggerPolicy.Source.HAND,EnergyTriggerPolicy.Cause.EFFECT,false,"bw8_en_127"),"Valid named Energy rejected");
        var general=EnergyTriggerPolicy.parse(com.google.gson.JsonParser.parseString(base+"}").getAsJsonObject());
        check(general.matches(A,A,A,A,EnergyTriggerPolicy.Source.HAND,EnergyTriggerPolicy.Cause.EFFECT,false),"Legacy unfiltered event changed");
    }
}

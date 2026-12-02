import dev.hua.ptcglive.ai.*;
import dev.hua.ptcglive.engine.*;
import dev.hua.ptcglive.engine.effect.*;
import dev.hua.ptcglive.engine.field.*;
import dev.hua.ptcglive.rules.*;
import java.util.*;

/** Actual anniversary programs, paid printed costs, deterministic RNG and contrasting boards. */
public final class RestoredAnniversaryRulesTest {
    static final UUID A=GeneratedRuleBatch28Test.A,B=GeneratedRuleBatch28Test.B;
    static final CombatCatalog DATA=BundledCombatData.load();
    static final CardDatabase DB=BundledRules.loadCardDefinitions();
    static final List<String> IDS=List.of("me5-5c_en_001","me5-5c_en_004","me5-5c_en_005","me5-5c_en_023","me5-5c_en_028","me5-5c_en_021","me5-5c_en_019","me5-5c_en_026","me5-5c_en_020");
    static void check(boolean ok,String why){GeneratedRuleBatch8Test.check(ok,why);}
    static UUID active(ServerMatch m,UUID player){return m.activePokemonView(player).pokemonId();}
    static ServerMatch game(String id,int slot){
        var p=DATA.pokemon(id).orElseThrow();var c=new GeneratedRuleBatch28Test.Config();
        c.attack=p.attacks().get(slot);c.energyType=p.pokemonType();c.ownTypes=Set.of(p.pokemonType());
        c.ownAbility=p.abilities().isEmpty()?null:p.abilities().getFirst();c.ownName=p.pokemonName();
        return GeneratedRuleBatch28Test.fixture(c);
    }
    static void pay(ServerMatch m,int count){for(int i=0;i<count;i++){
        var card=GeneratedRuleBatch28Test.hand(m,A,"energy");
        m.attachEnergyByEffect(A,A,EffectSourceZone.HAND,card.instanceId(),A,active(m,A));
    }}
    static void settle(ServerMatch m){AiCardOperationTest.settle(MatchSession.multiplayer(m,A,B),AiDifficulty.NORMAL);}
    public static void main(String[] args){metadata();pikachu();jigglypuff();sneasel();solgaleo();mew();gardevoir();rayquaza();zacian();RestoredPlasmaSignalTest.main(args);RestoredMistyRulesTest.main(args);ModernCopyRepairTest.main(args);
        System.out.println("RestoredAnniversaryRulesTest passed: anniversary profiles, LEGEND pair, LV.X and AI preflight; paid costs and contrasting boards; Rayquaza all chosen Basic type/excluded Special/zero and top discard attachment; Zacian private top window/0..2 choices/short deck/Active or Bench/source filter/turn-end/next-turn attack lock; Genesect actual incoming Plasma/HAND/SELF/owner filters; prior six regressions.");}
    static void crobat(){
        var id="me5-5c_en_014";
        var profile=DATA.pokemon(id).orElseThrow();
        TriggeredAbilityRules.validate(profile.abilities().getFirst());
        AttackProgramRules.validate(profile.attacks().getFirst());
        var match=game(id,0);
        GeneratedRuleBatch8Test.reject(()->match.attack(A,"toxic-fang"));
        pay(match,2);
        match.attack(A,"toxic-fang");
        settle(match);
        check(match.activePokemonView(B).damage()==20,"Toxic Fang must place two counters during checkup");
    }
    static void scizor(){
        var id="me5-5c_en_010";
        var profile=DATA.pokemon(id).orElseThrow();
        var deck=List.of(new CardInstance(new UUID(0,1),A,id));
        check(AiSupport.matchProblems(deck,deck,DB,DATA).isEmpty(),"AI rejected Scizor ex");
        for(String parent:List.of("Scyther","Scyther ex","Scyther-EX")){
            var c=new GeneratedRuleBatch28Test.Config();c.ownName=parent;
            c.restoredProfiles=Map.of("evolved",profile);
            var match=GeneratedRuleBatch28Test.fixture(c);
            var card=GeneratedRuleBatch28Test.hand(match,A,"evolved");
            if(parent.equals("Scyther-EX"))GeneratedRuleBatch8Test.reject(()->match.evolve(A,active(match,A),card.instanceId()));
            else match.evolve(A,active(match,A),card.instanceId());
        }
        for(int damage:List.of(50,60)){
            var c=new GeneratedRuleBatch28Test.Config();c.ownHp=120;c.energyType=EnergyType.METAL;
            c.ownTypes=Set.of(EnergyType.METAL);c.ownAbility=profile.abilities().getFirst();
            c.weakness=true;c.defenderWeakness=EnergyType.METAL;c.attack=profile.attacks().getFirst();
            var match=GeneratedRuleBatch28Test.fixture(c);pay(match,2);
            match.placeDamageCountersByEffect(A,A,active(match,A),damage/10);
            match.attack(A,"steel-wing");
            check(match.lastAttack().finalDamage()==(damage==60?160:80),"Danger Perception threshold or timing");
            match.attack(B,c.defenderAttack.id());
            check(match.lastAttack().finalDamage()==80,"Steel Wing incoming damage reduction");
        }
    }
    static void delcatty(){
        var id="me5-5c_en_008";var profile=DATA.pokemon(id).orElseThrow();
        ActivatedAbilityRules.validate(profile.abilities().getFirst());
        AttackProgramRules.validate(profile.attacks().getFirst());
        var match=game(id,0);var source=active(match,A);
        check(match.canUseAbility(A,source,"energy-draw"),"Healthy Delcatty cannot activate");
        var handSize=match.privateView(A).hand().size();
        match.useAbility(A,source,"energy-draw");
        var cost=match.effectCardPrompt(A);
        check(cost.minimum()==1&&cost.maximum()==1&&cost.candidates().stream().allMatch(c->c.definitionId().equals("energy")),"Delcatty cost filter");
        match.submitEffectCards(A,cost.resolutionId(),cost.step(),List.of(cost.candidates().getFirst().instanceId()));
        var amount=match.effectChoicePrompt(A);
        check(amount.optionsZh().size()==4,"Delcatty must offer zero through three");
        settle(match);
        check(match.privateView(A).hand().size()>=handSize-1&&match.privateView(A).hand().size()<=handSize+2&&!match.canUseAbility(A,source,"energy-draw"),"Delcatty draw or once-per-turn");
        pay(match,2);match.attack(A,"max-energy-source");
        check(match.lastAttack().finalDamage()==20,"Delcatty energy damage");
        var poisoned=game(id,0);poisoned.applySpecialConditionByEffect(A,A,SpecialCondition.POISONED);
        check(!poisoned.canUseAbility(A,active(poisoned,A),"energy-draw"),"Poison did not block Energy Draw");
    }
    static void celebi(){
        var id="me5-5c_en_006";var profile=DATA.pokemon(id).orElseThrow();
        profile.attacks().forEach(AttackProgramRules::validate);
        var deck=List.of(new CardInstance(new UUID(0,1),A,id));
        check(AiSupport.matchProblems(deck,deck,DB,DATA).isEmpty(),"AI rejected Shining Celebi");
        for(int cards:List.of(1,2)){
            var c=new GeneratedRuleBatch28Test.Config();c.attack=profile.attacks().getFirst();
            c.specialEnergy=EnergyProfile.fixed(EnergyType.WATER,2);
            var match=GeneratedRuleBatch28Test.fixture(c);
            var benched=match.benchPokemonView(A).getFirst().pokemonId();
            match.placeDamageCountersByEffect(A,A,benched,3);
            pay(match,cards);match.attack(A,"healing-water");settle(match);
            check(match.benchPokemonView(A).getFirst().damage()==30-cards*10,"Healing Water counted energy units instead of cards");
        }
    }
    static void metagross(){
        var id="me5-5c_en_011";var profile=DATA.pokemon(id).orElseThrow();
        ActivatedAbilityRules.validate(profile.abilities().getFirst());
        AttackProgramRules.validate(profile.attacks().getFirst());
        var c=new GeneratedRuleBatch28Test.Config();c.ownAbility=profile.abilities().getFirst();
        c.attack=profile.attacks().getFirst();c.specialEnergy=AiCardOperationTest.rainbow();
        for(int count:List.of(0,2)){
            var match=GeneratedRuleBatch28Test.fixture(c);
            var original=List.copyOf(match.privateView(A).deck());
            match.useAbility(A,active(match,A),"delta-control");
            var pick=match.effectCardPrompt(A);
            check(pick.candidates().size()==4,"Delta Control top four");
            GeneratedRuleBatch8Test.reject(()->match.effectCardPrompt(B));
            var taken=pick.candidates().getFirst();
            check(original.subList(original.size()-4,original.size()).contains(taken),"Delta Control exposed other cards");
            match.submitEffectCards(A,pick.resolutionId(),pick.step(),List.of(taken.instanceId()));
            var order=match.effectCardPrompt(A);
            var bottom=order.candidates().reversed();check(bottom.size()==3,"Delta Control remainder");
            match.submitEffectCards(A,order.resolutionId(),order.step(),bottom.stream().map(CardInstance::instanceId).toList());
            check(match.privateView(A).hand().contains(taken)&&match.privateView(A).deck().subList(0,3).equals(bottom),"Delta Control order");
            pay(match,2);
            var benchEnergy=GeneratedRuleBatch28Test.hand(match,A,"energy");
            match.attachEnergyByEffect(A,A,EffectSourceZone.HAND,benchEnergy.instanceId(),A,match.benchPokemonView(A).getFirst().pokemonId());
            match.attack(A,"crush-and-burn");var cost=match.effectCardPrompt(A);
            check(cost.candidates().size()==3&&cost.candidates().contains(benchEnergy),"Crush and Burn field sources");
            var paid=count==0?List.<UUID>of():List.of(benchEnergy.instanceId(),match.activePokemonView(A).attachedEnergyIds().getFirst());
            match.submitEffectCards(A,cost.resolutionId(),cost.step(),paid);settle(match);
            check(match.lastAttack().finalDamage()==30+20*count,"Crush and Burn actual energy cards");
        }
    }
    static void darkTyranitar(){
        var id="me5-5c_en_009";var p=DATA.pokemon(id).orElseThrow();
        var deck=List.of(new CardInstance(new UUID(0,1),A,id));
        check(AiSupport.matchProblems(deck,deck,DB,DATA).isEmpty(),"AI rejected Dark Tyranitar");
        for(String name:List.of("Pupitar","Dark Pupitar","Larvitar")){
            var c=new GeneratedRuleBatch28Test.Config();c.ownName=name;c.restoredProfiles=Map.of("evolved",p);
            var m=GeneratedRuleBatch28Test.fixture(c);var hand=GeneratedRuleBatch28Test.hand(m,A,"evolved");
            if(name.equals("Dark Pupitar"))m.evolve(A,active(m,A),hand.instanceId());
            else GeneratedRuleBatch8Test.reject(()->m.evolve(A,active(m,A),hand.instanceId()));
            if(name.equals("Larvitar"))m.evolveByEffect(A,active(m,A),hand.instanceId(),EvolutionPermission.CARD_EFFECT_SKIP_ONE_STAGE_STRICT_TIMING);
        }
        for(int i=0;i<3;i++)for(var family:List.of(PokemonFamily.EX,PokemonFamily.EX_LEGACY)){
            var c=new GeneratedRuleBatch28Test.Config();c.attack=p.attacks().get(i);c.ownTypes=Set.of(EnergyType.DARKNESS);
            c.specialEnergy=EnergyProfile.fixed(EnergyType.DARKNESS,2);c.defenderFamilies=Set.of(family);
            c.weakness=true;c.defenderWeakness=EnergyType.DARKNESS;
            var m=GeneratedRuleBatch28Test.fixture(c);pay(m,3);m.attack(A,c.attack.id());
            int base=i==0?70:i==1?20:family==PokemonFamily.EX?120:70;
            check(m.activePokemonView(B).damage()==2*base&&m.benchPokemonView(B).getFirst().damage()==(i==1?20:0),"Dark Tyranitar "+c.attack.id()+" "+family);
        }
    }
    static void lugia(){
        var id="me5-5c_en_007";var p=DATA.pokemon(id).orElseThrow();
        var deck=List.of(new CardInstance(new UUID(0,1),A,id));
        check(AiSupport.matchProblems(deck,deck,DB,DATA).isEmpty(),"AI rejected Lugia");
        for(var energy:List.of(EnergyType.FIRE,EnergyType.WATER,EnergyType.PSYCHIC,EnergyType.GRASS)){
            var c=new GeneratedRuleBatch28Test.Config();c.energyType=energy;c.ownTypes=Set.of(EnergyType.COLORLESS);
            c.ownAbility=p.abilities().getFirst();var m=GeneratedRuleBatch28Test.fixture(c);
            var fromDeck=m.privateView(A).deck().stream().filter(card->card.definitionId().equals("energy")).findFirst().orElseThrow();
            m.attachEnergyByEffect(A,A,EffectSourceZone.DECK,fromDeck.instanceId(),A,active(m,A));
            check(m.activePokemonView(A).pokemonType()==EnergyType.COLORLESS,"Crystal Type reacted to deck");
            m.attachEnergy(A,GeneratedRuleBatch28Test.hand(m,A,"energy").instanceId(),active(m,A));
            check(m.activePokemonView(A).pokemonType()==(energy==EnergyType.GRASS?EnergyType.COLORLESS:energy),"Crystal Type hand filter");
            m.endTurn(A);check(m.activePokemonView(A).pokemonType()==EnergyType.COLORLESS,"Crystal Type expired late");
        }
        for(int slot:List.of(0,1)){
            var c=new GeneratedRuleBatch28Test.Config();c.specialEnergy=AiCardOperationTest.rainbow();
            c.ownTypes=Set.of(EnergyType.COLORLESS);c.attack=p.attacks().get(slot);c.ownAbility=p.abilities().getFirst();
            var m=GeneratedRuleBatch28Test.fixture(c);pay(m,1);
            check(m.activePokemonView(A).pokemonType()==EnergyType.COLORLESS,"Special Energy triggered Crystal Type");
            for(int i=0;i<2;i++)m.attachEnergyByEffect(A,B,EffectSourceZone.HAND,GeneratedRuleBatch28Test.hand(m,B,"energy").instanceId(),B,active(m,B));
            m.attack(A,c.attack.id());settle(m);
            check(m.lastAttack().finalDamage()==(slot==0?20:50)&&m.activePokemonView(A).attachedEnergyIds().size()==(slot==0?1:0),"Lugia card count/discard");
        }
    }
    static void charizard(){
        var id="me5-5c_en_002";var p=DATA.pokemon(id).orElseThrow();var attack=p.attacks().getFirst();
        var deck=List.of(new CardInstance(new UUID(0,1),A,id));
        check(AiSupport.matchProblems(deck,deck,DB,DATA).isEmpty(),"AI rejected Charizard");
        var c=new GeneratedRuleBatch28Test.Config();c.attack=attack;c.ownAbility=p.abilities().getFirst();
        c.specialEnergy=EnergyProfile.fixed(EnergyType.COLORLESS,2);
        for(var status:SpecialCondition.values()){
            var m=GeneratedRuleBatch28Test.fixture(c);pay(m,1);
            m.applySpecialConditionByEffect(A,A,status);
            check(m.canUseAbility(A,active(m,A),"energy-burn")==!Set.of(SpecialCondition.ASLEEP,SpecialCondition.PARALYZED,SpecialCondition.CONFUSED).contains(status),"Energy Burn "+status);
        }
        var m=GeneratedRuleBatch28Test.fixture(c);pay(m,1);m.useAbility(A,active(m,A),"energy-burn");
        pay(m,1);check(!m.canPayActiveAttackCost(A,attack),"Later attachment changed without activation");
        m.useAbility(A,active(m,A),"energy-burn");check(m.canPayActiveAttackCost(A,attack),"Double units lost");
        m.endTurn(A);m.endTurn(B);check(!m.canPayActiveAttackCost(A,attack),"Conversion survived turn");
        m.useAbility(A,active(m,A),"energy-burn");m.attack(A,"fire-spin");
        var cost=m.effectCardPrompt(A);check(cost.minimum()==2&&cost.maximum()==2,"Fire Spin cost");
        GeneratedRuleBatch8Test.reject(()->m.submitEffectCards(A,cost.resolutionId(),cost.step(),List.of(cost.candidates().getFirst().instanceId())));
        settle(m);check(m.activePokemonView(A).attachedEnergyIds().isEmpty()&&m.activePokemonView(B).damage()==100,"Fire Spin settlement");
        c.specialEnergy=EnergyProfile.fixed(EnergyType.FIRE,4);
        var single=GeneratedRuleBatch28Test.fixture(c);pay(single,1);
        GeneratedRuleBatch8Test.reject(()->single.attack(A,"fire-spin"));
        check(single.activePokemonView(A).attachedEnergyIds().size()==1&&single.activePokemonView(B).damage()==0,"One-card cost mutated state");
    }
    static void uxie(){
        var id="me5-5c_en_013";var p=DATA.pokemon(id).orElseThrow();
        var deck=List.of(new CardInstance(new UUID(0,1),A,id));
        check(AiSupport.matchProblems(deck,deck,DB,DATA).isEmpty(),"AI rejected Uxie");
        for(boolean accept:List.of(false,true)){
            var c=new GeneratedRuleBatch28Test.Config();c.source=p.abilities().getFirst();
            var m=GeneratedRuleBatch28Test.fixture(c);
            var source=GeneratedRuleBatch28Test.hand(m,A,"source");
            m.discardHandCardsByEffect(A,A,m.privateView(A).hand().stream().filter(card->!card.equals(source)).skip(2).map(CardInstance::instanceId).toList());
            m.playBasicPokemonToBench(A,source.instanceId());RestoredPlasmaSignalTest.decision(m,accept);
            check(m.privateView(A).hand().size()==(accept?7:2),"Uxie optional entry draw");
        }
        for(boolean take:List.of(false,true)){
            var m=game(id,0);pay(m,2);var original=active(m,A);
            m.attack(A,"psychic-restore");var q=m.effectChoicePrompt(A);
            m.chooseEffectOption(A,q.resolutionId(),q.step(),take?0:1);
            if(take){
                var sort=m.effectCardPrompt(A);var order=sort.candidates().reversed();
                check(order.size()==3&&sort.minimum()==3,"Uxie plus both attached cards");
                GeneratedRuleBatch8Test.reject(()->m.submitEffectCards(B,sort.resolutionId(),sort.step(),order.stream().map(CardInstance::instanceId).toList()));
                m.submitEffectCards(A,sort.resolutionId(),sort.step(),order.stream().map(CardInstance::instanceId).toList());
                check(m.privateView(A).deck().subList(0,3).equals(order),"Uxie deck-bottom order");
            }
            settle(m);check(m.activePokemonView(B).damage()==20&&(active(m,A).equals(original)!=take),"Uxie damage/promotion");
        }
    }
    static void gengar(){
        var id="me5-5c_en_015";var p=DATA.pokemon(id).orElseThrow();
        var deck=List.of(new CardInstance(new UUID(0,1),A,id));
        check(AiSupport.matchProblems(deck,deck,DB,DATA).isEmpty(),"AI rejected Gengar");
        for(int count:List.of(0,2)){
            var c=new GeneratedRuleBatch28Test.Config();c.attack=p.attacks().getFirst();c.specialEnergy=EnergyProfile.fixed(EnergyType.PSYCHIC,2);
            var m=GeneratedRuleBatch28Test.fixture(c);pay(m,1);var hand=List.copyOf(m.privateView(B).hand());
            m.attack(A,c.attack.id());var q=m.effectCardPrompt(A);
            check(q.maximum()==2&&q.minimum()==0&&q.visibleCards().equals(hand),"Hurl hand window or energy-unit count");
            var wrong=hand.stream().filter(card->card.definitionId().equals("trainer")).findFirst().orElseThrow();
            GeneratedRuleBatch8Test.reject(()->m.submitEffectCards(A,q.resolutionId(),q.step(),List.of(wrong.instanceId())));
            GeneratedRuleBatch8Test.reject(()->m.effectCardPrompt(B));
            var cards=q.candidates().stream().limit(count).toList();m.submitEffectCards(A,q.resolutionId(),q.step(),cards.stream().map(CardInstance::instanceId).toList());
            check(m.privateView(B).lostZone().equals(cards),"Hurl wrong destination");
        }
        for(boolean active:List.of(false,true)){
            var c=new GeneratedRuleBatch28Test.Config();c.defenderHp=40;c.attack=p.attacks().get(1);c.energyType=EnergyType.PSYCHIC;
            if(active)c.ownAbility=p.abilities().getFirst();else c.source=p.abilities().getFirst();
            var m=GeneratedRuleBatch28Test.fixture(c);
            if(!active)m.playBasicPokemonToBench(A,GeneratedRuleBatch28Test.hand(m,A,"source").instanceId());
            pay(m,2);var energy=GeneratedRuleBatch28Test.hand(m,B,"energy");m.attachEnergyByEffect(A,B,EffectSourceZone.HAND,energy.instanceId(),B,active(m,B));
            m.attack(A,c.attack.id());var q=m.damageAllocationPrompt(A);
            m.submitDamageAllocation(A,q.resolutionId(),q.step(),List.of(new ServerMatch.DamageCounterPlacement(B,active(m,B),4)));settle(m);
            check(m.privateView(B).lostZone().size()==(active?1:0)&&m.privateView(B).discard().contains(energy),"Catastrophe active scope/attachments");
        }
    }
    static void palkia(){
        var id="me5-5c_en_012";var p=DATA.pokemon(id).orElseThrow();
        var deck=List.of(new CardInstance(new UUID(0,1),A,id));
        check(AiSupport.matchProblems(deck,deck,DB,DATA).isEmpty(),"AI rejected Palkia LV.X");
        var c=new GeneratedRuleBatch28Test.Config();c.ownName="Palkia";c.energyType=EnergyType.WATER;c.restoredProfiles=Map.of("evolved",p);
        var m=GeneratedRuleBatch28Test.fixture(c);var host=active(m,A);var enemy=active(m,B);
        var level=GeneratedRuleBatch28Test.hand(m,A,"evolved");var bench=m.benchPokemonView(A).getFirst().pokemonId();
        check(!m.canLevelUp(A,bench,"evolved")&&!m.canEvolve(A,host,"evolved"),"Palkia level-up position/evolution distinction");
        m.applySpecialConditionByEffect(A,A,SpecialCondition.POISONED);m.placeDamageCountersByEffect(A,A,host,2);pay(m,1);
        m.levelUp(A,host,level.instanceId());
        check(m.activePokemonView(A).hitPoints()==120&&m.activePokemonView(A).damage()==20&&m.activePokemonView(A).conditions().isEmpty()
            &&m.activePokemonView(A).attachedEnergyIds().size()==1,"Level-up did not preserve physical field state");
        check(m.activeAttacks(A).stream().map(AttackDefinition::id).toList().containsAll(List.of("hydro-reflect",c.attack.id())),"Missing inherited attack");
        check(!m.canLevelUp(A,host,"evolved"),"Second level-up");
        m.useAbility(A,host,"restructure");
        var first=m.effectPokemonPrompt(B);GeneratedRuleBatch8Test.reject(()->m.chooseEffectPokemon(A,first.resolutionId(),first.step(),bench));
        m.chooseEffectPokemon(B,first.resolutionId(),first.step(),bench);
        var second=m.effectPokemonPrompt(A);m.chooseEffectPokemon(A,second.resolutionId(),second.step(),m.benchPokemonView(B).getFirst().pokemonId());
        check(active(m,A).equals(bench)&&!active(m,B).equals(enemy),"Restructure swaps");
        for(boolean move:List.of(false,true)){
            var n=GeneratedRuleBatch28Test.fixture(c);n.levelUp(A,active(n,A),GeneratedRuleBatch28Test.hand(n,A,"evolved").instanceId());
            pay(n,3);n.attack(A,"hydro-reflect");var choice=n.effectChoicePrompt(A);
            n.chooseEffectOption(A,choice.resolutionId(),choice.step(),move?0:1);settle(n);
            check(n.activePokemonView(B).damage()==60&&n.activePokemonView(A).attachedEnergyIds().size()==(move?0:3)
                &&n.benchPokemonView(A).getFirst().attachedEnergyIds().size()==(move?3:0),"Hydro Reflect optional redistribution");
        }
    }
    static void legend(){
        var top=DATA.pokemon("me5-5c_en_016").orElseThrow();var bottom=DATA.pokemon("me5-5c_en_017").orElseThrow();
        bottom.attacks().forEach(AttackProgramRules::validate);
        for(var id:List.of("me5-5c_en_016","me5-5c_en_017")) {
            check(!DB.find(id).orElseThrow().basicPokemon(),"LEGEND accepted as opening Basic");
            check(AiSupport.matchProblems(List.of(new CardInstance(new UUID(0,1),A,id)),List.of(),DB,DATA).isEmpty(),"AI rejected "+id);
        }
        var c=new GeneratedRuleBatch28Test.Config();c.restoredProfiles=Map.of("evolved",top,"new",bottom);
        var m=GeneratedRuleBatch28Test.fixture(c);
        var upper=GeneratedRuleBatch28Test.hand(m,A,"evolved");var lower=GeneratedRuleBatch28Test.hand(m,A,"new");
        check(!m.canPlayLegendPair(A,upper,upper),"Two identical halves permitted");
        var count=m.benchPokemonView(A).size();m.playLegendPair(A,upper.instanceId(),lower.instanceId());
        check(m.benchPokemonView(A).size()==count+1 && m.privateView(A).hand().stream().noneMatch(x->x.equals(upper)||x.equals(lower)),"Half pair duplicated");
        var pair=m.benchPokemonView(A).getLast();
        check(pair.hitPoints()==150,"Combined HP");
        m.knockOutPokemonByEffect(A,A,pair.pokemonId());
        check(m.privateView(A).discard().containsAll(List.of(upper,lower)) && UnrestrictedAttackPrizeTest.take(m,B)==2,"LEGEND disposal or prize count");
        for(boolean lethal:List.of(false,true)) {
            var cfg=new GeneratedRuleBatch28Test.Config();cfg.energyType=EnergyType.DARKNESS;
            cfg.defenderHp=lethal?100:120;cfg.attack=bottom.attacks().getFirst();
            var n=GeneratedRuleBatch28Test.fixture(cfg);
            var energy=GeneratedRuleBatch28Test.hand(n,B,"energy");
            n.attachEnergyByEffect(A,B,EffectSourceZone.HAND,energy.instanceId(),B,active(n,B));
            pay(n,4);n.attack(A,cfg.attack.id());settle(n);
            check(n.privateView(A).lostZone().size()==2,"Lost Crisis energy payment");
            check(n.privateView(B).lostZone().contains(energy)==lethal && n.privateView(B).lostZone().size()==(lethal?2:0),"Lost Crisis knockout replacement");
        }
    }
    static void metadata(){crobat();scizor();delcatty();celebi();metagross();darkTyranitar();lugia();charizard();uxie();gengar();palkia();legend();for(String id:IDS){
        var d=DB.find(id).orElseThrow();var p=DATA.pokemon(id).orElseThrow();
        check(d.effectSupport()==EffectSupport.SUPPORTED,"Unsupported printing "+id);
            p.attacks().forEach(AttackProgramRules::validate);p.abilities().forEach(a->{if(a.triggered())TriggeredAbilityRules.validate(a);else ActivatedAbilityRules.validate(a);});
        var deck=List.of(new CardInstance(new UUID(0,1),A,id));check(AiSupport.matchProblems(deck,deck,DB,DATA).isEmpty(),"AI rejected "+id);
    }
        check(DATA.pokemon(IDS.get(0)).orElseThrow().hitPoints()==40,"Pikachu HP");
        check(DATA.pokemon(IDS.get(1)).orElseThrow().resistanceAmount()==30,"Jigglypuff resistance");
        check(DATA.pokemon(IDS.get(2)).orElseThrow().retreatCost()==0,"Sneasel retreat");
        var sol=DATA.pokemon(IDS.get(3)).orElseThrow();check(sol.hitPoints()==250&&sol.prizeCards()==2&&sol.evolvesFromName().equals("Cosmoem"),"Solgaleo printing/evolution");
        var mew=DATA.pokemon(IDS.get(4)).orElseThrow();check(mew.hitPoints()==310&&mew.prizeCards()==3&&mew.evolvesFromName().equals("Mew V"),"Mew printing/evolution");
        var gardevoir=DATA.pokemon(IDS.get(5)).orElseThrow();check(gardevoir.hitPoints()==210&&gardevoir.prizeCards()==2&&gardevoir.printedRules()==PokemonPrintedRules.EVOLUTION_ENDS_TURN,"Legacy Mega printing rule");
    }
    static void pikachu(){var observed=new HashSet<Integer>();for(int skip=0;skip<32&&observed.size()<2;skip++){
        var m=game(IDS.get(0),1);GeneratedRuleBatch8Test.reject(()->m.attack(A,"thunder-jolt"));pay(m,2);
        for(int i=0;i<skip;i++)m.flipCoinsByEffect(A,1);int start=m.randomTranscript().size();m.attack(A,"thunder-jolt");settle(m);
        var flips=m.randomTranscript().subList(start,m.randomTranscript().size()).stream().filter(e->e.operation().startsWith("effect-coin:")).toList();
        check(flips.size()==1,"Pikachu must flip once");int result=flips.getFirst().result();observed.add(result);
        check(m.activePokemonView(B).damage()==30&&m.activePokemonView(A).damage()==(result==1?10:0),"Thunder Jolt heads/tails result");
    }check(observed.size()==2,"Both coin outcomes required");}
    static void jigglypuff(){
        var healed=game(IDS.get(1),0);pay(healed,1);
        for(UUID player:List.of(A,B)){healed.placeDamageCountersByEffect(A,player,active(healed,player),3);healed.placeDamageCountersByEffect(A,player,healed.benchPokemonView(player).getFirst().pokemonId(),2);}
        healed.attack(A,"group-therapy");settle(healed);
        for(UUID player:List.of(A,B))check(healed.activePokemonView(player).damage()==20&&healed.benchPokemonView(player).getFirst().damage()==10,"Group Therapy must heal both fields");
        for(boolean damaged:List.of(false,true)){
            var m=game(IDS.get(1),1);pay(m,2);if(damaged)m.placeDamageCountersByEffect(A,B,active(m,B),1);
            m.attack(A,"pulled-punch");check(m.lastAttack().finalDamage()==(damaged?10:40),"Pulled Punch condition changed after damage");
        }
    }
    static void sneasel(){for(int benchSize:List.of(1,3,5)){
        var m=game(IDS.get(2),1);pay(m,2);
        while(m.benchPokemonView(A).size()<benchSize){var card=m.privateView(A).hand().stream().filter(c->m.cardDefinition(c.definitionId()).basicPokemon()).findFirst().orElseThrow();m.playBasicPokemonToBench(A,card.instanceId());}
        int start=m.randomTranscript().size();m.attack(A,"beat-up");settle(m);
        var coins=m.randomTranscript().subList(start,m.randomTranscript().size()).stream().filter(e->e.operation().startsWith("attack-effect-coin:")).toList();
        check(coins.size()==benchSize+1,"Beat Up omitted Active or cached Bench count");
        check(m.lastAttack().finalDamage()==20*coins.stream().filter(e->e.result()==0).count(),"Beat Up damage must count heads");
    }}
    static void solgaleo(){
        var move=game(IDS.get(3),0);UUID host=active(move,A),next=move.benchPokemonView(A).getFirst().pokemonId();
        move.useAbility(A,host,"ultra-road");var prompt=move.effectPokemonPrompt(A);
        move.chooseEffectPokemon(A,prompt.resolutionId(),prompt.step(),next);settle(move);
        check(active(move,A).equals(next)&&!move.canUseAbility(A,host,"ultra-road"),"Ultra Road switch/quota");
        var strike=game(IDS.get(3),0);pay(strike,3);strike.attack(A,"sunsteel-strike");settle(strike);
        check(strike.lastAttack().finalDamage()==230&&strike.activePokemonView(A).attachedEnergyIds().isEmpty(),"Sunsteel Strike damage/discard");
        for(var level:AiDifficulty.values()){
            var burst=game(IDS.get(3),1);pay(burst,1);int deck=burst.privateView(A).deck().size();burst.attack(A,"sol-burst-gx");
            AiCardOperationTest.settle(MatchSession.multiplayer(burst,A,B),level);
            int attached=burst.activePokemonView(A).attachedEnergyIds().size()+burst.benchPokemonView(A).stream().mapToInt(p->p.attachedEnergyIds().size()).sum();
            check(attached>=1&&attached<=6&&burst.privateView(A).deck().size()==deck-(attached-1),"Sol Burst Energy distribution "+level);
            burst.endTurn(B);GeneratedRuleBatch8Test.reject(()->burst.attack(A,"sol-burst-gx"));
        }
    }
    static void mew(){for(var family:List.of(PokemonFamily.FUSION_STRIKE,PokemonFamily.TERA,PokemonFamily.V)){
        var profile=DATA.pokemon(IDS.get(4)).orElseThrow();var copy=profile.attacks().getFirst();
        var hit=CopyAttackTest.selected(",\"triggers\":[{\"trigger\":\"AFTER_ATTACK\",\"effects\":[{\"type\":\"damage_counter\",\"target\":\"SELF\",\"amount\":2}]}]");
        var c=new GeneratedRuleBatch28Test.Config();c.attack=copy;c.ownFamilies=Set.of(family);c.defenderFamilies=Set.of(PokemonFamily.FUSION_STRIKE);
        c.ownTypes=Set.of(EnergyType.PSYCHIC);c.energyType=EnergyType.PSYCHIC;c.defenderAttack=hit;c.weakness=true;c.defenderWeakness=EnergyType.PSYCHIC;
        c.restoredProfiles=Map.of("source",new PokemonProfile(300,0,null,null,0,null,0,1,List.of(hit),List.of(),EnergyType.FIRE));
        var m=GeneratedRuleBatch28Test.fixture(c);var source=GeneratedRuleBatch28Test.hand(m,A,"source");m.playBasicPokemonToBench(A,source.instanceId());
        UUID provider=m.benchPokemonView(A).stream().filter(p->p.topCardId().equals("source")).findFirst().orElseThrow().pokemonId();
        var options=m.copyAttackOptions(A,copy.id());
        check(options.isEmpty()==(family!=PokemonFamily.FUSION_STRIKE),"Mew accepted a non-Fusion Strike Bench provider");
        pay(m,1);var before=m.clientView(A);var rng=m.randomTranscript();
        GeneratedRuleBatch8Test.reject(()->m.attack(A,copy.id()));
        check(before.equals(m.clientView(A))&&rng.equals(m.randomTranscript()),"Unpaid Mew changed state");pay(m,1);
        if(family!=PokemonFamily.FUSION_STRIKE){before=m.clientView(A);GeneratedRuleBatch8Test.reject(()->m.attack(A,copy.id()));check(before.equals(m.clientView(A))&&m.currentPlayer().equals(A),"Empty source pool fabricated attack");continue;}
        check(options.stream().allMatch(o->o.owner().equals(A)&&m.benchPokemonView(A).stream().anyMatch(p->p.pokemonId().equals(o.pokemonId()))),"Mew exposed a source outside own Bench");
        var selectable=options.stream().filter(o->o.effectiveAttack()!=null).toList();
        check(selectable.size()==1&&selectable.getFirst().pokemonId().equals(provider),"Mew selectable source must be own eligible Bench only");
        var option=selectable.getFirst();before=m.clientView(A);rng=m.randomTranscript();
        for(var disabled:options.stream().filter(o->o.effectiveAttack()==null).toList())GeneratedRuleBatch8Test.reject(()->m.copyAttackWithEnergyDiscards(A,copy.id(),disabled.pokemonId(),disabled.entrySequence(),disabled.attackId(),List.of(),List.of()));
        for(UUID forged:List.of(active(m,A),active(m,B)))GeneratedRuleBatch8Test.reject(()->m.copyAttackWithEnergyDiscards(A,copy.id(),forged,option.entrySequence(),hit.id(),List.of(),List.of()));
        GeneratedRuleBatch8Test.reject(()->m.copyAttackWithEnergyDiscards(A,copy.id(),provider,option.entrySequence()+1,hit.id(),List.of(),List.of()));
        check(before.equals(m.clientView(A))&&rng.equals(m.randomTranscript()),"Forged Mew source changed state");
        var session=MatchSession.multiplayer(m,A,B);var view=session.view(A,A);var action=view.options().stream().filter(o->o.labelZh().contains("交错汇流")&&o.labelZh().contains(hit.nameZh())).findFirst().orElseThrow();
        GeneratedRuleBatch8Test.reject(()->session.submit(B,A,view.revision(),action.index()));session.submit(A,A,view.revision(),action.index());settle(m);
        check(m.activePokemonView(B).damage()==80&&m.activePokemonView(A).damage()==20,"Mew copied provider type or resolved SELF on provider");
        check(m.benchPokemonView(A).stream().filter(p->p.pokemonId().equals(provider)).findFirst().orElseThrow().damage()==0&&m.currentPlayer().equals(B),"Provider damaged or turn unfinished");
        GeneratedRuleBatch8Test.reject(()->session.submit(A,A,view.revision(),action.index()));
    }}
    static void gardevoir(){for(int units:List.of(1,2))for(int benched:List.of(0,1,2)){
        var p=DATA.pokemon(IDS.get(5)).orElseThrow();var c=new GeneratedRuleBatch28Test.Config();c.attack=p.attacks().getFirst();
        c.ownTypes=Set.of(EnergyType.FAIRY);c.energyType=EnergyType.FAIRY;if(units==2)c.specialEnergy=EnergyProfile.fixed(EnergyType.FAIRY,2);
        var m=GeneratedRuleBatch28Test.fixture(c);GeneratedRuleBatch8Test.reject(()->m.attack(A,"brilliant-arrow"));pay(m,3);
        for(UUID owner:List.of(A,B))for(int i=0;i<(owner.equals(A)?benched:3);i++){
            var hand=m.privateView(owner).hand().stream().filter(e->e.definitionId().equals("energy")).findFirst();
            var energy=hand.orElseGet(()->m.privateView(owner).deck().stream().filter(e->e.definitionId().equals("energy")).findFirst().orElseThrow());
            m.attachEnergyByEffect(A,owner,hand.isPresent()?EffectSourceZone.HAND:EffectSourceZone.DECK,energy.instanceId(),owner,m.benchPokemonView(owner).getFirst().pokemonId());
        }
        m.attack(A,"brilliant-arrow");check(m.lastAttack().finalDamage()==30*units*(3+benched),"Brilliant Arrow counted cards/opponent Energy or omitted own Bench");
    }
        var p=DATA.pokemon(IDS.get(5)).orElseThrow();var c=new GeneratedRuleBatch28Test.Config();c.ownName="Gardevoir-EX";
        c.restoredProfiles=Map.of("evolved",p,p.evolvesFromDefinitionId(),DATA.pokemon(p.evolvesFromDefinitionId()).orElseThrow());
        var m=GeneratedRuleBatch28Test.fixture(c);m.evolve(A,active(m,A),GeneratedRuleBatch28Test.hand(m,A,"evolved").instanceId());
        check(m.currentPlayer().equals(B)&&m.activePokemonView(A).topCardId().equals("evolved"),"Printed Mega evolution must end owner's turn");
    }
    static void rayquaza(){
        var p=DATA.pokemon("me5-5c_en_019").orElseThrow();
        for(int branch:List.of(0,1))for(boolean onlySpecial:List.of(false,true)){
            var m=GeneratedRuleBatch49Test.fixture(p.attacks().get(1));
            GeneratedRuleBatch8Test.reject(()->m.attack(A,"dragon-burst"));
            var cards=onlySpecial?GeneratedRuleBatch49Test.attach(m,"double"):GeneratedRuleBatch49Test.attach(m,"fire","fire","lightning","double");
            m.attack(A,"dragon-burst");var q=m.effectChoicePrompt(A);
            GeneratedRuleBatch8Test.reject(()->m.chooseEffectOption(B,q.resolutionId(),q.step(),branch));
            m.chooseEffectOption(A,q.resolutionId(),q.step(),branch);settle(m);
            int count=onlySpecial?0:branch==0?2:1;
            check(m.lastAttack().finalDamage()==60*count,"Dragon Burst must discard ALL of one Basic type, not any number or Special units");
            check(m.activePokemonView(A).attachedEnergyIds().size()==cards.size()-count&&m.activePokemonView(A).attachedEnergyIds().contains(cards.getLast().instanceId()),"Dragon Burst discarded Special or other-type Energy");
            GeneratedRuleBatch8Test.reject(()->m.chooseEffectOption(A,q.resolutionId(),q.step(),branch));
        }
        for(boolean special:List.of(false,true))for(int size:List.of(1,2,3)){
            var c=new GeneratedRuleBatch28Test.Config();c.attack=p.attacks().getFirst();if(special)c.specialEnergy=AiCardOperationTest.rainbow();
            var m=GeneratedRuleBatch28Test.fixture(c);pay(m,1);
            var top=PokemonWindowEntryTest.window(m,A,List.of("energy","trainer","energy").subList(0,size),true);
            int before=m.activePokemonView(A).attachedEnergyIds().size();m.attack(A,"celestial-roar");settle(m);
            check(m.privateView(A).deck().isEmpty()&&m.activePokemonView(A).attachedEnergyIds().size()==before+top.stream().filter(e->e.definitionId().equals("energy")).count(),"Celestial Roar omitted Energy or looked beyond short deck");
            for(var card:top)check(card.definitionId().equals("energy")?m.activePokemonView(A).attachedEnergyIds().contains(card.instanceId()):m.privateView(A).discard().contains(card),"Celestial Roar wrong destination");
        }
        for(var level:AiDifficulty.values()){
            var m=GeneratedRuleBatch49Test.fixture(p.attacks().get(1));GeneratedRuleBatch49Test.attach(m,"fire","fire","lightning","double");m.attack(A,"dragon-burst");
            AiCardOperationTest.settle(MatchSession.multiplayer(m,A,B),level);
            check(m.currentPlayer().equals(B)&&Set.of(60,120).contains(m.lastAttack().finalDamage()),"AI failed Dragon Burst choice "+level);
        }
    }
    static void zacian(){
        var p=DATA.pokemon("me5-5c_en_026").orElseThrow();
        for(boolean bench:List.of(false,true))for(boolean special:List.of(false,true))for(int count:List.of(0,1,2)){
            var c=new GeneratedRuleBatch28Test.Config();c.ownAbility=p.abilities().getFirst();c.source=c.ownAbility;c.energyType=EnergyType.METAL;if(special)c.specialEnergy=EnergyProfile.fixed(EnergyType.METAL,2);
            var m=GeneratedRuleBatch28Test.fixture(c);UUID host=active(m,A);
            if(bench){var card=GeneratedRuleBatch28Test.hand(m,A,"source");m.playBasicPokemonToBench(A,card.instanceId());host=m.benchPokemonView(A).stream().filter(v->v.topCardId().equals("source")).findFirst().orElseThrow().pokemonId();}
            var top=PokemonWindowEntryTest.window(m,A,List.of("energy","trainer","energy"),false);var deck=m.privateView(A).deck();int hand=m.privateView(A).hand().size();
            m.useAbility(A,host,"intrepid-sword");var q=m.effectCardPrompt(A);PokemonWindowEntryTest.privateTo(m,A,top);
            check(new HashSet<>(q.inspectedCards()).equals(new HashSet<>(top))&&q.candidates().size()==(special?0:2),"Intrepid Sword hid unselectable cards or accepted Special Metal");
            GeneratedRuleBatch8Test.reject(()->m.submitEffectCards(A,q.resolutionId(),q.step(),List.of(top.get(1).instanceId())));
            GeneratedRuleBatch8Test.reject(()->m.submitEffectCards(A,q.resolutionId(),q.step(),List.of(deck.getFirst().instanceId())));
            var selected=special?List.<CardInstance>of():top.stream().filter(e->e.definitionId().equals("energy")).limit(count).toList();
            m.submitEffectCards(A,q.resolutionId(),q.step(),selected.stream().map(CardInstance::instanceId).toList());settle(m);
            var view=bench?m.benchPokemonView(A).stream().filter(v->v.topCardId().equals("source")).findFirst().orElseThrow():m.activePokemonView(A);
            check(view.attachedEnergyIds().size()==selected.size()&&m.privateView(A).hand().size()==hand+3-selected.size(),"Intrepid Sword wrong self attachment or hand remainder");
            check(m.privateView(A).deck().equals(deck.subList(0,deck.size()-3))&&m.currentPlayer().equals(B),"Intrepid Sword shuffled unseen cards or failed to end turn");
            GeneratedRuleBatch8Test.reject(()->m.submitEffectCards(A,q.resolutionId(),q.step(),List.of()));
        }
        for(int size:List.of(0,1,2)){
            var m=game("me5-5c_en_026",0);var top=PokemonWindowEntryTest.window(m,A,Collections.nCopies(size,"trainer"),true);int hand=m.privateView(A).hand().size();
            if(size==0){GeneratedRuleBatch8Test.reject(()->m.useAbility(A,active(m,A),"intrepid-sword"));continue;}
            m.useAbility(A,active(m,A),"intrepid-sword");var q=m.effectCardPrompt(A);m.submitEffectCards(A,q.resolutionId(),q.step(),List.of());settle(m);
            check(m.privateView(A).hand().size()==hand+size&&m.privateView(A).deck().isEmpty()&&m.currentPlayer().equals(B),"Short Intrepid Sword window failed");
        }
        var attack=game("me5-5c_en_026",0);pay(attack,3);attack.attack(A,"brave-blade");settle(attack);attack.endTurn(B);
        GeneratedRuleBatch8Test.reject(()->attack.attack(A,"brave-blade"));attack.endTurn(A);attack.endTurn(B);attack.attack(A,"brave-blade");settle(attack);
        check(attack.activePokemonView(B).damage()==460,"Brave Blade lock never expired or damage repeated");
    }
}

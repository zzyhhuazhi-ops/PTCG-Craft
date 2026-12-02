import dev.hua.ptcglive.engine.field.SpecialCondition;
import dev.hua.ptcglive.engine.field.EnergyType;
import dev.hua.ptcglive.view.MatchPresentation.Kind;
import java.util.List;

/** Both confirmed Confusion results, from attack declaration to public feedback. */
public final class ConfusionPresentationTest {
    public static void main(String[] args) {
        confirmedOutcomes(3);
        confirmedOutcomes(5);
    }
    private static void confirmedOutcomes(int counters) {
        var attack=AttackSelfDamageCalculationTest.attack("native",0,EnergyType.COLORLESS,"");
        var a=CopyAttackTest.A;
        var b=CopyAttackTest.B;
        boolean heads=false,tails=false;
        for(int seed=0;seed<32&&!(heads&&tails);seed++){
            var game=CopyAttackTest.fixture(attack,List.of(attack),attack,EnergyType.COLORLESS,seed);
            game.applySpecialConditionByEffect(a,a,SpecialCondition.CONFUSED,counters);
            if(counters!=3&&!game.replayTranscript().getLast().operation().contains("混乱判定失败时放 "+counters))
                throw new AssertionError("Incorrect timing in public-facing replay");
            game.enablePublicEvents();
            long before=game.publicEvents().stream().mapToLong(e->e.sequence()).max().orElse(0);
            game.attack(a,attack.id());
            var events=game.publicEvents().stream().filter(e->e.sequence()>before).map(e->e.cue()).toList();
            var coins=events.stream().filter(e->e.kind()==Kind.COIN&&e.text().startsWith("硬币·混乱")).toList();
            if(coins.size()!=1)throw new AssertionError(events);
            boolean success=coins.getFirst().text().endsWith("正面");
            if(success&&heads||!success&&tails)continue;
            var damage=events.stream().filter(e->e.kind()==Kind.DAMAGE).toList();
            if(damage.size()!=1||!damage.getFirst().seat().equals(success?b:a)
                    ||damage.getFirst().amount()!=(success?40:counters*10)||events.indexOf(coins.getFirst())>=events.indexOf(damage.getFirst()))
                throw new AssertionError(events);
            if(game.activePokemonView(a).damage()!=(success?0:counters*10)||game.activePokemonView(b).damage()!=(success?40:0)
                    ||!game.activePokemonView(a).conditions().contains(SpecialCondition.CONFUSED))throw new AssertionError(events);
            if(!success&&!damage.getFirst().text().equals("混乱伤害"))throw new AssertionError(events);
            var actions=events.stream().filter(e->e.kind()==Kind.ATTACK).toList();
            if(actions.size()!=1||actions.getFirst().text().endsWith("攻击失败")==success)throw new AssertionError(events);
            System.out.println((success?"heads ":"tails ")+events.stream().map(e->e.kind()+" "+e.text()+" "+e.amount()).toList());
            if(success)heads=true;else tails=true;
        }
        if(!(heads&&tails))throw new AssertionError("missing Confusion coin branch");
    }
}

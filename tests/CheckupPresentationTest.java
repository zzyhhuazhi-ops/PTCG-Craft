import dev.hua.ptcglive.engine.field.EnergyType;
import dev.hua.ptcglive.engine.field.SpecialCondition;
import dev.hua.ptcglive.view.MatchPresentation.Kind;
import java.util.List;
import java.util.Set;

/** Exercise the public Checkup sequence and compare it to the field after settlement. */
public final class CheckupPresentationTest {
    public static void main(String[] args) {
        separateTargets(false);
        separateTargets(true);
        for (var owner : List.of(CopyAttackTest.A, CopyAttackTest.B)) {
            var other = owner.equals(CopyAttackTest.A) ? CopyAttackTest.B : CopyAttackTest.A;
            var attack = AttackSelfDamageCalculationTest.attack("native", 0, EnergyType.COLORLESS, "");
            boolean heads = false, tails = false;
            for (int seed = 0; seed < 32 && !(heads && tails); seed++) {
                var game = CopyAttackTest.fixture(attack, List.of(attack), attack, EnergyType.COLORLESS, seed);
                if (owner.equals(CopyAttackTest.B)) game.endTurn(other);
                var id = game.activePokemonView(owner).pokemonId();
                game.placeDamageCountersByEffect(owner, owner, id, 2);
                game.applySpecialConditionByEffect(owner, owner, SpecialCondition.POISONED);
                game.applySpecialConditionByEffect(owner, owner, SpecialCondition.BURNED);
                var unaffected = game.activePokemonView(other);
                game.enablePublicEvents();
                long before = game.publicEvents().stream().mapToLong(e -> e.sequence()).max().orElse(0);
                game.endTurn(owner);
                var cues = game.publicEvents().stream().filter(e -> e.sequence() > before).map(e -> e.cue()).toList();
                var damage = cues.stream().filter(c -> c.kind() == Kind.DAMAGE).toList();
                var coins = cues.stream().filter(c -> c.kind() == Kind.COIN).toList();
                if (cues.isEmpty() || cues.getFirst().kind() != Kind.CHECKUP || cues.getLast().kind() != Kind.TURN
                        || !other.equals(cues.getLast().seat()) || cues.get(cues.size()-2).kind() != Kind.DRAW)
                    throw new AssertionError(cues);
                if (damage.size() != 2 || coins.size() != 1
                        || damage.stream().anyMatch(c -> !id.equals(c.pokemon()) || !owner.equals(c.seat()))
                        || !damage.getFirst().text().equals("中毒伤害") || damage.getFirst().amount() != 10
                        || !damage.getLast().text().equals("灼伤伤害") || damage.getLast().amount() != 20
                        || cues.indexOf(damage.getLast()) >= cues.indexOf(coins.getFirst()))
                    throw new AssertionError(cues);
                var coin = coins.getFirst();
                boolean recovered = coin.text().equals("硬币·灼伤恢复：正面");
                if (!recovered && !coin.text().equals("硬币·灼伤恢复：反面")) throw new AssertionError(coin);
                var clear = cues.stream().filter(c -> c.kind() == Kind.STATUS && c.text().equals("灼伤·解除")).toList();
                if (clear.size() != (recovered ? 1 : 0) || recovered && (!id.equals(clear.getFirst().pokemon())
                        || cues.indexOf(clear.getFirst()) <= cues.indexOf(coin))) throw new AssertionError(cues);
                var target = game.activePokemonView(owner);
                var expected = recovered ? Set.of(SpecialCondition.POISONED) : Set.of(SpecialCondition.POISONED, SpecialCondition.BURNED);
                if (target.damage() != 50 || !Set.copyOf(target.conditions()).equals(expected) || !unaffected.equals(game.activePokemonView(other)))
                    throw new AssertionError(target);
                if (recovered && !heads || !recovered && !tails)
                    System.out.println(owner + " " + cues.stream().map(c -> c.kind()+"/"+c.text()).toList());
                if (recovered) heads = true; else tails = true;
            }
            if (!(heads && tails)) throw new AssertionError("Missing Burn recovery outcome");
        }
        System.out.println("CheckupPresentationTest passed");
    }

    private static void separateTargets(boolean applyConditions) {
        var attack = AttackSelfDamageCalculationTest.attack("native", 0, EnergyType.COLORLESS, "");
        var game = CopyAttackTest.fixture(attack, List.of(attack), attack, EnergyType.COLORLESS, 0);
        var first = CopyAttackTest.A;
        var second = CopyAttackTest.B;
        if (applyConditions) {
            game.applySpecialConditionByEffect(first, first, SpecialCondition.POISONED);
            game.applySpecialConditionByEffect(first, second, SpecialCondition.BURNED);
        }
        game.enablePublicEvents();
        long before = game.publicEvents().stream().mapToLong(e -> e.sequence()).max().orElse(0);
        game.endTurn(first);
        var cues = game.publicEvents().stream().filter(e -> e.sequence() > before).map(e -> e.cue()).toList();
        var damage = cues.stream().filter(c -> c.kind() == Kind.DAMAGE).toList();
        if (game.activePokemonView(first).damage() != (applyConditions ? 10 : 0)
                || game.activePokemonView(second).damage() != (applyConditions ? 20 : 0)
                || damage.size() != (applyConditions ? 2 : 0)
                || cues.stream().filter(c -> c.kind() == Kind.COIN).count() != (applyConditions ? 1 : 0))
            throw new AssertionError(cues);
        for (var cue : damage) {
            var owner = cue.amount() == 10 ? first : second;
            if (!owner.equals(cue.seat()) || !game.activePokemonView(owner).pokemonId().equals(cue.pokemon()))
                throw new AssertionError(damage);
        }
    }
}

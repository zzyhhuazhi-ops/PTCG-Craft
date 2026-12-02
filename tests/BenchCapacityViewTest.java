import com.google.gson.Gson;
import dev.hua.ptcglive.engine.*;
import dev.hua.ptcglive.rules.PokemonFamily;
import java.util.*;

/** Public capacity must follow the real stadium and Tera state, not the occupied count. */
public final class BenchCapacityViewTest {
    static final UUID A=GeneratedRuleBatch8Test.A,B=GeneratedRuleBatch8Test.B;
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void capacity(ServerMatch match,int own,int other){
        for(UUID viewer:Arrays.asList(A,B,null))for(var player:match.clientView(viewer).players())
            check(player.benchCapacity()==(player.id().equals(A)?own:other),"Wrong public Bench capacity");
    }
    public static void main(String[] args){
        NonPokemonBatch43Test.areaZero();
        for(String stadium:NonPokemonBatch43Test.AREAS){
            var config=new GeneratedRuleBatch28Test.Config();
            config.trainer=NonPokemonBatch43Test.profile(stadium);
            config.ownEvolutionFamilies=Set.of(PokemonFamily.TERA);
            var match=GeneratedRuleBatch28Test.fixture(config);
            capacity(match,5,5);
            match.playTrainer(A,NonPokemonBatch43Test.card(match,A,"trainer").instanceId(),null);
            capacity(match,5,5);
            UUID active=match.activePokemonView(A).pokemonId();
            match.evolve(A,active,NonPokemonBatch43Test.card(match,A,"evolved").instanceId());
            capacity(match,8,5);
            var gson=new Gson();var wire=gson.toJsonTree(match.clientView(A));
            var roundTrip=gson.fromJson(wire,MatchClientView.class);
            check(roundTrip.players().getFirst().benchCapacity()==8,"Capacity lost on wire");
            for(var player:wire.getAsJsonObject().getAsJsonArray("players"))player.getAsJsonObject().remove("benchCapacity");
            check(gson.fromJson(wire,MatchClientView.class).players().stream().allMatch(p->p.benchCapacity()==5),"Old snapshot fallback failed");
            while(match.benchPokemonView(A).size()<8){
                if(match.privateView(A).hand().stream().noneMatch(c->c.definitionId().equals("attacker")))match.drawCardsByEffect(A,A,3);
                match.playBasicPokemonToBench(A,NonPokemonBatch43Test.card(match,A,"attacker").instanceId());
            }
            int prizes=match.privateView(B).prizes().size();
            match.devolvePokemonToHandByEffect(A,A,active);
            capacity(match,5,5);
            check(match.benchPokemonView(A).size()==8,"Overflow cards disappeared before choice");
            for(int i=0;i<3;i++){
                var prompt=match.toolOverflowPrompt();
                check(prompt!=null&&prompt.bench()&&prompt.owner().equals(A)&&prompt.capacity()==5,"Missing Tera-loss discard choice");
                match.discardOverflowTool(A,prompt.id(),prompt.tools().getFirst().instanceId());
            }
            check(match.benchPokemonView(A).size()==5&&match.privateView(B).prizes().size()==prizes,"Overflow changed prizes or left excess cards");
            match.discardStadiumByEffect(A);capacity(match,5,5);
        }
        System.out.println("BenchCapacityViewTest passed: per-side 5/8, Tera loss, stadium departure, overflow choices, no prizes, wire round-trip and old snapshots");
    }
}

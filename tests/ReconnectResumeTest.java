import dev.hua.ptcglive.engine.ServerRandom;
import dev.hua.ptcglive.rules.*;
import dev.hua.ptcglive.table.*;
import java.time.*;
import java.util.*;

/** Server-only regression coverage for volatile, same-UUID reconnect recovery. */
public final class ReconnectResumeTest {
    private static final String RULE="standard-international-2026";
    private static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
    private static void rejects(Runnable action){try{action.run();throw new AssertionError("expected rejection");}catch(IllegalStateException expected){}}
    private static final class Time extends Clock {
        long now=1_000_000L;
        @Override public ZoneId getZone(){return ZoneOffset.UTC;}
        @Override public Clock withZone(ZoneId zone){return this;}
        @Override public Instant instant(){return Instant.ofEpochMilli(now);}
        @Override public long millis(){return now;}
    }
    private static DeckBox box(CardBoxService boxes,UUID owner,String name){
        var box=boxes.create(owner,name,RULE);
        for(int i=0;i<60;i++)boxes.put(owner,box.id(),boxes.mint(owner,i<4?"fixture-basic-h":"fixture-energy-h").instanceId());
        return box;
    }
    public static void main(String[] args){
        var time=new Time();var boxes=new CardBoxService(time);
        var tables=CardTableManager.restore(BundledRules.loadRulesets(),boxes,BundledRules.loadCardDefinitions(),BundledCombatData.load(),
            ()->new ServerRandom(41),time,new CardTableManager.Snapshot(List.of(),List.of(),List.of()));
        UUID first=UUID.randomUUID(),second=UUID.randomUUID();
        var firstBox=box(boxes,first,"重连甲");var secondBox=box(boxes,second,"重连乙");
        var table=new CardTableKey("minecraft:overworld",4082);tables.open(table,first,RULE);tables.join(table,second);
        tables.selectBox(table,first,firstBox.id());tables.selectBox(table,second,secondBox.id());tables.setReady(table,first,true);tables.setReady(table,second,true);
        UUID match=tables.start(table,first).id();long revision=tables.matchView(match,first,first).revision();
        UUID actor=List.of(first,second).stream().filter(seat->tables.matchView(match,seat,seat).options().stream()
            .anyMatch(o->!o.labelZh().contains("认输"))).findFirst().orElseThrow();
        int action=tables.matchView(match,actor,actor).options().stream().filter(o->!o.labelZh().contains("认输"))
            .findFirst().orElseThrow().index();

        check(tables.suspendForReconnect(second).equals(List.of(match)),"active physical match was not held");
        check(tables.reconnectPaused(match)&&tables.hasMatch(match),"hold changed live match availability");
        check(boxes.isLocked(first,firstBox.id())&&boxes.isLocked(second,secondBox.id()),"hold released card boxes");
        rejects(()->tables.submit(match,actor,actor,revision,action));
        check(tables.matchView(match,first,first).revision()==revision,"hold changed authoritative revision");
        check(tables.resumeForReconnect(second).equals(List.of(match))&&!tables.reconnectPaused(match),"same UUID did not resume held match");
        check(tables.matchView(match,second,second).revision()==revision,"resume rebuilt or advanced live state");

        var secondHand=tables.matchView(match,second,second).game().hand();
        check(tables.suspendForReconnect(first).equals(List.of(match)),"first seat hold missing");
        check(tables.suspendForReconnect(second).equals(List.of(match)),"second seat hold missing");
        check(tables.resumeForReconnect(new UUID(1,2)).isEmpty()&&tables.reconnectPaused(match),"unrelated player resumed a held match");
        check(tables.resumeForReconnect(first).equals(List.of(match))&&tables.reconnectPaused(match),"first return unlocked an absent opponent");
        check(tables.resumeForReconnect(first).isEmpty()&&tables.reconnectPaused(match),"duplicate return released the other seat");
        rejects(()->tables.submit(match,first,first,revision,0));
        time.now+=89_999L;
        check(tables.expireReconnects().isEmpty()&&tables.resumeForReconnect(second).equals(List.of(match)),"last valid millisecond lost the match");
        check(!tables.reconnectPaused(match)&&tables.matchView(match,second,second).game().hand().equals(secondHand),"resume changed the second seat's hand");
        tables.submit(match,actor,actor,revision,action);
        rejects(()->tables.submit(match,actor,actor,revision,action));
        check(tables.matchView(match,actor,actor).revision()==revision+1,"first resumed action failed to advance exactly once");
        check(tables.suspendForReconnect(second).equals(List.of(match)),"second hold missing");time.now+=90_000L;
        check(tables.resumeForReconnect(second).isEmpty(),"return at the expiry boundary revived a match");
        check(tables.expireReconnects().equals(List.of(match)),"expired hold did not end exactly its match");
        check(!tables.hasMatch(match)&&!boxes.isLocked(first,firstBox.id())&&!boxes.isLocked(second,secondBox.id()),"expiry retained live state or locks");
        check(tables.recoveryHistoryFor(first).size()==1&&tables.completedHistoryFor(first).isEmpty(),"timeout fabricated a completed result");
        check(tables.expireReconnects().isEmpty()&&tables.recoveryHistoryFor(first).size()==1,"duplicate expiry recorded a second outcome");
        System.out.println("ReconnectResumeTest passed: hold, input lock, same-UUID resume, timeout cleanup and no fabricated winner");
    }
}

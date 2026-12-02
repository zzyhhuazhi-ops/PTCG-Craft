package dev.hua.ptcglive.client;

import java.util.HashMap;
import java.util.Map;

/** Cosmetic target opacity only. Never supplies legal targets or blocks input. */
final class CardFocusAnimation {
    private static final double DURATION_SECONDS=.12;
    private static final class State {
        double phase;
        int color;
        boolean marked;
        boolean created=true;
    }
    private final Map<String,State> states=new HashMap<>();
    private long updated;
    private double step;
    void begin(long now){
        step=updated==0?0:Math.max(0,(now-updated)/1e9)/DURATION_SECONDS;
        updated=now;
        for(var state:states.values())state.marked=false;
    }
    void mark(String key,int color){
        var state=states.get(key);
        if(state==null){state=new State();states.put(key,state);}
        state.marked=true;state.color=color;
    }
    void end(){
        for(var it=states.values().iterator();it.hasNext();){
            var state=it.next();
            if(state.created)state.created=false;
            else state.phase=Math.clamp(state.phase+(state.marked?step:-step),0,1);
            if(!state.marked&&state.phase==0)it.remove();
        }
    }
    double opacity(String key,double fallback){
        var state=states.get(key);
        return state==null?fallback:state.phase*state.phase*(3-2*state.phase);
    }
    int color(String key,int fallback){var state=states.get(key);return state==null?fallback:state.color;}
}

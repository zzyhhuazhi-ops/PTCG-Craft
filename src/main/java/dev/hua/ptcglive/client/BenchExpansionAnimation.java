package dev.hua.ptcglive.client;

/** Live's short tray reflow after the causative card lands; no authoritative state changes. */
final class BenchExpansionAnimation {
    // 60 FPS reference: first changed tray at frame 10, settled at frame 14 (about 67–100 ms).
    static final long DURATION_NS=100_000_000L;
    private final double[] from=new double[2],target=new double[2];
    private final long[] started=new long[2];
    void reset(int own,int opponent){
        from[0]=target[0]=own;from[1]=target[1]=opponent;started[0]=started[1]=0;
    }
    void update(int own,int opponent,long now,long begin){
        for(int side=0;side<2;side++){
            int next=side==0?own:opponent;
            if(target[side]==next)continue; // Duplicate snapshots cannot restart the animation.
            from[side]=sample(side==1,now);target[side]=next;started[side]=Math.max(now,begin);
        }
    }
    double sample(boolean opponent,long now){
        int side=opponent?1:0;
        double p=Math.clamp((now-started[side])/(double)DURATION_NS,0,1);
        p=1-Math.pow(1-p,3);
        return from[side]+(target[side]-from[side])*p;
    }
    boolean locked(long now){
        for(int side=0;side<2;side++)if(from[side]!=target[side]&&now<started[side]+DURATION_NS)return true;
        return false;
    }
}

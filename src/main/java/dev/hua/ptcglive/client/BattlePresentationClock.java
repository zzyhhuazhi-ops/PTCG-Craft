package dev.hua.ptcglive.client;

/** Local animation time only. Server deadlines and intent timestamps never use this clock. */
final class BattlePresentationClock {
    private final java.util.function.LongSupplier source;
    private long real,shown,committedUntil;
    private record RateChange(long at,int rate){}
    private final java.util.ArrayDeque<RateChange> changes=new java.util.ArrayDeque<>();
    private int speed=1;
    private final long[] frameIntervals=new long[8];
    private long lastFrame;
    private int frameIndex,frameCount;
    BattlePresentationClock(){this(System::nanoTime);}
    BattlePresentationClock(java.util.function.LongSupplier source){this.source=source;real=source.getAsLong();shown=real;}
    long now(){
        long next=Math.max(real,source.getAsLong());
        while(!changes.isEmpty()&&changes.getFirst().at()<=next){
            var change=changes.removeFirst();
            shown+=(change.at()-real)*speed;real=change.at();speed=change.rate();
        }
        shown+=(next-real)*speed;real=next;return shown;
    }
    long realAt(long target){
        if(changes.isEmpty())return real+(target-shown)/speed;
        long wall=real,position=shown;int rate=speed;
        for(var change:changes){
            long contact=position+(change.at()-wall)*rate;
            if(target<=contact)break;
            wall=change.at();position=contact;rate=change.rate();
        }
        return wall+(target-position)/rate;
    }
    long realNow(){now();return real;}
    long beginFrame(){
        long position=now();
        if(lastFrame!=0 && real>lastFrame){
            frameIntervals[frameIndex]=real-lastFrame;
            frameIndex=(frameIndex+1)%frameIntervals.length;
            frameCount=Math.min(frameCount+1,frameIntervals.length);
        }
        lastFrame=real;
        return position;
    }
    long contactFrameAdjustment(long wallTarget){
        long ahead=wallTarget-lastFrame;
        if(frameCount!=frameIntervals.length||ahead<=0||ahead>160_000_000L)return 0;
        long sum=0,lo=Long.MAX_VALUE,hi=0;
        for(long dt:frameIntervals){sum+=dt;lo=Math.min(lo,dt);hi=Math.max(hi,dt);}
        long period=sum/frameIntervals.length;
        if(period<4_000_000L||period>36_000_000L||hi-lo>period/6)return 0;
        // The renderer first samples a contact on the following frame. Only
        // compensate its phase relative to the mean half-frame wait.
        long untilFrame=Math.floorMod(-ahead,period);
        return Math.clamp(untilFrame-period/2,-5_000_000L,5_000_000L);
    }
    void commitSound(long target){committedUntil=Math.max(committedUntil,target);}
    void releaseSounds(){now();speed=requestedSpeed();changes.clear();committedUntil=real;}
    boolean fast(){return speed>1;}
    int speed(){return speed;}
    int requestedSpeed(){return changes.isEmpty()?speed:changes.getLast().rate();}
    void toggle(){
        now();
        int next=switch(requestedSpeed()){case 1->2;case 2->4;default->1;};
        if(committedUntil<=real){speed=next;return;}
        // A source already sent to the device cannot follow a new rate retroactively.
        if(!changes.isEmpty()&&changes.getLast().at()==committedUntil)changes.removeLast();
        if(next!=requestedSpeed())changes.addLast(new RateChange(committedUntil,next));
    }
}

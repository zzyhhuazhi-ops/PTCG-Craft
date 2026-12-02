package dev.hua.ptcglive.client;

import java.util.Map;

/** Real-time equivalence, target handoff, cancellation and bounded retained state. */
public final class CardFocusAnimationTest {
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    private static int retained(CardFocusAnimation animation)throws Exception{
        var f=CardFocusAnimation.class.getDeclaredField("states");f.setAccessible(true);return ((Map<?,?>)f.get(animation)).size();
    }
    public static void main(String[] args)throws Exception{
        for(int fps:new int[]{30,60,120}){
            var a=new CardFocusAnimation();long start=1_000_000_000L;
            a.begin(start);a.mark("target",0xFFFFFFFF);a.end();check(a.opacity("target",0)==0,"No initial flash");
            double previous=0;
            for(int frame=1;frame<=fps;frame++){
                long elapsed=Math.round(frame*1e9/fps);a.begin(start+elapsed);a.mark("target",0xFFFFFFFF);a.end();
                double value=a.opacity("target",0);check(value>=previous&&value<=1,"Monotonic entrance");
                if(elapsed>=120_000_000L)check(value==1,"Entrance duration is independent of FPS");previous=value;
            }
            for(int frame=1;frame<=fps;frame++){
                long elapsed=Math.round(frame*1e9/fps);a.begin(start+1_000_000_000L+elapsed);a.end();
                double value=a.opacity("target",0);check(value<=previous&&value>=0,"Monotonic exit");
                if(elapsed>=120_000_000L)check(value==0,"Exit duration is independent of FPS");previous=value;
            }
            check(retained(a)==0,"Completed effects are released");
        }
        var a=new CardFocusAnimation();long time=1_000_000_000L;
        a.begin(time);a.mark("old",123);a.end();a.begin(time+=60_000_000L);a.mark("old",123);a.end();
        double midpoint=a.opacity("old",0);check(midpoint>0&&midpoint<1,"Partial entrance");
        a.begin(time);a.mark("new",456);a.end();check(a.opacity("old",0)==midpoint,"Handoff must not snap old target");
        a.begin(time+=30_000_000L);a.mark("new",456);a.end();
        check(a.opacity("old",0)<midpoint&&a.opacity("new",0)>0,"Independent crossfade");
        check(a.color("old",0)==123&&a.color("new",0)==456,"Color retained through fade");
        double fading=a.opacity("old",0);a.begin(time);a.mark("old",123);a.end();
        check(a.opacity("old",0)==fading,"Re-entry starts at current opacity");
        for(int i=0;i<1000;i++){
            a.begin(time+=200_000_000L);a.mark("card-"+i,789);a.end();
            check(retained(a)<=1,"Old card identities must not accumulate");
            check(a.opacity("card-"+i,0)==0,"New target after a long frame must not flash at full opacity");
        }
        a.begin(time+200_000_000L);a.end();check(retained(a)==0,"All temporary state released");
        System.out.println("CardFocusAnimation: 30/60/120 FPS, interruption, independent handoff and 1000-card cleanup passed");
    }
}

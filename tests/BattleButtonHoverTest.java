package dev.hua.ptcglive.client;

/** A hover may reverse before settling; tooltip dwell must restart after leaving. */
public final class BattleButtonHoverTest {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args){
        for(int fps:new int[]{30,60,120}){
            var press=new BattleMotion.ButtonPress();long tap=2_000_000_000L;
            check(press.sample(tap)==0,"No idle acknowledgement");press.press(tap);
            check(press.sample(tap)==1,"Immediate visual acknowledgement");double last=1;
            for(int frame=1;frame<=fps;frame++){
                double value=press.sample(tap+Math.round(frame*1e9/fps));
                check(value>=0&&value<=last,"Press must decay at "+fps);last=value;
            }
            check(last==0,"No lingering press glow");
            press.press(tap+1_000_000_000L);
            check(press.sample(tap+1_000_000_000L)==1,"A later press restarts feedback");
            var hover=new BattleMotion.ButtonHover();long begin=2_000_000_000L;
            check(hover.sample(true,begin)==0,"Focus must not snap on entry after a long idle");
            double previous=0;
            for(int frame=1;frame<=fps;frame++){
                long now=begin+Math.round(frame*1e9/fps);double p=hover.sample(true,now);
                check(p>=previous&&p<=1,"Monotonic bounded hover at "+fps);previous=p;
            }
            check(previous==1,"Focus must finish at every frame rate");
            check(hover.tooltipReady(begin+1_000_000_000L),"Settled uninterrupted focus should reveal its tooltip");
            check(hover.sample(false,begin+1_000_000_000L)==1,"Exit must begin from the current focus");
            check(!hover.tooltipReady(begin+1_000_000_001L),"Leaving must cancel tooltip dwell immediately");
            double leaving=hover.sample(false,begin+1_060_000_000L);
            check(leaving>0&&leaving<1,"Exit must visibly fade");
            check(hover.sample(true,begin+1_060_000_000L)==leaving,"Re-entry must preserve the partial fade");
            check(!hover.tooltipReady(begin+1_500_000_000L),"Re-entry must restart tooltip dwell");
            check(hover.tooltipReady(begin+1_620_000_000L),"New uninterrupted dwell should eventually show tooltip");
        }
        System.out.println("BattleButtonHover: 30/60/120FPS, idle entry, exit/re-entry continuity and tooltip dwell passed");
    }
}

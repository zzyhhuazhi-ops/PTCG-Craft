package dev.hua.ptcglive.client;

/** Entrance staging, exact action gate, interrupted return and frame-rate independence. */
public final class CardInspectionMotionTest {
    private static void check(boolean ok,String reason){if(!ok)throw new AssertionError(reason);}
    public static void main(String[] args){
        check(CardInspectionMotion.cardOpening(0)==0,"Card starts on its source");
        check(CardInspectionMotion.controlsOpening(159.9)==0,"Controls must wait for the lift");
        check(CardInspectionMotion.cardOpening(160)>0,"Card precedes controls");
        check(CardInspectionMotion.cardOpening(260)==1,"Card reaches destination");
        check(CardInspectionMotion.controlsOpening(260)<1&&!CardInspectionMotion.ready(260),"Card settling must not unlock incomplete controls");
        check(!CardInspectionMotion.ready(299.999)&&CardInspectionMotion.ready(300),"Exact animation completion gate");
        check(CardInspectionMotion.controlsOpening(300)==1,"Controls settled at unlock");
        for(int fps:new int[]{30,60,120}){
            double oldCard=0,oldControls=0;
            for(int frame=0;frame<=fps;frame++){
                double ms=frame*1000./fps,card=CardInspectionMotion.cardOpening(ms),controls=CardInspectionMotion.controlsOpening(ms);
                check(card>=oldCard&&controls>=oldControls&&card<=1&&controls<=1,"Monotonic entrance at "+fps);
                if(CardInspectionMotion.ready(ms))check(card==1&&controls==1,"No premature unlock at "+fps);
                oldCard=card;oldControls=controls;
            }
            for(double age:new double[]{0,40,160,220,320}){
                double from=CardInspectionMotion.cardOpening(age),fromControls=CardInspectionMotion.controlsOpening(age);
                check(CardInspectionMotion.cardClosing(from,0)==from&&CardInspectionMotion.controlsClosing(fromControls,0)==fromControls,"No jump when closing early");
                oldCard=from;oldControls=fromControls;
                for(int frame=0;frame<=fps;frame++){
                    double ms=frame*1000./fps,card=CardInspectionMotion.cardClosing(from,ms),controls=CardInspectionMotion.controlsClosing(fromControls,ms);
                    check(card<=oldCard&&controls<=oldControls&&card>=0&&controls>=0,"Monotonic interrupted return");
                    if(ms>=110)check(controls==0,"Controls do not trail returning card");
                    if(ms>=180)check(card==0,"Card returned at every frame rate");
                    oldCard=card;oldControls=controls;
                }
            }
        }
        System.out.println("CardInspectionMotion: staged controls, 300ms action gate, interrupted return and 30/60/120 FPS passed");
    }
}

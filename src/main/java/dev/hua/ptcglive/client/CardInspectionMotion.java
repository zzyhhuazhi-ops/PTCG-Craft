package dev.hua.ptcglive.client;

/** The card lifts first; contextual controls settle before they become actionable. */
final class CardInspectionMotion {
    static final double READY_MS=300;
    private CardInspectionMotion(){}
    private static double unit(double x){return Math.clamp(x,0,1);}
    private static double out(double x){return 1-Math.pow(1-unit(x),4);}
    private static double smooth(double x){x=unit(x);return x*x*x*(x*(x*6-15)+10);}
    static double cardOpening(double ms){return out(ms/260);}
    static double controlsOpening(double ms){return out((ms-160)/140);}
    static double cardClosing(double from,double ms){return from*(1-smooth(ms/180));}
    static double controlsClosing(double from,double ms){return from*(1-smooth(ms/110));}
    static boolean ready(double ms){return ms>=READY_MS;}
}

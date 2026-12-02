package dev.hua.ptcglive.client;

/**
 * Shared Live table geometry. Landscape uses full card faces, left-filled Bench trays,
 * smaller far-side regions and a cropped resting hand that lifts fully into view.
 * Rendering, hit rays, drop regions and effect endpoints consume these same rectangles.
 */
public record PtcgLiveTableLayout(int screenWidth, int screenHeight, int ui, int margin, int pad, int gap,
                                  int benchWidth, int benchHeight, int activeWidth, int activeHeight,
                                  int slotGap, int prizeFan, int trayX, int trayWidth,
                                  int opponentBenchY, int opponentActiveY, int ownActiveY, int ownBenchY, int centerY, int handY,
                                  int activeX, int prizeX, int lostX, int deckX, int discardX,
                                  int rightColumnX, int rightColumnWidth, int stadiumX, int stadiumY,
                                  int promptX, int promptRight, int ownBenchSlots, int opponentBenchSlots,
                                  double ownBenchPresentation, double opponentBenchPresentation) {
    public record Rect(int x, int y, int width, int height) {
        public int right() { return x + width; }
        public int bottom() { return y + height; }
        public boolean contains(double px, double py) { return px >= x && px < x + width && py >= y && py < y + height; }
        public boolean overlaps(Rect other) {
            return x < other.right() && other.x < right() && y < other.bottom() && other.y < bottom();
        }
    }

    private static final int MAX_BENCH_HEIGHT = 112, MIN_BENCH_HEIGHT = 24;

    public static PtcgLiveTableLayout forScreen(int width, int height) {
        return forScreen(width,height,5,5);
    }
    public static PtcgLiveTableLayout forScreen(int width,int height,int ownSlots,int opponentSlots) {
        if(width<320||height<240)throw new IllegalArgumentException("界面尺寸过小，无法布置对局桌");
        if(width>=height)return live(width,height,ownSlots,opponentSlots);
        int margin = 3, pad = 3;
        int gap = clamp(Math.min(height / 54, width / 64), 5, 10), center = clamp(height / 45, 6, 14), rightColumn = clamp(width / 11, 44, 88);
        for (int bench = Math.min(MAX_BENCH_HEIGHT, height / 4); bench >= MIN_BENCH_HEIGHT; bench--) {
            int active = round(bench * 1.25), benchWidth = round(bench * PtcgLiveTheme.CARD_ASPECT), activeWidth = round(active * PtcgLiveTheme.CARD_ASPECT);
            int ui = bench >= 72 ? 2 : 1;
            int handGap = 6 + 10 * ui;
            int total = margin + 2 * (bench + 2 * pad) + 2 * active + 2 * gap + center
                + handGap + active + margin;
            int slotGap = clamp(benchWidth / 12, 2, 6), trayWidth = 5 * benchWidth + 4 * slotGap + 2 * pad;
            int fan = clamp(benchWidth / 6, 3, 8), prizeWidth = benchWidth + 5 * fan, pilesWidth = 2 * benchWidth + slotGap;
            int side = width / 2 - trayWidth / 2 - gap;
            int leftNeed = prizeWidth + 2 * pad + gap + benchWidth + pad, rightNeed = pilesWidth + pad + gap + rightColumn;
            if (total > height || side < Math.max(leftNeed, rightNeed) + margin) continue;
            int extra = height - total; center += extra;
            int opponentBench = margin + pad, opponentActive = margin + bench + 2 * pad + gap;
            int ownActive = opponentActive + active + center, centerY = opponentActive + active + center / 2;
            int ownBench = ownActive + active + gap + pad, hand = ownBench + bench + pad + handGap;
            int trayX = width / 2 - trayWidth / 2, activeX = width / 2 - activeWidth / 2;
            int prizeX = trayX - gap - prizeWidth, lostX = prizeX - pad - gap - pad - benchWidth;
            int deckX = trayX + trayWidth + gap, discardX = deckX + benchWidth + slotGap;
            int rightX = width - margin - rightColumn;
            int stadiumX = activeX - 3 * gap - benchWidth, stadiumY = centerY - bench / 2;
            return new PtcgLiveTableLayout(width, height, ui, margin, pad, gap, benchWidth, bench, activeWidth, active,
                slotGap, fan, trayX, trayWidth, opponentBench, opponentActive, ownActive, ownBench, centerY, hand,
                activeX, prizeX, lostX, deckX, discardX, rightX, rightColumn, stadiumX, stadiumY,
                activeX + activeWidth + 3 * gap, rightX - gap,ownSlots,opponentSlots,ownSlots,opponentSlots);
        }
        throw new IllegalArgumentException("界面尺寸过小，无法布置对局桌");
    }

    /** One proportional Live composition for every landscape window, rather than enlarged legacy presets. */
    private static PtcgLiveTableLayout live(int width,int height,int ownSlots,int opponentSlots){
        double scale=Math.min(width/1655.,height/1023.);
        int pad=Math.max(2,round(10*scale)),gap=Math.max(3,round(18*scale));
        int bw=Math.max(18,round(136*scale)),bh=round(bw/.82);
        int ah=Math.max(30,round(210*scale)),aw=round(185*scale);
        int slotGap=Math.max(2,round(18*scale)),tw=5*bw+4*slotGap+2*pad,tx=(width-tw)/2;
        int fan=Math.max(2,round(25*scale)),prize=Math.max(pad+2,round(40*scale));
        int deck=width-prize-2*bw-slotGap,discard=deck+bw+slotGap;
        int far=round(height*.035),near=round(height*.703),fa=round(height*.192),na=round(height*.44);
        int center=(fa+ah+na)/2,ax=(width-aw)/2,right=Math.max(40,round(86*scale));
        int ui=scale>=1.6?2:1,stadium=round(width*.305);
        return new PtcgLiveTableLayout(width,height,ui,Math.max(3,round(9*scale)),pad,gap,bw,bh,aw,ah,
            slotGap,fan,tx,tw,far,fa,na,near,center,round(height*.90),
            ax,prize,round(width*.21),deck,discard,width-right-4,right,stadium,round(height*.345),
            ax+aw+gap*3,width-right-gap*2,ownSlots,opponentSlots,ownSlots,opponentSlots);
    }
    /** One sampled geometry for drawing, picking and effect endpoints during Bench reflow. */
    public PtcgLiveTableLayout withBenchPresentation(double own,double opponent){
        return new PtcgLiveTableLayout(screenWidth,screenHeight,ui,margin,pad,gap,benchWidth,benchHeight,
            activeWidth,activeHeight,slotGap,prizeFan,trayX,trayWidth,opponentBenchY,opponentActiveY,
            ownActiveY,ownBenchY,centerY,handY,activeX,prizeX,lostX,deckX,discardX,rightColumnX,
            rightColumnWidth,stadiumX,stadiumY,promptX,promptRight,ownBenchSlots,opponentBenchSlots,own,opponent);
    }
    private double benchPresentation(boolean opponent){return opponent?opponentBenchPresentation:ownBenchPresentation;}
    public boolean live(){return screenWidth>=screenHeight;}
    /** Saved field animations follow their original slot when the window changes size. */
    Rect resizedField(Rect field,int width,int height){
        if(width==screenWidth&&height==screenHeight)return field;
        var next=forScreen(width,height,ownBenchSlots,opponentBenchSlots)
            .withBenchPresentation(ownBenchPresentation,opponentBenchPresentation);
        for(boolean opponent:new boolean[]{false,true}){
            if(field.equals(activeCard(opponent)))return next.activeCard(opponent);
            int slots=benchCapacity(opponent);
            for(int i=0;i<slots;i++)if(field.equals(benchSlot(i,slots,opponent)))return next.benchSlot(i,slots,opponent);
        }
        // Non-field rectangles retain their normalized screen position.
        return new Rect(round(field.x()*width/(double)screenWidth),round(field.y()*height/(double)screenHeight),
            Math.max(1,round(field.width()*width/(double)screenWidth)),Math.max(1,round(field.height()*height/(double)screenHeight)));
    }
    public int benchDisplayHeight(){return benchHeight;}
    /** Far-side trays and full card faces share the same perspective scale. */
    private Rect far(Rect r,boolean opponent){
        if(!live()||!opponent)return r;
        return new Rect(round(screenWidth*.5+(r.x()-screenWidth*.5)*.84),r.y(),
            Math.max(1,round(r.width()*.84)),Math.max(1,round(r.height()*.76)));
    }
    private Rect farPile(Rect r,boolean opponent,boolean card){
        if(live()&&benchPresentation(opponent)>5){
            // Expand the Bench at normal card size; only the side piles yield space.
            int expandedWidth=presentedBenchWidth(benchPresentation(opponent));
            double room=(screenWidth-expandedWidth)/2.-margin-3*pad-gap;
            double scale=Math.min(1,Math.max(.35,room/(2*benchWidth+slotGap+2*pad)));
            double anchor=r.x()<screenWidth/2?prizeX:screenWidth-prizeX;
            r=new Rect(round(anchor+(r.x()-anchor)*scale),r.y(),
                Math.max(1,round(r.width()*scale)),Math.max(1,round(r.height()*scale)));
        }
        if(!live()||!opponent)return r;
        return new Rect(round(screenWidth*.5+(r.x()-screenWidth*.5)*.90),r.y(),
            Math.max(1,round(r.width()*(card?.84:.90))),Math.max(1,round(r.height()*.76)));
    }
    public int pileY(boolean opponent){return live()?round(screenHeight*(opponent?.035:.69)):benchY(opponent);}
    public Rect pileSlot(int x,boolean opponent){
        if(live()&&x==lostX){int w=round(benchWidth*.60);return new Rect(x,round(screenHeight*(opponent?.28:.53)),w,round(w*.64));}
        return farPile(new Rect(x,pileY(opponent),benchWidth,benchHeight),opponent,true);
    }
    public Rect activeCard(boolean opponent){
        if(!live()||!opponent)return new Rect(activeX,activeY(opponent),activeWidth,activeHeight);
        int w=round(activeWidth*.91),h=round(activeHeight*.87);
        return new Rect((screenWidth-w)/2,opponentActiveY,w,h);
    }

    /** 第 index 个备战格（0–4）的左边。 */
    public int benchX(int index) { return trayX + pad + index * (benchWidth + slotGap); }
    /** Shared geometry for expanded/restricted Bench cards, empty slots and drop rays. */
    public Rect benchSlot(int index,int slots,boolean opponent) {
        if(slots<1||index<0||index>=slots)throw new IllegalArgumentException("Invalid Bench slot");
        double shown=live()&&slots==benchCapacity(opponent)?benchPresentation(opponent):slots;
        int from=(int)Math.floor(shown),to=(int)Math.ceil(shown);
        return mix(benchSlotAt(index,from,opponent),benchSlotAt(index,to,opponent),shown-from);
    }
    private Rect benchSlotAt(int index,int slots,boolean opponent){
        var tray=rawBenchTray(opponent,benchRowWidth(slots));
        int inner=tray.width()-2*pad,gap=Math.min(slotGap,Math.max(1,inner/(slots*20)));
        int w=Math.min(live()&&opponent?round(benchWidth*.84):benchWidth,Math.max(1,(inner-(slots-1)*gap)/slots));
        int h=Math.min(tray.height()-2*pad,Math.max(1,round(w/(live()?.82:PtcgLiveTheme.CARD_ASPECT))));
        int used=slots*w+(slots-1)*gap;
        int start=live()?tray.x()+pad:tray.x()+pad+(inner-used)/2;
        return new Rect(start+index*(w+gap),tray.y()+pad,w,h);
    }
    public int benchY(boolean opponent) { return opponent ? opponentBenchY : ownBenchY; }
    public Rect benchCard(int index,int capacity,int occupied,boolean opponent){
        return benchSlot(index,capacity,opponent);
    }
    public int activeY(boolean opponent) { return opponent ? opponentActiveY : ownActiveY; }
    public int prizeWidth() { return benchWidth + 5 * prizeFan; }
    /** Resting hand is clipped by the bottom edge; hover lifts its complete face into view. */
    public int handPeek() { return screenHeight - handY; }
    public int handCardHeight(){return live()?round(activeWidth/PtcgLiveTheme.CARD_ASPECT):activeHeight;}
    public int handRaisedY() { return live()?Math.min(handY-Math.max(2,activeHeight/8),screenHeight-handCardHeight()-margin):handY-2; }
    public int handHintY() { return handY - 10 * ui; }

    /** Keep the cursor at the card centre, including at screen edges; never shift the drop anchor. */
    public Rect draggedCard(double mouseX, double mouseY, int width, int height) {
        return new Rect((int) Math.round(mouseX - width / 2.0),
            (int) Math.round(mouseY - height / 2.0), width, height);
    }

    /** 一行手牌：最多与卡同宽加 3 像素间距，放不下时互相压住，左右让出右侧栏的宽度。 */
    public record HandRow(int start, int spacing) {
        public int x(int index) { return start + index * spacing; }
    }
    public HandRow handRow(int count) {
        int room = screenWidth - 2 * (rightColumnWidth + margin + gap);
        int spacing = count <= 1 ? 0 : Math.max(2, Math.min(activeWidth + 3, (room - activeWidth) / (count - 1)));
        int span = activeWidth + Math.max(0, count - 1) * spacing;
        return new HandRow(screenWidth / 2 - span / 2, spacing);
    }
    public Rect handSlot(int index,int count,boolean raised){
        int x=handRow(count).x(index),y=raised?handRaisedY():handY;

        return new Rect(x,y,activeWidth,handCardHeight());
    }
    public double handRotation(Rect r){
        return 0;
    }
    public boolean handContains(Rect r,double x,double y){
        double a=Math.toRadians(-handRotation(r)),dx=x-r.x()-r.width()/2.,dy=y-r.y()-r.height()/2.;
        double px=dx*Math.cos(a)-dy*Math.sin(a),py=dx*Math.sin(a)+dy*Math.cos(a);
        return Math.abs(px)<r.width()/2.&&Math.abs(py)<r.height()/2.;
    }

    // ---- 托盘（卡位外面那一圈深色底）----
    public int benchCapacity(boolean opponent){return opponent?opponentBenchSlots:ownBenchSlots;}
    private int benchRowWidth(int slots){
        return live()&&slots>5?slots*benchWidth+(slots-1)*Math.min(slotGap,Math.max(1,benchWidth/12))+2*pad:trayWidth;
    }
    public Rect benchTray(boolean opponent){return benchTray(opponent,benchCapacity(opponent));}
    private Rect benchTray(boolean opponent,int slots){
        int width=live()&&slots==benchCapacity(opponent)?presentedBenchWidth(benchPresentation(opponent)):benchRowWidth(slots);
        return rawBenchTray(opponent,width);
    }
    private int presentedBenchWidth(double slots){
        int from=(int)Math.floor(slots),to=(int)Math.ceil(slots);
        return round(benchRowWidth(from)+(benchRowWidth(to)-benchRowWidth(from))*(slots-from));
    }
    private Rect rawBenchTray(boolean opponent,int width){
        return far(new Rect((screenWidth-width)/2,benchY(opponent)-pad,width,benchDisplayHeight()+2*pad),opponent);
    }
    private static Rect mix(Rect a,Rect b,double p){
        return new Rect(round(a.x()+(b.x()-a.x())*p),round(a.y()+(b.y()-a.y())*p),
            round(a.width()+(b.width()-a.width())*p),round(a.height()+(b.height()-a.height())*p));
    }
    public Rect activeSlot(boolean opponent) { var r=activeCard(opponent); return new Rect(r.x()-2,r.y()-2,r.width()+4,r.height()+4); }
    public Rect prizeTray(boolean opponent) { return farPile(new Rect(prizeX - pad, pileY(opponent) - pad, prizeWidth() + 2 * pad, benchHeight + 2 * pad),opponent,false); }
    public Rect lostTray(boolean opponent) { var r=pileSlot(lostX,opponent);return new Rect(r.x()-pad,r.y()-pad,r.width()+2*pad,r.height()+2*pad); }
    public Rect pileTray(boolean opponent) {
        return farPile(new Rect(deckX - pad, pileY(opponent) - pad, 2 * benchWidth + slotGap + 2 * pad, benchHeight + 2 * pad),opponent,false);
    }
    public Rect stadiumCard(){return new Rect(stadiumX,stadiumY,live()?round(benchWidth*.85):benchWidth,live()?round(benchHeight*.85):benchHeight);}
    public Rect stadiumSlot() { var r=stadiumCard(); return new Rect(r.x()-2,r.y()-2,r.width()+4,r.height()+4); }

    // ---- 中间带：头像、提示、弹层 ----
    /** 头像栏：头像、名字、回合标记、GX/VSTAR 标记，对方再多一行手牌数。 */
    public Rect avatar(boolean opponent) {
        if(live())return new Rect(margin+2,activeY(opponent)+(opponent?3:2)*ui,80*ui,16*ui);
        int x = margin + 2, width = Math.min(stadiumX - gap - x, 70 * ui);
        int height = (16 + 4 + 11 + 6 + (opponent ? 10 : 0)) * ui;
        int y = opponent ? opponentActiveY : ownActiveY + activeHeight - height;
        return new Rect(x, y, width, height);
    }
    public Rect prompt() { return new Rect(promptX, opponentActiveY, promptRight - promptX, ownActiveY + activeHeight - opponentActiveY); }
    /** 中间弹层：检索选牌、公开展示、超量工具、查看弃牌／放逐区。盖住中间带，不盖双方备战区和手牌。 */
    public Rect overlay() {
        int x = avatar(true).right() + gap;
        return new Rect(x, opponentActiveY - 4, promptRight - x, ownActiveY + activeHeight + 4 - (opponentActiveY - 4));
    }
    /** 中间对战区：无目标训练家（含场地）拖到这里使用。 */
    public Rect arena() {
        int x = (live()?round(screenWidth*.095):lostX) - pad, right = discardX + benchWidth + pad;
        return new Rect(x, opponentActiveY - 6, right - x, ownActiveY + activeHeight + 6 - (opponentActiveY - 6));
    }
    /** The Live shader clips the whole mat; the smaller drop zone would cut off its side wings. */
    public Rect turnMatBounds() {
        return live()?new Rect(0,0,screenWidth,screenHeight):arena();
    }

    // ---- 右侧栏 ----
    public int buttonHeight() { return 16 * ui; }
    public Rect resultSheet() {
        int w=Math.min(256*ui,screenWidth-24*ui),h=Math.min(196*ui,screenHeight-24*ui);
        return new Rect((screenWidth-w)/2,(screenHeight-h)/2,w,h);
    }
    public Rect menuButton() { return live()?new Rect(screenWidth-margin-18*ui,margin,18*ui,18*ui):new Rect(rightColumnX, margin, rightColumnWidth, buttonHeight()); }
    public Rect switchButton() { return new Rect(rightColumnX, margin + buttonHeight() + 3 * ui, rightColumnWidth, buttonHeight()); }
    public Rect endTurn() {
        int height = clamp(activeHeight * 6 / 10, 28, 40) * ui;
        return new Rect(rightColumnX, centerY - height / 2, rightColumnWidth, height);
    }

    /** 伤害指示物：放在提示区左上角（提示文字接在它下面，按钮在提示区底部），拖到高亮宝可梦上；不盖任何卡。 */
    public record CounterTray(int x, int y, int size) { }
    public CounterTray counterTray() {
        return new CounterTray(promptX, opponentActiveY, 18 * ui);
    }

    private static int round(double value) { return (int) Math.floor(value + 0.5); }
    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }
}

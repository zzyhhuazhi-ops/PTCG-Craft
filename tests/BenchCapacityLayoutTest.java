package dev.hua.ptcglive.client;

public final class BenchCapacityLayoutTest {
    public static void main(String[] args){
        for(int[] size:new int[][]{{320,240},{480,270},{640,360},{960,540},{1280,720},{1920,1080},{480,720}}){
            var ordinary=PtcgLiveTableLayout.forScreen(size[0],size[1]);
            for(boolean far:new boolean[]{false,true})for(int slots:new int[]{3,5,6,7,8}){
                var layout=PtcgLiveTableLayout.forScreen(size[0],size[1],far?5:slots,far?slots:5);
                var tray=layout.benchTray(far);
                if(!layout.benchTray(!far).equals(ordinary.benchTray(!far)))throw new AssertionError("Other seat resized");
                for(int i=0;i<slots;i++){
                    var card=layout.benchSlot(i,slots,far);
                    if(card.x()<tray.x()||card.right()>tray.right()||card.y()<tray.y()||card.bottom()>tray.bottom())throw new AssertionError("Bench escapes tray");
                    var normalFace=ordinary.benchSlot(0,5,far);
                    double aspect=layout.live()?normalFace.width()/(double)normalFace.height():PtcgLiveTheme.CARD_ASPECT;
                    if(card.height()<=card.width()||Math.abs(card.height()-card.width()/aspect)>1.5)
                        throw new AssertionError("Bench resize distorted the card: "+card);
                    for(int j=0;j<i;j++)if(card.overlaps(layout.benchSlot(j,slots,far)))throw new AssertionError("Expanded cards overlap");
                    if(slots==5&&!card.equals(ordinary.benchSlot(i,5,far)))throw new AssertionError("Ordinary Bench moved");
                }
            }
        }
        System.out.println("BenchCapacityLayoutTest passed: 3-8 slots per seat, six landscape sizes and one portrait size, stable opposite tray and card aspect");
    }
}

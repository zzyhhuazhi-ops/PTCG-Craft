package dev.hua.ptcglive.client;
import dev.hua.ptcglive.client.PtcgLiveTableLayout.Rect;

/** Window-adaptive camera framing, not a change to the monitor resolution or game rules. */
enum BattleTablePreset {
    // Retained IDs keep existing preview/replay inputs readable; all use the replacement composition.
    B("Live",62,1.8,0), C("Live",62,1.8,0), D("Live",62,1.8,0);
    final String label;final double pitch,aspect,fill;
    BattleTablePreset(String label,double pitch,double aspect,double fill){this.label=label;this.pitch=pitch;this.aspect=aspect;this.fill=fill;}
    BattleTablePreset next(){return values()[(ordinal()+1)%values().length];}
    PocketTableCamera.Settings settings(){return PocketTableCamera.Settings.defaults().pitch(pitch).aspect(aspect);}
    Rect viewport(PtcgLiveTableLayout l){
        if(l.live())return new Rect(0,0,l.screenWidth(),l.screenHeight());
        int right=this==B||l.screenHeight()>l.screenWidth()?l.rightColumnX():l.screenWidth();
        int left=l.screenWidth()<500?Math.min(l.avatar(true).right(),l.screenWidth()/6):8;
        return new Rect(left,8,right-left-8,Math.max(40,l.handHintY()-16));
    }
}

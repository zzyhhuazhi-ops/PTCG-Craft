package dev.hua.ptcglive.mixin;

import dev.hua.ptcglive.client.TimedBattleSound;
import net.minecraft.client.sound.Source;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Source.class)
abstract class BattleSoundSourceMixin implements TimedBattleSound.SourceTiming {
    @Shadow @Final private int pointer;
    @Unique private TimedBattleSound ptcglive$cue;
    public void ptcglive$setCue(TimedBattleSound cue){ptcglive$cue=cue;}
    @Inject(method="play",at=@At("HEAD"),cancellable=true)
    private void ptcglive$startCue(CallbackInfo ci){
        var cue=ptcglive$cue;ptcglive$cue=null;
        if(cue!=null&&cue.start((Source)(Object)this,pointer))ci.cancel();
    }
}

package dev.hua.ptcglive.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.hua.ptcglive.client.TimedBattleSound;
import java.util.function.Consumer;
import net.minecraft.client.sound.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(SoundSystem.class)
abstract class BattleSoundSystemMixin {
    @ModifyArg(method="play(Lnet/minecraft/client/sound/SoundInstance;)V",at=@At(value="INVOKE",
        target="Lnet/minecraft/client/sound/Channel$SourceManager;run(Ljava/util/function/Consumer;)V",ordinal=0),index=0)
    private Consumer<Source> ptcglive$prepareCue(Consumer<Source> setup,@Local(argsOnly=true) SoundInstance sound){
        if(!(sound instanceof TimedBattleSound timed))return setup;
        return source->{setup.accept(source);((TimedBattleSound.SourceTiming)source).ptcglive$setCue(timed);};
    }
}

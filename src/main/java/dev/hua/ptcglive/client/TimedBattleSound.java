package dev.hua.ptcglive.client;

import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.Source;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import org.lwjgl.openal.*;

/** A confirmed cue on Minecraft's normal master channel with a device-clock start. */
public final class TimedBattleSound extends PositionedSoundInstance {
    public interface SourceTiming { void ptcglive$setCue(TimedBattleSound sound); }
    private long outputTime;
    TimedBattleSound(Identifier id,float volume,long outputTime){
        super(id,SoundCategory.MASTER,volume,1f,SoundInstance.createRandom(),false,0,
            SoundInstance.AttenuationType.NONE,0,0,0,true);
        this.outputTime=outputTime;
    }
    static boolean supported(){
        try{return AL.getCapabilities().AL_SOFT_source_start_delay;}
        catch(RuntimeException|LinkageError unavailable){return false;}
    }
    synchronized void cancel(){outputTime=Long.MIN_VALUE;}
    public synchronized boolean start(Source owner,int source){
        if(outputTime==Long.MIN_VALUE){
            // Stopping an AL_INITIAL source leaves it initial. Close the unused
            // Minecraft source so its channel can retire it on the next tick.
            owner.close();
            return true;
        }
        if(outputTime==0)return false;
        try{
            long context=ALC10.alcGetCurrentContext();
            if(context==0||!supported())return false;
            long device=ALC10.alcGetContextsDevice(context);
            if(device==0||!ALC10.alcIsExtensionPresent(device,"ALC_SOFT_device_clock"))return false;
            long[] pair=new long[2];
            SOFTDeviceClock.alcGetInteger64vSOFT(device,SOFTDeviceClock.ALC_DEVICE_CLOCK_LATENCY_SOFT,pair);
            if(pair[0]<=0||pair[1]<=0||pair[1]>1_000_000_000L)return false;
            long delay=outputTime-System.nanoTime()-pair[1];
            if(delay<=0)return false;
            SOFTSourceStartDelay.alSourcePlayAtTimeSOFT(source,pair[0]+delay);
            outputTime=0;
            return true;
        }catch(RuntimeException|LinkageError unavailable){return false;}
    }
}

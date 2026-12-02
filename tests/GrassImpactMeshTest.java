package dev.hua.ptcglive.client;

/** Bounded deterministic procedural geometry at low/high quality and multiple frame rates. */
public final class GrassImpactMeshTest {
    public static void main(String[] args)throws Exception{
        var method=BattleEffects.class.getDeclaredMethod("grassImpact",BattleEffectMesh.Sink.class,int.class,int.class,int.class,double.class,BattleAnimationEngine.Quality.class);
        method.setAccessible(true);
        for(var quality:new BattleAnimationEngine.Quality[]{BattleAnimationEngine.Quality.LOW,BattleAnimationEngine.Quality.HIGH})
            for(int fps:new int[]{30,60,120})for(int f=0;f<=fps;f++){
                double time=f/(double)fps;long[] checksums=new long[2];
                for(int repeat=0;repeat<2;repeat++){
                    int[] count={0};long[] hash={1};
                    BattleEffectMesh.Sink sink=(x,y,color)->{
                        if(!Double.isFinite(x)||!Double.isFinite(y)||Math.abs(x)>320||Math.abs(y)>320)throw new AssertionError("Invalid grass geometry");
                        if(++count[0]>5000)throw new AssertionError("Grass vertex budget exceeded");
                        hash[0]=31*hash[0]+Double.doubleToLongBits(x);hash[0]=31*hash[0]+Double.doubleToLongBits(y);hash[0]=31*hash[0]+color;
                    };
                    method.invoke(null,sink,0,0,160,time,quality);
                    if(count[0]%4!=0)throw new AssertionError("Incomplete quad");checksums[repeat]=hash[0];
                }
                if(checksums[0]!=checksums[1])throw new AssertionError("Frame-rate independent sampling changed geometry");
            }
        System.out.println("GrassImpactMeshTest passed: finite bounded quads, deterministic elapsed-time geometry, LOW/HIGH at 30/60/120 FPS");
    }
}

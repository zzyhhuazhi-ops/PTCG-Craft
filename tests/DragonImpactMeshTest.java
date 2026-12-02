package dev.hua.ptcglive.client;

/** Guards the bounded, deterministic white-gold Dragon impact mesh at all target frame rates. */
public final class DragonImpactMeshTest {
    public static void main(String[] args) throws Exception {
        boolean spread = args.length == 1 && args[0].equals("spread");
        var method = BattleEffects.class.getDeclaredMethod(spread?"dragonSpreadImpact":"dragonImpact", BattleEffectMesh.Sink.class,
            int.class, int.class, int.class, double.class, BattleAnimationEngine.Quality.class);
        method.setAccessible(true);
        int[] peak = new int[2]; int qualityIndex = 0;
        for (var quality : new BattleAnimationEngine.Quality[] {BattleAnimationEngine.Quality.LOW, BattleAnimationEngine.Quality.HIGH}) {
            for (int fps : new int[] {30, 60, 120}) for (int frame = -1; frame <= fps; frame++) {
                double time = frame / (double) fps; long[] hashes = new long[2];
                for (int repeat = 0; repeat < 2; repeat++) {
                    long[] hash = {1}; int[] count = {0}; double[] quad = new double[8];
                    boolean[] whiteCore = {false};
                    BattleEffectMesh.Sink sink = (x, y, color) -> {
                        if (color == 0xFFFFFFFF && Math.abs(x) < 72 && Math.abs(y) < 72) whiteCore[0] = true;
                        if (!Double.isFinite(x) || !Double.isFinite(y) || Math.abs(x) > 400 || Math.abs(y) > 400)
                            throw new AssertionError("Unbounded dragon geometry");
                        int offset = count[0] % 4 * 2; quad[offset] = x; quad[offset + 1] = y;
                        if (++count[0] > 10000) throw new AssertionError("Dragon batch budget exceeded");
                        if (count[0] % 4 == 0) {
                            double area = 0;
                            for (int i = 0; i < 4; i++) { int j = (i + 1) % 4; area += quad[i * 2] * quad[j * 2 + 1] - quad[j * 2] * quad[i * 2 + 1]; }
                            if (area > 1e-5) throw new AssertionError("Dragon quad culled by GUI winding");
                        }
                        hash[0] = 31 * hash[0] + Double.doubleToLongBits(x);
                        hash[0] = 31 * hash[0] + Double.doubleToLongBits(y);
                        hash[0] = 31 * hash[0] + color;
                    };
                    method.invoke(null, sink, 0, 0, 160, time, quality);
                    if (count[0] % 4 != 0) throw new AssertionError("Partial quad");
                    if ((time < 0 || time >= (spread?.68:.72)) && count[0] != 0) throw new AssertionError("Expired dragon mesh retained");
                    if (frame == 0 && !whiteCore[0]) throw new AssertionError("Missing white core on the first contact frame");
                    peak[qualityIndex] = Math.max(peak[qualityIndex], count[0]); hashes[repeat] = hash[0];
                }
                if (hashes[0] != hashes[1]) throw new AssertionError("Nondeterministic elapsed-time mesh");
            }
            qualityIndex++;
        }
        if (peak[0] >= peak[1]) throw new AssertionError("LOW did not reduce geometry");
        System.out.println(method.getName()+" passed: winding, finite bounded geometry, deterministic 30/60/120 samples, LOW/HIGH budget and expiry (" + peak[0] + "/" + peak[1] + " vertices)");
    }
}

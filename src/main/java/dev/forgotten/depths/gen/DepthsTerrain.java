package dev.forgotten.depths.gen;

import org.bukkit.util.noise.SimplexOctaveGenerator;

/**
 * Pure math: which region a column is in and how high everything is.
 * Region borders are warped and blended over ~40 blocks so they read as natural transitions.
 *
 *   centre (r < 420)            -> THE DROWNED KINGDOM (flooded lowlands, castles poking above the water)
 *   outside, angle -60..60      -> THE SHATTERED SEA   (deep ocean + floating islands)
 *   outside, angle 60..180      -> THE SUNKEN LIBRARY  (deep basin, flooded halls)
 *   outside, angle -180..-60    -> THE HOLLOW          (roofed, lightless cavern above sea level)
 */
public final class DepthsTerrain {
    public static final int SEA = 62, SPAWN_Y = 65, SPAWN_X = 8, SPAWN_Z = 8;
    public static final double KINGDOM_RADIUS = 420;

    public enum Region { KINGDOM, SHATTERED_SEA, LIBRARY, HOLLOW }

    private static final double[][] RING = new double[8][2];
    static {
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            RING[i][0] = Math.cos(a) * 36;
            RING[i][1] = Math.sin(a) * 36;
        }
    }

    private final SimplexOctaveGenerator warpA, warpB, kingdom, shattered, library, hollow,
            ceiling, cluster, islandTop, islandUnder, patch;

    public DepthsTerrain(long seed) {
        warpA = gen(seed + 1, 2, 1 / 220.0);
        warpB = gen(seed + 2, 2, 1 / 220.0);
        kingdom = gen(seed + 3, 3, 1 / 110.0);
        shattered = gen(seed + 4, 3, 1 / 80.0);
        library = gen(seed + 5, 2, 1 / 90.0);
        hollow = gen(seed + 6, 3, 1 / 70.0);
        ceiling = gen(seed + 7, 2, 1 / 50.0);
        cluster = gen(seed + 8, 2, 1 / 70.0);
        islandTop = gen(seed + 9, 2, 1 / 40.0);
        islandUnder = gen(seed + 10, 2, 1 / 25.0);
        patch = gen(seed + 11, 2, 1 / 9.0);
    }

    private static SimplexOctaveGenerator gen(long seed, int octaves, double scale) {
        SimplexOctaveGenerator g = new SimplexOctaveGenerator(seed, octaves);
        g.setScale(scale);
        return g;
    }

    private static double n(SimplexOctaveGenerator g, double x, double z) {
        return g.noise(x, z, 2.0, 0.5, true); // -1..1
    }

    // ------------------------------------------------------------------ regions

    public Region regionAt(double x, double z) {
        double wx = x + n(warpA, x, z) * 90, wz = z + n(warpB, x, z) * 90;
        if (Math.hypot(wx, wz) < KINGDOM_RADIUS) return Region.KINGDOM;
        double a = Math.toDegrees(Math.atan2(wz, wx));
        if (a >= -60 && a < 60) return Region.SHATTERED_SEA;
        if (a >= 60) return Region.LIBRARY;
        return Region.HOLLOW;
    }

    /** Blend weights per region (index = Region.ordinal()), summing to 1. */
    public double[] weights(int x, int z) {
        double[] w = new double[4];
        w[regionAt(x, z).ordinal()]++;
        for (double[] d : RING) w[regionAt(x + d[0], z + d[1]).ordinal()]++;
        for (int i = 0; i < 4; i++) w[i] /= 9.0;
        return w;
    }

    public static Region dominant(double[] w) {
        int best = 0;
        for (int i = 1; i < 4; i++) if (w[i] > w[best]) best = i;
        return Region.values()[best];
    }

    // ------------------------------------------------------------------ heights

    public int baseHeight(int x, int z, double[] w) {
        double kn = n(kingdom, x, z);
        double k = 50 + kn * 12 + Math.max(0, kn - 0.35) * 25;
        double s = 16 + n(shattered, x, z) * 6;
        double l = 30 + n(library, x, z) * 4;
        double h = 66 + n(hollow, x, z) * 5;
        double v = w[0] * k + w[1] * s + w[2] * l + w[3] * h;
        if (w[3] > 0.5) v = Math.max(v, 64);

        // flat arrival island around the spawn pavilion
        double d = Math.hypot(x - SPAWN_X, z - SPAWN_Z);
        double f = 1 - Math.min(1, Math.max(0, (d - 14) / 26));
        f = f * f * (3 - 2 * f);
        v = v * (1 - f) + SPAWN_Y * f;
        return (int) Math.round(v);
    }

    public int ceilBottom(int x, int z, int floor) {
        return floor + 16 + (int) Math.round(n(ceiling, x, z) * 4);
    }

    // ------------------------------------------------------------------ floating islands

    public double clusterValue(int x, int z) { return (n(cluster, x, z) + 1) / 2; }

    /** Top Y of the floating island at this column, or -1. */
    public int islandTop(int x, int z, double shatteredWeight) {
        if (shatteredWeight < 0.5 || clusterValue(x, z) < 0.56) return -1;
        return 98 + (int) Math.round(n(islandTop, x, z) * 8);
    }

    public int islandTopAt(int x, int z) { return islandTop(x, z, weights(x, z)[Region.SHATTERED_SEA.ordinal()]); }

    public int islandBottom(int x, int z, int top) {
        double thick = 3 + (clusterValue(x, z) - 0.56) / 0.44 * 34;
        double var = 0.6 + 0.4 * (n(islandUnder, x, z) + 1) / 2;
        return top - Math.max(2, (int) (thick * var));
    }

    /** Small patches of "unstable" blocks that blink out client-side. */
    public boolean patch(int x, int z) { return n(patch, x, z) > 0.62; }
}

package dev.forgotten.depths.gen;

import org.bukkit.Material;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;

import java.util.Random;

public final class DepthsPopulator extends BlockPopulator {
    private static final Material[] ORES = {Material.DEEPSLATE_DIAMOND_ORE, Material.DEEPSLATE_EMERALD_ORE,
            Material.ANCIENT_DEBRIS, Material.DEEPSLATE_GOLD_ORE, Material.DEEPSLATE_LAPIS_ORE};

    private final DepthsGenerator gen;

    public DepthsPopulator(DepthsGenerator gen) { this.gen = gen; }

    @Override
    public void populate(WorldInfo info, Random rnd, int chunkX, int chunkZ, LimitedRegion region) {
        DepthsTerrain t = gen.terrain(info);
        Build b = new Build(region);
        int cx = chunkX * 16 + 8, cz = chunkZ * 16 + 8;

        if (chunkX == 0 && chunkZ == 0) {
            Structures.pavilion(b, cx, cz);
            return;
        }
        double[] w = t.weights(cx, cz);
        switch (DepthsTerrain.dominant(w)) {
            case KINGDOM -> {
                if (w[0] > 0.98 && Math.hypot(cx, cz) > 60 && rnd.nextInt(40) == 0)
                    Structures.castle(b, rnd, cx, cz, t.baseHeight(cx, cz, w));
            }
            case LIBRARY -> {
                if (w[2] > 0.98 && rnd.nextInt(34) == 0)
                    Structures.library(b, rnd, cx, cz, t.baseHeight(cx, cz, w));
            }
            case SHATTERED_SEA -> {
                if (rnd.nextInt(24) == 0) Structures.vault(b, t, cx, cz);
                else if (rnd.nextInt(5) == 0) Structures.ruin(b, rnd, t, cx, cz);
            }
            case HOLLOW -> {
                for (int i = 0; i < 8; i++) {
                    int x = chunkX * 16 + rnd.nextInt(16), z = chunkZ * 16 + rnd.nextInt(16);
                    double[] ww = t.weights(x, z);
                    if (ww[3] <= 0.5) continue;
                    int y = t.ceilBottom(x, z, t.baseHeight(x, z, ww)) + rnd.nextInt(10);
                    Material ore = ORES[rnd.nextInt(ORES.length)];
                    for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++)
                        if (rnd.nextInt(3) > 0) b.replace(x + dx, y + dy, z + dz, Material.DEEPSLATE, ore);
                }
                if (rnd.nextInt(3) == 0) {
                    int x = chunkX * 16 + rnd.nextInt(16), z = chunkZ * 16 + rnd.nextInt(16);
                    double[] ww = t.weights(x, z);
                    if (ww[3] > 0.9) b.container(x, t.baseHeight(x, z, ww) + 1, z, Material.BARREL);
                }
            }
        }
    }
}

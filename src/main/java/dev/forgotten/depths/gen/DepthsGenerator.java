package dev.forgotten.depths.gen;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.List;
import java.util.Random;

public final class DepthsGenerator extends ChunkGenerator {
    private volatile DepthsTerrain terrain;

    public DepthsTerrain terrain(WorldInfo info) {
        DepthsTerrain t = terrain;
        if (t == null) {
            synchronized (this) {
                if (terrain == null) terrain = new DepthsTerrain(info.getSeed());
                t = terrain;
            }
        }
        return t;
    }

    @Override
    public void generateNoise(WorldInfo info, Random random, int chunkX, int chunkZ, ChunkData data) {
        DepthsTerrain t = terrain(info);
        int minY = data.getMinHeight();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = chunkX * 16 + lx, z = chunkZ * 16 + lz;
                double[] w = t.weights(x, z);
                int h = t.baseHeight(x, z, w);
                DepthsTerrain.Region dom = DepthsTerrain.dominant(w);
                boolean hollow = w[DepthsTerrain.Region.HOLLOW.ordinal()] > 0.5;
                boolean nearSpawn = Math.hypot(x - DepthsTerrain.SPAWN_X, z - DepthsTerrain.SPAWN_Z) < 40;

                data.setBlock(lx, minY, lz, Material.BEDROCK);
                data.setRegion(lx, minY + 1, lz, lx + 1, h - 3, lz + 1, Material.DEEPSLATE);
                Material sub = sub(dom);
                for (int y = Math.max(minY + 1, h - 3); y < h; y++) data.setBlock(lx, y, lz, sub);
                Material top = top(dom, h);
                if (!nearSpawn && t.patch(x, z)) top = ((x * 31 + z * 17) & 1) == 0 ? Material.CRYING_OBSIDIAN : Material.AMETHYST_BLOCK;
                data.setBlock(lx, h, lz, top);

                if (!hollow && h < DepthsTerrain.SEA) {
                    data.setRegion(lx, h + 1, lz, lx + 1, DepthsTerrain.SEA + 1, lz + 1, Material.WATER);
                }

                if (hollow) { // roof over a lightless cavern
                    int cb = t.ceilBottom(x, z, h);
                    data.setRegion(lx, cb, lz, lx + 1, cb + 12, lz + 1, Material.DEEPSLATE);
                    data.setBlock(lx, cb - 1, lz, Material.DEEPSLATE_TILES);
                }

                int top2 = t.islandTop(x, z, w[DepthsTerrain.Region.SHATTERED_SEA.ordinal()]);
                if (top2 > 0) {
                    int bottom = t.islandBottom(x, z, top2);
                    data.setRegion(lx, bottom, lz, lx + 1, top2, lz + 1, Material.TUFF);
                    data.setBlock(lx, bottom, lz, Material.DEEPSLATE);
                    data.setBlock(lx, bottom + 1, lz, Material.DEEPSLATE);
                    boolean p = t.patch(x, z);
                    data.setBlock(lx, top2, lz, p ? Material.CRYING_OBSIDIAN : Material.MOSS_BLOCK);
                }
            }
        }
    }

    private static Material top(DepthsTerrain.Region r, int h) {
        return switch (r) {
            case KINGDOM -> h >= DepthsTerrain.SEA ? Material.COARSE_DIRT : Material.GRAVEL;
            case SHATTERED_SEA -> Material.GRAVEL;
            case LIBRARY -> Material.SMOOTH_BASALT;
            case HOLLOW -> Material.BLACKSTONE;
        };
    }

    private static Material sub(DepthsTerrain.Region r) {
        return switch (r) {
            case KINGDOM -> Material.TUFF;
            case SHATTERED_SEA -> Material.DEEPSLATE;
            case LIBRARY -> Material.DEEPSLATE;
            case HOLLOW -> Material.DEEPSLATE;
        };
    }

    @Override
    public List<BlockPopulator> getDefaultPopulators(World world) { return List.of(new DepthsPopulator(this)); }

    @Override
    public Location getFixedSpawnLocation(World world, Random random) {
        return new Location(world, 10.5, DepthsTerrain.SPAWN_Y + 1, 8.5);
    }
}

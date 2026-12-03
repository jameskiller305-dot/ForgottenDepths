package dev.forgotten.depths.gen;

import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.generator.LimitedRegion;

import java.util.Random;

/** Tiny helper over LimitedRegion that silently skips anything outside the writable area. */
final class Build {
    private final LimitedRegion r;

    Build(LimitedRegion r) { this.r = r; }

    Material get(int x, int y, int z) { return r.isInRegion(x, y, z) ? r.getType(x, y, z) : Material.AIR; }

    void set(int x, int y, int z, Material m) { if (r.isInRegion(x, y, z)) r.setType(x, y, z, m); }

    void fill(int x1, int y1, int z1, int x2, int y2, int z2, Material m) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) set(x, y, z, m);
    }

    void fillBricks(Random rnd, int x1, int y1, int z1, int x2, int y2, int z2) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) set(x, y, z, Structures.brick(rnd));
    }

    /** Water at or below sea level, air above: how a "flooded" interior should look. */
    void fluid(int x1, int y1, int z1, int x2, int y2, int z2) {
        int ya = Math.min(y1, y2), yb = Math.max(y1, y2);
        if (ya <= DepthsTerrain.SEA) fill(x1, ya, z1, x2, Math.min(yb, DepthsTerrain.SEA), z2, Material.WATER);
        if (yb > DepthsTerrain.SEA) fill(x1, Math.max(ya, DepthsTerrain.SEA + 1), z1, x2, yb, z2, Material.AIR);
    }

    void replace(int x, int y, int z, Material from, Material to) { if (get(x, y, z) == from) set(x, y, z, to); }

    void container(int x, int y, int z, Material m) {
        if (!r.isInRegion(x, y, z)) return;
        BlockData d = m.createBlockData();
        if (d instanceof Waterlogged wl && y <= DepthsTerrain.SEA) wl.setWaterlogged(true);
        r.setBlockData(x, y, z, d);
    }
}

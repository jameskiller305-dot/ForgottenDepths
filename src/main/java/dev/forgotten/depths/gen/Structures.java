package dev.forgotten.depths.gen;

import org.bukkit.Material;

import java.util.Random;

/** Every footprint is <= +/-16 blocks from the chunk centre so it always fits inside the LimitedRegion. */
final class Structures {
    private Structures() {}

    static Material brick(Random r) {
        int n = r.nextInt(100);
        return n < 60 ? Material.STONE_BRICKS : n < 85 ? Material.MOSSY_STONE_BRICKS : Material.CRACKED_STONE_BRICKS;
    }

    // -------------------------------------------------------------- arrival pavilion (holds Journal I)

    static void pavilion(Build b, int cx, int cz) {
        int y = DepthsTerrain.SPAWN_Y;
        b.fill(cx - 6, y - 8, cz - 6, cx + 6, y, cz + 6, Material.POLISHED_BLACKSTONE_BRICKS);
        b.fill(cx - 5, y, cz - 5, cx + 5, y, cz + 5, Material.POLISHED_DEEPSLATE);
        b.fill(cx - 6, y + 1, cz - 6, cx + 6, y + 8, cz + 6, Material.AIR);
        for (int sx : new int[]{-5, 5}) for (int sz : new int[]{-5, 5}) {
            b.fill(cx + sx, y + 1, cz + sz, cx + sx, y + 4, cz + sz, Material.POLISHED_BLACKSTONE_BRICK_WALL);
            b.set(cx + sx, y + 5, cz + sz, Material.PEARLESCENT_FROGLIGHT);
        }
        b.set(cx, y + 1, cz, Material.LECTERN); // (8,66,8): LootFiller puts Journal I here
    }

    // -------------------------------------------------------------- Drowned Kingdom castle

    static void castle(Build b, Random rnd, int cx, int cz, int baseY) {
        final int R = 14;
        int f = baseY + 1;
        b.fluid(cx - R - 2, f, cz - R - 2, cx + R + 2, f + 20, cz + R + 2);
        b.fill(cx - R - 2, baseY - 10, cz - R - 2, cx + R + 2, baseY, cz + R + 2, Material.STONE_BRICKS);

        // curtain wall with crenellations
        for (int i = -R; i <= R; i++) {
            for (int h = 0; h < 8; h++) {
                b.set(cx + i, f + h, cz - R, brick(rnd));
                b.set(cx + i, f + h, cz + R, brick(rnd));
                b.set(cx - R, f + h, cz + i, brick(rnd));
                b.set(cx + R, f + h, cz + i, brick(rnd));
            }
            if ((i & 1) == 0) {
                b.set(cx + i, f + 8, cz - R, brick(rnd));
                b.set(cx + i, f + 8, cz + R, brick(rnd));
                b.set(cx - R, f + 8, cz + i, brick(rnd));
                b.set(cx + R, f + 8, cz + i, brick(rnd));
            }
        }
        b.fluid(cx - 1, f, cz + R, cx + 1, f + 3, cz + R); // gate

        for (int sx : new int[]{-1, 1}) for (int sz : new int[]{-1, 1}) tower(b, rnd, cx + sx * R, cz + sz * R, f);

        // keep
        final int K = 5;
        b.fillBricks(rnd, cx - K, f, cz - K, cx + K, f + 15, cz + K);
        b.fluid(cx - K + 1, f, cz - K + 1, cx + K - 1, f + 14, cz + K - 1);
        b.fluid(cx - 1, f, cz + K, cx + 1, f + 3, cz + K);
        for (int fy : new int[]{f + 5, f + 10}) {
            for (int x = -K + 1; x <= K - 1; x++) for (int z = -K + 1; z <= K - 1; z++) {
                if (Math.abs(x) <= 1 && Math.abs(z) <= 1) continue;
                b.set(cx + x, fy, cz + z, brick(rnd));
            }
        }
        b.container(cx + 3, f + 6, cz + 3, Material.CHEST);
        b.set(cx - 3, f + 11, cz - 3, Material.PEARLESCENT_FROGLIGHT);

        // hidden treasure room under the keep
        b.fill(cx - 4, baseY - 9, cz - 4, cx + 4, baseY - 3, cz + 4, Material.POLISHED_BLACKSTONE_BRICKS);
        b.fluid(cx - 3, baseY - 8, cz - 3, cx + 3, baseY - 4, cz + 3);
        b.container(cx, baseY - 8, cz, Material.CHEST);
        b.container(cx + 2, baseY - 8, cz - 2, Material.CHEST);
        b.set(cx - 3, baseY - 5, cz - 3, Material.PEARLESCENT_FROGLIGHT);
        b.set(cx + 3, baseY - 5, cz + 3, Material.PEARLESCENT_FROGLIGHT);
    }

    private static void tower(Build b, Random rnd, int tx, int tz, int f) {
        b.fillBricks(rnd, tx - 2, f, tz - 2, tx + 2, f + 13, tz + 2);
        b.fluid(tx - 1, f, tz - 1, tx + 1, f + 12, tz + 1);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if ((Math.abs(dx) == 2 || Math.abs(dz) == 2) && (dx + dz) % 2 == 0) b.set(tx + dx, f + 14, tz + dz, brick(rnd));
        }
        b.container(tx, f, tz, Material.CHEST);
        b.set(tx, f + 8, tz, Material.PEARLESCENT_FROGLIGHT);
    }

    // -------------------------------------------------------------- Sunken Library

    static void library(Build b, Random rnd, int cx, int cz, int baseY) {
        final int R = 12;
        int f = baseY + 1;
        b.fluid(cx - R - 1, f, cz - R - 1, cx + R + 1, f + 16, cz + R + 1);
        b.fill(cx - R, baseY - 8, cz - R, cx + R, baseY, cz + R, Material.DEEPSLATE_BRICKS);
        b.fill(cx - R, f, cz - R, cx + R, f + 11, cz + R, Material.DEEPSLATE_BRICKS);
        b.fluid(cx - R + 1, f, cz - R + 1, cx + R - 1, f + 10, cz + R - 1);
        b.fluid(cx - 1, f, cz + R, cx + 1, f + 3, cz + R); // entrance

        for (int row = -8; row <= 8; row += 4) {
            for (int x = -9; x <= 9; x++) {
                if (x >= -1 && x <= 1) continue;
                b.fill(cx + x, f, cz + row, cx + x, f + 4, cz + row, Material.BOOKSHELF);
            }
        }
        for (int z : new int[]{-6, -2, 2, 6}) b.set(cx, f, cz + z, Material.LECTERN);
        for (int sx : new int[]{-9, 0, 9}) for (int sz : new int[]{-9, 9})
            b.set(cx + sx, f + 9, cz + sz, Material.PEARLESCENT_FROGLIGHT);
    }

    // -------------------------------------------------------------- Shattered Sea vault + ruin

    static void vault(Build b, DepthsTerrain t, int cx, int cz) {
        int[][] pts = {{0, 0}, {3, 3}, {-3, 3}, {3, -3}, {-3, -3}};
        int base = Integer.MAX_VALUE;
        for (int[] p : pts) {
            int top = t.islandTopAt(cx + p[0], cz + p[1]);
            if (top < 0) return;
            base = Math.min(base, top);
        }
        b.fill(cx - 4, base + 1, cz - 4, cx + 4, base + 8, cz + 4, Material.AIR);
        b.fill(cx - 4, base - 3, cz - 4, cx + 4, base, cz + 4, Material.TUFF_BRICKS);
        b.fill(cx - 3, base + 1, cz - 3, cx + 3, base + 5, cz + 3, Material.POLISHED_BLACKSTONE_BRICKS);
        b.fill(cx - 2, base + 1, cz - 2, cx + 2, base + 4, cz + 2, Material.AIR);
        b.container(cx, base + 1, cz, Material.TRAPPED_CHEST); // sealed: needs a Key of the Lost
        b.set(cx - 2, base + 4, cz - 2, Material.PEARLESCENT_FROGLIGHT);
        b.set(cx + 2, base + 4, cz + 2, Material.PEARLESCENT_FROGLIGHT);
    }

    static void ruin(Build b, Random rnd, DepthsTerrain t, int cx, int cz) {
        int top = t.islandTopAt(cx, cz);
        if (top < 0) return;
        int h = 3 + rnd.nextInt(5);
        for (int y = 1; y <= h; y++) {
            if (y > 2 && rnd.nextInt(4) == 0) continue;
            b.set(cx, top + y, cz, y == h ? Material.CHISELED_STONE_BRICKS : Material.STONE_BRICK_WALL);
        }
    }
}

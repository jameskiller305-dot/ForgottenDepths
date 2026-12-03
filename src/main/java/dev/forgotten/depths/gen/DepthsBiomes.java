package dev.forgotten.depths.gen;

import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.WorldInfo;

import java.util.List;

public final class DepthsBiomes extends BiomeProvider {
    @Override
    public Biome getBiome(WorldInfo info, int x, int y, int z) { return Biome.THE_END; }

    @Override
    public List<Biome> getBiomes(WorldInfo info) { return List.of(Biome.THE_END); }
}

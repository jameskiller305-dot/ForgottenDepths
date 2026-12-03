package dev.forgotten.depths;

import dev.forgotten.depths.gen.DepthsTerrain;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** Everything that makes The Forgotten Depths hostile and strange. */
public final class CurseManager {
    private static final Set<Material> FLICKER = Set.of(Material.CRYING_OBSIDIAN, Material.AMETHYST_BLOCK);
    private static final Sound[] WHISPER_SOUNDS = {Sound.AMBIENT_CAVE, Sound.ENTITY_WARDEN_NEARBY_CLOSE,
            Sound.ENTITY_ENDERMAN_AMBIENT, Sound.ENTITY_VEX_AMBIENT};
    private static final String[] WHISPERS = {"...turn back...", "...you are not the first...",
            "...it can hear you breathing...", "...the rod chose you...", "...don't look behind you...",
            "...someone is still here..."};

    private final ForgottenDepths plugin;
    private final Random rnd = new Random();
    private final Map<UUID, Long> entered = new HashMap<>(), lastPressure = new HashMap<>(),
            nextDark = new HashMap<>(), nextSlow = new HashMap<>();
    private final Map<UUID, Integer> stageSeen = new HashMap<>();
    private final Map<UUID, List<Mirage>> mirages = new HashMap<>();
    private BukkitTask secondLoop, shimmerLoop, mirageLoop;

    public CurseManager(ForgottenDepths plugin) { this.plugin = plugin; }

    public void start() {
        secondLoop = Bukkit.getScheduler().runTaskTimer(plugin, this::tickSecond, 20L, 20L);
        shimmerLoop = Bukkit.getScheduler().runTaskTimer(plugin, this::tickShimmer, 10L, 10L);
        mirageLoop = Bukkit.getScheduler().runTaskTimer(plugin, this::tickMirages, 40L, 40L);
    }

    public void stop() {
        if (secondLoop != null) secondLoop.cancel();
        if (shimmerLoop != null) shimmerLoop.cancel();
        if (mirageLoop != null) mirageLoop.cancel();
        for (UUID id : new HashSet<>(mirages.keySet())) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) mirages.get(id).forEach(m -> m.restore(p));
        }
    }

    // ------------------------------------------------------------ main loop (1s)

    private void tickSecond() {
        World w = plugin.depths().world();
        if (w == null) return;
        long now = System.currentTimeMillis();
        Set<UUID> present = new HashSet<>();
        DepthsTerrain terrain = plugin.depths().generator().terrain(w);
        var cfg = plugin.getConfig();

        for (Player p : w.getPlayers()) {
            UUID id = p.getUniqueId();
            present.add(id);
            long since = entered.computeIfAbsent(id, k -> now);
            lastPressure.putIfAbsent(id, now);
            if (p.isGliding()) p.setGliding(false);

            GameMode gm = p.getGameMode();
            boolean vulnerable = gm == GameMode.SURVIVAL || gm == GameMode.ADVENTURE;
            long secs = (now - since) / 1000;
            Location loc = p.getLocation();
            int bx = loc.getBlockX(), bz = loc.getBlockZ();

            // --- The Depths Are Watching: stage messages
            int stage = secs >= cfg.getInt("curse.stage-4-seconds", 900) ? 4
                    : secs >= cfg.getInt("curse.stage-3-seconds", 600) ? 3
                    : secs >= cfg.getInt("curse.stage-2-seconds", 300) ? 2 : 1;
            int seen = stageSeen.getOrDefault(id, 1);
            if (stage > seen) {
                stageSeen.put(id, stage);
                String msg = switch (stage) {
                    case 2 -> "The pressure thickens. The Depths have noticed you.";
                    case 3 -> "The dark leans closer.";
                    default -> "The Depths are watching. Leave. Now.";
                };
                p.sendMessage(Component.text(msg, NamedTextColor.DARK_PURPLE, TextDecoration.ITALIC));
                p.playSound(loc, Sound.ENTITY_WARDEN_HEARTBEAT, 1f, 0.6f);
            } else if (stage < seen) {
                stageSeen.put(id, stage);
            }

            if (vulnerable) {
                // --- Abyssal Pressure
                long interval = stage >= 2 ? 20 : 30;
                double dmg = stage >= 4 ? 2.0 : 1.0;   // 1 heart = 2 hp, 1/2 heart = 1 hp
                if (now - lastPressure.get(id) >= interval * 1000L) {
                    lastPressure.put(id, now);
                    p.damage(dmg, DamageSource.builder(DamageType.MAGIC).build());
                    p.sendActionBar(Component.text("The pressure crushes in.", NamedTextColor.DARK_PURPLE));
                    p.playSound(loc, Sound.ENTITY_PLAYER_HURT_DROWN, 0.6f, 0.5f);
                }
                // --- occasional Darkness once 10+ minutes in
                if (stage >= 3 && now >= nextDark.getOrDefault(id, 0L) && rnd.nextInt(8) == 0) {
                    p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 60, 0, false, false, false));
                    nextDark.put(id, now + 12_000);
                }
                // --- Dimensional Instability (Slowness I) and dark zones (Darkness) in certain areas
                boolean nearSpawn = Math.hypot(bx - 8, bz - 8) < 48;
                if (!nearSpawn) {
                    long seed = w.getSeed();
                    if (zone(seed, bx, bz, 20, 6, 1) && now >= nextSlow.getOrDefault(id, 0L) && rnd.nextInt(3) == 0) {
                        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 0, false, true, true));
                        p.sendActionBar(Component.text("The ground here refuses to hold still.", NamedTextColor.DARK_PURPLE));
                        nextSlow.put(id, now + 10_000);
                    }
                    if (zone(seed, bx, bz, 28, 8, 2) && now >= nextDark.getOrDefault(id, 0L) && rnd.nextInt(3) == 0) {
                        p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 60, 0, false, false, false));
                        nextDark.put(id, now + 15_000);
                    }
                }
            }

            // --- The Hollow: almost nothing can be seen
            if (terrain.weights(bx, bz)[DepthsTerrain.Region.HOLLOW.ordinal()] > 0.6) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 80, 0, true, false, false));
            }

            // --- whispers
            if (rnd.nextInt(9) == 0) {
                Location at = loc.clone().add(rnd.nextInt(17) - 8, rnd.nextInt(5) - 2, rnd.nextInt(17) - 8);
                p.playSound(at, WHISPER_SOUNDS[rnd.nextInt(WHISPER_SOUNDS.length)], SoundCategory.AMBIENT,
                        0.5f + rnd.nextFloat() * 0.4f, 0.5f + rnd.nextFloat() * 0.4f);
                if (rnd.nextInt(3) == 0) {
                    p.sendActionBar(Component.text(WHISPERS[rnd.nextInt(WHISPERS.length)],
                            NamedTextColor.DARK_PURPLE, TextDecoration.ITALIC));
                }
            }

            // --- blocks that vanish and return
            if (rnd.nextInt(2) == 0) flicker(p);
        }
        entered.keySet().retainAll(present);
        lastPressure.keySet().retainAll(present);
        stageSeen.keySet().retainAll(present);
    }

    private static boolean zone(long seed, int x, int z, int cell, int mod, int salt) {
        long h = seed * 341873128712L + Math.floorDiv(x, cell) * 132897987541L
                + Math.floorDiv(z, cell) * 42317861L + salt * 1000003L;
        h ^= h >>> 33; h *= 0xff51afd7ed558ccdL; h ^= h >>> 33;
        return (int) ((h & 0x7fffffff) % mod) == 0;
    }

    // ------------------------------------------------------------ glowing water (client-side particles)

    private void tickShimmer() {
        World w = plugin.depths().world();
        if (w == null) return;
        Particle.DustOptions glow = new Particle.DustOptions(Color.fromRGB(190, 110, 255), 1.4f);
        for (Player p : w.getPlayers()) {
            Location l = p.getLocation();
            for (int i = 0; i < 14; i++) {
                int x = l.getBlockX() + rnd.nextInt(33) - 16, z = l.getBlockZ() + rnd.nextInt(33) - 16;
                if (!w.isChunkLoaded(x >> 4, z >> 4)) continue;
                Block b = w.getBlockAt(x, DepthsTerrain.SEA, z);
                if (b.getType() != Material.WATER) continue;
                p.spawnParticle(Particle.DUST, x + rnd.nextDouble(), DepthsTerrain.SEA + 0.95, z + rnd.nextDouble(),
                        1, 0.1, 0.02, 0.1, 0, glow);
                if (rnd.nextInt(6) == 0) {
                    p.spawnParticle(Particle.END_ROD, x + rnd.nextDouble(), DepthsTerrain.SEA + 0.4,
                            z + rnd.nextDouble(), 1, 0.2, 0.3, 0.2, 0.01);
                }
            }
        }
    }

    // ------------------------------------------------------------ disappearing blocks

    private void flicker(Player p) {
        World w = p.getWorld();
        Location base = p.getLocation();
        int found = 0;
        for (int i = 0; i < 80 && found < 2; i++) {
            int x = base.getBlockX() + rnd.nextInt(29) - 14;
            int y = base.getBlockY() + rnd.nextInt(17) - 8;
            int z = base.getBlockZ() + rnd.nextInt(29) - 14;
            if (!w.isChunkLoaded(x >> 4, z >> 4)) continue;
            Block b = w.getBlockAt(x, y, z);
            if (!FLICKER.contains(b.getType())) continue;

            List<Block> group = new ArrayList<>();
            boolean underFeet = false;
            for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                Block n = b.getRelative(dx, dy, dz);
                if (!FLICKER.contains(n.getType())) continue;
                group.add(n);
                if (n.getX() == base.getBlockX() && n.getZ() == base.getBlockZ() && n.getY() == base.getBlockY() - 1)
                    underFeet = true;
            }
            if (underFeet) continue;
            found++;
            BlockData air = Material.AIR.createBlockData();
            for (Block n : group) p.sendBlockChange(n.getLocation(), air);
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!p.isOnline()) return;
                for (Block n : group) p.sendBlockChange(n.getLocation(), n.getBlockData());
            }, 30 + rnd.nextInt(60));
        }
    }

    // ------------------------------------------------------------ fake structures in the distance

    private final class Mirage {
        final World world;
        final double ox, oz;
        final long expires;
        final Map<Location, BlockData> blocks = new HashMap<>();

        Mirage(World w, double ox, double oz, long expires) {
            this.world = w; this.ox = ox; this.oz = oz; this.expires = expires;
        }

        void send(Player p) { blocks.forEach(p::sendBlockChange); }

        void restore(Player p) {
            for (Location l : blocks.keySet()) {
                if (world.isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4))
                    p.sendBlockChange(l, l.getBlock().getBlockData());
            }
        }
    }

    private void tickMirages() {
        World w = plugin.depths().world();
        if (w == null) return;
        long now = System.currentTimeMillis();
        for (Player p : w.getPlayers()) {
            List<Mirage> list = mirages.computeIfAbsent(p.getUniqueId(), k -> new ArrayList<>());
            Location pl = p.getLocation();
            // vanish when approached (or after a while)
            list.removeIf(m -> {
                if (Math.hypot(m.ox - pl.getX(), m.oz - pl.getZ()) < 26 || now > m.expires) {
                    m.restore(p);
                    p.playSound(new Location(w, m.ox, pl.getY(), m.oz), Sound.BLOCK_AMETHYST_BLOCK_CHIME,
                            SoundCategory.AMBIENT, 0.8f, 0.5f);
                    p.spawnParticle(Particle.REVERSE_PORTAL, m.ox, pl.getY() + 4, m.oz, 40, 3, 4, 3, 0.05);
                    return true;
                }
                return false;
            });
            if (list.size() >= 2 || rnd.nextInt(5) != 0) continue;

            double ang = rnd.nextDouble() * Math.PI * 2, dist = 50 + rnd.nextInt(24);
            int x = (int) (pl.getX() + Math.cos(ang) * dist), z = (int) (pl.getZ() + Math.sin(ang) * dist);
            if (!w.isChunkLoaded(x >> 4, z >> 4)) continue;
            int y = w.getHighestBlockYAt(x, z) + 1;
            Mirage m = new Mirage(w, x, z, now + 60_000);
            if (rnd.nextBoolean()) buildTower(m, x, y, z, 12 + rnd.nextInt(8));
            else buildCastle(m, x, y, z);
            m.send(p);
            list.add(m);
        }
        mirages.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
    }

    private void put(Mirage m, int x, int y, int z, Material mat) {
        m.blocks.put(new Location(m.world, x, y, z), mat.createBlockData());
    }

    private void buildTower(Mirage m, int cx, int y, int cz, int h) {
        for (int dy = 0; dy < h; dy++) for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
            if (!edge) continue;
            if (dy > 3 && dy % 4 == 2 && (dx == 0 || dz == 0)) continue; // windows
            put(m, cx + dx, y + dy, cz + dz, Material.DEEPSLATE_BRICKS);
        }
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
            if ((Math.abs(dx) == 2 || Math.abs(dz) == 2) && (dx + dz) % 2 == 0)
                put(m, cx + dx, y + h, cz + dz, Material.DEEPSLATE_BRICKS);
    }

    private void buildCastle(Mirage m, int cx, int y, int cz) {
        for (int dx = -9; dx <= 9; dx++) for (int dy = 0; dy < 7; dy++) {
            put(m, cx + dx, y + dy, cz - 6, Material.DEEPSLATE_BRICKS);
            put(m, cx + dx, y + dy, cz + 6, Material.DEEPSLATE_BRICKS);
        }
        for (int dz = -6; dz <= 6; dz++) for (int dy = 0; dy < 7; dy++) {
            put(m, cx - 9, y + dy, cz + dz, Material.DEEPSLATE_BRICKS);
            put(m, cx + 9, y + dy, cz + dz, Material.DEEPSLATE_BRICKS);
        }
        for (int sx : new int[]{-9, 9}) for (int sz : new int[]{-6, 6}) buildTower(m, cx + sx, y, cz + sz, 13);
        buildTower(m, cx, y, cz, 18);
    }

    public void forget(UUID id) { mirages.remove(id); }
}

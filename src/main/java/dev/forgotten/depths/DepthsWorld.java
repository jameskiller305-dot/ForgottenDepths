package dev.forgotten.depths;

import dev.forgotten.depths.gen.DepthsBiomes;
import dev.forgotten.depths.gen.DepthsGenerator;
import dev.forgotten.depths.gen.DepthsTerrain;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

public final class DepthsWorld {
    public static final String NAME = "forgotten_depths";

    private final ForgottenDepths plugin;
    private final DepthsGenerator generator = new DepthsGenerator();
    private final NamespacedKey returnKey;
    private World world;

    public DepthsWorld(ForgottenDepths plugin) {
        this.plugin = plugin;
        this.returnKey = new NamespacedKey(plugin, "return_location");
    }

    public DepthsGenerator generator() { return generator; }
    public World world() { return world; }

    public boolean isDepths(World w) { return w != null && w.getName().equals(NAME); }

    /**
     * The End environment gives us the dark purple sky, spinning compasses and
     * mob-spawn rules for free. Terrain is 100% custom.
     */
    public void load() {
        world = new WorldCreator(NAME)
                .environment(World.Environment.THE_END)
                .generator(generator)
                .biomeProvider(new DepthsBiomes())
                .generateStructures(false)
                .createWorld();
        if (world == null) throw new IllegalStateException("Could not create " + NAME);
        double radius = plugin.getConfig().getDouble("world-border-radius", 1200);
        world.getWorldBorder().setCenter(0, 0);
        world.getWorldBorder().setSize(radius * 2);
        world.setSpawnLocation(10, DepthsTerrain.SPAWN_Y + 1, 8);
    }

    public Location spawnLocation() {
        return new Location(world, 10.5, DepthsTerrain.SPAWN_Y + 1, 8.5, 90f, 0f);
    }

    public void sendIn(Player p) {
        if (world == null) return;
        if (!isDepths(p.getWorld())) {
            Location l = p.getLocation();
            p.getPersistentDataContainer().set(returnKey, PersistentDataType.STRING,
                    String.join("|", l.getWorld().getName(), "" + l.getX(), "" + l.getY(), "" + l.getZ(),
                            "" + l.getYaw(), "" + l.getPitch()));
        }
        p.teleportAsync(spawnLocation()).thenAccept(ok -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (!ok) return;
            p.setFallDistance(0);
            p.setGliding(false);
            p.playSound(p.getLocation(), Sound.BLOCK_END_PORTAL_SPAWN, 1f, 0.5f);
            p.sendMessage(Component.text("The water closes behind you. Welcome to The Forgotten Depths.",
                    NamedTextColor.DARK_PURPLE));
        }));
    }

    public void sendOut(Player p) {
        Location back = readReturn(p);
        if (back == null) {
            back = p.getRespawnLocation();
            if (back == null || isDepths(back.getWorld())) back = Bukkit.getWorlds().get(0).getSpawnLocation();
        }
        Location dest = back;
        p.teleportAsync(dest).thenAccept(ok -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (!ok) return;
            p.setFallDistance(0);
            p.playSound(p.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 0.6f);
            p.sendMessage(Component.text("You surface. Something let you go.", NamedTextColor.AQUA));
        }));
    }

    private Location readReturn(Player p) {
        String s = p.getPersistentDataContainer().get(returnKey, PersistentDataType.STRING);
        if (s == null) return null;
        try {
            String[] a = s.split("\\|");
            World w = Bukkit.getWorld(a[0]);
            if (w == null) return null;
            return new Location(w, Double.parseDouble(a[1]), Double.parseDouble(a[2]), Double.parseDouble(a[3]),
                    Float.parseFloat(a[4]), Float.parseFloat(a[5]));
        } catch (Exception ex) {
            return null;
        }
    }
}

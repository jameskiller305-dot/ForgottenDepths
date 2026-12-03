package dev.forgotten.depths;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** Opens the big purple tear. Right-clicking it (an Interaction entity) moves you through. */
public final class PortalManager implements Listener {
    public enum Kind { ENTER, EXIT }

    private final ForgottenDepths plugin;
    private final NamespacedKey kindKey;
    private final Random rnd = new Random();
    private final Set<Portal> open = new HashSet<>();
    private final Map<UUID, Long> useCooldown = new HashMap<>();

    public PortalManager(ForgottenDepths plugin) {
        this.plugin = plugin;
        this.kindKey = new NamespacedKey(plugin, "portal_kind");
    }

    private final class Portal {
        Interaction hitbox;
        BukkitRunnable task;
    }

    public void open(Kind kind, Location surface, Location viewer) {
        World w = surface.getWorld();
        Vector d = viewer.toVector().subtract(surface.toVector());
        d.setY(0);
        if (d.lengthSquared() < 0.01) d = new Vector(0, 0, 1);
        d.normalize();
        final Vector right = new Vector(-d.getZ(), 0, d.getX());
        final double rx = 3.2, ry = 2.8;
        final Location center = surface.clone().add(0, ry + 0.4, 0);
        final int lifetime = plugin.getConfig().getInt("rod.portal-seconds", 45) * 20;
        final Particle.DustOptions dust = new Particle.DustOptions(
                kind == Kind.ENTER ? Color.fromRGB(160, 40, 255) : Color.fromRGB(80, 220, 255), 1.8f);

        Portal portal = new Portal();
        portal.hitbox = w.spawn(surface.clone().add(0, -0.3, 0), Interaction.class, i -> {
            i.setInteractionWidth((float) (rx * 2));
            i.setInteractionHeight((float) (ry * 2 + 1));
            i.setResponsive(true);
            i.setPersistent(false);
            i.getPersistentDataContainer().set(kindKey, PersistentDataType.STRING, kind.name());
        });

        w.playSound(center, Sound.BLOCK_END_PORTAL_SPAWN, 2f, 0.7f);

        portal.task = new BukkitRunnable() {
            int age = 0;

            @Override
            public void run() {
                if (age >= lifetime || !portal.hitbox.isValid()) {
                    close(portal);
                    return;
                }
                double spin = age * 0.05;
                for (int i = 0; i < 48; i++) {
                    double th = i * Math.PI * 2 / 48 + spin;
                    double c = Math.cos(th) * rx;
                    w.spawnParticle(Particle.DUST, center.getX() + right.getX() * c,
                            center.getY() + Math.sin(th) * ry, center.getZ() + right.getZ() * c,
                            1, 0, 0, 0, 0, dust);
                }
                for (int i = 0; i < 12; i++) {
                    double r = Math.sqrt(rnd.nextDouble()), th = rnd.nextDouble() * Math.PI * 2;
                    double c = Math.cos(th) * r * rx;
                    w.spawnParticle(Particle.PORTAL, center.getX() + right.getX() * c,
                            center.getY() + Math.sin(th) * r * ry, center.getZ() + right.getZ() * c,
                            2, 0.2, 0.2, 0.2, 0.1);
                }
                if (age % 40 == 0) w.playSound(center, Sound.BLOCK_PORTAL_AMBIENT, 0.8f, 0.6f);
                age += 2;
            }
        };
        portal.task.runTaskTimer(plugin, 0L, 2L);
        open.add(portal);
    }

    private void close(Portal p) {
        p.task.cancel();
        if (p.hitbox.isValid()) {
            p.hitbox.getWorld().playSound(p.hitbox.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 1f, 0.5f);
            p.hitbox.remove();
        }
        open.remove(p);
    }

    public void closeAll() {
        for (Portal p : new HashSet<>(open)) close(p);
    }

    @EventHandler
    public void onUse(PlayerInteractEntityEvent e) {
        if (!(e.getRightClicked() instanceof Interaction i)) return;
        String k = i.getPersistentDataContainer().get(kindKey, PersistentDataType.STRING);
        if (k == null) return;
        e.setCancelled(true);
        Player p = e.getPlayer();
        long now = System.currentTimeMillis();
        if (now - useCooldown.getOrDefault(p.getUniqueId(), 0L) < 1500) return; // PlayerInteractAtEntity double-fire
        useCooldown.put(p.getUniqueId(), now);
        if (k.equals(Kind.ENTER.name())) {
            plugin.depths().sendIn(p);
        } else {
            p.sendMessage(Component.text("The tear pulls you upward...", NamedTextColor.AQUA));
            plugin.depths().sendOut(p);
        }
    }
}

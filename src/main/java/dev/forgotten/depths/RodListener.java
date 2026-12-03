package dev.forgotten.depths;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public final class RodListener implements Listener {
    private final ForgottenDepths plugin;
    private final Map<UUID, Long> cooldownUntil = new HashMap<>();
    private final Random rnd = new Random();
    private final Particle.DustOptions purple = new Particle.DustOptions(Color.fromRGB(170, 60, 255), 1.2f);

    public RodListener(ForgottenDepths plugin) { this.plugin = plugin; }

    private String rodKind(Player p, EquipmentSlot hand) {
        ItemStack it = hand == EquipmentSlot.OFF_HAND ? p.getInventory().getItemInOffHand()
                : p.getInventory().getItemInMainHand();
        String id = plugin.items().id(it);
        return (Items.ROD.equals(id) || Items.UNFORGOTTEN.equals(id)) ? id : null;
    }

    private void deny(PlayerFishEvent e, String msg) {
        e.setCancelled(true);
        e.getPlayer().sendActionBar(Component.text(msg, NamedTextColor.DARK_PURPLE));
    }

    @EventHandler
    public void onFish(PlayerFishEvent e) {
        if (e.getState() != PlayerFishEvent.State.FISHING) return;
        Player p = e.getPlayer();
        String kind = rodKind(p, e.getHand());
        if (kind == null) return;

        World w = p.getWorld();
        boolean forgotten = kind.equals(Items.ROD);
        if (forgotten && w.getEnvironment() != World.Environment.NORMAL) {
            deny(e, "The rod is dead weight here. It only works in the Overworld.");
            return;
        }
        if (!forgotten && !plugin.depths().isDepths(w)) {
            deny(e, "The Unforgotten answers only inside The Forgotten Depths.");
            return;
        }
        long now = System.currentTimeMillis();
        long until = cooldownUntil.getOrDefault(p.getUniqueId(), 0L);
        if (now < until) {
            deny(e, "The rod is silent for " + ((until - now + 999) / 1000) + " more seconds.");
            return;
        }
        cooldownUntil.put(p.getUniqueId(), now + plugin.getConfig().getInt("rod.cooldown-seconds", 60) * 1000L);
        track(p, e.getHook(), forgotten);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) { cooldownUntil.remove(e.getPlayer().getUniqueId()); }

    private Team hookTeam() {
        Scoreboard sb = Bukkit.getScoreboardManager().getMainScoreboard();
        Team t = sb.getTeam("fd_hook");
        if (t == null) {
            t = sb.registerNewTeam("fd_hook");
            t.color(NamedTextColor.LIGHT_PURPLE);
        }
        return t;
    }

    /** Glowing purple bobber + the "did a tear open?" loop. */
    private void track(Player p, FishHook hook, boolean forgotten) {
        Team team = hookTeam();
        String entry = hook.getUniqueId().toString();
        team.addEntry(entry);
        hook.setGlowing(true);

        final int rollTicks = forgotten ? plugin.getConfig().getInt("rod.tear-roll-seconds", 5) * 20
                : plugin.getConfig().getInt("rod.unforgotten-delay-seconds", 3) * 20;
        final double chance = forgotten ? plugin.getConfig().getDouble("rod.tear-chance", 0.25) : 1.0;

        new BukkitRunnable() {
            int settled = 0;

            @Override
            public void run() {
                if (!hook.isValid() || !p.isOnline()) {
                    team.removeEntry(entry);
                    cancel();
                    return;
                }
                Location l = hook.getLocation();
                World w = l.getWorld();
                w.spawnParticle(Particle.DUST, l, 2, 0.1, 0.1, 0.1, 0, purple);
                w.spawnParticle(Particle.PORTAL, l, 2, 0.15, 0.15, 0.15, 0.2);

                boolean inWater = hook.isInWater() || l.getBlock().getType() == Material.WATER;
                if (inWater && hook.getVelocity().lengthSquared() < 0.01) settled += 2;
                else settled = 0;

                if (settled >= rollTicks) {
                    settled = 0;
                    if (rnd.nextDouble() < chance) {
                        Location surface = l.clone();
                        hook.remove();
                        team.removeEntry(entry);
                        plugin.portals().open(forgotten ? PortalManager.Kind.ENTER : PortalManager.Kind.EXIT,
                                surface, p.getLocation());
                        p.sendActionBar(Component.text(forgotten
                                ? "Something tears. The water opens." : "A way back opens.",
                                NamedTextColor.LIGHT_PURPLE));
                        cancel();
                    } else if (rnd.nextInt(3) == 0) {
                        p.sendActionBar(Component.text("The water ripples. Nothing answers.", NamedTextColor.GRAY));
                    }
                }
            }
        }.runTaskTimer(plugin, 2L, 2L);
    }
}

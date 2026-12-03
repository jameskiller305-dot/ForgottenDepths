package dev.forgotten.depths;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerBedEnterEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.world.PortalCreateEvent;

/** The Forgotten Curse: no elytra, no portals, no sleeping, and a death penalty. */
public final class RulesListener implements Listener {
    private final ForgottenDepths plugin;

    public RulesListener(ForgottenDepths plugin) { this.plugin = plugin; }

    @EventHandler
    public void onGlide(EntityToggleGlideEvent e) {
        if (e.getEntity() instanceof Player p && e.isGliding() && plugin.depths().isDepths(p.getWorld())) {
            e.setCancelled(true);
            p.sendActionBar(Component.text("The air here will not hold you.", NamedTextColor.DARK_PURPLE));
        }
    }

    @EventHandler
    public void onPortal(PlayerPortalEvent e) {
        if (plugin.depths().isDepths(e.getFrom().getWorld())) {
            e.setCancelled(true);
            e.getPlayer().sendActionBar(Component.text("There is no easy way out.", NamedTextColor.DARK_PURPLE));
        }
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent e) {
        var cause = e.getCause();
        if (plugin.depths().isDepths(e.getFrom().getWorld())
                && (cause == PlayerTeleportEvent.TeleportCause.NETHER_PORTAL
                || cause == PlayerTeleportEvent.TeleportCause.END_PORTAL
                || cause == PlayerTeleportEvent.TeleportCause.END_GATEWAY)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onPortalCreate(PortalCreateEvent e) {
        if (plugin.depths().isDepths(e.getWorld())) e.setCancelled(true);
    }

    @EventHandler
    public void onBed(PlayerBedEnterEvent e) {
        if (plugin.depths().isDepths(e.getBed().getWorld())) {
            e.setCancelled(true);
            e.getPlayer().sendActionBar(Component.text("You cannot sleep here.", NamedTextColor.DARK_PURPLE));
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        Player p = e.getPlayer();
        if (!plugin.depths().isDepths(p.getWorld())) return;
        Location l = p.getLocation();
        Item drop = l.getWorld().dropItemNaturally(l, plugin.items().fragment(p.getName()));
        drop.setInvulnerable(true);
        drop.setUnlimitedLifetime(true);
        drop.setGlowing(true);
    }
}

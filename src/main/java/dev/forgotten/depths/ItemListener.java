package dev.forgotten.depths;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

public final class ItemListener implements Listener {
    private final ForgottenDepths plugin;

    public ItemListener(ForgottenDepths plugin) { this.plugin = plugin; }

    private NamespacedKey vaultKey(Block b) {
        return new NamespacedKey(plugin, "vault_" + b.getX() + "_" + b.getY() + "_" + b.getZ());
    }

    private boolean unlocked(Block b) {
        return b.getChunk().getPersistentDataContainer().has(vaultKey(b), PersistentDataType.BYTE);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        Action a = e.getAction();

        // ---- sealed vaults (trapped chests in the Depths) ----
        Block clicked = e.getClickedBlock();
        if (a == Action.RIGHT_CLICK_BLOCK && clicked != null && clicked.getType() == Material.TRAPPED_CHEST
                && plugin.depths().isDepths(p.getWorld())) {
            if (unlocked(clicked)) return;
            e.setCancelled(true);
            if (e.getHand() != EquipmentSlot.HAND) return;
            ItemStack main = p.getInventory().getItemInMainHand();
            ItemStack off = p.getInventory().getItemInOffHand();
            ItemStack key = plugin.items().is(main, Items.KEY) ? main : plugin.items().is(off, Items.KEY) ? off : null;
            if (key == null) {
                p.sendActionBar(Component.text("The vault is sealed. It wants a Key of the Lost.", NamedTextColor.GOLD));
                p.playSound(p.getLocation(), Sound.BLOCK_CHEST_LOCKED, 1f, 0.6f);
                return;
            }
            if (p.getGameMode() != GameMode.CREATIVE) key.setAmount(key.getAmount() - 1);
            clicked.getChunk().getPersistentDataContainer().set(vaultKey(clicked), PersistentDataType.BYTE, (byte) 1);
            p.playSound(clicked.getLocation(), Sound.BLOCK_VAULT_OPEN_SHUTTER, 1f, 0.8f);
            p.sendActionBar(Component.text("The seal gives way.", NamedTextColor.GOLD));
            if (clicked.getState() instanceof Chest c) p.openInventory(c.getInventory());
            return;
        }

        if (!a.isRightClick()) return;
        ItemStack item = e.getItem();
        String id = plugin.items().id(item);
        if (id == null) return;

        if (id.equals(Items.PEARL)) {
            e.setCancelled(true);
            e.setUseItemInHand(Event.Result.DENY);
            if (throwPearl(p) && p.getGameMode() != GameMode.CREATIVE) item.setAmount(item.getAmount() - 1);
        } else if (id.equals(Items.FRAGMENT)) {
            e.setCancelled(true);
            e.setUseItemInHand(Event.Result.DENY);
            String owner = plugin.items().fragmentOwner(item);
            if (p.getGameMode() != GameMode.CREATIVE) item.setAmount(item.getAmount() - 1);
            p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 200, 1));
            p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 600, 0));
            p.playSound(p.getLocation(), Sound.ENTITY_ALLAY_DEATH, 1f, 0.5f);
            p.sendMessage(Component.text("You hear " + owner + " whisper: \"...keep going...\"",
                    NamedTextColor.LIGHT_PURPLE));
        }
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        Block b = e.getBlock();
        if (b.getType() == Material.TRAPPED_CHEST && plugin.depths().isDepths(b.getWorld())
                && !unlocked(b) && e.getPlayer().getGameMode() != GameMode.CREATIVE) {
            e.setCancelled(true);
            e.getPlayer().sendActionBar(Component.text("The vault shrugs off your tools.", NamedTextColor.GOLD));
        }
    }

    /** Abyssal Pearl: raycast short-range teleport, no fall damage. Returns whether it was consumed. */
    private boolean throwPearl(Player p) {
        double range = plugin.getConfig().getDouble("abyssal-pearl.range", 10);
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection();
        RayTraceResult rr = p.getWorld().rayTraceBlocks(eye, dir, range, FluidCollisionMode.NEVER, true);
        double max = rr == null ? range : Math.max(0, rr.getHitPosition().distance(eye.toVector()) - 0.6);

        Location dest = null;
        for (double d = max; d >= 1.5; d -= 0.5) {
            Location feet = eye.clone().add(dir.clone().multiply(d)).subtract(0, p.getEyeHeight(), 0);
            Block b1 = feet.getBlock(), b2 = feet.clone().add(0, 1, 0).getBlock();
            if (b1.isPassable() && b2.isPassable() && b1.getType() != Material.LAVA && b2.getType() != Material.LAVA) {
                dest = feet;
                break;
            }
        }
        if (dest == null) {
            p.sendActionBar(Component.text("The pearl finds no room to open.", NamedTextColor.GRAY));
            return false;
        }
        dest.setYaw(p.getLocation().getYaw());
        dest.setPitch(p.getLocation().getPitch());

        Location from = p.getLocation();
        Vector step = dest.toVector().subtract(from.toVector());
        int n = 20;
        for (int i = 0; i <= n; i++) {
            Location pt = from.clone().add(step.clone().multiply(i / (double) n)).add(0, 1, 0);
            from.getWorld().spawnParticle(Particle.PORTAL, pt, 4, 0.2, 0.3, 0.2, 0.3);
        }
        p.getWorld().playSound(from, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 0.7f);
        p.teleport(dest);
        p.setFallDistance(0);
        p.getWorld().playSound(dest, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1.2f);
        return true;
    }
}

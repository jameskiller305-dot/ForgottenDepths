package dev.forgotten.depths;

import org.bukkit.Material;
import org.bukkit.block.Barrel;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Structures place empty containers during generation; this fills them the first time the chunk loads.
 *   CHEST         -> Drowned Kingdom loot (keys live here)
 *   TRAPPED_CHEST -> sealed vault in the Shattered Sea (needs Key of the Lost; may hold the Unforgotten rod)
 *   BARREL        -> The Hollow rare-material cache
 *   LECTERN       -> journal volume
 */
public final class LootFiller implements Listener {
    private final ForgottenDepths plugin;

    public LootFiller(ForgottenDepths plugin) { this.plugin = plugin; }

    @EventHandler
    public void onChunk(ChunkLoadEvent e) {
        if (!e.isNewChunk() || !plugin.depths().isDepths(e.getWorld())) return;
        long seed = e.getWorld().getSeed();
        for (BlockState st : e.getChunk().getTileEntities(b -> true, false)) {
            Block b = st.getBlock();
            Random r = new Random(seed ^ (b.getX() * 341873128712L) ^ (b.getZ() * 132897987541L) ^ b.getY());
            switch (b.getType()) {
                case CHEST -> { if (st instanceof Chest c) kingdom(c.getBlockInventory(), r); }
                case TRAPPED_CHEST -> { if (st instanceof Chest c) vault(c.getBlockInventory(), r); }
                case BARREL -> { if (st instanceof Barrel br) hollow(br.getInventory(), r); }
                case LECTERN -> lectern(b, r);
                default -> { }
            }
        }
    }

    private void scatter(Inventory inv, List<ItemStack> loot, Random r) {
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < inv.getSize(); i++) slots.add(i);
        Collections.shuffle(slots, r);
        for (int i = 0; i < loot.size() && i < slots.size(); i++) inv.setItem(slots.get(i), loot.get(i));
    }

    private void maybe(List<ItemStack> l, Random r, double chance, ItemStack it) {
        if (r.nextDouble() < chance) l.add(it);
    }

    private int between(Random r, int a, int b) { return a + r.nextInt(b - a + 1); }

    private void kingdom(Inventory inv, Random r) {
        var cfg = plugin.getConfig();
        List<ItemStack> l = new ArrayList<>();
        maybe(l, r, 0.9, new ItemStack(Material.GOLD_INGOT, between(r, 2, 9)));
        maybe(l, r, 0.8, new ItemStack(Material.PRISMARINE_SHARD, between(r, 4, 12)));
        maybe(l, r, 0.6, new ItemStack(Material.EMERALD, between(r, 1, 4)));
        maybe(l, r, 0.35, new ItemStack(Material.DIAMOND, between(r, 1, 3)));
        maybe(l, r, 0.15, new ItemStack(Material.GOLDEN_APPLE));
        if (r.nextDouble() < 0.5) {
            ItemStack potion = new ItemStack(Material.POTION);
            PotionMeta pm = (PotionMeta) potion.getItemMeta();
            pm.setBasePotionType(PotionType.LONG_WATER_BREATHING);
            potion.setItemMeta(pm);
            l.add(potion);
        }
        maybe(l, r, cfg.getDouble("loot.key-chance", 0.35), plugin.items().keyOfTheLost(1));
        maybe(l, r, 0.2, plugin.items().abyssalPearl(between(r, 1, 3)));
        maybe(l, r, 0.15, plugin.items().journal(between(r, 2, Items.journalCount())));
        scatter(inv, l, r);
    }

    private void vault(Inventory inv, Random r) {
        List<ItemStack> l = new ArrayList<>();
        l.add(new ItemStack(Material.DIAMOND, between(r, 4, 10)));
        l.add(plugin.items().abyssalPearl(between(r, 2, 6)));
        maybe(l, r, 0.8, new ItemStack(Material.NETHERITE_SCRAP, between(r, 1, 4)));
        maybe(l, r, 0.5, new ItemStack(Material.ENCHANTED_GOLDEN_APPLE));
        maybe(l, r, 0.6, new ItemStack(Material.ANCIENT_DEBRIS, between(r, 1, 3)));
        maybe(l, r, plugin.getConfig().getDouble("loot.unforgotten-rod-chance", 0.35), plugin.items().unforgottenRod());
        scatter(inv, l, r);
    }

    private void hollow(Inventory inv, Random r) {
        List<ItemStack> l = new ArrayList<>();
        maybe(l, r, 0.9, new ItemStack(Material.ANCIENT_DEBRIS, between(r, 1, 3)));
        maybe(l, r, 0.7, new ItemStack(Material.NETHERITE_SCRAP, between(r, 1, 2)));
        maybe(l, r, 0.7, new ItemStack(Material.DIAMOND, between(r, 2, 5)));
        maybe(l, r, 0.6, new ItemStack(Material.EMERALD, between(r, 2, 6)));
        maybe(l, r, 0.5, new ItemStack(Material.ECHO_SHARD, between(r, 1, 3)));
        maybe(l, r, 0.4, new ItemStack(Material.AMETHYST_SHARD, between(r, 4, 12)));
        maybe(l, r, 0.08, new ItemStack(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
        scatter(inv, l, r);
    }

    private void lectern(Block b, Random r) {
        boolean spawnLectern = b.getX() == 8 && b.getY() == 66 && b.getZ() == 8;
        int volume = spawnLectern ? 1 : between(r, 2, Items.journalCount());
        if (b.getBlockData() instanceof org.bukkit.block.data.type.Lectern ld) {
            ld.setHasBook(true);
            b.setBlockData(ld, false);
        }
        if (b.getState(false) instanceof org.bukkit.block.Lectern lec) {
            lec.getInventory().setItem(0, plugin.items().journal(volume));
        }
    }
}

package dev.forgotten.depths;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public final class Items {
    public static final String ROD = "forgotten_rod", UNFORGOTTEN = "unforgotten_rod",
            PEARL = "abyssal_pearl", KEY = "key_of_the_lost", FRAGMENT = "fragment", JOURNAL = "journal";

    private final NamespacedKey idKey, ownerKey;

    public Items(ForgottenDepths plugin) {
        idKey = new NamespacedKey(plugin, "item_id");
        ownerKey = new NamespacedKey(plugin, "fragment_owner");
    }

    public static Component line(String text, NamedTextColor color, boolean italic) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, italic);
    }

    /** Returns our custom item id, or null if the stack isn't one of ours. */
    public String id(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(idKey, PersistentDataType.STRING);
    }

    public boolean is(ItemStack item, String id) { return id.equals(id(item)); }

    public String fragmentOwner(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return "someone";
        String s = item.getItemMeta().getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
        return s == null ? "someone" : s;
    }

    private ItemStack make(Material m, String id, Component name, List<Component> lore, boolean glint) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(name);
        meta.lore(lore);
        if (glint) meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(idKey, PersistentDataType.STRING, id);
        it.setItemMeta(meta);
        return it;
    }

    public ItemStack forgottenRod() {
        return make(Material.FISHING_ROD, ROD,
                line("Rod of the Forgotten", NamedTextColor.DARK_PURPLE, false),
                List.of(
                        line("Some things were never meant to be pulled from the depths.", NamedTextColor.GRAY, true),
                        Component.empty(),
                        line("Ability: Dimensional Hook", NamedTextColor.LIGHT_PURPLE, false),
                        line("Cast into water to tear open a way", NamedTextColor.DARK_GRAY, false),
                        line("into The Forgotten Depths.", NamedTextColor.DARK_GRAY, false),
                        line("Overworld only. Cooldown: 60s", NamedTextColor.DARK_GRAY, false)),
                true);
    }

    public ItemStack unforgottenRod() {
        return make(Material.FISHING_ROD, UNFORGOTTEN,
                line("Rod of the Unforgotten", NamedTextColor.AQUA, false),
                List.of(
                        line("What was taken may yet be returned.", NamedTextColor.GRAY, true),
                        Component.empty(),
                        line("Ability: Dimensional Release", NamedTextColor.AQUA, false),
                        line("Cast into water inside The Forgotten Depths", NamedTextColor.DARK_GRAY, false),
                        line("to open a way back out.", NamedTextColor.DARK_GRAY, false)),
                true);
    }

    public ItemStack abyssalPearl(int amount) {
        ItemStack it = make(Material.ENDER_PEARL, PEARL,
                line("Abyssal Pearl", NamedTextColor.DARK_AQUA, false),
                List.of(line("Throw to slip a short distance through the dark.", NamedTextColor.GRAY, true)),
                true);
        it.setAmount(Math.max(1, Math.min(16, amount)));
        return it;
    }

    public ItemStack keyOfTheLost(int amount) {
        ItemStack it = make(Material.TRIAL_KEY, KEY,
                line("Key of the Lost", NamedTextColor.GOLD, false),
                List.of(line("Opens sealed vaults hidden in the Shattered Sea.", NamedTextColor.GRAY, true)),
                true);
        it.setAmount(Math.max(1, amount));
        return it;
    }

    public ItemStack fragment(String ownerName) {
        ItemStack it = make(Material.ECHO_SHARD, FRAGMENT,
                line("Fragment of the Forgotten", NamedTextColor.LIGHT_PURPLE, false),
                List.of(
                        line("What remains of " + ownerName + ".", NamedTextColor.GRAY, true),
                        line("Right-click to hear their last whisper", NamedTextColor.DARK_GRAY, false),
                        line("and borrow their strength.", NamedTextColor.DARK_GRAY, false)),
                true);
        ItemMeta meta = it.getItemMeta();
        meta.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, ownerName);
        it.setItemMeta(meta);
        return it;
    }

    // ---------------------------------------------------------------- journals

    private static final String[][] JOURNALS = {
            {"The Rod Has Chosen",
                    "If you've found this place, then the rod has chosen another. I thought I was the last one. I was wrong."},
            {"The Drowned Kingdom",
                    "They did not flood the kingdom by accident. The king ordered the sea to rise, and the sea obeyed.",
                    "The treasure rooms were never meant to be found. They were meant to be buried deeper than greed could dig."},
            {"What the Library Remembers",
                    "The library keeps the true history. Everyone who found the rod believed it was a way into this place.",
                    "It is not. In the margin of the smiths' ledger: 'We did not build a door. We built a lock.'"},
            {"A Lock, Not A Door",
                    "The rod was never made to find the depths. It was made to keep something inside them.",
                    "Each cast presses the seal a little thinner. I did not understand until I had already cast it."},
            {"The Unforgotten",
                    "There is a second rod. The smiths called it the Unforgotten. It cannot open the way in, only out.",
                    "They hid it in the Shattered Sea behind a sealed vault, and left the key in the kingdom, trusting greed to do what mercy could not."},
            {"The Hollow",
                    "Do not trust the dark of the Hollow. It is not empty.",
                    "The rare things that lie there are pieces of the Thing, shed like skin. I took one. It has whispered in my pocket ever since."},
            {"It Is Watching",
                    "The longer you stay, the more the Depths notice you. The water grows heavy. The dark learns your name.",
                    "I count my days by the pressure in my chest. Do not stay longer than you must."},
            {"Last Entry",
                    "Someone is still here. I hear them writing in rooms I have already searched.",
                    "If you find the Unforgotten, go. And whoever holds the Forgotten rod: please, never cast it again."}
    };

    public static int journalCount() { return JOURNALS.length; }

    /** volume is 1-based. */
    public ItemStack journal(int volume) {
        int i = Math.max(1, Math.min(JOURNALS.length, volume)) - 1;
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) book.getItemMeta();
        meta.title(Component.text(JOURNALS[i][0]));
        meta.author(Component.text("Unknown"));
        List<Component> pages = new ArrayList<>();
        for (int p = 1; p < JOURNALS[i].length; p++) pages.add(Component.text(JOURNALS[i][p]));
        meta.pages(pages);
        meta.getPersistentDataContainer().set(idKey, PersistentDataType.STRING, JOURNAL);
        book.setItemMeta(meta);
        return book;
    }
}

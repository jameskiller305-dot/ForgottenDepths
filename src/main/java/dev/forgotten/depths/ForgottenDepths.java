package dev.forgotten.depths;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.java.JavaPlugin;

public final class ForgottenDepths extends JavaPlugin {
    private Items items;
    private DepthsWorld depths;
    private PortalManager portals;
    private CurseManager curse;

    public Items items() { return items; }
    public DepthsWorld depths() { return depths; }
    public PortalManager portals() { return portals; }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        items = new Items(this);
        depths = new DepthsWorld(this);
        portals = new PortalManager(this);

        var pm = getServer().getPluginManager();
        // LootFiller must be registered BEFORE the world is created (spawn chunks generate on creation)
        pm.registerEvents(new LootFiller(this), this);
        pm.registerEvents(new RodListener(this), this);
        pm.registerEvents(new RulesListener(this), this);
        pm.registerEvents(new ItemListener(this), this);
        pm.registerEvents(portals, this);

        depths.load();
        curse = new CurseManager(this);
        curse.start();

        registerRecipe();
        var cmd = new ForgottenCommand(this);
        getCommand("forgotten").setExecutor(cmd);
        getCommand("forgotten").setTabCompleter(cmd);
    }

    @Override
    public void onDisable() {
        if (portals != null) portals.closeAll();
        if (curse != null) curse.stop();
    }

    private void registerRecipe() {
        if (!getConfig().getBoolean("recipe.enabled", true)) return;
        var key = new NamespacedKey(this, "rod_of_the_forgotten");
        var recipe = new ShapedRecipe(key, items.forgottenRod());
        recipe.shape("AEA", "ERE", "AEA");
        recipe.setIngredient('A', Material.ECHO_SHARD);
        recipe.setIngredient('E', Material.ENDER_EYE);
        recipe.setIngredient('R', Material.FISHING_ROD);
        getServer().addRecipe(recipe);
    }
}

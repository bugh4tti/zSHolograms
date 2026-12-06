package com.zs.holograms;

import org.bukkit.NamespacedKey;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class ZSHolograms extends JavaPlugin {

    private static ZSHolograms instance;
    private HologramManager manager;
    private MenuListener menus;
    private NamespacedKey key;

    public static ZSHolograms get() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        key = new NamespacedKey(this, "hologram");
        ColorUtil.setPapi(getServer().getPluginManager().getPlugin("PlaceholderAPI") != null);

        manager = new HologramManager(this);
        manager.reload();

        menus = new MenuListener(this);
        getServer().getPluginManager().registerEvents(menus, this);

        HoloCommand cmd = new HoloCommand(this);
        PluginCommand pc = getCommand("zsholograms");
        if (pc != null) {
            pc.setExecutor(cmd);
            pc.setTabCompleter(cmd);
        }
        getServer().getPluginManager().registerEvents(new HoloListener(this), this);
        getLogger().info("zSHolograms activado con " + manager.all().size() + " hologramas.");
    }

    @Override
    public void onDisable() {
        for (Player p : getServer().getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof Menu) {
                p.closeInventory();
            }
        }
        if (manager != null) manager.shutdown();
    }

    public HologramManager getManager() {
        return manager;
    }

    public MenuListener menus() {
        return menus;
    }

    public NamespacedKey key() {
        return key;
    }

    public String prefix() {
        return getConfig().getString("messages.prefix", "");
    }

    public String text(String path, Object... args) {
        String m = getConfig().getString("messages." + path, path);
        for (int i = 0; i < args.length; i++) {
            m = m.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return m;
    }

    public String msg(String path, Object... args) {
        return ColorUtil.colorize(prefix() + text(path, args));
    }
}

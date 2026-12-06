package com.zs.holograms;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class HologramManager {

    private record Animation(int interval, List<String> frames) {
    }

    private final ZSHolograms plugin;
    private final File file;
    private final Map<String, Hologram> holograms = new LinkedHashMap<>();
    private final Map<String, Animation> animations = new HashMap<>();
    private final List<BukkitTask> tasks = new ArrayList<>();
    private long tick = 0;

    public HologramManager(ZSHolograms plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "holograms.yml");
    }

    // ---------- Ciclo de vida ----------

    public void reload() {
        shutdown();
        loadAnimations();
        load();
        for (Hologram h : holograms.values()) h.spawn();
        start();
    }

    public void shutdown() {
        for (BukkitTask t : tasks) t.cancel();
        tasks.clear();
        for (Hologram h : holograms.values()) h.despawn();
    }

    private void start() {
        int papiTicks = Math.max(5, plugin.getConfig().getInt("update-ticks.placeholders", 20));

        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            tick += 5;
            for (Hologram h : holograms.values()) {
                h.animate(tick);
                h.refresh(true, false);
            }
        }, 5L, 5L));

        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Hologram h : holograms.values()) h.refresh(false, true);
        }, 20L, papiTicks));

        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Hologram h : holograms.values()) {
                if (!h.isAlive()) h.spawn();
                if (!h.permission.isEmpty()) {
                    for (Player p : Bukkit.getOnlinePlayers()) h.applyVisibility(p);
                }
            }
        }, 40L, 40L));
    }

    // ---------- Datos ----------

    private void load() {
        holograms.clear();
        if (!file.exists()) return;
        YamlConfiguration yc = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yc.getConfigurationSection("holograms");
        if (root == null) return;
        for (String k : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(k);
            if (s == null) continue;
            holograms.put(k.toLowerCase(Locale.ROOT), Hologram.load(k, s));
        }
    }

    public void save() {
        YamlConfiguration yc = new YamlConfiguration();
        for (Hologram h : holograms.values()) {
            h.save(yc.createSection("holograms." + h.name));
        }
        try {
            plugin.getDataFolder().mkdirs();
            yc.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("No se pudo guardar holograms.yml: " + e.getMessage());
        }
    }

    /** Vuelve a spawnear el holograma y guarda todo. */
    public void update(Hologram h) {
        h.spawn();
        save();
    }

    public long tick() {
        return tick;
    }

    private void loadAnimations() {
        animations.clear();
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("animations");
        if (sec == null) return;
        for (String k : sec.getKeys(false)) {
            int iv = Math.max(1, sec.getInt(k + ".interval", 20));
            List<String> frames = sec.getStringList(k + ".frames");
            if (!frames.isEmpty()) animations.put(k, new Animation(iv, frames));
        }
    }

    String applyAnimations(String s) {
        if (animations.isEmpty() || !s.contains("{anim:")) return s;
        for (Map.Entry<String, Animation> en : animations.entrySet()) {
            Animation a = en.getValue();
            int idx = (int) ((tick / Math.max(1, a.interval())) % a.frames().size());
            s = s.replace("{anim:" + en.getKey() + "}", a.frames().get(idx));
        }
        return s;
    }

    // ---------- Acceso ----------

    public Hologram get(String name) {
        return holograms.get(name.toLowerCase(Locale.ROOT));
    }

    public void add(Hologram h) {
        holograms.put(h.name.toLowerCase(Locale.ROOT), h);
    }

    public void remove(String name) {
        Hologram h = holograms.remove(name.toLowerCase(Locale.ROOT));
        if (h != null) h.despawn();
    }

    public Collection<Hologram> all() {
        return holograms.values();
    }

    public List<String> names() {
        List<String> list = new ArrayList<>();
        for (Hologram h : holograms.values()) list.add(h.name);
        return list;
    }

    void spawnInChunk(Chunk c) {
        if (!c.isLoaded()) return;
        for (Hologram h : holograms.values()) {
            if (!h.world.equals(c.getWorld().getName())) continue;
            if ((((int) Math.floor(h.x)) >> 4) != c.getX() || (((int) Math.floor(h.z)) >> 4) != c.getZ()) continue;
            if (!h.isAlive()) h.spawn();
        }
    }

    void applyVisibility(Player p) {
        for (Hologram h : holograms.values()) h.applyVisibility(p);
    }
}

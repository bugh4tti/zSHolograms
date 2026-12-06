package com.zs.holograms;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class HoloListener implements Listener {

    private final ZSHolograms plugin;
    private final Map<UUID, Long> cooldown = new HashMap<>();

    public HoloListener(ZSHolograms plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> plugin.getManager().applyVisibility(p), 20L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        cooldown.remove(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent e) {
        Chunk c = e.getChunk();
        Bukkit.getScheduler().runTaskLater(plugin, () -> plugin.getManager().spawnInChunk(c), 2L);
    }

    @EventHandler
    public void onRightClick(PlayerInteractEntityEvent e) {
        if (!(e.getRightClicked() instanceof Interaction in)) return;
        handle(e.getPlayer(), in);
    }

    @EventHandler
    public void onLeftClick(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Interaction in)) return;
        if (!(e.getDamager() instanceof Player p)) return;
        e.setCancelled(true);
        handle(p, in);
    }

    private void handle(Player p, Interaction in) {
        String name = in.getPersistentDataContainer().get(plugin.key(), PersistentDataType.STRING);
        if (name == null) return;
        Hologram h = plugin.getManager().get(name);
        if (h == null) return;

        long now = System.currentTimeMillis();
        Long last = cooldown.get(p.getUniqueId());
        if (last != null && now - last < 250) return;
        cooldown.put(p.getUniqueId(), now);

        h.runActions(p);
    }
}

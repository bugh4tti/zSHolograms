package com.zs.holograms;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class MenuListener implements Listener {

    private record Prompt(Consumer<String> handler, Runnable cancel) {
    }

    private final ZSHolograms plugin;
    private final Map<UUID, Prompt> prompts = new ConcurrentHashMap<>();

    public MenuListener(ZSHolograms plugin) {
        this.plugin = plugin;
    }

    /** Pide un texto por chat. El jugador puede escribir "cancelar" para volver. */
    public void ask(Player p, String message, Consumer<String> handler, Runnable onCancel) {
        prompts.put(p.getUniqueId(), new Prompt(handler, onCancel));
        Bukkit.getScheduler().runTask(plugin, () -> {
            p.closeInventory();
            p.sendMessage(ColorUtil.colorize(plugin.prefix() + message));
            p.sendMessage(ColorUtil.colorize("&8» &7Escribí &fcancelar &7para volver."));
        });
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent e) {
        Prompt pr = prompts.remove(e.getPlayer().getUniqueId());
        if (pr == null) return;
        e.setCancelled(true);
        final String msg = e.getMessage();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (msg.equalsIgnoreCase("cancelar") || msg.equalsIgnoreCase("cancel")) {
                if (pr.cancel() != null) pr.cancel().run();
                return;
            }
            pr.handler().accept(msg);
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        prompts.remove(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!(top.getHolder() instanceof Menu menu)) return;
        e.setCancelled(true);
        if (e.getClickedInventory() == null || e.getClickedInventory() != top) return;
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (!p.hasPermission("zsholograms.admin")) return;
        menu.click(e);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Menu) {
            e.setCancelled(true);
        }
    }
}

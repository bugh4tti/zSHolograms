package com.zs.holograms;

import net.md_5.bungee.api.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.function.Consumer;

public abstract class Menu implements InventoryHolder {

    protected final ZSHolograms plugin = ZSHolograms.get();
    protected final Player player;
    protected Inventory inv;

    protected Menu(Player player) {
        this.player = player;
    }

    protected void create(int size, String title) {
        inv = Bukkit.createInventory(this, size, ColorUtil.colorize(title));
    }

    protected abstract void build();

    public abstract void click(InventoryClickEvent e);

    public void open() {
        inv.clear();
        build();
        player.openInventory(inv);
    }

    protected void refresh() {
        inv.clear();
        build();
    }

    protected void set(int slot, ItemStack item) {
        if (slot >= 0 && slot < inv.getSize()) inv.setItem(slot, item);
    }

    protected void fillAll() {
        ItemStack pane = ItemBuilder.pane();
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, pane);
    }

    protected void frame() {
        ItemStack pane = ItemBuilder.pane();
        int size = inv.getSize();
        for (int i = 0; i < size; i++) {
            int row = i / 9;
            int col = i % 9;
            if (row == 0 || row == size / 9 - 1 || col == 0 || col == 8) inv.setItem(i, pane);
        }
    }

    protected void say(String text) {
        player.sendMessage(ColorUtil.colorize(plugin.prefix() + text));
    }

    protected void ding() {
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
    }

    protected void ask(String message, Consumer<String> handler, Runnable onCancel) {
        plugin.menus().ask(player, message, handler, onCancel);
    }

    // ---------- Utilidades compartidas ----------

    protected static String fmt(double d) {
        return ObjectLine.fmt(d);
    }

    protected static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    protected static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    protected static String shorten(String s, int max) {
        if (s.length() <= max) return s;
        return s.substring(0, Math.max(1, max - 1)) + "…";
    }

    protected static String kindName(ObjectLine o) {
        return switch (o.kind) {
            case ID -> "Ítem";
            case HEAD -> "Cabeza";
            case BLOCK -> "Bloque";
        };
    }

    /** Vista previa corta de una línea, para usar en lores. */
    protected static String preview(String raw) {
        ObjectLine o = ObjectLine.parse(raw);
        if (o != null) {
            return "&7[" + kindName(o) + "] &f" + shorten(o.value, 24);
        }
        String r = Hologram.render(raw).replace("\n", " ");
        String plain = ChatColor.stripColor(r);
        if (plain.length() <= 34) return r;
        return "&f" + plain.substring(0, 33) + "…";
    }

    @Override
    public Inventory getInventory() {
        return inv;
    }
}

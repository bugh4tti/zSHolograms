package com.zs.holograms;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class AnimMenu extends Menu {

    private final Hologram h;
    private final int idx;

    public AnimMenu(Player player, Hologram h, int idx) {
        super(player);
        this.h = h;
        this.idx = idx;
        create(36, "&8Animación &7» &fLínea #" + (idx + 1));
    }

    private ObjectLine obj() {
        if (idx < 0 || idx >= h.lines.size()) return null;
        return ObjectLine.parse(h.lines.get(idx));
    }

    @Override
    protected void build() {
        frame();
        ObjectLine o = obj();
        if (o == null) return;

        set(4, new ItemBuilder(o.buildItem())
                .name("&d&lAnimaciones &7- Línea #" + (idx + 1))
                .lore("&7Tipo: &f" + kindName(o),
                        "&7Valor: &f" + shorten(o.value, 28),
                        "",
                        "&7Giro: &f" + (o.spin > 0 ? fmt(o.spin) + " s por vuelta" : "no"),
                        "&7Flote: &f" + (o.bob > 0 ? fmt(o.bob) + " bloques" : "no"),
                        "&7Latido: &f" + (o.pulse > 0 ? fmt(o.pulse * 100) + "%" : "no"),
                        "",
                        "&7Los cambios se ven en vivo.")
                .glow().build());

        set(10, ctl(Material.AMETHYST_SHARD, "&d&lTamaño",
                "Tamaño de este objeto.", fmt(o.scale),
                "&e▶ &fClick izquierdo &7» &a+0.1",
                "&e▶ &fClick derecho &7» &c-0.1",
                "&e▶ &fShift + click &7» &7pasos de &f0.5"));
        set(11, ctl(Material.COMPASS, "&b&lGiro",
                "Rota el objeto sobre sí mismo.", o.spin > 0 ? fmt(o.spin) + " s por vuelta" : "&cDesactivado",
                "&e▶ &fClick izquierdo &7» &aMás rápido",
                "&e▶ &fClick derecho &7» &cMás lento",
                "&e▶ &fShift + click &7» &4Desactivar"));
        set(12, ctl(Material.FEATHER, "&f&lFlote",
                "Sube y baja suavemente.", o.bob > 0 ? fmt(o.bob) + " bloques" : "&cDesactivado",
                "&e▶ &fClick izquierdo &7» &aMás alto",
                "&e▶ &fClick derecho &7» &cMás bajo",
                "&e▶ &fShift + click &7» &4Desactivar"));
        set(13, ctl(Material.SLIME_BALL, "&a&lLatido",
                "Se agranda y achica.", o.pulse > 0 ? fmt(o.pulse * 100) + "%" : "&cDesactivado",
                "&e▶ &fClick izquierdo &7» &aMás fuerte",
                "&e▶ &fClick derecho &7» &cMás suave",
                "&e▶ &fShift + click &7» &4Desactivar"));
        set(14, ctl(Material.CLOCK, "&e&lVelocidad de flote y latido",
                "Segundos que dura cada ciclo.", fmt(o.period) + " s por ciclo",
                "&e▶ &fClick izquierdo &7» &aMás rápido",
                "&e▶ &fClick derecho &7» &cMás lento",
                "&e▶ &fShift + click &7» &7Restablecer"));
        set(15, ctl(Material.STICK, "&6&lInclinación",
                "Inclina el objeto hacia adelante.", fmt(o.tilt) + "°",
                "&e▶ &fClick izquierdo &7» &a+15°",
                "&e▶ &fClick derecho &7» &c-15°",
                "&e▶ &fShift + click &7» &7Restablecer"));

        set(19, preset(Material.COMPASS, "&b&lGiro lento", "Gira una vuelta cada 6 segundos."));
        set(20, preset(Material.FEATHER, "&f&lFlotar", "Sube y baja suavemente."));
        set(21, preset(Material.NETHER_STAR, "&d&lGiro + flote", "Gira y flota a la vez."));
        set(22, preset(Material.SLIME_BALL, "&a&lLatido", "Late como un corazón."));
        set(23, preset(Material.FIREWORK_ROCKET, "&c&lGiro rápido", "Gira una vuelta cada 2 segundos."));
        set(24, new ItemBuilder(Material.BARRIER)
                .name("&4&lQuitar animaciones")
                .lore("&7Desactiva giro, flote y latido.", "", "&e▶ &fClick &7» &4Quitar")
                .build());

        set(31, new ItemBuilder(Material.ARROW)
                .name("&e&l« Volver")
                .lore("&7Volver a la línea.")
                .build());
    }

    private ItemStack ctl(Material m, String title, String desc, String current,
                          String l1, String l2, String l3) {
        return new ItemBuilder(m).name(title)
                .lore("&7" + desc, "", "&7Actual: &f" + current, "", l1, l2, l3)
                .build();
    }

    private ItemStack preset(Material m, String title, String desc) {
        return new ItemBuilder(m).name(title)
                .lore("&8Preajuste", "", "&7" + desc, "", "&e▶ &fClick &7» &aAplicar")
                .build();
    }

    private void save(ObjectLine o) {
        h.lines.set(idx, o.toRaw());
        plugin.getManager().update(h);
        refresh();
    }

    @Override
    public void click(InventoryClickEvent e) {
        int slot = e.getSlot();
        ObjectLine o = obj();
        if (o == null) {
            new LinesMenu(player, h, 0).open();
            return;
        }
        ding();

        if (slot == 31) {
            new LineMenu(player, h, idx).open();
            return;
        }

        ClickType t = e.getClick();
        boolean left = t == ClickType.LEFT || t == ClickType.SHIFT_LEFT;
        boolean right = t == ClickType.RIGHT || t == ClickType.SHIFT_RIGHT;
        boolean shift = t.isShiftClick();
        boolean changed = true;

        switch (slot) {
            case 10 -> {
                if (left) o.scale = clamp(round2(o.scale + (shift ? 0.5 : 0.1)), 0.1, 20);
                else if (right) o.scale = clamp(round2(o.scale - (shift ? 0.5 : 0.1)), 0.1, 20);
                else changed = false;
            }
            case 11 -> {
                if (shift) o.spin = 0;
                else if (left) o.spin = o.spin <= 0 ? 6 : Math.max(1, o.spin - 0.5);
                else if (right) o.spin = o.spin <= 0 ? 6 : Math.min(60, o.spin + 0.5);
                else changed = false;
            }
            case 12 -> {
                if (shift) o.bob = 0;
                else if (left) o.bob = o.bob <= 0 ? 0.08 : Math.min(2, round2(o.bob + 0.02));
                else if (right) o.bob = Math.max(0, round2(o.bob - 0.02));
                else changed = false;
            }
            case 13 -> {
                if (shift) o.pulse = 0;
                else if (left) o.pulse = o.pulse <= 0 ? 0.1 : Math.min(1, round2(o.pulse + 0.05));
                else if (right) o.pulse = Math.max(0, round2(o.pulse - 0.05));
                else changed = false;
            }
            case 14 -> {
                if (shift) o.period = 2;
                else if (left) o.period = Math.max(1, o.period - 0.25);
                else if (right) o.period = Math.min(20, o.period + 0.25);
                else changed = false;
            }
            case 15 -> {
                if (shift) o.tilt = 0;
                else if (left) o.tilt = Math.min(180, o.tilt + 15);
                else if (right) o.tilt = Math.max(-180, o.tilt - 15);
                else changed = false;
            }
            case 19 -> {
                o.spin = 6;
                o.bob = 0;
                o.pulse = 0;
            }
            case 20 -> {
                o.spin = 0;
                o.bob = 0.08;
                o.pulse = 0;
                o.period = 2;
            }
            case 21 -> {
                o.spin = 6;
                o.bob = 0.08;
                o.pulse = 0;
                o.period = 2;
            }
            case 22 -> {
                o.spin = 0;
                o.bob = 0;
                o.pulse = 0.15;
                o.period = 1.5;
            }
            case 23 -> {
                o.spin = 2;
                o.bob = 0;
                o.pulse = 0;
            }
            case 24 -> {
                o.spin = 0;
                o.bob = 0;
                o.pulse = 0;
            }
            default -> changed = false;
        }

        if (changed) save(o);
    }
}

package com.zs.holograms;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LinesMenu extends Menu {

    private static final int[] SLOTS = MainMenu.SLOTS;

    private final Hologram h;
    private int page;
    private int pages = 1;

    public LinesMenu(Player player, Hologram h, int page) {
        super(player);
        this.h = h;
        this.page = page;
        create(54, "&8Líneas &7» &f" + h.name);
    }

    @Override
    protected void build() {
        frame();

        int per = SLOTS.length;
        pages = Math.max(1, (int) Math.ceil(h.lines.size() / (double) per));
        if (page >= pages) page = pages - 1;
        if (page < 0) page = 0;

        set(4, new ItemBuilder(Material.WRITABLE_BOOK)
                .name("&e&lLíneas de &f" + h.name)
                .lore("&7Líneas: &f" + h.lines.size(),
                        "",
                        "&7Tocá una línea para editarla,",
                        "&7moverla, duplicarla o animarla.")
                .glow().build());

        for (int i = 0; i < per; i++) {
            int idx = page * per + i;
            if (idx >= h.lines.size()) break;
            set(SLOTS[i], lineItem(idx));
        }

        if (page > 0) {
            set(45, new ItemBuilder(Material.ARROW).name("&e&l« Página anterior")
                    .lore("&7Ir a la página &f" + page).build());
        }
        if (page < pages - 1) {
            set(53, new ItemBuilder(Material.ARROW).name("&e&lPágina siguiente »")
                    .lore("&7Ir a la página &f" + (page + 2)).build());
        }

        set(46, new ItemBuilder(Material.OAK_SIGN).name("&a&lAñadir texto")
                .lore("&7Agrega una línea de texto.", "&7Admite colores, hex y degradados.", "", "&e▶ &fClick &7» &aAñadir").build());
        set(47, new ItemBuilder(Material.DIAMOND).name("&b&lAñadir ítem")
                .lore("&7Agrega cualquier ítem del juego.", "&7Ej: &fdiamond_pickaxe &7o un alias.", "", "&e▶ &fClick &7» &aAñadir").build());
        set(48, new ItemBuilder(Material.PLAYER_HEAD).name("&d&lAñadir cabeza")
                .lore("&7Cabeza de jugador o personalizada.", "&7Nombre, base64, URL o hash.", "", "&e▶ &fClick &7» &aAñadir").build());
        set(49, new ItemBuilder(Material.ARROW).name("&e&l« Volver")
                .lore("&7Volver al editor del holograma.").build());
        set(50, new ItemBuilder(Material.GRASS_BLOCK).name("&2&lAñadir bloque")
                .lore("&7Agrega un bloque 3D.", "&7Ej: &fgold_block", "", "&e▶ &fClick &7» &aAñadir").build());
        set(51, new ItemBuilder(Material.STRING).name("&7&lAñadir separación")
                .lore("&7Agrega un espacio vacío entre líneas.", "", "&e▶ &fClick &7» &aAñadir").build());
    }

    private org.bukkit.inventory.ItemStack lineItem(int idx) {
        String raw = h.lines.get(idx);
        ObjectLine o = ObjectLine.parse(raw);
        ItemBuilder b;
        List<String> lore = new ArrayList<>();

        if (o != null) {
            b = new ItemBuilder(o.buildItem());
            lore.add("&8Línea de objeto");
            lore.add("");
            lore.add("&7Tipo: &f" + kindName(o));
            lore.add("&7Valor: &f" + shorten(o.value, 28));
            lore.add("&7Tamaño: &f" + fmt(o.scale));
            lore.add("&7Animación: " + (o.animated() ? "&aActiva" : "&cNinguna"));
        } else if (raw.trim().toLowerCase(Locale.ROOT).startsWith("{space")) {
            b = new ItemBuilder(Material.STRING);
            lore.add("&8Separación");
            lore.add("");
            lore.add("&7Valor: &f" + shorten(raw.trim(), 28));
        } else {
            b = new ItemBuilder(Material.PAPER);
            lore.add("&8Línea de texto");
            lore.add("");
            lore.add("&7Contenido:");
            lore.add("&8 » &r" + preview(raw));
        }
        lore.add("");
        lore.add("&e▶ &fClick &7» &aEditar esta línea");

        return b.name("&f&lLínea #" + (idx + 1)).lore(lore).build();
    }

    private void reopen() {
        new LinesMenu(player, h, page).open();
    }

    private void reopenLast() {
        int last = Math.max(0, (h.lines.size() - 1) / SLOTS.length);
        new LinesMenu(player, h, last).open();
    }

    @Override
    public void click(InventoryClickEvent e) {
        int slot = e.getSlot();
        ding();

        if (slot == 45 && page > 0) {
            page--;
            refresh();
            return;
        }
        if (slot == 53 && page < pages - 1) {
            page++;
            refresh();
            return;
        }

        switch (slot) {
            case 46 -> ask("&7Escribí el &ftexto &7de la nueva línea &8(admite colores, hex y degradados)",
                    in -> {
                        h.lines.add(in);
                        plugin.getManager().update(h);
                        reopenLast();
                    },
                    this::reopen);
            case 47 -> ask("&7Escribí el &fID del ítem &8(ej: diamond_pickaxe o un alias como pico)",
                    in -> {
                        ObjectLine o = new ObjectLine(ObjectLine.Kind.ID, in.trim());
                        if (!o.valid()) {
                            say("&cÍtem inválido: &f" + in.trim());
                            reopen();
                            return;
                        }
                        h.lines.add(o.toRaw());
                        plugin.getManager().update(h);
                        reopenLast();
                    },
                    this::reopen);
            case 48 -> ask("&7Escribí el &fnombre de un jugador&7, o el &fbase64&7, la &fURL &7o el &fhash &7de la textura",
                    in -> {
                        ObjectLine o = new ObjectLine(ObjectLine.Kind.HEAD, in.trim());
                        if (!o.valid()) {
                            say("&cValor de cabeza inválido.");
                            reopen();
                            return;
                        }
                        h.lines.add(o.toRaw());
                        plugin.getManager().update(h);
                        reopenLast();
                    },
                    this::reopen);
            case 49 -> new EditMenu(player, h).open();
            case 50 -> ask("&7Escribí el &fID del bloque &8(ej: gold_block)",
                    in -> {
                        ObjectLine o = new ObjectLine(ObjectLine.Kind.BLOCK, in.trim());
                        if (!o.valid()) {
                            say("&cBloque inválido: &f" + in.trim());
                            reopen();
                            return;
                        }
                        h.lines.add(o.toRaw());
                        plugin.getManager().update(h);
                        reopenLast();
                    },
                    this::reopen);
            case 51 -> {
                h.lines.add("{space:0.5}");
                plugin.getManager().update(h);
                reopenLast();
            }
            default -> {
                for (int i = 0; i < SLOTS.length; i++) {
                    if (SLOTS[i] != slot) continue;
                    int idx = page * SLOTS.length + i;
                    if (idx < h.lines.size()) new LineMenu(player, h, idx).open();
                    return;
                }
            }
        }
    }
}

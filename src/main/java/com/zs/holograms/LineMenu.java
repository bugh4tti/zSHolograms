package com.zs.holograms;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Collections;

public class LineMenu extends Menu {

    private final Hologram h;
    private final int idx;
    private boolean deleteArmed = false;

    public LineMenu(Player player, Hologram h, int idx) {
        super(player);
        this.h = h;
        this.idx = idx;
        create(27, "&8Línea #" + (idx + 1) + " &7» &f" + h.name);
    }

    @Override
    protected void build() {
        fillAll();
        if (idx >= h.lines.size()) return;

        String raw = h.lines.get(idx);
        ObjectLine o = ObjectLine.parse(raw);

        ItemStack head;
        if (o != null) {
            head = new ItemBuilder(o.buildItem())
                    .name("&f&lLínea #" + (idx + 1))
                    .lore("&8Línea de objeto", "",
                            "&7Tipo: &f" + kindName(o),
                            "&7Valor: &f" + shorten(o.value, 28),
                            "&7Tamaño: &f" + fmt(o.scale),
                            "&7Animación: " + (o.animated() ? "&aActiva" : "&cNinguna"))
                    .build();
        } else {
            head = new ItemBuilder(Material.PAPER)
                    .name("&f&lLínea #" + (idx + 1))
                    .lore("&8Línea de texto", "", "&7Contenido:", "&8 » &r" + preview(raw))
                    .build();
        }
        set(4, head);

        set(10, new ItemBuilder(Material.WRITABLE_BOOK)
                .name("&e&lEditar contenido")
                .lore(o != null
                                ? new String[]{"&7Cambia el ítem, la cabeza o el", "&7bloque de esta línea.", "", "&e▶ &fClick &7» &aEditar"}
                                : new String[]{"&7Cambia el texto de esta línea.", "", "&e▶ &fClick &7» &aEditar"})
                .build());

        set(11, idx > 0
                ? new ItemBuilder(Material.ARROW).name("&a&lSubir")
                .lore("&7Mueve la línea una posición", "&7hacia arriba.", "", "&e▶ &fClick &7» &aSubir").build()
                : new ItemBuilder(Material.GRAY_DYE).name("&8&lSubir")
                .lore("&7Ya es la primera línea.").build());

        set(12, idx < h.lines.size() - 1
                ? new ItemBuilder(Material.ARROW).name("&c&lBajar")
                .lore("&7Mueve la línea una posición", "&7hacia abajo.", "", "&e▶ &fClick &7» &cBajar").build()
                : new ItemBuilder(Material.GRAY_DYE).name("&8&lBajar")
                .lore("&7Ya es la última línea.").build());

        set(13, new ItemBuilder(Material.BOOK)
                .name("&9&lDuplicar")
                .lore("&7Crea una copia justo debajo.", "", "&e▶ &fClick &7» &aDuplicar")
                .build());

        if (o != null) {
            set(14, new ItemBuilder(Material.NETHER_STAR)
                    .name("&d&lAnimaciones")
                    .lore("&7Giro, flote, latido, tamaño",
                            "&7e inclinación de este objeto.",
                            "",
                            "&7Estado: " + (o.animated() ? "&aActiva" : "&cNinguna"),
                            "",
                            "&e▶ &fClick &7» &aAbrir animaciones")
                    .glow().build());
        } else {
            set(14, new ItemBuilder(Material.GRAY_DYE)
                    .name("&8&lAnimaciones")
                    .lore("&7Solo disponible para líneas de", "&7ítem, cabeza o bloque.")
                    .build());
        }

        if (h.lines.size() <= 1) {
            set(16, new ItemBuilder(Material.BARRIER)
                    .name("&8&lEliminar")
                    .lore("&7Un holograma necesita al", "&7menos una línea.")
                    .build());
        } else if (deleteArmed) {
            set(16, new ItemBuilder(Material.TNT)
                    .name("&4&l¿Seguro?")
                    .lore("&cSe elimina esta línea.", "", "&e▶ &fClick otra vez &7» &4Eliminar")
                    .glow().build());
        } else {
            set(16, new ItemBuilder(Material.TNT)
                    .name("&c&lEliminar línea")
                    .lore("&7Borra esta línea.", "", "&e▶ &fClick &7» &cEliminar")
                    .build());
        }

        set(22, new ItemBuilder(Material.ARROW)
                .name("&e&l« Volver")
                .lore("&7Volver a la lista de líneas.")
                .build());
    }

    private void backToLines() {
        new LinesMenu(player, h, idx / MainMenu.SLOTS.length).open();
    }

    @Override
    public void click(InventoryClickEvent e) {
        int slot = e.getSlot();
        ding();

        if (idx >= h.lines.size()) {
            backToLines();
            return;
        }

        if (slot != 16 && deleteArmed) {
            deleteArmed = false;
            refresh();
        }

        String raw = h.lines.get(idx);
        ObjectLine o = ObjectLine.parse(raw);

        switch (slot) {
            case 10 -> {
                if (o != null) {
                    ask("&7Escribí el nuevo valor: &f" + kindName(o).toLowerCase() + " &8(ID, nombre, base64, URL o hash según el tipo)",
                            in -> {
                                ObjectLine n = ObjectLine.parse(h.lines.get(idx));
                                if (n == null) {
                                    new LineMenu(player, h, idx).open();
                                    return;
                                }
                                n.value = in.trim();
                                if (!n.valid()) {
                                    say("&cValor inválido: &f" + in.trim());
                                    new LineMenu(player, h, idx).open();
                                    return;
                                }
                                h.lines.set(idx, n.toRaw());
                                plugin.getManager().update(h);
                                new LineMenu(player, h, idx).open();
                            },
                            () -> new LineMenu(player, h, idx).open());
                } else {
                    ask("&7Escribí el nuevo &ftexto &7para la línea &f#" + (idx + 1),
                            in -> {
                                h.lines.set(idx, in);
                                plugin.getManager().update(h);
                                new LineMenu(player, h, idx).open();
                            },
                            () -> new LineMenu(player, h, idx).open());
                }
            }
            case 11 -> {
                if (idx <= 0) return;
                Collections.swap(h.lines, idx, idx - 1);
                plugin.getManager().update(h);
                new LineMenu(player, h, idx - 1).open();
            }
            case 12 -> {
                if (idx >= h.lines.size() - 1) return;
                Collections.swap(h.lines, idx, idx + 1);
                plugin.getManager().update(h);
                new LineMenu(player, h, idx + 1).open();
            }
            case 13 -> {
                h.lines.add(idx + 1, raw);
                plugin.getManager().update(h);
                new LineMenu(player, h, idx + 1).open();
            }
            case 14 -> {
                if (o != null) new AnimMenu(player, h, idx).open();
            }
            case 16 -> {
                if (h.lines.size() <= 1) return;
                if (!deleteArmed) {
                    deleteArmed = true;
                    refresh();
                } else {
                    h.lines.remove(idx);
                    plugin.getManager().update(h);
                    backToLines();
                }
            }
            case 22 -> backToLines();
            default -> {
            }
        }
    }
}

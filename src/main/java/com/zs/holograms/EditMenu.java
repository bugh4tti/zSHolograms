package com.zs.holograms;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public class EditMenu extends Menu {

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_\\-]{1,32}");
    private static final List<String> BG_PRESETS =
            List.of("none", "default", "#000000:80", "#000000:170", "#0B1E3F:150");

    private final Hologram h;
    private boolean deleteArmed = false;

    public EditMenu(Player player, Hologram h) {
        super(player);
        this.h = h;
        create(54, "&8Editando &7» &f" + h.name);
    }

    // ---------- Construcción ----------

    @Override
    protected void build() {
        frame();

        set(4, new ItemBuilder(Material.NAME_TAG)
                .name("<gradient:#00C6FF:#7B2FFF>&l" + h.name + "</gradient>")
                .lore("&8Panel de edición",
                        "",
                        "&7Mundo: &f" + h.world,
                        "&7Posición: &f" + fmt(h.x) + "&7, &f" + fmt(h.y) + "&7, &f" + fmt(h.z),
                        "&7Líneas: &f" + h.lines.size())
                .glow().build());

        set(10, new ItemBuilder(Material.WRITABLE_BOOK)
                .name("&e&lLíneas")
                .lore("&7Agregá, editá, ordená y animá",
                        "&7las líneas de este holograma.",
                        "&7Podés poner texto, ítems, cabezas",
                        "&7y bloques.",
                        "",
                        "&7Líneas: &f" + h.lines.size(),
                        "",
                        "&e▶ &fClick &7» &aAbrir líneas")
                .build());

        set(11, num(Material.AMETHYST_SHARD, "&d&lTamaño", "Tamaño de todo el holograma.",
                fmt(h.scale), "0.1", "0.5"));
        set(12, num(Material.LADDER, "&6&lSeparación de líneas", "Espacio entre una línea y la siguiente.",
                fmt(h.spacing), "0.01", "0.05"));
        set(13, cycle(Material.ENDER_EYE, "&b&lBillboard", "Hacia dónde mira el holograma.",
                billboardLabel()));
        set(14, cycle(Material.OAK_SIGN, "&f&lAlineación", "Alineación del texto.",
                alignmentLabel()));
        set(15, new ItemBuilder(Material.BLACK_DYE)
                .name("&8&lFondo")
                .lore("&7Fondo detrás del texto.",
                        "",
                        "&7Actual: &f" + backgroundLabel(),
                        "",
                        "&e▶ &fClick izquierdo &7» &aCambiar preset",
                        "&e▶ &fClick derecho &7» &bEscribir color")
                .build());
        set(16, num(Material.SPYGLASS, "&3&lDistancia de vista", "A cuántos bloques se ve el holograma.",
                fmt(h.viewDistance), "8", "32"));

        set(19, toggle(Material.COAL, "&7&lSombra", "Sombra detrás de las letras.", h.shadow));
        set(20, toggle(Material.GLASS, "&f&lVer a través", "El texto se ve a través de los bloques.", h.seeThrough));
        set(21, toggle(Material.GLOWSTONE_DUST, "&e&lBrillo máximo", "Ignora la luz del lugar.", h.fullbright));
        set(22, toggle(Material.LEVER, "&c&lHitbox / Click", "Zona clickeable para ejecutar acciones.", h.clickable));

        List<String> actionsLore = new ArrayList<>();
        actionsLore.add("&7Se ejecutan al hacer click");
        actionsLore.add("&7en el holograma.");
        actionsLore.add("");
        if (h.actions.isEmpty()) {
            actionsLore.add("&7Actuales: &cninguna");
        } else {
            actionsLore.add("&7Actuales:");
            int n = Math.min(5, h.actions.size());
            for (int i = 0; i < n; i++) actionsLore.add("&8 " + (i + 1) + ". &f" + shorten(h.actions.get(i), 32));
            if (h.actions.size() > n) actionsLore.add("&8 ... y &f" + (h.actions.size() - n) + " &7más");
        }
        actionsLore.add("");
        actionsLore.add("&e▶ &fClick izquierdo &7» &aAgregar");
        actionsLore.add("&e▶ &fClick derecho &7» &cQuitar la última");
        actionsLore.add("&e▶ &fShift + derecho &7» &4Quitar todas");
        set(23, new ItemBuilder(Material.COMMAND_BLOCK).name("&6&lAcciones de click").lore(actionsLore).build());

        set(24, new ItemBuilder(Material.TRIPWIRE_HOOK)
                .name("&a&lPermiso de visibilidad")
                .lore("&7Solo los jugadores con este",
                        "&7permiso ven el holograma.",
                        "",
                        "&7Actual: &f" + (h.permission.isEmpty() ? "ninguno" : h.permission),
                        "",
                        "&e▶ &fClick izquierdo &7» &aCambiar",
                        "&e▶ &fClick derecho &7» &cQuitar")
                .build());

        set(25, new ItemBuilder(Material.BOOK)
                .name("&9&lCopiar holograma")
                .lore("&7Crea una copia exacta con", "&7otro nombre.", "", "&e▶ &fClick &7» &aCopiar")
                .build());

        set(28, new ItemBuilder(Material.ENDER_PEARL)
                .name("&5&lMover aquí")
                .lore("&7Mueve el holograma a donde", "&7estás parado.", "", "&e▶ &fClick &7» &aMover")
                .build());
        set(29, new ItemBuilder(Material.COMPASS)
                .name("&b&lIr al holograma")
                .lore("&7Te teletransporta al holograma.", "", "&e▶ &fClick &7» &bTeletransportarme")
                .build());

        set(49, new ItemBuilder(Material.ARROW)
                .name("&e&l« Volver")
                .lore("&7Volver al menú principal.")
                .build());

        if (deleteArmed) {
            set(52, new ItemBuilder(Material.TNT)
                    .name("&4&l¿Seguro?")
                    .lore("&cEsto elimina el holograma", "&cpara siempre.", "", "&e▶ &fClick otra vez &7» &4Eliminar")
                    .glow().build());
        } else {
            set(52, new ItemBuilder(Material.TNT)
                    .name("&c&lEliminar holograma")
                    .lore("&7Borra este holograma.", "", "&e▶ &fClick &7» &cEliminar")
                    .build());
        }
    }

    // ---------- Items de control ----------

    private ItemStack num(Material m, String title, String desc, String current, String step, String shiftStep) {
        return new ItemBuilder(m).name(title)
                .lore("&7" + desc,
                        "",
                        "&7Actual: &f" + current,
                        "",
                        "&e▶ &fClick izquierdo &7» &a+" + step,
                        "&e▶ &fClick derecho &7» &c-" + step,
                        "&e▶ &fShift + click &7» &7pasos de &f" + shiftStep)
                .build();
    }

    private ItemStack cycle(Material m, String title, String desc, String current) {
        return new ItemBuilder(m).name(title)
                .lore("&7" + desc,
                        "",
                        "&7Actual: &f" + current,
                        "",
                        "&e▶ &fClick izquierdo &7» &aSiguiente",
                        "&e▶ &fClick derecho &7» &cAnterior")
                .build();
    }

    private ItemStack toggle(Material m, String title, String desc, boolean on) {
        return new ItemBuilder(m).name(title)
                .lore("&7" + desc,
                        "",
                        "&7Estado: " + (on ? "&a✔ Activado" : "&c✘ Desactivado"),
                        "",
                        "&e▶ &fClick &7» &aCambiar")
                .build();
    }

    private String billboardLabel() {
        return switch (h.billboard) {
            case FIXED -> "Fijo";
            case VERTICAL -> "Vertical";
            case HORIZONTAL -> "Horizontal";
            default -> "Siempre mira al jugador";
        };
    }

    private String alignmentLabel() {
        return switch (h.alignment) {
            case LEFT -> "Izquierda";
            case RIGHT -> "Derecha";
            default -> "Centrado";
        };
    }

    private String backgroundLabel() {
        if (h.background.equalsIgnoreCase("none")) return "Sin fondo";
        if (h.background.equalsIgnoreCase("default")) return "Normal de Minecraft";
        String[] p = h.background.split(":");
        return p[0] + (p.length > 1 ? " (alpha " + p[1] + ")" : "");
    }

    // ---------- Clicks ----------

    private void changed() {
        plugin.getManager().update(h);
        refresh();
    }

    private void reopen() {
        new EditMenu(player, h).open();
    }

    @Override
    public void click(InventoryClickEvent e) {
        int slot = e.getSlot();
        ClickType type = e.getClick();
        boolean left = type == ClickType.LEFT || type == ClickType.SHIFT_LEFT;
        boolean right = type == ClickType.RIGHT || type == ClickType.SHIFT_RIGHT;
        boolean shift = type.isShiftClick();
        double dir = left ? 1 : (right ? -1 : 0);

        ding();

        if (slot != 52 && deleteArmed) {
            deleteArmed = false;
            refresh();
        }

        switch (slot) {
            case 10 -> new LinesMenu(player, h, 0).open();

            case 11 -> {
                if (dir == 0) return;
                h.scale = clamp(round2(h.scale + dir * (shift ? 0.5 : 0.1)), 0.1, 50);
                changed();
            }
            case 12 -> {
                if (dir == 0) return;
                h.spacing = clamp(round2(h.spacing + dir * (shift ? 0.05 : 0.01)), 0, 5);
                changed();
            }
            case 13 -> {
                if (dir == 0) return;
                Display.Billboard[] vals = Display.Billboard.values();
                h.billboard = vals[(h.billboard.ordinal() + (right ? -1 : 1) + vals.length) % vals.length];
                changed();
            }
            case 14 -> {
                if (dir == 0) return;
                TextDisplay.TextAlignment[] vals = TextDisplay.TextAlignment.values();
                h.alignment = vals[(h.alignment.ordinal() + (right ? -1 : 1) + vals.length) % vals.length];
                changed();
            }
            case 15 -> {
                if (right) {
                    ask("&7Escribí el fondo: &fnone&7, &fdefault &7o un color &f#RRGGBB &7con alpha opcional &8(0-255)",
                            in -> {
                                setBackground(in);
                                reopen();
                            },
                            this::reopen);
                } else if (left) {
                    int i = BG_PRESETS.indexOf(h.background);
                    h.background = BG_PRESETS.get((i + 1) % BG_PRESETS.size());
                    changed();
                }
            }
            case 16 -> {
                if (dir == 0) return;
                h.viewDistance = clamp(h.viewDistance + dir * (shift ? 32 : 8), 1, 512);
                changed();
            }

            case 19 -> {
                h.shadow = !h.shadow;
                changed();
            }
            case 20 -> {
                h.seeThrough = !h.seeThrough;
                changed();
            }
            case 21 -> {
                h.fullbright = !h.fullbright;
                changed();
            }
            case 22 -> {
                h.clickable = !h.clickable;
                changed();
            }

            case 23 -> {
                if (left) {
                    ask("&7Escribí la acción: &fplayer <comando>&7, &fconsole <comando> &7o &fmessage <texto> &8(ej: player spawn)",
                            in -> {
                                addAction(in);
                                reopen();
                            },
                            this::reopen);
                } else if (right) {
                    if (shift) {
                        h.actions.clear();
                        changed();
                    } else if (!h.actions.isEmpty()) {
                        h.actions.remove(h.actions.size() - 1);
                        changed();
                    }
                }
            }
            case 24 -> {
                if (left) {
                    ask("&7Escribí el &fpermiso &7necesario para ver el holograma",
                            in -> {
                                h.permission = in.trim();
                                plugin.getManager().update(h);
                                reopen();
                            },
                            this::reopen);
                } else if (right) {
                    h.permission = "";
                    changed();
                }
            }
            case 25 -> ask("&7Escribí el &fnombre &7de la copia",
                    in -> {
                        String name = in.trim();
                        if (!NAME.matcher(name).matches()) {
                            say("&cNombre inválido.");
                            reopen();
                            return;
                        }
                        if (plugin.getManager().get(name) != null) {
                            say("&cYa existe un holograma llamado &f" + name + "&c.");
                            reopen();
                            return;
                        }
                        Hologram copy = h.copyAs(name);
                        plugin.getManager().add(copy);
                        plugin.getManager().update(copy);
                        say("&aHolograma &f" + name + " &acreado.");
                        new EditMenu(player, copy).open();
                    },
                    this::reopen);

            case 28 -> {
                Location l = player.getLocation().add(0, 1.5, 0);
                l.setPitch(0f);
                h.setLocation(l);
                changed();
            }
            case 29 -> {
                Location l = h.location();
                if (l == null) {
                    say("&cEl mundo &f" + h.world + " &cno está cargado.");
                    return;
                }
                player.teleport(l);
                player.closeInventory();
            }

            case 49 -> new MainMenu(player, 0).open();

            case 52 -> {
                if (!deleteArmed) {
                    deleteArmed = true;
                    refresh();
                } else {
                    plugin.getManager().remove(h.name);
                    plugin.getManager().save();
                    say("&aHolograma &f" + h.name + " &aeliminado.");
                    new MainMenu(player, 0).open();
                }
            }

            default -> {
            }
        }
    }

    private void setBackground(String input) {
        String[] p = input.trim().split("\\s+");
        if (p[0].equalsIgnoreCase("none") || p[0].equalsIgnoreCase("default")) {
            h.background = p[0].toLowerCase(Locale.ROOT);
        } else if (p[0].matches("#?[0-9a-fA-F]{6}")) {
            int alpha = 100;
            if (p.length > 1) {
                try {
                    alpha = Math.max(0, Math.min(255, Integer.parseInt(p[1])));
                } catch (NumberFormatException ignored) {
                }
            }
            h.background = "#" + p[0].replace("#", "").toUpperCase(Locale.ROOT) + ":" + alpha;
        } else {
            say("&cValor inválido.");
            return;
        }
        plugin.getManager().update(h);
    }

    private void addAction(String input) {
        String[] p = input.trim().split("\\s+", 2);
        String type = p[0].toUpperCase(Locale.ROOT);
        if (p.length < 2 || !List.of("PLAYER", "CONSOLE", "MESSAGE").contains(type)) {
            say("&cFormato inválido. Ejemplo: &fplayer spawn");
            return;
        }
        h.actions.add(type + ":" + p[1]);
        h.clickable = true;
        plugin.getManager().update(h);
    }
                       }

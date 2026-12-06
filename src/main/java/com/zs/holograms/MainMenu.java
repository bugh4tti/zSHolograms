package com.zs.holograms;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public class MainMenu extends Menu {

    static final int[] SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_\\-]{1,32}");

    private int page;
    private int pages = 1;
    private final List<Hologram> shown = new ArrayList<>();

    public MainMenu(Player player, int page) {
        super(player);
        this.page = page;
        create(54, "&8zSHolograms &7» &fMenú principal");
    }

    @Override
    protected void build() {
        frame();

        List<Hologram> all = new ArrayList<>(plugin.getManager().all());
        all.sort(Comparator.comparing(h -> h.name.toLowerCase(Locale.ROOT)));

        int per = SLOTS.length;
        pages = Math.max(1, (int) Math.ceil(all.size() / (double) per));
        if (page >= pages) page = pages - 1;
        if (page < 0) page = 0;

        set(4, new ItemBuilder(Material.NETHER_STAR)
                .name("<gradient:#00C6FF:#7B2FFF>&lzSHolograms</gradient>")
                .lore("&7Panel de administración de hologramas.",
                        "",
                        "&7Hologramas: &f" + all.size(),
                        "&7Versión: &f" + plugin.getDescription().getVersion(),
                        "",
                        "&7Elegí un holograma para editarlo",
                        "&7o creá uno nuevo desde abajo.")
                .glow().build());

        shown.clear();
        for (int i = 0; i < per; i++) {
            int idx = page * per + i;
            if (idx >= all.size()) break;
            Hologram h = all.get(idx);
            shown.add(h);
            set(SLOTS[i], icon(h));
        }

        if (all.isEmpty()) {
            set(22, new ItemBuilder(Material.STRUCTURE_VOID)
                    .name("&c&lNo hay hologramas")
                    .lore("&7Todavía no creaste ninguno.", "", "&7Usá el botón &aCrear holograma", "&7para hacer el primero.")
                    .build());
        }

        if (page > 0) {
            set(45, new ItemBuilder(Material.ARROW).name("&e&l« Página anterior")
                    .lore("&7Ir a la página &f" + page).build());
        }
        if (page < pages - 1) {
            set(53, new ItemBuilder(Material.ARROW).name("&e&lPágina siguiente »")
                    .lore("&7Ir a la página &f" + (page + 2)).build());
        }

        set(47, new ItemBuilder(Material.EMERALD)
                .name("&a&lCrear holograma")
                .lore("&7Crea un holograma nuevo en",
                        "&7el lugar donde estás parado.",
                        "",
                        "&e▶ &fClick &7» &aCrear")
                .build());

        set(49, new ItemBuilder(Material.PAPER)
                .name("&f&lPágina &e" + (page + 1) + "&7/&e" + pages)
                .lore("&7Hologramas: &f" + all.size())
                .build());

        set(51, new ItemBuilder(Material.CLOCK)
                .name("&b&lRecargar")
                .lore("&7Recarga la configuración y",
                        "&7vuelve a crear los hologramas.",
                        "",
                        "&e▶ &fClick &7» &bRecargar")
                .build());
    }

    private ItemStack icon(Hologram h) {
        ItemStack base = null;
        int objects = 0;
        for (String raw : h.lines) {
            ObjectLine o = ObjectLine.parse(raw);
            if (o == null) continue;
            objects++;
            if (base == null) base = o.buildItem();
        }
        ItemBuilder b = base != null ? new ItemBuilder(base) : new ItemBuilder(Material.NAME_TAG);

        List<String> lore = new ArrayList<>();
        lore.add("&8Holograma");
        lore.add("");
        lore.add("&7Mundo: &f" + h.world);
        lore.add("&7Posición: &f" + fmt(h.x) + "&7, &f" + fmt(h.y) + "&7, &f" + fmt(h.z));
        lore.add("&7Líneas: &f" + h.lines.size() + " &8(&f" + objects + " &7objetos&8)");
        lore.add("&7Tamaño: &f" + fmt(h.scale));
        lore.add("&7Hitbox: " + (h.clickable ? "&aActiva" : "&cDesactivada"));
        lore.add("");
        lore.add("&7Vista previa:");
        int n = Math.min(4, h.lines.size());
        for (int i = 0; i < n; i++) lore.add("&8 » " + preview(h.lines.get(i)));
        if (h.lines.size() > n) lore.add("&8 » &7... y &f" + (h.lines.size() - n) + " &7más");
        lore.add("");
        lore.add("&e▶ &fClick izquierdo &7» &aEditar");
        lore.add("&e▶ &fClick derecho &7» &bTeletransportarte");

        return b.name("<gradient:#00C6FF:#7B2FFF>&l" + h.name + "</gradient>").lore(lore).build();
    }

    @Override
    public void click(InventoryClickEvent e) {
        int slot = e.getSlot();
        ClickType type = e.getClick();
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
        if (slot == 47) {
            createNew();
            return;
        }
        if (slot == 51) {
            plugin.reloadConfig();
            plugin.getManager().reload();
            say("&aConfiguración y hologramas recargados.");
            refresh();
            return;
        }

        for (int i = 0; i < SLOTS.length && i < shown.size(); i++) {
            if (SLOTS[i] != slot) continue;
            Hologram h = shown.get(i);
            if (type == ClickType.RIGHT || type == ClickType.SHIFT_RIGHT) {
                Location l = h.location();
                if (l == null) {
                    say("&cEl mundo &f" + h.world + " &cno está cargado.");
                    return;
                }
                player.teleport(l);
                player.closeInventory();
            } else {
                new EditMenu(player, h).open();
            }
            return;
        }
    }

    private void createNew() {
        ask("&7Escribí el &fnombre &7del nuevo holograma &8(solo letras, números, - y _)",
                in -> {
                    String name = in.trim();
                    if (!NAME.matcher(name).matches()) {
                        say("&cNombre inválido.");
                        new MainMenu(player, page).open();
                        return;
                    }
                    if (plugin.getManager().get(name) != null) {
                        say("&cYa existe un holograma llamado &f" + name + "&c.");
                        new MainMenu(player, page).open();
                        return;
                    }
                    Location loc = player.getLocation().add(0, 1.5, 0);
                    loc.setPitch(0f);
                    Hologram h = new Hologram(name, loc);
                    h.lines.add("&fHolograma &7" + name);
                    plugin.getManager().add(h);
                    plugin.getManager().update(h);
                    say("&aHolograma &f" + name + " &acreado.");
                    new EditMenu(player, h).open();
                },
                () -> new MainMenu(player, page).open());
    }
}

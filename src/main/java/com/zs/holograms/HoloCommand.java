package com.zs.holograms;

import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class HoloCommand implements CommandExecutor, TabCompleter {

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_\\-]{1,32}");
    private static final Pattern HEX = Pattern.compile("#?[0-9a-fA-F]{6}");
    private static final double OFFSET_Y = 1.5;

    private static final List<String> SUBS = List.of(
            "menu", "edit", "create", "delete", "list", "info", "tp", "near", "copy", "movehere", "rotate",
            "addline", "setline", "insertline", "removeline",
            "scale", "spacing", "billboard", "background", "shadow", "seethrough", "fullbright",
            "alignment", "viewdistance", "permission",
            "click", "clickbox", "addaction", "removeaction", "clearactions",
            "reload", "help");

    private final ZSHolograms plugin;
    private final HologramManager mgr;

    public HoloCommand(ZSHolograms plugin) {
        this.plugin = plugin;
        this.mgr = plugin.getManager();
    }

    // ---------- Utilidades ----------

    private void send(CommandSender s, String key, Object... args) {
        s.sendMessage(plugin.msg(key, args));
    }

    private void say(CommandSender s, String text) {
        s.sendMessage(ColorUtil.colorize(plugin.prefix() + text));
    }

    private void usage(CommandSender s, String text) {
        say(s, "&cUso: &f/holo " + text);
    }

    private Hologram find(CommandSender s, String[] a, int idx) {
        if (a.length <= idx) {
            usage(s, a[0] + " <nombre> ...");
            return null;
        }
        Hologram h = mgr.get(a[idx]);
        if (h == null) send(s, "not-found", a[idx]);
        return h;
    }

    private String join(String[] a, int from) {
        return String.join(" ", Arrays.copyOfRange(a, from, a.length));
    }

    private void apply(Hologram h) {
        h.spawn();
        mgr.save();
    }

    private static String fmt(double d) {
        return String.format(Locale.US, "%.2f", d);
    }

    // ---------- Comando ----------

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (!s.hasPermission("zsholograms.admin")) {
            send(s, "no-permission");
            return true;
        }
        if (a.length == 0) {
            if (s instanceof Player p) {
                new MainMenu(p, 0).open();
            } else {
                help(s);
            }
            return true;
        }
        if (a[0].equalsIgnoreCase("help")) {
            help(s);
            return true;
        }

        String sub = a[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "menu", "gui" -> {
                if (s instanceof Player p) {
                    new MainMenu(p, 0).open();
                } else {
                    send(s, "player-only");
                }
            }
            case "edit" -> {
                if (!(s instanceof Player p)) {
                    send(s, "player-only");
                } else {
                    Hologram h = find(s, a, 1);
                    if (h != null) new EditMenu(p, h).open();
                }
            }
            case "create" -> create(s, a);
            case "delete", "remove" -> delete(s, a);
            case "list" -> list(s);
            case "info" -> {
                Hologram h = find(s, a, 1);
                if (h != null) info(s, h);
            }
            case "tp", "teleport" -> tp(s, a);
            case "near" -> near(s, a);
            case "copy" -> copy(s, a);
            case "movehere" -> moveHere(s, a);
            case "rotate" -> rotate(s, a);
            case "addline" -> addLine(s, a);
            case "setline" -> lineCmd(s, a, "set");
            case "insertline" -> lineCmd(s, a, "insert");
            case "removeline" -> lineCmd(s, a, "remove");
            case "scale" -> number(s, a, 0.1, 50, (h, v) -> h.scale = v);
            case "spacing" -> number(s, a, 0, 5, (h, v) -> h.spacing = v);
            case "viewdistance" -> number(s, a, 1, 512, (h, v) -> h.viewDistance = v);
            case "billboard" -> enumProp(s, a, Display.Billboard.class, (h, v) -> h.billboard = v);
            case "alignment" -> enumProp(s, a, TextDisplay.TextAlignment.class, (h, v) -> h.alignment = v);
            case "background" -> background(s, a);
            case "shadow" -> bool(s, a, (h, v) -> h.shadow = v);
            case "seethrough" -> bool(s, a, (h, v) -> h.seeThrough = v);
            case "fullbright" -> bool(s, a, (h, v) -> h.fullbright = v);
            case "click" -> bool(s, a, (h, v) -> h.clickable = v);
            case "clickbox" -> clickBox(s, a);
            case "permission" -> permission(s, a);
            case "addaction" -> addAction(s, a);
            case "removeaction" -> removeAction(s, a);
            case "clearactions" -> {
                Hologram h = find(s, a, 1);
                if (h != null) {
                    h.actions.clear();
                    apply(h);
                    send(s, "updated", h.name);
                }
            }
            case "reload" -> {
                plugin.reloadConfig();
                mgr.reload();
                send(s, "reloaded");
            }
            default -> help(s);
        }
        return true;
    }

    // ---------- Subcomandos ----------

    private void help(CommandSender s) {
        s.sendMessage(ColorUtil.colorize("&8&m      &r &b&lzSHolograms &8&m      "));
        s.sendMessage(ColorUtil.colorize("&e/holo &7- abre el menú principal"));
        s.sendMessage(ColorUtil.colorize("&e/holo edit <nombre> &7- abre el editor de un holograma"));
        s.sendMessage(ColorUtil.colorize("&e/holo create <nombre> [texto] &7- crea uno donde estás"));
        s.sendMessage(ColorUtil.colorize("&e/holo delete|info|tp|copy|movehere|rotate <nombre> ..."));
        s.sendMessage(ColorUtil.colorize("&e/holo list &7| &e/holo near [radio] &7| &e/holo reload"));
        s.sendMessage(ColorUtil.colorize("&e/holo addline|setline|insertline|removeline <nombre> ..."));
        s.sendMessage(ColorUtil.colorize("&7Líneas de objeto: &f[id:diamond_pickaxe] [head:Notch] [block:gold_block]"));
        s.sendMessage(ColorUtil.colorize("&7Opciones: &f[id:diamond_pickaxe;scale=1.5;spin=4;bob=0.1;pulse=0.1;tilt=20]"));
        s.sendMessage(ColorUtil.colorize("&e/holo scale|spacing|billboard|alignment|viewdistance <nombre> <valor>"));
        s.sendMessage(ColorUtil.colorize("&e/holo background <nombre> <none|default|#RRGGBB> [alpha]"));
        s.sendMessage(ColorUtil.colorize("&e/holo shadow|seethrough|fullbright|click <nombre> <true|false>"));
        s.sendMessage(ColorUtil.colorize("&e/holo clickbox <nombre> <ancho> <alto> &7(alto 0 = automático)"));
        s.sendMessage(ColorUtil.colorize("&e/holo addaction <nombre> <player|console|message> <texto>"));
        s.sendMessage(ColorUtil.colorize("&e/holo removeaction|clearactions <nombre> [n]"));
        s.sendMessage(ColorUtil.colorize("&e/holo permission <nombre> <permiso|none>"));
    }

    private void create(CommandSender s, String[] a) {
        if (!(s instanceof Player p)) {
            send(s, "player-only");
            return;
        }
        if (a.length < 2) {
            usage(s, "create <nombre> [texto]");
            return;
        }
        if (!NAME.matcher(a[1]).matches()) {
            send(s, "invalid-name");
            return;
        }
        if (mgr.get(a[1]) != null) {
            send(s, "exists", a[1]);
            return;
        }
        Location loc = p.getLocation().add(0, OFFSET_Y, 0);
        loc.setPitch(0f);
        Hologram h = new Hologram(a[1], loc);
        h.lines.add(a.length > 2 ? join(a, 2) : "&fHolograma &7" + a[1]);
        mgr.add(h);
        apply(h);
        send(s, "created", h.name);
    }

    private void delete(CommandSender s, String[] a) {
        Hologram h = find(s, a, 1);
        if (h == null) return;
        mgr.remove(h.name);
        mgr.save();
        send(s, "deleted", h.name);
    }

    private void list(CommandSender s) {
        if (mgr.all().isEmpty()) {
            send(s, "no-holograms");
            return;
        }
        s.sendMessage(ColorUtil.colorize(plugin.prefix() + plugin.text("list-header")));
        for (Hologram h : mgr.all()) {
            s.sendMessage(ColorUtil.colorize(" &8- &f" + h.name + " &7(" + h.world + " "
                    + fmt(h.x) + " " + fmt(h.y) + " " + fmt(h.z) + ") &8[" + h.lines.size() + " líneas]"));
        }
    }

    private void kv(CommandSender s, String k, String v) {
        s.sendMessage(ColorUtil.colorize(" &7" + k + ": &f") + v);
    }

    private void info(CommandSender s, Hologram h) {
        s.sendMessage(ColorUtil.colorize("&8&m      &r &f" + h.name + " &8&m      "));
        kv(s, "Mundo", h.world + " (" + fmt(h.x) + " " + fmt(h.y) + " " + fmt(h.z) + ")");
        kv(s, "Tamaño", fmt(h.scale));
        kv(s, "Separación de líneas", fmt(h.spacing));
        kv(s, "Billboard", h.billboard.name());
        kv(s, "Alineación", h.alignment.name());
        kv(s, "Fondo", h.background);
        kv(s, "Sombra", String.valueOf(h.shadow));
        kv(s, "See-through", String.valueOf(h.seeThrough));
        kv(s, "Fullbright", String.valueOf(h.fullbright));
        kv(s, "Distancia de vista", fmt(h.viewDistance));
        kv(s, "Permiso", h.permission.isEmpty() ? "ninguno" : h.permission);
        kv(s, "Click (hitbox)", String.valueOf(h.clickable));
        s.sendMessage(ColorUtil.colorize(" &7Líneas:"));
        for (int i = 0; i < h.lines.size(); i++) {
            s.sendMessage(ColorUtil.colorize("  &8" + (i + 1) + ". &f") + h.lines.get(i));
        }
        if (!h.actions.isEmpty()) {
            s.sendMessage(ColorUtil.colorize(" &7Acciones:"));
            for (int i = 0; i < h.actions.size(); i++) {
                s.sendMessage(ColorUtil.colorize("  &8" + (i + 1) + ". &f") + h.actions.get(i));
            }
        }
    }

    private void tp(CommandSender s, String[] a) {
        if (!(s instanceof Player p)) {
            send(s, "player-only");
            return;
        }
        Hologram h = find(s, a, 1);
        if (h == null) return;
        Location l = h.location();
        if (l == null) {
            send(s, "world-missing", h.world);
            return;
        }
        p.teleport(l);
    }

    private void near(CommandSender s, String[] a) {
        if (!(s instanceof Player p)) {
            send(s, "player-only");
            return;
        }
        double radius = 10;
        if (a.length > 1) {
            try {
                radius = Double.parseDouble(a[1]);
            } catch (NumberFormatException e) {
                send(s, "invalid-number", a[1]);
                return;
            }
        }
        boolean any = false;
        for (Hologram h : mgr.all()) {
            if (!h.world.equals(p.getWorld().getName())) continue;
            double d = p.getLocation().distance(new Location(p.getWorld(), h.x, h.y, h.z));
            if (d <= radius) {
                any = true;
                s.sendMessage(ColorUtil.colorize(" &8- &f" + h.name + " &7(" + fmt(d) + " bloques)"));
            }
        }
        if (!any) send(s, "no-holograms");
    }

    private void copy(CommandSender s, String[] a) {
        Hologram h = find(s, a, 1);
        if (h == null) return;
        if (a.length < 3) {
            usage(s, "copy <nombre> <nuevo>");
            return;
        }
        if (!NAME.matcher(a[2]).matches()) {
            send(s, "invalid-name");
            return;
        }
        if (mgr.get(a[2]) != null) {
            send(s, "exists", a[2]);
            return;
        }
        Hologram c = h.copyAs(a[2]);
        mgr.add(c);
        apply(c);
        send(s, "created", c.name);
    }

    private void moveHere(CommandSender s, String[] a) {
        if (!(s instanceof Player p)) {
            send(s, "player-only");
            return;
        }
        Hologram h = find(s, a, 1);
        if (h == null) return;
        Location loc = p.getLocation().add(0, OFFSET_Y, 0);
        loc.setPitch(0f);
        h.setLocation(loc);
        apply(h);
        send(s, "updated", h.name);
    }

    private void rotate(CommandSender s, String[] a) {
        Hologram h = find(s, a, 1);
        if (h == null) return;
        if (a.length < 3) {
            usage(s, "rotate <nombre> <yaw> [pitch]");
            return;
        }
        try {
            h.yaw = (float) Double.parseDouble(a[2]);
            if (a.length > 3) h.pitch = (float) Double.parseDouble(a[3]);
        } catch (NumberFormatException e) {
            send(s, "invalid-number", a[2]);
            return;
        }
        apply(h);
        send(s, "updated", h.name);
    }

    private void addLine(CommandSender s, String[] a) {
        Hologram h = find(s, a, 1);
        if (h == null) return;
        if (a.length < 3) {
            usage(s, "addline <nombre> <texto>");
            return;
        }
        h.lines.add(join(a, 2));
        apply(h);
        send(s, "updated", h.name);
    }

    private void lineCmd(CommandSender s, String[] a, String mode) {
        Hologram h = find(s, a, 1);
        if (h == null) return;
        boolean needsText = !mode.equals("remove");
        if (a.length < (needsText ? 4 : 3)) {
            usage(s, a[0] + " <nombre> <línea>" + (needsText ? " <texto>" : ""));
            return;
        }
        int n;
        try {
            n = Integer.parseInt(a[2]);
        } catch (NumberFormatException e) {
            send(s, "invalid-number", a[2]);
            return;
        }
        int max = mode.equals("insert") ? h.lines.size() + 1 : h.lines.size();
        if (n < 1 || n > max) {
            send(s, "invalid-line", n);
            return;
        }
        switch (mode) {
            case "set" -> h.lines.set(n - 1, join(a, 3));
            case "insert" -> h.lines.add(n - 1, join(a, 3));
            default -> {
                if (h.lines.size() <= 1) {
                    say(s, "&cUn holograma necesita al menos 1 línea. Usá &f/holo delete&c.");
                    return;
                }
                h.lines.remove(n - 1);
            }
        }
        apply(h);
        send(s, "updated", h.name);
    }

    private void number(CommandSender s, String[] a, double min, double max, BiConsumer<Hologram, Double> setter) {
        Hologram h = find(s, a, 1);
        if (h == null) return;
        if (a.length < 3) {
            usage(s, a[0] + " <nombre> <valor>");
            return;
        }
        double v;
        try {
            v = Double.parseDouble(a[2]);
        } catch (NumberFormatException e) {
            send(s, "invalid-number", a[2]);
            return;
        }
        if (v < min || v > max) {
            send(s, "invalid-number", a[2]);
            return;
        }
        setter.accept(h, v);
        apply(h);
        send(s, "updated", h.name);
    }

    private void bool(CommandSender s, String[] a, BiConsumer<Hologram, Boolean> setter) {
        Hologram h = find(s, a, 1);
        if (h == null) return;
        if (a.length < 3) {
            usage(s, a[0] + " <nombre> <true|false>");
            return;
        }
        String v = a[2].toLowerCase(Locale.ROOT);
        boolean val;
        if (v.equals("true") || v.equals("on") || v.equals("si")) val = true;
        else if (v.equals("false") || v.equals("off") || v.equals("no")) val = false;
        else {
            send(s, "invalid-value", a[2]);
            return;
        }
        setter.accept(h, val);
        apply(h);
        send(s, "updated", h.name);
    }

    private <E extends Enum<E>> void enumProp(CommandSender s, String[] a, Class<E> cls, BiConsumer<Hologram, E> setter) {
        Hologram h = find(s, a, 1);
        if (h == null) return;
        String valid = Arrays.stream(cls.getEnumConstants())
                .map(x -> x.name().toLowerCase(Locale.ROOT))
                .collect(Collectors.joining(", "));
        if (a.length < 3) {
            usage(s, a[0] + " <nombre> <" + valid.replace(", ", "|") + ">");
            return;
        }
        E val;
        try {
            val = Enum.valueOf(cls, a[2].toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            say(s, "&cValores válidos: &f" + valid);
            return;
        }
        setter.accept(h, val);
        apply(h);
        send(s, "updated", h.name);
    }

    private void background(CommandSender s, String[] a) {
        Hologram h = find(s, a, 1);
        if (h == null) return;
        if (a.length < 3) {
            usage(s, "background <nombre> <none|default|#RRGGBB> [alpha 0-255]");
            return;
        }
        String v = a[2].toLowerCase(Locale.ROOT);
        if (v.equals("none") || v.equals("default")) {
            h.background = v;
        } else if (HEX.matcher(a[2]).matches()) {
            int alpha = 100;
            if (a.length > 3) {
                try {
                    alpha = Math.max(0, Math.min(255, Integer.parseInt(a[3])));
                } catch (NumberFormatException e) {
                    send(s, "invalid-number", a[3]);
                    return;
                }
            }
            h.background = "#" + a[2].replace("#", "").toUpperCase(Locale.ROOT) + ":" + alpha;
        } else {
            send(s, "invalid-value", a[2]);
            return;
        }
        apply(h);
        send(s, "updated", h.name);
    }

    private void permission(CommandSender s, String[] a) {
        Hologram h = find(s, a, 1);
        if (h == null) return;
        if (a.length < 3) {
            usage(s, "permission <nombre> <permiso|none>");
            return;
        }
        h.permission = a[2].equalsIgnoreCase("none") ? "" : a[2];
        apply(h);
        send(s, "updated", h.name);
    }

    private void clickBox(CommandSender s, String[] a) {
        Hologram h = find(s, a, 1);
        if (h == null) return;
        if (a.length < 4) {
            usage(s, "clickbox <nombre> <ancho> <alto>");
            return;
        }
        try {
            double w = Double.parseDouble(a[2]);
            double hh = Double.parseDouble(a[3]);
            if (w < 0 || hh < 0) throw new NumberFormatException();
            h.clickWidth = w;
            h.clickHeight = hh;
        } catch (NumberFormatException e) {
            send(s, "invalid-number", a[2] + " " + a[3]);
            return;
        }
        h.clickable = true;
        apply(h);
        send(s, "updated", h.name);
    }

    private void addAction(CommandSender s, String[] a) {
        Hologram h = find(s, a, 1);
        if (h == null) return;
        if (a.length < 4) {
            usage(s, "addaction <nombre> <player|console|message> <texto>");
            return;
        }
        String type = a[2].toUpperCase(Locale.ROOT);
        if (!List.of("PLAYER", "CONSOLE", "MESSAGE").contains(type)) {
            send(s, "invalid-value", a[2]);
            return;
        }
        h.actions.add(type + ":" + join(a, 3));
        h.clickable = true;
        apply(h);
        send(s, "updated", h.name);
    }

    private void removeAction(CommandSender s, String[] a) {
        Hologram h = find(s, a, 1);
        if (h == null) return;
        if (a.length < 3) {
            usage(s, "removeaction <nombre> <número>");
            return;
        }
        int n;
        try {
            n = Integer.parseInt(a[2]);
        } catch (NumberFormatException e) {
            send(s, "invalid-number", a[2]);
            return;
        }
        if (n < 1 || n > h.actions.size()) {
            send(s, "invalid-line", n);
            return;
        }
        h.actions.remove(n - 1);
        apply(h);
        send(s, "updated", h.name);
    }

    // ---------- Tab ----------

    private List<String> filter(List<String> src, String prefix) {
        String p = prefix.toLowerCase(Locale.ROOT);
        return src.stream().filter(x -> x.toLowerCase(Locale.ROOT).startsWith(p)).collect(Collectors.toList());
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] a) {
        if (!s.hasPermission("zsholograms.admin")) return List.of();
        if (a.length == 1) return filter(SUBS, a[0]);

        String sub = a[0].toLowerCase(Locale.ROOT);
        if (a.length == 2) {
            if (List.of("create", "list", "near", "reload", "help", "menu", "gui").contains(sub)) return List.of();
            return filter(mgr.names(), a[1]);
        }
        if (a.length == 3) {
            switch (sub) {
                case "billboard":
                    return filter(List.of("center", "fixed", "vertical", "horizontal"), a[2]);
                case "alignment":
                    return filter(List.of("center", "left", "right"), a[2]);
                case "background":
                    return filter(List.of("none", "default", "#000000"), a[2]);
                case "shadow":
                case "seethrough":
                case "fullbright":
                case "click":
                    return filter(List.of("true", "false"), a[2]);
                case "addaction":
                    return filter(List.of("player", "console", "message"), a[2]);
                case "permission":
                    return filter(List.of("none"), a[2]);
                default:
                    return List.of();
            }
        }
        return List.of();
    }
            }

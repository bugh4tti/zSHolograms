package com.zs.holograms;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Hologram {

    final String name;
    String world;
    double x, y, z;
    float yaw, pitch;

    final List<String> lines = new ArrayList<>();
    double scale = 1.0;
    double spacing = 0.27;
    Display.Billboard billboard = Display.Billboard.CENTER;
    String background = "none";
    boolean shadow = true;
    boolean seeThrough = false;
    boolean fullbright = false;
    TextDisplay.TextAlignment alignment = TextDisplay.TextAlignment.CENTER;
    double viewDistance = 48;
    String permission = "";
    boolean clickable = false;
    double clickWidth = 0;
    double clickHeight = 0;
    final List<String> actions = new ArrayList<>();

    private final List<Entity> entities = new ArrayList<>();
    private final List<TextDisplay> textEntities = new ArrayList<>();
    private final List<String> textRaw = new ArrayList<>();
    private final List<String> textLast = new ArrayList<>();
    private boolean spawned = false;

    private Hologram(String name) {
        this.name = name;
        FileConfiguration c = ZSHolograms.get().getConfig();
        scale = c.getDouble("defaults.scale", 1.0);
        spacing = c.getDouble("defaults.line-spacing", 0.27);
        billboard = parse(Display.Billboard.class, c.getString("defaults.billboard"), Display.Billboard.CENTER);
        background = c.getString("defaults.background", "none");
        shadow = c.getBoolean("defaults.shadow", true);
        seeThrough = c.getBoolean("defaults.see-through", false);
        fullbright = c.getBoolean("defaults.fullbright", false);
        alignment = parse(TextDisplay.TextAlignment.class, c.getString("defaults.alignment"), TextDisplay.TextAlignment.CENTER);
        viewDistance = c.getDouble("defaults.view-distance", 48);
    }

    public Hologram(String name, Location loc) {
        this(name);
        setLocation(loc);
    }

    private static <E extends Enum<E>> E parse(Class<E> cls, String v, E def) {
        if (v == null) return def;
        try {
            return Enum.valueOf(cls, v.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return def;
        }
    }

    // ---------- Ubicación ----------

    void setLocation(Location l) {
        this.world = l.getWorld().getName();
        this.x = l.getX();
        this.y = l.getY();
        this.z = l.getZ();
        this.yaw = l.getYaw();
        this.pitch = l.getPitch();
    }

    Location location() {
        World w = Bukkit.getWorld(world);
        if (w == null) return null;
        return new Location(w, x, y, z, yaw, pitch);
    }

    private Location at(World w, double yy) {
        return new Location(w, x, yy, z, yaw, pitch);
    }

    // ---------- Guardado ----------

    void save(ConfigurationSection s) {
        s.set("world", world);
        s.set("x", x);
        s.set("y", y);
        s.set("z", z);
        s.set("yaw", (double) yaw);
        s.set("pitch", (double) pitch);
        s.set("lines", new ArrayList<>(lines));
        s.set("scale", scale);
        s.set("line-spacing", spacing);
        s.set("billboard", billboard.name());
        s.set("background", background);
        s.set("shadow", shadow);
        s.set("see-through", seeThrough);
        s.set("fullbright", fullbright);
        s.set("alignment", alignment.name());
        s.set("view-distance", viewDistance);
        s.set("permission", permission);
        s.set("clickable", clickable);
        s.set("click-width", clickWidth);
        s.set("click-height", clickHeight);
        s.set("actions", new ArrayList<>(actions));
    }

    static Hologram load(String name, ConfigurationSection s) {
        Hologram h = new Hologram(name);
        h.world = s.getString("world", "world");
        h.x = s.getDouble("x");
        h.y = s.getDouble("y");
        h.z = s.getDouble("z");
        h.yaw = (float) s.getDouble("yaw");
        h.pitch = (float) s.getDouble("pitch");
        h.lines.addAll(s.getStringList("lines"));
        h.scale = s.getDouble("scale", h.scale);
        h.spacing = s.getDouble("line-spacing", h.spacing);
        h.billboard = parse(Display.Billboard.class, s.getString("billboard"), h.billboard);
        h.background = s.getString("background", h.background);
        h.shadow = s.getBoolean("shadow", h.shadow);
        h.seeThrough = s.getBoolean("see-through", h.seeThrough);
        h.fullbright = s.getBoolean("fullbright", h.fullbright);
        h.alignment = parse(TextDisplay.TextAlignment.class, s.getString("alignment"), h.alignment);
        h.viewDistance = s.getDouble("view-distance", h.viewDistance);
        h.permission = s.getString("permission", "");
        h.clickable = s.getBoolean("clickable", false);
        h.clickWidth = s.getDouble("click-width", 0);
        h.clickHeight = s.getDouble("click-height", 0);
        h.actions.addAll(s.getStringList("actions"));
        return h;
    }

    Hologram copyAs(String newName) {
        YamlConfiguration yc = new YamlConfiguration();
        save(yc);
        return load(newName, yc);
    }

    // ---------- Texto ----------

    static String render(String raw) {
        String s = raw.replace("\\n", "\n");
        s = ZSHolograms.get().getManager().applyAnimations(s);
        s = ColorUtil.papi(s);
        return ColorUtil.colorize(s);
    }

    private double spaceValue(String t) {
        int c = t.indexOf(':');
        if (c < 0) return spacing;
        String n = t.substring(c + 1).replace("}", "").trim();
        try {
            return Double.parseDouble(n);
        } catch (NumberFormatException e) {
            return spacing;
        }
    }

    private static Transformation tf(float s, float tx, float ty, float tz) {
        return new Transformation(new Vector3f(tx, ty, tz), new AxisAngle4f(), new Vector3f(s, s, s), new AxisAngle4f());
    }

    private void common(Display d) {
        d.setPersistent(false);
        d.setBillboard(billboard);
        d.setViewRange((float) (viewDistance / 64.0));
        if (fullbright) d.setBrightness(new Display.Brightness(15, 15));
        if (!permission.isEmpty()) d.setVisibleByDefault(false);
        d.getPersistentDataContainer().set(ZSHolograms.get().key(), PersistentDataType.STRING, name);
    }

    private void applyBackground(TextDisplay t) {
        if (background.equalsIgnoreCase("default")) {
            t.setDefaultBackground(true);
            return;
        }
        t.setDefaultBackground(false);
        if (background.equalsIgnoreCase("none")) {
            t.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            return;
        }
        try {
            String[] p = background.split(":");
            int rgb = Integer.parseInt(p[0].replace("#", ""), 16);
            int alpha = p.length > 1 ? Integer.parseInt(p[1]) : 100;
            t.setBackgroundColor(Color.fromARGB(alpha, (rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255));
        } catch (Exception ex) {
            t.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
        }
    }

    // ---------- Spawn ----------

    void spawn() {
        despawn();
        World w = Bukkit.getWorld(world);
        if (w == null) return;
        if (!w.isChunkLoaded(((int) Math.floor(x)) >> 4, ((int) Math.floor(z)) >> 4)) return;

        final int lineWidth = ZSHolograms.get().getConfig().getInt("line-width", 1000);
        final double lineH = 0.25 * scale;
        final double step = spacing * scale;
        double cursor = y;
        double minY = Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;

        for (String raw : lines) {
            String t = raw.trim();
            String low = t.toLowerCase(Locale.ROOT);

            // Separación manual: {space} o {space:0.5}
            if (low.startsWith("{space")) {
                cursor -= spaceValue(t) * scale;
                continue;
            }

            // Ítem o bloque: {item:DIAMOND} {item:DIAMOND:1.5} {block:GOLD_BLOCK}
            if (low.startsWith("{item:") || low.startsWith("{block:")) {
                boolean isItem = low.startsWith("{item:");
                String body = t.substring(isItem ? 6 : 7);
                if (body.endsWith("}")) body = body.substring(0, body.length() - 1);
                String[] p = body.split(":");
                Material mat = Material.matchMaterial(p[0].trim());
                double mult = 1.0;
                if (p.length > 1) {
                    try {
                        mult = Double.parseDouble(p[1].trim());
                    } catch (NumberFormatException ignored) {
                    }
                }
                final double fm = mult;

                if (isItem) {
                    final Material im = (mat != null && mat.isItem()) ? mat : Material.BARRIER;
                    double ih = lineH * fm;
                    final Location l = at(w, cursor + ih / 2.0);
                    entities.add(w.spawn(l, ItemDisplay.class, e -> {
                        common(e);
                        e.setItemStack(new ItemStack(im));
                        e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GROUND);
                        e.setTransformation(tf((float) (scale * fm), 0f, 0f, 0f));
                    }));
                    minY = Math.min(minY, cursor);
                    maxY = Math.max(maxY, cursor + ih);
                    cursor -= Math.max(step, ih);
                } else {
                    final Material bm = (mat != null && mat.isBlock()) ? mat : Material.STONE;
                    final double b = 0.3 * scale * fm;
                    final Location l = at(w, cursor);
                    entities.add(w.spawn(l, BlockDisplay.class, e -> {
                        common(e);
                        e.setBlock(Bukkit.createBlockData(bm));
                        e.setTransformation(tf((float) b, (float) (-b / 2.0), 0f, (float) (-b / 2.0)));
                    }));
                    minY = Math.min(minY, cursor);
                    maxY = Math.max(maxY, cursor + b);
                    cursor -= Math.max(step, b + 0.05 * scale);
                }
                continue;
            }

            // Línea de texto
            final String rendered = render(raw);
            final Location l = at(w, cursor);
            TextDisplay td = w.spawn(l, TextDisplay.class, e -> {
                common(e);
                e.setTransformation(tf((float) scale, 0f, 0f, 0f));
                e.setText(rendered);
                e.setShadowed(shadow);
                e.setSeeThrough(seeThrough);
                e.setAlignment(alignment);
                e.setLineWidth(lineWidth);
                applyBackground(e);
            });
            entities.add(td);
            textEntities.add(td);
            textRaw.add(raw);
            textLast.add(rendered);

            int count = Math.max(1, raw.split("\\\\n", -1).length);
            minY = Math.min(minY, cursor);
            maxY = Math.max(maxY, cursor + lineH * count);
            cursor -= step;
        }

        // Hitbox de click (solo si click está activado)
        if (clickable && minY < maxY) {
            final double height = clickHeight > 0 ? clickHeight : (maxY - minY);
            final float width = (float) (clickWidth > 0 ? clickWidth : 1.5 * scale);
            final Location l = at(w, minY);
            entities.add(w.spawn(l, Interaction.class, e -> {
                e.setPersistent(false);
                e.setInteractionWidth(width);
                e.setInteractionHeight((float) height);
                e.setResponsive(true);
                e.getPersistentDataContainer().set(ZSHolograms.get().key(), PersistentDataType.STRING, name);
            }));
        }

        spawned = true;
    }

    void despawn() {
        for (Entity e : entities) {
            if (e.isValid()) e.remove();
        }
        entities.clear();
        textEntities.clear();
        textRaw.clear();
        textLast.clear();
        spawned = false;
    }

    boolean isAlive() {
        if (!spawned) return false;
        for (Entity e : entities) {
            if (!e.isValid()) return false;
        }
        return true;
    }

    // ---------- Actualización (animaciones / placeholders) ----------

    void refresh(boolean anim, boolean papi) {
        for (int i = 0; i < textEntities.size(); i++) {
            TextDisplay t = textEntities.get(i);
            if (!t.isValid()) continue;
            String raw = textRaw.get(i);
            boolean dynamic = (anim && raw.contains("{anim:")) || (papi && raw.indexOf('%') >= 0);
            if (!dynamic) continue;
            String r = render(raw);
            if (!r.equals(textLast.get(i))) {
                t.setText(r);
                textLast.set(i, r);
            }
        }
    }

    // ---------- Permiso de visibilidad ----------

    void applyVisibility(Player p) {
        if (permission.isEmpty()) return;
        boolean has = p.hasPermission(permission);
        for (Entity e : entities) {
            if (!e.isValid()) continue;
            if (has) p.showEntity(ZSHolograms.get(), e);
            else p.hideEntity(ZSHolograms.get(), e);
        }
    }

    // ---------- Acciones de click ----------

    void runActions(Player p) {
        for (String a : actions) {
            int i = a.indexOf(':');
            if (i < 0) continue;
            String type = a.substring(0, i).toUpperCase(Locale.ROOT);
            String text = a.substring(i + 1).replace("{player}", p.getName());
            String cmd = text.startsWith("/") ? text.substring(1) : text;
            switch (type) {
                case "PLAYER" -> p.performCommand(cmd);
                case "CONSOLE" -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
                case "MESSAGE" -> p.sendMessage(ColorUtil.colorize(text));
                default -> {
                }
            }
        }
    }
              }

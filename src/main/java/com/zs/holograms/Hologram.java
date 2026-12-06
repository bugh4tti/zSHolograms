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
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Hologram {

    private record Anim(Display entity, ObjectLine spec, boolean block, float size) {
    }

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
    private final List<Anim> anims = new ArrayList<>();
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

    private Transformation textTransform() {
        float s = (float) scale;
        return new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(s, s, s), new Quaternionf());
    }

    private static Transformation objTransform(ObjectLine o, boolean block, float size,
                                               float angle, float bob, float pulse) {
        Quaternionf q = new Quaternionf().rotationY(angle).rotateX((float) Math.toRadians(o.tilt));
        float s = size * (block ? 0.5f : 1f) * pulse;
        Vector3f t = new Vector3f(0f, bob, 0f);
        if (block) {
            Vector3f c = new Vector3f(0.5f * s, 0f, 0.5f * s).rotate(q).negate();
            t.add(c);
        }
        return new Transformation(t, q, new Vector3f(s, s, s), new Quaternionf());
    }

    private void common(Display d, boolean fixed) {
        d.setPersistent(false);
        d.setBillboard(fixed ? Display.Billboard.FIXED : billboard);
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

    private double spawnObject(World w, ObjectLine o, double top) {
        final boolean block = o.kind == ObjectLine.Kind.BLOCK;
        final float size = (float) (scale * o.scale);
        final double height = 0.5 * size;
        final double bottom = top - height;
        final boolean fixed = o.spin > 0 || o.tilt != 0;
        final Transformation base = objTransform(o, block, size, 0f, 0f, 1f);

        Display d;
        if (block) {
            Material m = o.material();
            final Material bm = (m != null && m.isBlock() && !m.isAir()) ? m : Material.STONE;
            d = w.spawn(at(w, bottom), BlockDisplay.class, e -> {
                common(e, fixed);
                e.setBlock(Bukkit.createBlockData(bm));
                e.setTransformation(base);
            });
        } else {
            final ItemStack stack = o.buildItem();
            final boolean head = o.kind == ObjectLine.Kind.HEAD;
            d = w.spawn(at(w, bottom + height / 2.0), ItemDisplay.class, e -> {
                common(e, fixed);
                e.setItemStack(stack);
                e.setItemDisplayTransform(head
                        ? ItemDisplay.ItemDisplayTransform.HEAD
                        : ItemDisplay.ItemDisplayTransform.GROUND);
                e.setTransformation(base);
            });
        }
        entities.add(d);
        anims.add(new Anim(d, o, block, size));
        return height;
    }

    void spawn() {
        despawn();
        World w = Bukkit.getWorld(world);
        if (w == null) return;
        if (!w.isChunkLoaded(((int) Math.floor(x)) >> 4, ((int) Math.floor(z)) >> 4)) return;

        final int lineWidth = ZSHolograms.get().getConfig().getInt("line-width", 1000);
        final double lineH = 0.25 * scale;
        final double gap = spacing * scale - lineH;
        double top = y + lineH;
        double minY = Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;

        for (String raw : lines) {
            String t = raw.trim();

            // Separación manual: {space} o {space:0.5}
            if (t.toLowerCase(Locale.ROOT).startsWith("{space")) {
                top -= spaceValue(t) * scale;
                continue;
            }

            // Ítem, cabeza o bloque
            ObjectLine obj = ObjectLine.parse(raw);
            if (obj != null) {
                double objH = spawnObject(w, obj, top);
                maxY = Math.max(maxY, top);
                minY = Math.min(minY, top - objH);
                top -= objH + gap;
                continue;
            }

            // Línea de texto
            final String rendered = render(raw);
            int count = Math.max(1, rendered.split("\n", -1).length);
            double textH = lineH * count;
            double bottom = top - textH;
            final Location l = at(w, bottom);
            TextDisplay td = w.spawn(l, TextDisplay.class, e -> {
                common(e, false);
                e.setTransformation(textTransform());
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

            maxY = Math.max(maxY, top);
            minY = Math.min(minY, bottom);
            top = bottom - gap;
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
        anims.clear();
        spawned = false;
    }

    boolean isAlive() {
        if (!spawned) return false;
        for (Entity e : entities) {
            if (!e.isValid()) return false;
        }
        return true;
    }

    // ---------- Animaciones de objetos (giro / flote / latido) ----------

    void animate(long tick) {
        if (anims.isEmpty()) return;
        double sec = tick / 20.0;
        for (Anim a : anims) {
            ObjectLine o = a.spec();
            if (!o.animated() || !a.entity().isValid()) continue;

            float angle = 0f;
            if (o.spin > 0) {
                angle = (float) Math.toRadians(((sec / o.spin) % 1.0) * 360.0);
            }
            double phase = (sec / Math.max(1.0, o.period)) * Math.PI * 2.0;
            float bob = (float) (o.bob * Math.sin(phase));
            float pulse = (float) (1.0 + o.pulse * Math.sin(phase));

            a.entity().setInterpolationDelay(0);
            a.entity().setInterpolationDuration(5);
            a.entity().setTransformation(objTransform(o, a.block(), a.size(), angle, bob, pulse));
        }
    }

    // ---------- Actualización (animaciones de texto / placeholders) ----------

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

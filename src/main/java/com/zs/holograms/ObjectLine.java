package com.zs.holograms;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Línea de objeto de un holograma: ítem, cabeza o bloque.
 * Formato: [id:DIAMOND_PICKAXE;scale=1.5;spin=4;bob=0.1;pulse=0.1;period=2;tilt=20]
 */
public class ObjectLine {

    public enum Kind { ID, HEAD, BLOCK }

    private static final Pattern URL_JSON = Pattern.compile("\"url\"\\s*:\\s*\"([^\"]+)\"");

    public Kind kind;
    public String value;
    public double scale = 1.0;
    public double spin = 0;
    public double bob = 0;
    public double pulse = 0;
    public double period = 2.0;
    public double tilt = 0;

    public ObjectLine(Kind kind, String value) {
        this.kind = kind;
        this.value = value;
    }

    // ---------- Lectura ----------

    public static ObjectLine parse(String raw) {
        if (raw == null) return null;
        String t = raw.trim();
        ObjectLine legacy = legacy(t);
        if (legacy != null) return legacy;
        if (!t.startsWith("[") || !t.endsWith("]")) return null;

        String body = t.substring(1, t.length() - 1);
        String[] parts = body.split(";");
        String head = parts[0];
        int c = head.indexOf(':');
        if (c < 0) return null;

        String type = head.substring(0, c).trim().toLowerCase(Locale.ROOT);
        String value = head.substring(c + 1).trim();
        Kind kind = switch (type) {
            case "id", "item" -> Kind.ID;
            case "head", "skull" -> Kind.HEAD;
            case "block" -> Kind.BLOCK;
            default -> null;
        };
        if (kind == null || value.isEmpty()) return null;

        ObjectLine o = new ObjectLine(kind, value);
        for (int i = 1; i < parts.length; i++) {
            String[] kv = parts[i].split("=", 2);
            if (kv.length < 2) continue;
            double d;
            try {
                d = Double.parseDouble(kv[1].trim());
            } catch (NumberFormatException e) {
                continue;
            }
            switch (kv[0].trim().toLowerCase(Locale.ROOT)) {
                case "scale", "size" -> o.scale = clamp(d, 0.05, 20);
                case "spin" -> o.spin = d <= 0 ? 0 : clamp(d, 1, 60);
                case "bob" -> o.bob = clamp(d, 0, 2);
                case "pulse" -> o.pulse = clamp(d, 0, 1);
                case "period" -> o.period = clamp(d, 1, 20);
                case "tilt" -> o.tilt = clamp(d, -180, 180);
                default -> {
                }
            }
        }
        return o;
    }

    private static ObjectLine legacy(String t) {
        String low = t.toLowerCase(Locale.ROOT);
        boolean item = low.startsWith("{item:");
        boolean block = low.startsWith("{block:");
        if (!item && !block) return null;
        String body = t.substring(item ? 6 : 7);
        if (body.endsWith("}")) body = body.substring(0, body.length() - 1);
        String[] p = body.split(":");
        ObjectLine o = new ObjectLine(item ? Kind.ID : Kind.BLOCK, p[0].trim());
        if (p.length > 1) {
            try {
                o.scale = clamp(Double.parseDouble(p[1].trim()), 0.05, 20);
            } catch (NumberFormatException ignored) {
            }
        }
        return o;
    }

    // ---------- Escritura ----------

    public String toRaw() {
        StringBuilder sb = new StringBuilder("[");
        sb.append(switch (kind) {
            case ID -> "id";
            case HEAD -> "head";
            case BLOCK -> "block";
        });
        sb.append(':').append(value);
        opt(sb, "scale", scale, 1.0);
        opt(sb, "spin", spin, 0);
        opt(sb, "bob", bob, 0);
        opt(sb, "pulse", pulse, 0);
        opt(sb, "period", period, 2.0);
        opt(sb, "tilt", tilt, 0);
        return sb.append(']').toString();
    }

    private static void opt(StringBuilder sb, String key, double v, double def) {
        if (Math.abs(v - def) < 0.0001) return;
        sb.append(';').append(key).append('=').append(fmt(v));
    }

    public static String fmt(double d) {
        String s = String.format(Locale.US, "%.2f", d);
        if (s.contains(".")) {
            s = s.replaceAll("0+$", "");
            if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    // ---------- Estado ----------

    public boolean animated() {
        return spin > 0 || bob != 0 || pulse != 0;
    }

    public boolean valid() {
        if (value == null || value.isEmpty()) return false;
        if (value.contains(";") || value.contains("[") || value.contains("]")) return false;
        switch (kind) {
            case HEAD:
                return true;
            case ID: {
                Material m = material();
                return m != null && m.isItem() && !m.isAir();
            }
            default: {
                Material m = material();
                return m != null && m.isBlock() && !m.isAir();
            }
        }
    }

    // ---------- Material / ítem ----------

    public Material material() {
        if (kind == Kind.HEAD) return Material.PLAYER_HEAD;
        String v = value;
        String alias = ZSHolograms.get().getConfig().getString("item-aliases." + v.toLowerCase(Locale.ROOT));
        if (alias != null) v = alias;
        return Material.matchMaterial(v);
    }

    public ItemStack buildItem() {
        if (kind == Kind.HEAD) return head(value);
        Material m = material();
        if (m == null || !m.isItem() || m.isAir()) m = Material.BARRIER;
        return new ItemStack(m);
    }

    public static ItemStack head(String v) {
        ItemStack it = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta meta = it.getItemMeta();
        if (!(meta instanceof SkullMeta sm)) return it;
        try {
            URL url = skinUrl(v);
            if (url != null) {
                PlayerProfile pf = Bukkit.createPlayerProfile(
                        UUID.nameUUIDFromBytes(v.getBytes(StandardCharsets.UTF_8)), "zSHead");
                PlayerTextures tx = pf.getTextures();
                tx.setSkin(url);
                pf.setTextures(tx);
                sm.setOwnerProfile(pf);
            } else {
                sm.setOwningPlayer(Bukkit.getOfflinePlayer(v));
            }
        } catch (Exception ignored) {
        }
        it.setItemMeta(sm);
        return it;
    }

    private static URL skinUrl(String v) throws MalformedURLException {
        String s = v.trim();
        if (s.startsWith("http://") || s.startsWith("https://")) return URI.create(s).toURL();
        if (s.matches("[0-9a-fA-F]{64}")) {
            return URI.create("http://textures.minecraft.net/texture/" + s).toURL();
        }
        if (s.length() > 40 && s.matches("[A-Za-z0-9+/=]+")) {
            try {
                String json = new String(Base64.getDecoder().decode(s), StandardCharsets.UTF_8);
                Matcher m = URL_JSON.matcher(json);
                if (m.find()) return URI.create(m.group(1)).toURL();
            } catch (IllegalArgumentException ignored) {
            }
        }
        return null;
    }
      }

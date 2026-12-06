package com.zs.holograms;

import me.clip.placeholderapi.PlaceholderAPI;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.OfflinePlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ColorUtil {

    private static boolean papi = false;

    private static final Pattern GRADIENT =
            Pattern.compile("<gradient:([#0-9a-fA-F:]+)>(.*?)</gradient>", Pattern.DOTALL);
    private static final Pattern TAB_GRADIENT =
            Pattern.compile("<(#[0-9a-fA-F]{6})>(.*?)</(#[0-9a-fA-F]{6})>", Pattern.DOTALL);
    private static final Pattern SOLID =
            Pattern.compile("(?:&#|<#|\\{#|#)([0-9a-fA-F]{6})[>}]?");

    private ColorUtil() {
    }

    public static void setPapi(boolean value) {
        papi = value;
    }

    private static final class Hook {
        static String apply(String s) {
            return PlaceholderAPI.setPlaceholders((OfflinePlayer) null, s);
        }
    }

    public static String papi(String s) {
        if (!papi || s.indexOf('%') < 0) return s;
        try {
            return Hook.apply(s);
        } catch (Throwable t) {
            return s;
        }
    }

    public static String colorize(String text) {
        if (text == null || text.isEmpty()) return "";
        String s = replace(GRADIENT, text, m -> applyGradient(m.group(2), parseStops(m.group(1))));
        s = replace(TAB_GRADIENT, s, m -> applyGradient(m.group(2), parseStops(m.group(1) + ":" + m.group(3))));
        s = replace(SOLID, s, m -> ChatColor.of("#" + m.group(1)).toString());
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    private static String replace(Pattern p, String in, Function<Matcher, String> f) {
        Matcher m = p.matcher(in);
        StringBuilder sb = new StringBuilder();
        int last = 0;
        while (m.find()) {
            sb.append(in, last, m.start()).append(f.apply(m));
            last = m.end();
        }
        sb.append(in.substring(last));
        return sb.toString();
    }

    private static List<int[]> parseStops(String spec) {
        List<int[]> stops = new ArrayList<>();
        for (String raw : spec.split(":")) {
            String part = raw.replace("#", "").trim();
            if (part.length() != 6) continue;
            try {
                int rgb = Integer.parseInt(part, 16);
                stops.add(new int[]{(rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255});
            } catch (NumberFormatException ignored) {
            }
        }
        if (stops.isEmpty()) stops.add(new int[]{255, 255, 255});
        if (stops.size() == 1) stops.add(stops.get(0));
        return stops;
    }

    private static String applyGradient(String text, List<int[]> stops) {
        List<Character> chars = new ArrayList<>();
        List<String> fmts = new ArrayList<>();
        StringBuilder active = new StringBuilder();

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if ((c == '&' || c == '\u00A7') && i + 1 < text.length()) {
                char n = Character.toLowerCase(text.charAt(i + 1));
                if ("lmnok".indexOf(n) >= 0) {
                    active.append('\u00A7').append(n);
                    i++;
                    continue;
                }
                if (n == 'r') {
                    active.setLength(0);
                    i++;
                    continue;
                }
            }
            chars.add(c);
            fmts.add(active.toString());
        }

        int n = chars.size();
        StringBuilder out = new StringBuilder();
        for (int idx = 0; idx < n; idx++) {
            double t = n <= 1 ? 0 : (double) idx / (n - 1);
            double pos = t * (stops.size() - 1);
            int seg = Math.min((int) pos, stops.size() - 2);
            double local = pos - seg;
            int[] a = stops.get(seg);
            int[] b = stops.get(seg + 1);
            int r = (int) Math.round(a[0] + (b[0] - a[0]) * local);
            int g = (int) Math.round(a[1] + (b[1] - a[1]) * local);
            int bl = (int) Math.round(a[2] + (b[2] - a[2]) * local);
            out.append(ChatColor.of(String.format("#%02X%02X%02X", r, g, bl)).toString());
            out.append(fmts.get(idx));
            out.append(chars.get(idx));
        }
        return out.toString();
    }
}

package com.coordspointer.tracking;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ChatCoordParser {
    private static final String N = "(-?\\d+(?:\\.\\d+)?)";
    // "120, 64, -450", "-120 70 300", "[x: 100, y: 65, z: -200]", "X=100 Y=65 Z=-200"
    private static final Pattern CHAT = Pattern.compile(
            "(?<![\\w.])(?:x\\s*[:=]\\s*)?" + N + "[,\\s]+(?:y\\s*[:=]\\s*)?" + N
                    + "[,\\s]+(?:z\\s*[:=]\\s*)?" + N + "(?!\\w)",
            Pattern.CASE_INSENSITIVE);

    private ChatCoordParser() {}

    /** Parses "X Y Z", "X, Y, Z" or "X Z". Returns {x, y, z} (y is NaN when omitted) or null. */
    public static double[] parseInput(String s) {
        if (s == null || s.isBlank()) return null;

        // Permit common coordinate labels and separators, but reject arbitrary text
        // such as "meet at 120 64 -450 tomorrow" instead of silently extracting numbers.
        String normalized = s.trim().replaceAll("(?i)[xyz]\\s*[:=]", " ")
                .replaceAll("[\\[\\](){}]", " ");
        if (!normalized.matches("[\\s,;+\\-0-9.]+")) return null;

        List<Double> v = new ArrayList<>(3);
        for (String token : normalized.trim().split("[\\s,;+]+")) {
            if (token.isBlank()) continue;
            try {
                double value = Double.parseDouble(token);
                if (!Double.isFinite(value)) return null;
                v.add(value);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        if (v.size() == 3) return new double[]{v.get(0), v.get(1), v.get(2)};
        if (v.size() == 2) return new double[]{v.get(0), Double.NaN, v.get(1)};
        return null;
    }

    public static Component process(Component message) {
        if (!CHAT.matcher(message.getString()).find()) return message;
        MutableComponent out = Component.empty();
        message.visit((style, text) -> {
            append(out, style, text);
            return Optional.<Void>empty();
        }, Style.EMPTY);
        return out;
    }

    private static void append(MutableComponent out, Style base, String text) {
        Matcher m = CHAT.matcher(text);
        int last = 0;
        while (m.find()) {
            if (m.start() > last) out.append(Component.literal(text.substring(last, m.start())).withStyle(base));
            String x = fmt(m.group(1)), y = fmt(m.group(2)), z = fmt(m.group(3));
            Style link = base
                    .withColor(ChatFormatting.AQUA)
                    .withUnderlined(true)
                    .withClickEvent(new ClickEvent.RunCommand("/coordspointer set " + x + " " + y + " " + z))
                    .withHoverEvent(new HoverEvent.ShowText(
                            Component.literal("Click to point CoordsPointer to " + x + ", " + y + ", " + z)));
            out.append(Component.literal(m.group()).withStyle(link));
            last = m.end();
        }
        if (last < text.length()) out.append(Component.literal(text.substring(last)).withStyle(base));
    }

    private static String fmt(String raw) {
        double d = Double.parseDouble(raw);
        return d == Math.rint(d) ? String.valueOf((long) d) : String.format(Locale.ROOT, "%.1f", d);
    }
}

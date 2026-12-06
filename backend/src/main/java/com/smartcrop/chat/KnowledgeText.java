package com.smartcrop.chat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the built-in knowledge file. Each entry starts with a line like
 * "## [HOWTO] How to create an account" and runs until the next "## " line.
 */
public final class KnowledgeText {

    public record Section(String key, String kind, String title, String body) {
    }

    private static final Pattern HEADING = Pattern.compile("^##\\s*\\[([A-Z]+)]\\s*(.+?)\\s*$");

    private KnowledgeText() {
    }

    public static List<Section> parse(InputStream in) throws IOException {
        List<Section> out = new ArrayList<>();
        String kind = null;
        String title = null;
        StringBuilder body = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                Matcher m = HEADING.matcher(line);
                if (m.matches()) {
                    add(out, kind, title, body);
                    kind = m.group(1);
                    title = m.group(2);
                    body.setLength(0);
                } else if (title != null) {
                    body.append(line).append('\n');
                }
            }
        }
        add(out, kind, title, body);
        return out;
    }

    private static void add(List<Section> out, String kind, String title, StringBuilder body) {
        if (title == null) {
            return;
        }
        String text = body.toString().strip();
        if (!text.isEmpty()) {
            out.add(new Section("static:" + slug(title), kind, title, text));
        }
    }

    public static String slug(String title) {
        return title.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }
}

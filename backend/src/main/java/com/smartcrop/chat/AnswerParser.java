package com.smartcrop.chat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the model reply, which must look like:
 * FOUND: yes
 * SOURCES: S1, S3
 * ANSWER: text...
 */
public final class AnswerParser {

    public record Parsed(boolean found, List<Integer> sources, String answer) {
    }

    private static final Pattern SOURCE = Pattern.compile("S(\\d+)");

    private AnswerParser() {
    }

    public static Parsed parse(String reply, int sourceCount) {
        if (reply == null || reply.isBlank()) {
            return new Parsed(false, List.of(), "");
        }
        boolean found = false;
        List<Integer> sources = new ArrayList<>();
        StringBuilder answer = new StringBuilder();
        boolean inAnswer = false;
        for (String raw : reply.strip().split("\\R")) {
            String line = raw.strip();
            String upper = line.toUpperCase(Locale.ROOT);
            if (!inAnswer && upper.startsWith("FOUND:")) {
                found = upper.substring(6).trim().startsWith("YES");
            } else if (!inAnswer && upper.startsWith("SOURCES:")) {
                Matcher m = SOURCE.matcher(line.substring(8));
                while (m.find()) {
                    int n = Integer.parseInt(m.group(1));
                    if (n >= 1 && n <= sourceCount && !sources.contains(n)) {
                        sources.add(n);
                    }
                }
            } else if (!inAnswer && upper.startsWith("ANSWER:")) {
                inAnswer = true;
                answer.append(line.substring(7).strip());
            } else if (inAnswer) {
                answer.append('\n').append(raw);
            }
        }
        String text = answer.toString().strip().replaceAll("\\s*\\[S\\d+]", "").replaceAll(" {2,}", " ").strip();
        if (text.isEmpty() || text.toLowerCase(Locale.ROOT).startsWith("not found")) {
            found = false;
        }
        return new Parsed(found, sources, text);
    }
}

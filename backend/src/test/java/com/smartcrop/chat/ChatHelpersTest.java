package com.smartcrop.chat;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class ChatHelpersTest {

    @Test
    void cosineOfSameVectorIsOne() {
        float[] v = {0.2f, -0.5f, 0.8f};
        assertEquals(1.0, VectorMath.cosine(v, v), 1e-6);
    }

    @Test
    void cosineOfOppositeIsMinusOneAndOfPerpendicularIsZero() {
        assertEquals(-1.0, VectorMath.cosine(new float[] {1, 0}, new float[] {-1, 0}), 1e-6);
        assertEquals(0.0, VectorMath.cosine(new float[] {1, 0}, new float[] {0, 1}), 1e-6);
    }

    @Test
    void cosineIgnoresLength() {
        assertEquals(1.0, VectorMath.cosine(new float[] {1, 2, 3}, new float[] {2, 4, 6}), 1e-6);
    }

    @Test
    void cosineOfMismatchedOrMissingVectorsIsZero() {
        assertEquals(0.0, VectorMath.cosine(new float[] {1, 2}, new float[] {1, 2, 3}));
        assertEquals(0.0, VectorMath.cosine(null, new float[] {1}));
    }

    @Test
    void vectorSurvivesBytesRoundTrip() {
        float[] v = {0.023322355f, -0.00031426494f, -0.006911649f, 1.5f};
        assertArrayEquals(v, VectorMath.fromBytes(VectorMath.toBytes(v)));
    }

    @Test
    void hashChangesWhenTextChanges() {
        assertEquals(64, VectorMath.sha256("a").length());
        assertNotEquals(VectorMath.sha256("Onion 2600"), VectorMath.sha256("Onion 2700"));
    }

    @Test
    void knowledgeFileIsSplitIntoSections() throws Exception {
        String text = "Intro is ignored\n## [HOWTO] How to log in\nOpen the page.\nType email.\n\n"
                + "## [FAQ] What is a quintal?\nOne quintal is 100 kg.\n## [FAQ] Empty one\n\n";
        List<KnowledgeText.Section> s = KnowledgeText.parse(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
        assertEquals(2, s.size());
        assertEquals("static:how-to-log-in", s.get(0).key());
        assertEquals("HOWTO", s.get(0).kind());
        assertEquals("Open the page.\nType email.", s.get(0).body());
        assertEquals("One quintal is 100 kg.", s.get(1).body());
    }

    @Test
    void builtInKnowledgeFileHas29UniqueEntries() throws Exception {
        try (InputStream in = ChatHelpersTest.class.getResourceAsStream("/data/knowledge.md")) {
            List<KnowledgeText.Section> s = KnowledgeText.parse(in);
            assertEquals(29, s.size());
            assertEquals(29, s.stream().map(KnowledgeText.Section::key).distinct().count());
        }
    }

    @Test
    void answerWithSourcesIsParsed() {
        String reply = "FOUND: yes\nSOURCES: S2, S1, S9\nANSWER: Onion needs medium water [S2].\nIt takes about 130 days.";
        AnswerParser.Parsed p = AnswerParser.parse(reply, 3);
        assertTrue(p.found());
        assertEquals(List.of(2, 1), p.sources());
        assertEquals("Onion needs medium water.\nIt takes about 130 days.", p.answer());
    }

    @Test
    void notFoundReplyIsRefused() {
        assertFalse(AnswerParser.parse("FOUND: no\nSOURCES:\nANSWER: Not found in my knowledge base.", 3).found());
        assertFalse(AnswerParser.parse("FOUND: yes\nSOURCES: S1\nANSWER: ", 3).found());
        assertFalse(AnswerParser.parse("", 3).found());
    }
}

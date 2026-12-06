package com.smartcrop.chat;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Answers a question only from the knowledge base (retrieval-augmented generation):
 * 1. embed the question, 2. find the closest entries by cosine similarity,
 * 3. refuse if nothing is close enough, 4. otherwise ask Gemini to answer from
 * those entries only and cite them, 5. log the question and answer.
 */
@Service
public class ChatService {

    public static final String NOT_FOUND = "Not found in my knowledge base. I can answer questions about "
            + "SmartCrop, its crops, mandi prices, the scoring rules and how to use the app. For other questions, "
            + "please ask your local agriculture officer.";

    private static final String SYSTEM = """
            You are the SmartCrop help assistant for Indian farmers.
            Answer ONLY from the numbered sources in the user message. Do not use any other knowledge.
            If the sources do not contain the answer, reply with FOUND: no.
            Use simple English and short sentences, at most 120 words.
            Never invent numbers, prices, dates or crop facts; copy them exactly from the sources.
            When you give a price, say it is per quintal and give its date and place.
            Do not give fertiliser doses, pesticide names, or medical, legal or financial advice.
            You cannot see the user's farm details or results.
            Reply in exactly this format:
            FOUND: yes or no
            SOURCES: the source numbers you used, for example S1, S3
            ANSWER: your answer
            """;

    public record SourceView(String title, String kind, String source, double score) {
    }

    public record ChatAnswer(boolean found, String answer, List<SourceView> sources) {
    }

    private record Scored(KnowledgeEntry entry, double score) {
    }

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private final GeminiClient gemini;
    private final KnowledgeRepository entries;
    private final ChatLogRepository logs;
    private final double minScore;
    private final int maxSources;
    private final int maxPerHour;
    private final Map<String, Deque<Instant>> recent = new ConcurrentHashMap<>();

    public ChatService(GeminiClient gemini, KnowledgeRepository entries, ChatLogRepository logs,
                       @Value("${app.ai.min-score}") double minScore,
                       @Value("${app.ai.max-sources}") int maxSources,
                       @Value("${app.ai.max-questions-per-hour}") int maxPerHour) {
        this.gemini = gemini;
        this.entries = entries;
        this.logs = logs;
        this.minScore = minScore;
        this.maxSources = maxSources;
        this.maxPerHour = maxPerHour;
    }

    public ChatAnswer ask(String question, String userEmail) {
        String q = question.trim();
        checkRate(userEmail);
        if (!gemini.isConfigured()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The chatbot is not set up yet (GEMINI_API_KEY is missing).");
        }
        try {
            float[] qv = gemini.embed(List.of(q), "RETRIEVAL_QUERY").get(0);
            List<Scored> ranked = entries.findByActiveTrue().stream()
                    .filter(e -> e.getEmbedding() != null && gemini.embedModel().equals(e.getEmbeddingModel()))
                    .map(e -> new Scored(e, VectorMath.cosine(qv, VectorMath.fromBytes(e.getEmbedding()))))
                    .sorted(Comparator.comparingDouble(Scored::score).reversed())
                    .toList();
            double top = ranked.isEmpty() ? 0 : ranked.get(0).score();
            if (top < minScore) {
                return save(userEmail, q, new ChatAnswer(false, NOT_FOUND, List.of()), top);
            }
            List<Scored> context = ranked.stream()
                    .filter(s -> s.score() >= minScore - 0.05)
                    .limit(maxSources)
                    .toList();
            String reply = gemini.generate(SYSTEM, prompt(q, context));
            AnswerParser.Parsed parsed = AnswerParser.parse(reply, context.size());
            if (!parsed.found()) {
                return save(userEmail, q, new ChatAnswer(false, NOT_FOUND, List.of()), top);
            }
            List<Scored> used = parsed.sources().isEmpty()
                    ? context.subList(0, 1)
                    : parsed.sources().stream().map(i -> context.get(i - 1)).toList();
            List<SourceView> views = used.stream()
                    .map(s -> new SourceView(s.entry().getTitle(), s.entry().getKind(), s.entry().getSource(),
                            Math.round(s.score() * 100) / 100.0))
                    .toList();
            return save(userEmail, q, new ChatAnswer(true, parsed.answer(), views), top);
        } catch (ResponseStatusException e) {
            throw e;
        } catch (RuntimeException e) {
            log.warn("Chat failed: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The chatbot is busy right now. Please try again in a minute.");
        }
    }

    private static String prompt(String question, List<Scored> context) {
        StringBuilder sb = new StringBuilder("Sources:\n\n");
        for (int i = 0; i < context.size(); i++) {
            KnowledgeEntry e = context.get(i).entry();
            sb.append("[S").append(i + 1).append("] ").append(e.getTitle()).append('\n')
                    .append(e.getBody()).append("\n\n");
        }
        return sb.append("Question: ").append(question).toString();
    }

    private ChatAnswer save(String userEmail, String question, ChatAnswer answer, double top) {
        ChatLog row = new ChatLog();
        row.setUserEmail(userEmail);
        row.setQuestion(question.length() > 500 ? question.substring(0, 500) : question);
        row.setAnswer(answer.answer());
        row.setFound(answer.found());
        String sources = answer.sources().stream().map(SourceView::title).collect(Collectors.joining(" | "));
        row.setSources(sources.length() > 1000 ? sources.substring(0, 1000) : sources);
        row.setTopScore(Math.round(top * 1000) / 1000.0);
        row.setCreatedAt(Instant.now());
        logs.save(row);
        return answer;
    }

    private void checkRate(String userEmail) {
        Deque<Instant> times = recent.computeIfAbsent(userEmail, k -> new ArrayDeque<>());
        synchronized (times) {
            Instant cutoff = Instant.now().minus(Duration.ofHours(1));
            while (!times.isEmpty() && times.peekFirst().isBefore(cutoff)) {
                times.pollFirst();
            }
            if (times.size() >= maxPerHour) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "You have asked " + maxPerHour + " questions in the last hour. Please try again later.");
            }
            times.addLast(Instant.now());
        }
    }
}

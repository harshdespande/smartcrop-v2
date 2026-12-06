package com.smartcrop.chat;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/knowledge")
public class KnowledgeAdminController {

    public record EntryView(Long id, String key, String kind, String title, String body, String source,
                            boolean active, boolean embedded, boolean editable, Instant updatedAt) {
    }

    public record Status(boolean configured, boolean syncing, long total, long active, long embedded,
                         String chatModel, String embedModel, double minScore) {
    }

    public record EntryRequest(@NotBlank @Size(max = 200) String title, @NotBlank @Size(max = 5000) String body,
                               @Size(max = 255) String source, @NotNull Boolean active) {
    }

    private final KnowledgeService knowledge;
    private final KnowledgeRepository entries;
    private final ChatLogRepository logs;
    private final GeminiClient gemini;
    private final double minScore;

    public KnowledgeAdminController(KnowledgeService knowledge, KnowledgeRepository entries, ChatLogRepository logs,
                                    GeminiClient gemini, @Value("${app.ai.min-score}") double minScore) {
        this.knowledge = knowledge;
        this.entries = entries;
        this.logs = logs;
        this.gemini = gemini;
        this.minScore = minScore;
    }

    @GetMapping("/status")
    public Status status() {
        List<KnowledgeEntry> all = entries.findAll();
        long active = all.stream().filter(KnowledgeEntry::isActive).count();
        long embedded = all.stream().filter(e -> e.isActive() && e.getEmbedding() != null).count();
        return new Status(gemini.isConfigured(), knowledge.isSyncing(), all.size(), active, embedded,
                gemini.chatModel(), gemini.embedModel(), minScore);
    }

    @GetMapping
    public List<EntryView> list() {
        return entries.findAll().stream()
                .sorted(Comparator.comparing(KnowledgeEntry::getKind).thenComparing(KnowledgeEntry::getTitle))
                .map(KnowledgeAdminController::view)
                .toList();
    }

    @PostMapping
    public EntryView create(@Valid @RequestBody EntryRequest req) {
        return view(knowledge.saveCustom(null, req.title(), req.body(), req.source(), req.active()));
    }

    @PutMapping("/{id}")
    public EntryView update(@PathVariable Long id, @Valid @RequestBody EntryRequest req) {
        return view(knowledge.saveCustom(id, req.title(), req.body(), req.source(), req.active()));
    }

    @PostMapping("/rebuild")
    public Map<String, Object> rebuild() {
        boolean started = knowledge.startSync();
        return Map.of("started", started, "message", started
                ? "Rebuilding the knowledge base in the background. This takes under a minute."
                : "A rebuild is already running.");
    }

    @GetMapping("/chats")
    public List<ChatLog> chats() {
        return logs.findTop100ByOrderByCreatedAtDesc();
    }

    private static EntryView view(KnowledgeEntry e) {
        return new EntryView(e.getId(), e.getEntryKey(), e.getKind(), e.getTitle(), e.getBody(), e.getSource(),
                e.isActive(), e.getEmbedding() != null, e.getEntryKey().startsWith("custom:"), e.getUpdatedAt());
    }
}

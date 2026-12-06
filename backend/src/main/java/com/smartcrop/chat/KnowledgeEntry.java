package com.smartcrop.chat;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "kb_entries")
@Getter
@Setter
@NoArgsConstructor
public class KnowledgeEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "entry_key", nullable = false, unique = true, length = 150)
    private String entryKey;

    @Column(nullable = false, length = 20)
    private String kind;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    @Column(length = 255)
    private String source;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "content_hash", length = 64)
    private String contentHash;

    @Column(columnDefinition = "BLOB")
    private byte[] embedding;

    @Column(name = "embedding_model", length = 60)
    private String embeddingModel;

    @Column(name = "updated_at")
    private Instant updatedAt;
}

package com.isaacai.ai.retrieval;

import com.isaacai.ai.embedding.EmbeddingClient;
import com.isaacai.ai.embedding.VectorFormatter;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class KnowledgeRetriever {

    private static final int DEFAULT_LIMIT = 5;
    @org.springframework.beans.factory.annotation.Value("${isaac.retrieval.max-distance:0.50}")
    private double maxDistance = 0.50;

    // Conservative full-message patterns; ambiguous requests retain document retrieval.
    static boolean isStandaloneToolRequest(String query) {
        String text = query.strip().replace('“','"').replace('”','"');
        return text.matches("(?i)(?:please\\s+)?(?:use the calculator tool to )?calculate\\s+[+-]?\\d+(?:\\.\\d+)?\\s*[+*/-]\\s*[+-]?\\d+(?:\\.\\d+)?[.!]?")
            || text.matches("(?i)(?:please\\s+)?(?:use the list_tasks tool to )?(?:list|retrieve|show) (?:all )?my tasks[.!]?")
            || text.matches("(?i)(?:please\\s+)?create a task (?:called|titled|named) \"[^\"\\r\\n]+\"[.!]?")
            || text.matches("(?i)(?:please\\s+)?mark (?:the )?task \"[^\"\\r\\n]+\" as complete[.!]?");
    }

    private final EmbeddingClient embeddingClient;
    private final VectorFormatter vectorFormatter;
    private final KnowledgeRetrievalRepository retrievalRepository;

    public KnowledgeRetriever(
            EmbeddingClient embeddingClient,
            VectorFormatter vectorFormatter,
            KnowledgeRetrievalRepository retrievalRepository
    ) {
        this.embeddingClient = embeddingClient;
        this.vectorFormatter = vectorFormatter;
        this.retrievalRepository = retrievalRepository;
    }

    public List<RetrievedKnowledge> retrieve(
            UUID workspaceId,
            String query
    ) {

        if (workspaceId == null) {
            throw new IllegalArgumentException(
                    "Workspace ID is required."
            );
        }

        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException(
                    "Knowledge query cannot be blank."
            );
        }

        if (isStandaloneToolRequest(query)) return List.of();

        float[] embedding =
                embeddingClient.embed(query);

        if (embedding.length != 768) {
            throw new IllegalStateException(
                    "Expected embedding dimension 768 but received "
                            + embedding.length
            );
        }

        String formattedEmbedding =
                vectorFormatter.format(embedding);

        return retrievalRepository.findSimilar(
                workspaceId,
                formattedEmbedding,
                DEFAULT_LIMIT
        ).stream().filter(chunk -> Double.isFinite(chunk.distance()) && chunk.distance() <= maxDistance).toList();
    }
}
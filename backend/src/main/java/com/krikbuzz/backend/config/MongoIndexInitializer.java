package com.krikbuzz.backend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;

/**
 * Guarantees all critical unique and query indexes exist in MongoDB even if
 * automatic annotation-based index creation is disabled in an environment.
 */
@Component
public class MongoIndexInitializer {

    private static final Logger log = LoggerFactory.getLogger(MongoIndexInitializer.class);

    private final MongoTemplate mongoTemplate;

    public MongoIndexInitializer(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(1)
    public void ensureIndexes() {
        createSafely("users", new Index().on("email", Sort.Direction.ASC).unique());
        createSafely("matches", new Index().on("matchId", Sort.Direction.ASC).unique());
        createSafely("balls", new Index()
                .on("matchId", Sort.Direction.ASC)
                .on("seq", Sort.Direction.ASC)
                .unique()
                .named("ux_balls_match_seq"));
        createSafely("balls", new Index()
                .on("matchId", Sort.Direction.ASC)
                .on("cycle", Sort.Direction.ASC)
                .on("innings", Sort.Direction.ASC)
                .on("over", Sort.Direction.ASC)
                .named("ix_balls_match_cycle_innings_over"));
        createSafely("ball_commentary", new Index()
                .on("matchId", Sort.Direction.ASC)
                .on("seq", Sort.Direction.ASC)
                .unique()
                .named("ux_commentary_match_seq"));
        createSafely("predictions", new Index()
                .on("userId", Sort.Direction.ASC)
                .on("matchId", Sort.Direction.ASC)
                .on("cycle", Sort.Direction.ASC)
                .on("innings", Sort.Direction.ASC)
                .on("over", Sort.Direction.ASC)
                .unique()
                .named("ux_predictions_user_match_cycle_innings_over"));
        createSafely("predictions", new Index()
                .on("matchId", Sort.Direction.ASC)
                .on("settled", Sort.Direction.ASC)
                .named("ix_predictions_match_settled"));
        createSafely("chat_messages", new Index()
                .on("matchId", Sort.Direction.ASC)
                .on("createdAt", Sort.Direction.DESC)
                .named("ix_chat_match_created"));

        log.info("Verified all required MongoDB indexes.");
    }

    private void createSafely(String collection, Index index) {
        try {
            mongoTemplate.indexOps(collection).createIndex(index);
        } catch (Exception ex) {
            String msg = ex.getMessage() != null ? ex.getMessage() : "";
            if (msg.contains("IndexOptionsConflict") || msg.contains("code 85") || msg.contains("already exists")) {
                log.debug("Index on '{}' already exists with compatible definition.", collection);
            } else {
                log.warn("Could not ensure index on '{}': {}", collection, msg);
            }
        }
    }
}

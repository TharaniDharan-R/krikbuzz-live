package com.krikbuzz.backend.match;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "ball_commentary")
@CompoundIndex(name = "ux_commentary_match_seq", def = "{'matchId': 1, 'seq': 1}", unique = true)
public class BallCommentaryDocument {

    @Id
    private String id;
    private String matchId;
    private long seq;
    private String text;
    private String provider;
    private Instant createdAt;

    public BallCommentaryDocument() {
    }

    public BallCommentaryDocument(String matchId, long seq, String text, String provider, Instant createdAt) {
        this.matchId = matchId;
        this.seq = seq;
        this.text = text;
        this.provider = provider;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getMatchId() { return matchId; }
    public void setMatchId(String matchId) { this.matchId = matchId; }
    public long getSeq() { return seq; }
    public void setSeq(long seq) { this.seq = seq; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

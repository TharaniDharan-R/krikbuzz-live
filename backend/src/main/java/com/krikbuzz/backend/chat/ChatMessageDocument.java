package com.krikbuzz.backend.chat;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "chat_messages")
@CompoundIndex(name = "ix_chat_match_created", def = "{'matchId': 1, 'createdAt': -1}")
public class ChatMessageDocument {

    @Id
    private String id;
    private String matchId;
    private String userId;
    private String userName;
    private String userRole;
    private String text;
    private Instant createdAt;

    public ChatMessageDocument() {
    }

    public ChatMessageDocument(String matchId, String userId, String userName, String userRole, String text, Instant createdAt) {
        this.matchId = matchId;
        this.userId = userId;
        this.userName = userName;
        this.userRole = userRole;
        this.text = text;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getMatchId() { return matchId; }
    public void setMatchId(String matchId) { this.matchId = matchId; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
    public String getUserRole() { return userRole; }
    public void setUserRole(String userRole) { this.userRole = userRole; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

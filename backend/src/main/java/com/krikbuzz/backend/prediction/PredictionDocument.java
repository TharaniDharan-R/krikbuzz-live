package com.krikbuzz.backend.prediction;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "predictions")
@CompoundIndex(
        name = "ux_predictions_user_match_cycle_innings_over",
        def = "{'userId': 1, 'matchId': 1, 'cycle': 1, 'innings': 1, 'over': 1}",
        unique = true
)
@CompoundIndex(name = "ix_predictions_match_settled", def = "{'matchId': 1, 'settled': 1}")
public class PredictionDocument {

    @Id
    private String id;
    private String userId;
    private String userName;
    private String matchId;
    private int cycle;
    private int innings;
    private int over;
    private String bucket;
    private boolean settled;
    private Integer actualRuns;
    private String actualBucket;
    private int pointsAwarded;
    private Instant createdAt;
    private Instant settledAt;

    public PredictionDocument() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
    public String getMatchId() { return matchId; }
    public void setMatchId(String matchId) { this.matchId = matchId; }
    public int getCycle() { return cycle; }
    public void setCycle(int cycle) { this.cycle = cycle; }
    public int getInnings() { return innings; }
    public void setInnings(int innings) { this.innings = innings; }
    public int getOver() { return over; }
    public void setOver(int over) { this.over = over; }
    public String getBucket() { return bucket; }
    public void setBucket(String bucket) { this.bucket = bucket; }
    public boolean isSettled() { return settled; }
    public void setSettled(boolean settled) { this.settled = settled; }
    public Integer getActualRuns() { return actualRuns; }
    public void setActualRuns(Integer actualRuns) { this.actualRuns = actualRuns; }
    public String getActualBucket() { return actualBucket; }
    public void setActualBucket(String actualBucket) { this.actualBucket = actualBucket; }
    public int getPointsAwarded() { return pointsAwarded; }
    public void setPointsAwarded(int pointsAwarded) { this.pointsAwarded = pointsAwarded; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getSettledAt() { return settledAt; }
    public void setSettledAt(Instant settledAt) { this.settledAt = settledAt; }
}

package com.krikbuzz.backend.match;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "balls")
@CompoundIndex(name = "ux_balls_match_seq", def = "{'matchId': 1, 'seq': 1}", unique = true)
@CompoundIndex(name = "ix_balls_match_cycle_innings_over", def = "{'matchId': 1, 'cycle': 1, 'innings': 1, 'over': 1}")
public class BallDocument {

    @Id
    private String id;

    private String matchId;
    private long seq;
    private int cycle;
    private int innings;
    private int over;
    private int ball;
    private int runs;
    private int batRuns;
    private int extraRuns;
    private String extraType; // NONE, WIDE, NO_BALL
    private boolean legal;
    private boolean wicket;
    private String dismissalType;
    private String batsman;
    private String bowler;
    private String battingTeam;
    private int totalRuns;
    private int totalWickets;
    private int legalBallsInInnings;
    private double runRate;
    private String oversDisplay;
    private String eventLabel;
    private Instant createdAt;

    public BallDocument() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getMatchId() { return matchId; }
    public void setMatchId(String matchId) { this.matchId = matchId; }
    public long getSeq() { return seq; }
    public void setSeq(long seq) { this.seq = seq; }
    public int getCycle() { return cycle; }
    public void setCycle(int cycle) { this.cycle = cycle; }
    public int getInnings() { return innings; }
    public void setInnings(int innings) { this.innings = innings; }
    public int getOver() { return over; }
    public void setOver(int over) { this.over = over; }
    public int getBall() { return ball; }
    public void setBall(int ball) { this.ball = ball; }
    public int getRuns() { return runs; }
    public void setRuns(int runs) { this.runs = runs; }
    public int getBatRuns() { return batRuns; }
    public void setBatRuns(int batRuns) { this.batRuns = batRuns; }
    public int getExtraRuns() { return extraRuns; }
    public void setExtraRuns(int extraRuns) { this.extraRuns = extraRuns; }
    public String getExtraType() { return extraType; }
    public void setExtraType(String extraType) { this.extraType = extraType; }
    public boolean isLegal() { return legal; }
    public void setLegal(boolean legal) { this.legal = legal; }
    public boolean isWicket() { return wicket; }
    public void setWicket(boolean wicket) { this.wicket = wicket; }
    public String getDismissalType() { return dismissalType; }
    public void setDismissalType(String dismissalType) { this.dismissalType = dismissalType; }
    public String getBatsman() { return batsman; }
    public void setBatsman(String batsman) { this.batsman = batsman; }
    public String getBowler() { return bowler; }
    public void setBowler(String bowler) { this.bowler = bowler; }
    public String getBattingTeam() { return battingTeam; }
    public void setBattingTeam(String battingTeam) { this.battingTeam = battingTeam; }
    public int getTotalRuns() { return totalRuns; }
    public void setTotalRuns(int totalRuns) { this.totalRuns = totalRuns; }
    public int getTotalWickets() { return totalWickets; }
    public void setTotalWickets(int totalWickets) { this.totalWickets = totalWickets; }
    public int getLegalBallsInInnings() { return legalBallsInInnings; }
    public void setLegalBallsInInnings(int legalBallsInInnings) { this.legalBallsInInnings = legalBallsInInnings; }
    public double getRunRate() { return runRate; }
    public void setRunRate(double runRate) { this.runRate = runRate; }
    public String getOversDisplay() { return oversDisplay; }
    public void setOversDisplay(String oversDisplay) { this.oversDisplay = oversDisplay; }
    public String getEventLabel() { return eventLabel; }
    public void setEventLabel(String eventLabel) { this.eventLabel = eventLabel; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

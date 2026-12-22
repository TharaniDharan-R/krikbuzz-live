package com.krikbuzz.backend.match;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Document(collection = "matches")
public class MatchDocument {

    @Id
    private String id;

    @Indexed(unique = true)
    private String matchId;

    private String title;
    private String teamA;
    private String teamB;
    private int totalOversPerInnings;
    private String status;

    private int cycle;
    private long lastSeq;

    private int innings;
    private int over;
    private int legalBallsInInnings;
    private int runs;
    private int wickets;

    private int firstInningsRuns;
    private int firstInningsWickets;
    private int firstInningsLegalBalls;

    private String battingTeam;
    private String bowlingTeam;
    private String striker;
    private String nonStriker;
    private String bowler;
    private int nextBatterIndex;
    private String lastBallText;
    private boolean paused;

    private Map<String, BattingStat> battingStats = new LinkedHashMap<>();
    private Map<String, BowlingStat> bowlingStats = new LinkedHashMap<>();
    private Instant updatedAt;

    public MatchDocument() {
    }

    public static class BattingStat {
        private String player;
        private String team;
        private int runs;
        private int balls;
        private int fours;
        private int sixes;
        private boolean out;

        public BattingStat() {
        }

        public BattingStat(String player, String team) {
            this.player = player;
            this.team = team;
        }

        public String getPlayer() { return player; }
        public void setPlayer(String player) { this.player = player; }
        public String getTeam() { return team; }
        public void setTeam(String team) { this.team = team; }
        public int getRuns() { return runs; }
        public void setRuns(int runs) { this.runs = runs; }
        public int getBalls() { return balls; }
        public void setBalls(int balls) { this.balls = balls; }
        public int getFours() { return fours; }
        public void setFours(int fours) { this.fours = fours; }
        public int getSixes() { return sixes; }
        public void setSixes(int sixes) { this.sixes = sixes; }
        public boolean isOut() { return out; }
        public void setOut(boolean out) { this.out = out; }
    }

    public static class BowlingStat {
        private String player;
        private String team;
        private int runsConceded;
        private int legalBalls;
        private int wickets;
        private int wides;
        private int noBalls;

        public BowlingStat() {
        }

        public BowlingStat(String player, String team) {
            this.player = player;
            this.team = team;
        }

        public String getPlayer() { return player; }
        public void setPlayer(String player) { this.player = player; }
        public String getTeam() { return team; }
        public void setTeam(String team) { this.team = team; }
        public int getRunsConceded() { return runsConceded; }
        public void setRunsConceded(int runsConceded) { this.runsConceded = runsConceded; }
        public int getLegalBalls() { return legalBalls; }
        public void setLegalBalls(int legalBalls) { this.legalBalls = legalBalls; }
        public int getWickets() { return wickets; }
        public void setWickets(int wickets) { this.wickets = wickets; }
        public int getWides() { return wides; }
        public void setWides(int wides) { this.wides = wides; }
        public int getNoBalls() { return noBalls; }
        public void setNoBalls(int noBalls) { this.noBalls = noBalls; }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getMatchId() { return matchId; }
    public void setMatchId(String matchId) { this.matchId = matchId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getTeamA() { return teamA; }
    public void setTeamA(String teamA) { this.teamA = teamA; }
    public String getTeamB() { return teamB; }
    public void setTeamB(String teamB) { this.teamB = teamB; }
    public int getTotalOversPerInnings() { return totalOversPerInnings; }
    public void setTotalOversPerInnings(int totalOversPerInnings) { this.totalOversPerInnings = totalOversPerInnings; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getCycle() { return cycle; }
    public void setCycle(int cycle) { this.cycle = cycle; }
    public long getLastSeq() { return lastSeq; }
    public void setLastSeq(long lastSeq) { this.lastSeq = lastSeq; }
    public int getInnings() { return innings; }
    public void setInnings(int innings) { this.innings = innings; }
    public int getOver() { return over; }
    public void setOver(int over) { this.over = over; }
    public int getLegalBallsInInnings() { return legalBallsInInnings; }
    public void setLegalBallsInInnings(int legalBallsInInnings) { this.legalBallsInInnings = legalBallsInInnings; }
    public int getRuns() { return runs; }
    public void setRuns(int runs) { this.runs = runs; }
    public int getWickets() { return wickets; }
    public void setWickets(int wickets) { this.wickets = wickets; }
    public int getFirstInningsRuns() { return firstInningsRuns; }
    public void setFirstInningsRuns(int firstInningsRuns) { this.firstInningsRuns = firstInningsRuns; }
    public int getFirstInningsWickets() { return firstInningsWickets; }
    public void setFirstInningsWickets(int firstInningsWickets) { this.firstInningsWickets = firstInningsWickets; }
    public int getFirstInningsLegalBalls() { return firstInningsLegalBalls; }
    public void setFirstInningsLegalBalls(int firstInningsLegalBalls) { this.firstInningsLegalBalls = firstInningsLegalBalls; }
    public String getBattingTeam() { return battingTeam; }
    public void setBattingTeam(String battingTeam) { this.battingTeam = battingTeam; }
    public String getBowlingTeam() { return bowlingTeam; }
    public void setBowlingTeam(String bowlingTeam) { this.bowlingTeam = bowlingTeam; }
    public String getStriker() { return striker; }
    public void setStriker(String striker) { this.striker = striker; }
    public String getNonStriker() { return nonStriker; }
    public void setNonStriker(String nonStriker) { this.nonStriker = nonStriker; }
    public String getBowler() { return bowler; }
    public void setBowler(String bowler) { this.bowler = bowler; }
    public int getNextBatterIndex() { return nextBatterIndex; }
    public void setNextBatterIndex(int nextBatterIndex) { this.nextBatterIndex = nextBatterIndex; }
    public String getLastBallText() { return lastBallText; }
    public void setLastBallText(String lastBallText) { this.lastBallText = lastBallText; }
    public boolean isPaused() { return paused; }
    public void setPaused(boolean paused) { this.paused = paused; }
    public Map<String, BattingStat> getBattingStats() { return battingStats; }
    public void setBattingStats(Map<String, BattingStat> battingStats) { this.battingStats = battingStats; }
    public Map<String, BowlingStat> getBowlingStats() { return bowlingStats; }
    public void setBowlingStats(Map<String, BowlingStat> bowlingStats) { this.bowlingStats = bowlingStats; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}

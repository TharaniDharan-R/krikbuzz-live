package com.krikbuzz.backend.simulator;

import java.util.List;

/**
 * Fixed demo match squads and delivery outcomes for the looping 5-over match.
 */
public final class DemoScript {

    public static final String DEMO_MATCH_ID = "demo";
    public static final String MATCH_TITLE = "Chennai Kings XI vs Mumbai Royals XI";
    public static final String TEAM_A = "Chennai Kings XI";
    public static final String TEAM_B = "Mumbai Royals XI";
    public static final int OVERS_PER_INNINGS = 5;

    public static final List<String> TEAM_A_BATTERS = List.of(
            "Ruturaj Gaikwad",
            "Devon Conway",
            "Virat Sharma",
            "Surya Verma",
            "MS Kumar",
            "Ravindra Jadeja",
            "Shivam Dube",
            "Deepak Chahar",
            "Shardul Thakur",
            "Matheesha Silva",
            "Tushar Deshpande"
    );

    public static final List<String> TEAM_B_BATTERS = List.of(
            "Rohit Menon",
            "Ishan Kishan",
            "Tilak Varma",
            "Hardik Rao",
            "Kieron Pollard",
            "Tim David",
            "Suryakumar Yadav",
            "Jasprit Bumrah",
            "Piyush Chawla",
            "Trent Boult",
            "Akash Madhwal"
    );

    public static final List<String> TEAM_A_BOWLERS = List.of(
            "Deepak Chahar",
            "Ravindra Jadeja",
            "Shardul Thakur",
            "Matheesha Silva",
            "Tushar Deshpande"
    );

    public static final List<String> TEAM_B_BOWLERS = List.of(
            "Jasprit Bumrah",
            "Trent Boult",
            "Hardik Rao",
            "Piyush Chawla",
            "Akash Madhwal"
    );

    public static final List<String> DISMISSALS = List.of(
            "caught at mid-off",
            "bowled",
            "lbw",
            "caught behind",
            "caught at deep square leg"
    );

    private DemoScript() {
    }

    public static List<String> battersFor(String team) {
        return TEAM_A.equals(team) ? TEAM_A_BATTERS : TEAM_B_BATTERS;
    }

    public static List<String> bowlersFor(String team) {
        return TEAM_A.equals(team) ? TEAM_A_BOWLERS : TEAM_B_BOWLERS;
    }
}

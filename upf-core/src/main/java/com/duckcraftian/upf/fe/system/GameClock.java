package com.duckcraftian.upf.fe.system;

public class GameClock {

    public static final int CLOCK_LIMIT = 215999999;
    public static final int CLOCK_WRAP = 213840000;

    private static int gameClock;


    public static void incrementGameClock() {
        gameClock += 1;

        if (gameClock > CLOCK_LIMIT) gameClock = CLOCK_WRAP;
    }

    public static int getGameClock() {
        return gameClock;
    }

}
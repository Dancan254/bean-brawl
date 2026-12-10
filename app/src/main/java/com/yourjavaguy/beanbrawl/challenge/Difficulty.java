package com.yourjavaguy.beanbrawl.challenge;

public enum Difficulty {

    EASY(1), MEDIUM(2), HARD(3);

    private final int heat;

    Difficulty(int heat) {
        this.heat = heat;
    }

    public int heat() {
        return heat;
    }
}

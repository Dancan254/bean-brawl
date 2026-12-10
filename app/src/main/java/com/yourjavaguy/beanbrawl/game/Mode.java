package com.yourjavaguy.beanbrawl.game;

public enum Mode {

    REFACTOR_RELAY("Refactor Relay", "Pass the class back and forth. First to break the build loses.", 6),
    ROAST_MY_CODE("Roast My Code", "Two roasts each. Name a real bug or get voided.", 4);

    private final String label;
    private final String tagline;
    private final int turnCap;

    Mode(String label, String tagline, int turnCap) {
        this.label = label;
        this.tagline = tagline;
        this.turnCap = turnCap;
    }

    public String label() {
        return label;
    }

    public String tagline() {
        return tagline;
    }

    public int turnCap() {
        return turnCap;
    }

    public boolean hasTests() {
        return this == REFACTOR_RELAY;
    }
}

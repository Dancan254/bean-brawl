package com.yourjavaguy.beanbrawl.game;

public enum Verdict {

    RED, BLUE, DRAW;

    public static Verdict of(Side side) {
        return side == Side.RED ? RED : BLUE;
    }

    public boolean isWonBy(Side side) {
        return this == of(side);
    }
}

package com.yourjavaguy.beanbrawl.game;

public enum Side {

    RED, BLUE;

    public Side opponent() {
        return this == RED ? BLUE : RED;
    }

    public String label() {
        return this == RED ? "Red" : "Blue";
    }
}

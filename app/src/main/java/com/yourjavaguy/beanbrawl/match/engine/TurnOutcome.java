package com.yourjavaguy.beanbrawl.match.engine;

public enum TurnOutcome {

    PLAYED, AWAITING_APPROVAL, APPROVED, APPLIED, BROKE_BUILD, BROKE_TESTS, REJECTED, FORFEIT_EMPTY, FORFEIT_ERROR, INACCURATE;

    public boolean isBreak() {
        return this == BROKE_BUILD || this == BROKE_TESTS;
    }

    public boolean isForfeit() {
        return this == FORFEIT_EMPTY || this == FORFEIT_ERROR || this == REJECTED;
    }
}

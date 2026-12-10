package com.yourjavaguy.beanbrawl.match;

public enum MatchStatus {

    RUNNING, AWAITING_APPROVAL, AWAITING_VOTE, FINISHED, REVEALED, FAILED;

    public boolean isOver() {
        return this == FINISHED || this == REVEALED;
    }
}

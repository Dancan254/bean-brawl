package com.yourjavaguy.beanbrawl.match.engine;

/** Payload of an interrupt: what the run waits for from the host. */
public record HostPrompt(Kind kind, int roundNumber, int turnNumber) {

    public enum Kind {
        APPROVAL, VOTE
    }
}

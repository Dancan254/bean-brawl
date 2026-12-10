package com.yourjavaguy.beanbrawl.match.engine;

/** The host's answer to an approval interrupt: run the turn's code in the sandbox or not. */
public record ApprovalDecision(boolean approved) {
}

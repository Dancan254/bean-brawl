package com.yourjavaguy.beanbrawl.sandbox;

public record SandboxResult(boolean buildOk, int testsPassed, int testsTotal, boolean timedOut, String log) {

    public boolean isGreen() {
        return buildOk && !timedOut && testsTotal > 0 && testsPassed == testsTotal;
    }
}

package com.yourjavaguy.beanbrawl.web.api;

import java.util.UUID;

public record MatchCreatedResponse(UUID id, String arenaUrl, String streamUrl) {
}

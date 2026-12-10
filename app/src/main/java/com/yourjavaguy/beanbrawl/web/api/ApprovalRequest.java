package com.yourjavaguy.beanbrawl.web.api;

import jakarta.validation.constraints.NotNull;

public record ApprovalRequest(@NotNull Boolean approved) {
}

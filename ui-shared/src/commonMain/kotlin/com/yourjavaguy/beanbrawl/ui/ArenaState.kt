package com.yourjavaguy.beanbrawl.ui

import kotlinx.serialization.Serializable

/** Hydration ID shared by the server-rendered arena and the browser entry point. */
const val ARENA_ID = "arena"

/**
 * Everything the arena screen shows, rendered by the server then replaced by each server-sent
 * event. It never carries a model name: identities stay on the server until the reveal.
 */
@Serializable
data class ArenaState(
    val matchId: String,
    val mode: String,
    val modeLabel: String,
    val challengeTitle: String,
    val challengeFile: String,
    val status: String,
    val roundNumber: Int,
    val maxRounds: Int,
    val turnCap: Int,
    val firstSide: String,
    val redRounds: Int,
    val blueRounds: Int,
    val rounds: List<ArenaRound>,
    val turns: List<ArenaTurn>,
    val pendingApprovalTurnId: String?,
    val costUsd: Double,
    val tokens: Long,
    val headline: String,
)

@Serializable
data class ArenaRound(val number: Int, val winner: String, val decidedBy: String)

@Serializable
data class ArenaTurn(
    val id: String,
    val number: Int,
    val side: String,
    val text: String,
    val live: Boolean,
    val startedAtMs: Long,
    val latencyMs: Long,
    val inputTokens: Int,
    val outputTokens: Int,
    val costUsd: Double,
    val testsPassed: Int?,
    val testsTotal: Int?,
    val outcome: String,
    val linesAdded: Int,
    val linesRemoved: Int,
)

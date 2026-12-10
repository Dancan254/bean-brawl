@file:JvmName("ArenaStateCodec")

package com.yourjavaguy.beanbrawl.ui

import kotlin.jvm.JvmName
import kotlinx.serialization.json.Json

private val json = Json { ignoreUnknownKeys = true }

fun encodeArenaState(state: ArenaState): String = json.encodeToString(ArenaState.serializer(), state)

fun decodeArenaState(value: String): ArenaState = json.decodeFromString(ArenaState.serializer(), value)

/** The arena with the turn being streamed appended, for the server's live updates. */
fun withLiveTurn(state: ArenaState, turn: ArenaTurn): ArenaState =
    state.copy(turns = state.turns.filterNot { it.number == turn.number } + turn)

fun streamPath(matchId: String): String = "/api/matches/$matchId/stream"

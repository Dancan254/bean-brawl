package com.yourjavaguy.beanbrawl.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import org.jetbrains.compose.web.hydrateRoot
import org.w3c.dom.EventSource
import kotlin.math.abs

/** Browser entry point: hydrate the server-rendered arena, then follow the match stream. */
fun main() {
    hydrateRoot(::decodeArenaState, hydrationId = ARENA_ID) { LiveArena(it) }
}

/**
 * Every server-sent event carries the whole arena, so the browser just swaps its state.
 * A ticking clock drives the turn timers between events; EventSource reconnects on its own.
 */
@Composable
fun LiveArena(initial: ArenaState) {
    var state by remember { mutableStateOf(initial) }
    var now by remember { mutableLongStateOf(nowMillis()) }

    DisposableEffect(initial.matchId) {
        setMood(mood(initial), intensity(initial))
        val events = EventSource(streamPath(initial.matchId))
        events.onmessage = { message ->
            val next = decodeArenaState(message.data.toString())
            cues(state, next).forEach(::playCue)
            if (broke(state, next)) cutMusic(1.8)
            typing(typedChars(state, next))
            if (mood(next) != mood(state) || intensity(next) != intensity(state)) setMood(mood(next), intensity(next))
            if (activeSide(next) != activeSide(state)) followLane(activeSide(next).lowercase())
            state = next
        }
        onDispose { events.close() }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(100)
            now = nowMillis()
        }
    }

    Arena(state, now)
}

/** The sounds for what just happened in the ring. */
private fun cues(before: ArenaState, after: ArenaState): List<String> {
    val sounds = mutableListOf<String>()
    if (after.status != before.status) {
        when (after.status) {
            "FINISHED" -> sounds += "final"
            "AWAITING_VOTE" -> sounds += "bell"
            "AWAITING_APPROVAL" -> sounds += "ping"
        }
    }
    if (after.redRounds + after.blueRounds > before.redRounds + before.blueRounds) sounds += "cheer"
    if (after.roundNumber > before.roundNumber && "bell" !in sounds) sounds += "bell"
    if (broke(before, after)) sounds += listOf("buzzer", "ooh")
    else if (changedOutcomes(before, after).any { it == "APPLIED" }) sounds += "green"
    return sounds
}

private fun broke(before: ArenaState, after: ArenaState): Boolean =
    changedOutcomes(before, after).any { it == "BROKE_BUILD" || it == "BROKE_TESTS" }

private fun changedOutcomes(before: ArenaState, after: ArenaState): List<String> {
    val previous = before.turns.associate { it.id to it.outcome }
    return after.turns.filter { previous[it.id] != it.outcome }.map { it.outcome }
}

/** How many characters the live turn gained since the last event. */
private fun typedChars(before: ArenaState, after: ArenaState): Int {
    val live = after.turns.lastOrNull { it.live } ?: return 0
    val previous = before.turns.firstOrNull { it.id == live.id }?.text?.length ?: 0
    return live.text.length - previous
}

/** The soundtrack for this moment: a beat while models write, a heartbeat while the host decides. */
private fun mood(state: ArenaState): String = when {
    state.status == "FINISHED" || state.status == "REVEALED" || state.status == "FAILED" -> "none"
    state.status == "AWAITING_VOTE" -> "vote"
    state.pendingApprovalTurnId != null || state.turns.lastOrNull()?.outcome == "APPROVED" -> "tension"
    else -> "fight"
}

/** The fight beat pushes harder in the deciding round and when one corner runs away with it. */
private fun intensity(state: ArenaState): Int = when {
    state.roundNumber >= state.maxRounds -> 2
    abs(momentum(state)) >= 5 -> 1
    else -> 0
}

// Sound and swipe live in the page's plain script (/js/brawl.js), shared with the pages that have no Wasm
private fun playCue(name: String): Unit = js("{ if (window.brawl) window.brawl.play(name); }")

private fun typing(chars: Int): Unit = js("{ if (window.brawl && chars > 0) window.brawl.typing(chars); }")

private fun setMood(mood: String, level: Int): Unit = js("{ if (window.brawl) window.brawl.mood(mood, level); }")

private fun cutMusic(seconds: Double): Unit = js("{ if (window.brawl) window.brawl.cut(seconds); }")

private fun followLane(side: String): Unit = js("{ if (window.brawl) window.brawl.follow('ring', 'lane-' + side); }")

package com.yourjavaguy.beanbrawl.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.FormMethod
import org.jetbrains.compose.web.attributes.method
import org.jetbrains.compose.web.attributes.name
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.attributes.value
import org.jetbrains.compose.web.dom.*

private const val RED = "RED"
private const val BLUE = "BLUE"
private const val RING_ID = "ring"

/**
 * The arena: a broadcast score bar, a headline ticker, the two corner lanes and the host's dock.
 * Rendered by the server, then hydrated and re-rendered by the browser on every match event.
 */
@Composable
fun Arena(state: ArenaState, now: Long) {
    Div(attrs = { classes("arena") }) {
        Broadcast(state)
        Ticker(state)
        LaneTabs(state)
        Div(attrs = {
            classes("ring", "snap")
            id(RING_ID)
        }) {
            Lane(state, RED, now)
            Lane(state, BLUE, now)
        }
        HostDock(state)
        Curtain(state)
    }
}

@Composable
private fun Broadcast(state: ArenaState) {
    Section(attrs = { classes("broadcast") }) {
        Div(attrs = { classes("side", "red") }) {
            H2 { Text("Red") }
            Pips(state.redRounds)
        }
        Div(attrs = { classes("center") }) {
            Div(attrs = { classes("mode") }) { Text("${state.modeLabel} · ${state.challengeTitle}") }
            Div(attrs = { classes("round") }) {
                Text("Round ${state.roundNumber} ")
                Small { Text("of ${state.maxRounds}") }
            }
            Div(attrs = { classes("file") }) { Text(state.challengeFile) }
        }
        Div(attrs = { classes("side", "blue") }) {
            Pips(state.blueRounds)
            H2 { Text("Blue") }
        }
    }
}

@Composable
private fun Pips(won: Int) {
    Div(attrs = { classes("pips") }) {
        repeat(2) { index -> I(attrs = { if (index < won) classes("won") }) }
    }
}

@Composable
private fun Ticker(state: ArenaState) {
    Div(attrs = { classes("ticker") }) {
        Div(attrs = { classes("turnbar") }) {
            repeat(state.turnCap) { index ->
                val turn = state.turns.getOrNull(index)
                I(attrs = {
                    if (turn != null) classes(turn.side)
                    if (turn?.live == true) classes("now")
                })
            }
        }
        // Keyed by the text, so a new headline replays its entrance
        key(state.headline) {
            Div(attrs = { classes("headline") }) { Text(state.headline) }
        }
        HypeMeter(state)
        Div(attrs = { classes("stats") }) {
            Span { Text("cost "); B { Text("$" + money(state.costUsd)) } }
            Span { Text("tokens "); B { Text(thousands(state.tokens)) } }
        }
    }
}

/** Swipe tabs for small screens, where the two lanes sit side by side in a scroller. */
@Composable
private fun LaneTabs(state: ArenaState) {
    val active = activeSide(state)
    Nav(attrs = {
        classes("snap-tabs")
        attr("data-for", RING_ID)
    }) {
        listOf(RED, BLUE).forEach { side ->
            A(href = "#lane-${side.lowercase()}", attrs = {
                classes(side.lowercase())
                if (side == active) classes("playing")
            }) {
                Text(side.lowercase().replaceFirstChar { it.uppercase() })
                if (side == active && state.status == "RUNNING") I { }
            }
        }
    }
}

/** Swings toward the corner doing better this round: green runs, clean roasts, speed and cost. */
@Composable
private fun HypeMeter(state: ArenaState) {
    val lead = momentum(state)
    val position = (50 - lead * 6).coerceIn(8, 92)
    val label = when {
        lead >= 4 -> "Red on fire"
        lead >= 2 -> "Red pressing"
        lead <= -4 -> "Blue on fire"
        lead <= -2 -> "Blue pressing"
        else -> "Dead even"
    }
    Div(attrs = {
        classes("hype")
        attr("title", "Momentum this round")
    }) {
        Div(attrs = { classes("track") }) {
            I(attrs = { attr("style", "left:$position%") })
        }
        Small { Text(label) }
    }
}

/** Positive favours Red, negative favours Blue. */
fun momentum(state: ArenaState): Int {
    fun score(side: String): Int {
        val turns = state.turns.filter { it.side == side && !it.live }
        val outcomes = turns.sumOf { turn ->
            when (turn.outcome) {
                "APPLIED" -> 3
                "PLAYED" -> 2
                "AWAITING_APPROVAL", "APPROVED" -> 1
                "BROKE_BUILD", "BROKE_TESTS" -> -5
                "INACCURATE" -> -3
                "REJECTED", "FORFEIT_EMPTY", "FORFEIT_ERROR" -> -2
                else -> 0
            }
        }
        return outcomes + 2 * (if (side == RED) state.redRounds else state.blueRounds)
    }
    var lead = score(RED) - score(BLUE)
    val red = state.turns.filter { it.side == RED && !it.live }
    val blue = state.turns.filter { it.side == BLUE && !it.live }
    if (red.isNotEmpty() && blue.isNotEmpty()) {
        val redPace = red.sumOf { it.latencyMs } / red.size
        val bluePace = blue.sumOf { it.latencyMs } / blue.size
        if (redPace * 3 < bluePace * 2) lead += 1
        if (bluePace * 3 < redPace * 2) lead -= 1
        val redCost = red.sumOf { it.costUsd } / red.size
        val blueCost = blue.sumOf { it.costUsd } / blue.size
        if (redCost * 3 < blueCost * 2) lead += 1
        if (blueCost * 3 < redCost * 2) lead -= 1
    }
    return lead
}

/** The corner that is playing, or about to. */
fun activeSide(state: ArenaState): String {
    val last = state.turns.lastOrNull() ?: return state.firstSide
    if (last.live || last.outcome == "AWAITING_APPROVAL" || last.outcome == "APPROVED") return last.side
    return if (last.side == RED) BLUE else RED
}

@Composable
private fun Lane(state: ArenaState, side: String, now: Long) {
    val turns = state.turns.filter { it.side == side }.reversed()
    val hot = state.turns.lastOrNull()?.let { it.side == side && it.live } == true
    Section(attrs = {
        classes("lane", side.lowercase())
        id("lane-${side.lowercase()}")
        if (hot) classes("hot")
    }) {
        if (turns.isEmpty()) {
            Div(attrs = { classes("waiting") }) {
                Div {
                    I { Text(if (side == RED) "◐" else "◑") }
                    Text(if (state.firstSide == side) "Opens the round" else "Waiting in the corner")
                }
            }
        }
        turns.forEachIndexed { index, turn ->
            key(turn.number) {
                TurnCard(state, turn, latest = index == 0, now = now)
            }
        }
    }
}

@Composable
private fun TurnCard(state: ArenaState, turn: ArenaTurn, latest: Boolean, now: Long) {
    val broke = turn.outcome == "BROKE_BUILD" || turn.outcome == "BROKE_TESTS"
    Article(attrs = {
        classes("turn")
        if (turn.live) classes("live")
        if (broke) classes("broke")
        if (!latest) classes("past")
    }) {
        Header {
            Span(attrs = { classes("no") }) { Text("Turn ${turn.number}") }
            if (turn.live) Span(attrs = { classes("onair") }) { Text("On air") }
            OutcomeBadge(turn)
            Span(attrs = { classes("timer") }) {
                val millis = if (turn.live) (now - turn.startedAtMs).coerceAtLeast(0) else turn.latencyMs
                Text(seconds(millis))
            }
        }
        if (state.mode == "ROAST_MY_CODE") {
            P(attrs = { classes("roast") }) { Text(turn.text.ifBlank { if (turn.live) "…" else "(silence)" }) }
        } else {
            RefactorBody(turn)
        }
        if (!turn.live) Metrics(turn)
    }
}

@Composable
private fun RefactorBody(turn: ArenaTurn) {
    val reply = splitReply(turn.text)
    if (reply.code != null) {
        Pre(attrs = { classes("code") }) {
            Code {
                JavaCode(reply.code)
                if (turn.live) Span(attrs = { classes("caret") })
            }
        }
        if (reply.prose.isNotBlank()) P(attrs = { classes("caption") }) { Text(reply.prose) }
    } else {
        P(attrs = { classes("prose") }) {
            Text(reply.prose.ifBlank { if (turn.live) "Warming up…" else "(no code returned)" })
        }
    }
}

@Composable
private fun OutcomeBadge(turn: ArenaTurn) {
    val (label, style) = when (turn.outcome) {
        "APPLIED" -> "✓ ${turn.testsPassed}/${turn.testsTotal} green" to "green"
        "BROKE_TESTS" -> "✗ ${turn.testsPassed}/${turn.testsTotal} tests" to "broke"
        "BROKE_BUILD" -> "✗ build broken" to "broke"
        "AWAITING_APPROVAL" -> "Awaiting approval" to "wait"
        "APPROVED" -> "Running tests…" to "wait"
        "REJECTED" -> "Rejected" to "void"
        "FORFEIT_EMPTY" -> "Forfeit: no change" to "void"
        "FORFEIT_ERROR" -> "Forfeit: no answer" to "void"
        "INACCURATE" -> "Voided" to "void"
        else -> return
    }
    Span(attrs = { classes("badge", style) }) { Text(label) }
}

@Composable
private fun Metrics(turn: ArenaTurn) {
    Div(attrs = { classes("metrics") }) {
        Span(attrs = { classes("metric") }) { B { Text(seconds(turn.latencyMs)) } }
        Span(attrs = { classes("metric") }) { Text("in "); B { Text(thousands(turn.inputTokens.toLong())) } }
        Span(attrs = { classes("metric") }) { Text("out "); B { Text(thousands(turn.outputTokens.toLong())) } }
        Span(attrs = { classes("metric") }) { B { Text("$" + money(turn.costUsd)) } }
        if (turn.linesAdded + turn.linesRemoved > 0) {
            Span(attrs = { classes("metric", "plus") }) { Text("+${turn.linesAdded}") }
            Span(attrs = { classes("metric", "minus") }) { Text("−${turn.linesRemoved}") }
        }
    }
}

@Composable
private fun HostDock(state: ArenaState) {
    val turnId = state.pendingApprovalTurnId ?: return
    val side = state.turns.lastOrNull()?.side ?: return
    Div(attrs = { classes("dock") }) {
        Div(attrs = { classes("ask") }) {
            Text("${side.lowercase().replaceFirstChar { it.uppercase() }} wants to run the tests")
            Small { Text("The code runs in a sealed Docker sandbox: no network, 60 second limit.") }
        }
        // brawl.js posts this in the background and the stream redraws the arena; without JS it is a plain post
        Form(action = "/matches/${state.matchId}/turns/$turnId/approval", attrs = {
            method(FormMethod.Post)
            attr("data-enhance", "stay")
        }) {
            Button(attrs = {
                classes("btn", "ghost")
                type(ButtonType.Submit)
                name("approved")
                value("false")
                attr("data-toast", "Rejected: the turn is forfeit")
            }) { Text("Reject") }
            Button(attrs = {
                classes("btn", "green", "approve")
                type(ButtonType.Submit)
                name("approved")
                value("true")
                attr("data-toast", "Approved: running the tests")
            }) { Text("Approve run ▶") }
        }
    }
}

@Composable
private fun Curtain(state: ArenaState) {
    val (title, subtitle, link, action) = when (state.status) {
        "AWAITING_VOTE" -> Quad("The judge decides", "No break by the cap. Vote blind.", "/matches/${state.matchId}/vote", "Cast the vote")
        "FINISHED" -> Quad("Final bell", "${state.redRounds} – ${state.blueRounds}. Who was in which corner?", "/matches/${state.matchId}/reveal", "Go to the reveal")
        "REVEALED" -> Quad("Revealed", "The corners have names now.", "/matches/${state.matchId}/reveal", "See the reveal")
        else -> return
    }
    Div(attrs = { classes("curtain") }) {
        Div {
            H2 { Text(title) }
            P { Text(subtitle) }
            A(href = link, attrs = { classes("btn") }) { Text(action) }
        }
    }
}

private data class Quad(val title: String, val subtitle: String, val link: String, val action: String)

fun seconds(millis: Long): String {
    val tenths = (millis + 50) / 100
    return "${tenths / 10}.${tenths % 10}s"
}

fun money(value: Double): String {
    val micros = kotlin.math.round(value * 10_000).toLong()
    val whole = micros / 10_000
    val fraction = (micros % 10_000).toString().padStart(4, '0')
    return "$whole.$fraction"
}

fun thousands(value: Long): String =
    if (value < 1_000) value.toString() else "${value / 1_000}.${(value % 1_000) / 100}k"

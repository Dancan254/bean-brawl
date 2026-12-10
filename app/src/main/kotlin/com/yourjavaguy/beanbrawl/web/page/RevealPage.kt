@file:JvmName("RevealPage")

package com.yourjavaguy.beanbrawl.web.page

import androidx.compose.runtime.Composable
import com.yourjavaguy.beanbrawl.game.Verdict
import com.yourjavaguy.beanbrawl.match.MatchStatus
import com.yourjavaguy.beanbrawl.match.RevealView
import com.yourjavaguy.beanbrawl.ui.money
import com.yourjavaguy.beanbrawl.ui.seconds
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.FormMethod
import org.jetbrains.compose.web.attributes.method
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.*
import org.springframework.experimental.compose.servlet.composeDocument
import org.springframework.web.servlet.View
import kotlin.random.Random

fun revealView(view: RevealView): View = composeDocument(key = "reveal") {
    BrawlDocument("Reveal", Section.ARENA) { Reveal(view) }
}

@Composable
private fun Reveal(view: RevealView) {
    Main(attrs = {
        classes("page", "reveal")
        if (view.revealed()) classes("revealed")
    }) {
        Span(attrs = { classes("kicker") }) { Text("${view.modeLabel()} · ${view.challengeTitle()}") }
        when {
            view.revealed() -> Stage(view)
            view.status() == MatchStatus.FINISHED -> Stage(view)
            else -> {
                P { Text("The match is still on. Come back after the final bell.") }
                A(href = "/matches/${view.matchId()}", attrs = { classes("btn") }) { Text("Back to the arena") }
                return@Main
            }
        }
        if (view.revealed()) {
            Rounds(view)
            if (view.callouts().isNotEmpty()) {
                Div(attrs = { classes("plot-twist") }) {
                    view.callouts().forEach { callout -> Div { Text(callout) } }
                }
            }
            Div(attrs = { classes("actions") }) {
                A(href = "/api/matches/${view.matchId()}/card.png", attrs = {
                    classes("btn")
                    attr("download", "bean-brawl-${view.matchId()}.png")
                }) { Text("Download result card") }
                A(href = "/scoreboard", attrs = { classes("btn", "ghost") }) { Text("Scoreboard") }
                A(href = "/", attrs = { classes("btn", "ghost") }) { Text("New match") }
            }
            Confetti(view.winner())
        } else {
            // brawl.js swaps the revealed page in place, so the click still counts as the gesture that allows sound
            Form(action = "/matches/${view.matchId()}/reveal", attrs = {
                method(FormMethod.Post)
                attr("data-enhance", "swap")
            }) {
                Button(attrs = { classes("btn"); type(ButtonType.Submit) }) { Text("Pull the curtain") }
            }
        }
    }
}

@Composable
private fun Stage(view: RevealView) {
    Div(attrs = { classes("stage") }) {
        Corner("red", "Red corner", view.red(), view.winner() == Verdict.RED)
        Div(attrs = { classes("scoreline") }) {
            B { Text("${view.redRounds()}–${view.blueRounds()}") }
            Span { Text(if (view.revealed()) verdict(view) else "Final score") }
            Div(attrs = { classes("drumroll") }) { Text("drumroll…") }
        }
        Corner("blue", "Blue corner", view.blue(), view.winner() == Verdict.BLUE)
    }
}

@Composable
private fun Corner(side: String, label: String, corner: RevealView.Corner, winner: Boolean) {
    Div(attrs = {
        classes("flip", side)
        if (winner) classes("winner")
    }) {
        Div(attrs = { classes("face", "front") }) {
            Span { Text("?") }
            Div(attrs = { classes("label") }) { Text(label) }
        }
        Div(attrs = { classes("face", "back") }) {
            Div(attrs = { classes("label") }) { Text(label) }
            Div(attrs = { classes("name") }) { Text(corner.name() ?: "?") }
            Div(attrs = { classes("facts") }) {
                Span(attrs = { classes("metric") }) { Text("avg "); B { Text(seconds(corner.averageLatencyMs())) } }
                Span(attrs = { classes("metric") }) { B { Text("$" + money(corner.costUsd())) } }
                Span(attrs = { classes("metric") }) { Text("tokens "); B { Text(corner.tokens().toString()) } }
                if (corner.greenRuns() > 0) {
                    Span(attrs = { classes("metric", "plus") }) { Text("${corner.greenRuns()} green runs") }
                }
            }
        }
    }
}

@Composable
private fun Rounds(view: RevealView) {
    Div(attrs = { classes("rounds") }) {
        view.rounds().forEach { round ->
            Div(attrs = { classes(round.winner().name) }) {
                Text("Round ${round.number()} · ${round.winner().name.lowercase()} · by ${round.decidedBy().name.lowercase()}")
            }
        }
    }
}

@Composable
private fun Confetti(winner: Verdict?) {
    val colors = when (winner) {
        Verdict.RED -> listOf("#ff3b4e", "#f0196a", "#ffffff", "#ffb020")
        Verdict.BLUE -> listOf("#2e8bff", "#f0196a", "#ffffff", "#21e6a1")
        else -> listOf("#f0196a", "#ffffff", "#ffb020")
    }
    val random = Random(42)
    Div(attrs = { classes("confetti") }) {
        repeat(70) {
            val style = "left:${random.nextInt(100)}%;background:${colors[it % colors.size]};" +
                "--d:${random.nextInt(900)}ms;--x:${random.nextInt(-180, 180)}px;--r:${random.nextInt(200, 900)}deg"
            I(attrs = { attr("style", style) })
        }
    }
}

private fun verdict(view: RevealView): String = when (view.winner()) {
    Verdict.RED -> "${view.red().name()} wins"
    Verdict.BLUE -> "${view.blue().name()} wins"
    else -> "Draw"
}

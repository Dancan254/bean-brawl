@file:JvmName("ArenaPage")

package com.yourjavaguy.beanbrawl.web.page

import androidx.compose.runtime.Composable
import com.yourjavaguy.beanbrawl.ui.ARENA_ID
import com.yourjavaguy.beanbrawl.ui.Arena
import com.yourjavaguy.beanbrawl.ui.ArenaState
import com.yourjavaguy.beanbrawl.ui.encodeArenaState
import com.yourjavaguy.beanbrawl.ui.nowMillis
import org.jetbrains.compose.web.HydrationRoot
import org.jetbrains.compose.web.attributes.ScriptType
import org.jetbrains.compose.web.attributes.src
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.*
import org.springframework.experimental.compose.servlet.composeDocument
import org.springframework.web.servlet.View

/**
 * The arena is the only hydrated island: the browser bundle takes it over and follows the match stream.
 * The intro and the toast sit outside it, because they play once and never change.
 */
fun arenaView(state: ArenaState, intro: Boolean, notice: String?): View = composeDocument(key = "arena") {
    BrawlDocument("Arena", Section.ARENA) {
        Main(attrs = { classes("page", "arena-page") }) {
            HydrationRoot(state, ::encodeArenaState, hydrationId = ARENA_ID) {
                Arena(it, nowMillis())
            }
        }
        if (intro) Intro(state)
        noticeText(notice)?.let { text ->
            Div(attrs = {
                classes("toast")
                attr("role", "status")
            }) { Text(text) }
        }
        Script(attrs = { type(ScriptType.Module); src("/arena.js") })
    }
}

/** The walk-out: both corners slam in, then the curtain lifts on the ring. Click to skip. */
@Composable
private fun Intro(state: ArenaState) {
    Div(attrs = {
        classes("intro")
        attr("aria-hidden", "true")
    }) {
        Div(attrs = { classes("intro-red") }) {
            Span { Text("Red") }
            Small { Text("corner") }
        }
        Div(attrs = { classes("intro-vs") }) { Text("VS") }
        Div(attrs = { classes("intro-blue") }) {
            Span { Text("Blue") }
            Small { Text("corner") }
        }
        Div(attrs = { classes("intro-card") }) {
            Span(attrs = { classes("kicker") }) { Text(state.modeLabel) }
            B { Text(state.challengeTitle) }
            Small { Text("Best of three · identities hidden") }
        }
    }
}

private fun noticeText(notice: String?): String? = when (notice) {
    "approved" -> "Approved: running the tests"
    "rejected" -> "Rejected: the turn is forfeit"
    "voted" -> "Vote locked in"
    else -> null
}

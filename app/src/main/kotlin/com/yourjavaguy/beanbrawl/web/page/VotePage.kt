@file:JvmName("VotePage")

package com.yourjavaguy.beanbrawl.web.page

import androidx.compose.runtime.Composable
import com.yourjavaguy.beanbrawl.match.VoteView
import com.yourjavaguy.beanbrawl.ui.JavaCode
import com.yourjavaguy.beanbrawl.ui.money
import com.yourjavaguy.beanbrawl.ui.seconds
import com.yourjavaguy.beanbrawl.ui.splitReply
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.FormMethod
import org.jetbrains.compose.web.attributes.method
import org.jetbrains.compose.web.attributes.name
import org.jetbrains.compose.web.attributes.required
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.attributes.value
import org.jetbrains.compose.web.dom.*
import org.springframework.experimental.compose.servlet.composeDocument
import org.springframework.web.servlet.View

fun voteView(view: VoteView): View = composeDocument(key = "vote") {
    BrawlDocument("Vote", Section.ARENA) { Vote(view) }
}

@Composable
private fun Vote(view: VoteView) {
    Main(attrs = { classes("page") }) {
        Div(attrs = { classes("vote-head") }) {
            Span(attrs = { classes("kicker") }) { Text("${view.modeLabel()} · round ${view.roundNumber()} · ${view.challengeTitle()}") }
            H1 { Text(if (view.roast()) "Best roast wins" else "Who improved it more?") }
            P {
                Text(if (view.roast()) "Void any roast that names no real problem: a side with every roast voided cannot win."
                else "Nobody broke the build by the turn cap. Judge the final versions, blind.")
            }
        }
        if (!view.open()) {
            Div(attrs = { classes("error-page") }) {
                P { Text("This round is not waiting for a vote.") }
                A(href = "/matches/${view.matchId()}", attrs = { classes("btn") }) { Text("Back to the arena") }
            }
            return@Main
        }
        Form(action = "/matches/${view.matchId()}/rounds/${view.roundNumber()}/vote", attrs = {
            classes("vote-form")
            method(FormMethod.Post)
        }) {
            Nav(attrs = {
                classes("snap-tabs")
                attr("data-for", "ballot")
            }) {
                A(href = "#ballot-red", attrs = { classes("red") }) { Text("Red · ${view.red().size}") }
                A(href = "#ballot-blue", attrs = { classes("blue") }) { Text("Blue · ${view.blue().size}") }
            }
            Div(attrs = {
                classes("ballot", "snap")
                id("ballot")
            }) {
                Ballot(view, "RED", view.red())
                Ballot(view, "BLUE", view.blue())
            }
            Div(attrs = { classes("vote-bar") }) {
                Label(forId = "pick-RED", attrs = { classes("mini-pick", "red") }) { Text("Red") }
                Label(forId = "pick-BLUE", attrs = { classes("mini-pick", "blue") }) { Text("Blue") }
                Button(attrs = { classes("btn"); type(ButtonType.Submit) }) { Text("Lock in") }
            }
        }
    }
}

@Composable
private fun Ballot(view: VoteView, side: String, entries: List<VoteView.Entry>) {
    Section(attrs = {
        classes("lane", side.lowercase())
        id("ballot-${side.lowercase()}")
    }) {
        Label(forId = "pick-$side", attrs = { classes("pick") }) {
            RadioInput(checked = false) {
                id("pick-$side")
                name("chosenSide")
                value(side)
                required()
            }
            Span { Text("${side.lowercase().replaceFirstChar { it.uppercase() }} takes it") }
        }
        entries.forEach { entry ->
            Article(attrs = { classes("turn") }) {
                Header {
                    Span(attrs = { classes("no") }) { Text("Turn ${entry.number()}") }
                    Span(attrs = { classes("timer") }) { Text(seconds(entry.latencyMs())) }
                }
                if (view.roast()) {
                    P(attrs = { classes("roast") }) { Text(entry.content()) }
                    Label(forId = "void-${entry.turnId()}", attrs = { classes("void-toggle") }) {
                        CheckboxInput(checked = false) {
                            id("void-${entry.turnId()}")
                            name("inaccurateTurnIds")
                            value(entry.turnId().toString())
                        }
                        Text("Mark inaccurate")
                    }
                } else {
                    val reply = splitReply(entry.content())
                    Pre(attrs = { classes("code") }) { Code { JavaCode(reply.code ?: entry.content()) } }
                    if (reply.prose.isNotBlank()) P(attrs = { classes("caption") }) { Text(reply.prose) }
                    Div(attrs = { classes("metrics") }) {
                        Span(attrs = { classes("metric") }) { B { Text("$" + money(entry.costUsd())) } }
                        if (entry.testsTotal() != null) {
                            Span(attrs = { classes("metric") }) { Text("tests "); B { Text("${entry.testsPassed()}/${entry.testsTotal()}") } }
                        }
                        Span(attrs = { classes("metric", "plus") }) { Text("+${entry.linesAdded()}") }
                        Span(attrs = { classes("metric", "minus") }) { Text("−${entry.linesRemoved()}") }
                    }
                }
            }
        }
    }
}

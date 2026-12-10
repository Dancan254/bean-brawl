@file:JvmName("ScoreboardPage")

package com.yourjavaguy.beanbrawl.web.page

import androidx.compose.runtime.Composable
import com.yourjavaguy.beanbrawl.scoreboard.ScoreboardView
import com.yourjavaguy.beanbrawl.ui.seconds
import org.jetbrains.compose.web.dom.*
import org.springframework.experimental.compose.servlet.composeDocument
import org.springframework.web.servlet.View
import java.util.Locale

fun scoreboardView(view: ScoreboardView, modes: List<Pair<String, String>>): View = composeDocument(key = "scoreboard") {
    BrawlDocument("Scoreboard", Section.SCOREBOARD) { Scoreboard(view, modes) }
}

@Composable
private fun Scoreboard(view: ScoreboardView, modes: List<Pair<String, String>>) {
    Main(attrs = { classes("page") }) {
        Div(attrs = { classes("board-head") }) {
            Div {
                Span(attrs = { classes("kicker") }) { Text("Power rankings · ${view.modeLabel()}") }
                H1 { Text("Scoreboard") }
            }
            Nav(attrs = { classes("tabs") }) {
                A(href = "/scoreboard", attrs = { if (view.mode() == null) classes("on") }) { Text("All-time") }
                modes.forEach { (name, label) ->
                    A(href = "/scoreboard?mode=$name", attrs = { if (view.mode() == name) classes("on") }) { Text(label) }
                }
            }
        }
        if (view.rows().all { it.wins() + it.losses() + it.draws() == 0 }) {
            Div(attrs = { classes("empty") }) {
                B { Text("No fights on the card yet") }
                P { Text("Every contestant starts at 1500 Elo. Ring the bell and the rankings start moving.") }
                A(href = "/", attrs = { classes("btn") }) { Text("Book the first fight") }
            }
        }
        val top = view.rows().maxOfOrNull { it.rating() } ?: 1
        val bottom = view.rows().minOfOrNull { it.rating() } ?: 0
        Div(attrs = { classes("rankings") }) {
            view.rows().forEach { row ->
                Div(attrs = { classes("rank") }) {
                    Div(attrs = { classes("pos") }) { Text(row.rank().toString()) }
                    Div(attrs = { classes("who") }) {
                        B { Text(row.name()) }
                        Small { Text("${row.wins()}W · ${row.losses()}L · ${row.draws()}D" + if (row.enabled()) "" else " · benched") }
                    }
                    Div(attrs = { classes("elo") }) {
                        B { Text(row.rating().toString()) }
                        Small(attrs = { classes("muted") }) { Text(" Elo") }
                        val width = if (top == bottom) 60 else 20 + 80 * (row.rating() - bottom) / (top - bottom)
                        Div(attrs = { classes("bar") }) { I(attrs = { attr("style", "--w:$width%") }) }
                    }
                    Div(attrs = {
                        classes("ring-stat")
                        attr("style", "--p:${row.winRatePercent()}")
                    }) { Span { Text("${row.winRatePercent()}%") } }
                    Div(attrs = { classes("stat") }) {
                        B { Text(seconds(row.averageLatencyMs())) }
                        Small { Text("avg turn") }
                    }
                    Div(attrs = { classes("stat") }) {
                        B { Text(String.format(Locale.US, "$%.4f", row.averageCostUsd())) }
                        Small { Text("avg cost") }
                    }
                }
            }
        }
        HeadToHead(view)
    }
}

@Composable
private fun HeadToHead(view: ScoreboardView) {
    Section(attrs = { classes("h2h") }) {
        H2 { Text("Head to head") }
        P(attrs = { classes("muted") }) { Text("Row against column: wins-losses-draws.") }
        Div(attrs = { classes("h2h-scroll") }) {
        Table {
            Thead {
                Tr {
                    Th { }
                    view.contestants().forEach { name -> Th { Text(name) } }
                }
            }
            Tbody {
                view.contestants().forEachIndexed { rowIndex, name ->
                    Tr {
                        Th { Text(name) }
                        view.headToHead()[rowIndex].forEachIndexed { columnIndex, cell ->
                            Td(attrs = {
                                when {
                                    rowIndex == columnIndex -> classes("self")
                                    leads(cell) > 0 -> classes("up")
                                    leads(cell) < 0 -> classes("down")
                                }
                            }) { Text(cell) }
                        }
                    }
                }
            }
        }
        }
    }
}

private fun leads(cell: String): Int {
    val parts = cell.split('-')
    if (parts.size != 3) return 0
    return (parts[0].toIntOrNull() ?: 0) - (parts[1].toIntOrNull() ?: 0)
}

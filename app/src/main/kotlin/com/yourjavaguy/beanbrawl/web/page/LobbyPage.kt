@file:JvmName("LobbyPage")

package com.yourjavaguy.beanbrawl.web.page

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.FormMethod
import org.jetbrains.compose.web.attributes.disabled
import org.jetbrains.compose.web.attributes.method
import org.jetbrains.compose.web.attributes.name
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.attributes.value
import org.jetbrains.compose.web.css.DisplayStyle
import org.jetbrains.compose.web.css.display
import org.jetbrains.compose.web.dom.*
import org.springframework.experimental.compose.servlet.composeDocument
import org.springframework.web.servlet.View

fun lobbyView(view: LobbyView): View = composeDocument(key = "lobby") {
    BrawlDocument("Lobby", Section.LOBBY) { Lobby(view) }
}

@Composable
private fun Lobby(view: LobbyView) {
    Main(attrs = { classes("page", "lobby") }) {
        Section(attrs = { classes("hero") }) {
            Div {
                Span(attrs = { classes("kicker") }) { Text("Fight night for models") }
                H1 {
                    Text("Bean")
                    Em { Text("Brawl") }
                }
            }
            Div {
                P(attrs = { classes("tagline") }) { Text("Two models. One ring. Blind until the bell.") }
                P(attrs = { classes("muted") }) {
                    Text("Real JUnit runs decide the refactors. Your blind vote decides the rest. Corners swap every round.")
                }
                Div(attrs = { classes("tale") }) {
                    TaleStat(view.readyFighters().toString(), "fighters ready")
                    TaleStat(view.challengeCount().toString(), "challenges")
                    TaleStat(view.matchesPlayed().toString(), "fights booked")
                }
            }
        }
        Marquee()
        Form(action = "/matches", attrs = {
            classes("fight-card")
            method(FormMethod.Post)
        }) {
            HiddenInput { name("mode"); value(view.selectedMode()) }
            ModeStep(view)
            FightersStep(view)
            ChallengeStep(view)
            Bell(view)
        }
        if (view.recent().isNotEmpty()) RecentFights(view)
    }
}

@Composable
private fun TaleStat(value: String, label: String) {
    Div {
        B { Text(value) }
        Span { Text(label) }
    }
}

@Composable
private fun Marquee() {
    val words = listOf("Refactor Relay", "Roast My Code", "Blind until the bell", "Break the build, lose the round",
        "Best of three", "Corners swap every round")
    Div(attrs = {
        classes("marquee")
        attr("aria-hidden", "true")
    }) {
        Div {
            repeat(2) {
                words.forEach { word -> Span { Text("$word  ✦  ") } }
            }
        }
    }
}

@Composable
private fun StepHeader(number: String, title: String, hint: String) {
    Header {
        B { Text(number) }
        H2 { Text(title) }
        P { Text(hint) }
    }
}

@Composable
private fun ModeStep(view: LobbyView) {
    Section(attrs = { classes("step") }) {
        StepHeader("01", "Choose your game", "Every mode runs on the same match engine")
        Div(attrs = { classes("tickets") }) {
            view.modes().forEach { mode ->
                A(href = "/?mode=${mode.name()}", attrs = {
                    classes("ticket", "choice")
                    attr("style", "text-decoration:none")
                }) {
                    RadioInput(checked = mode.name() == view.selectedMode()) { attr("tabindex", "-1") }
                    Span(attrs = { classes("glyph") }) { Text(mode.glyph()) }
                    B { Text(mode.label()) }
                    Span(attrs = { classes("tag") }) { Text(mode.tagline()) }
                }
            }
        }
    }
}

@Composable
private fun FightersStep(view: LobbyView) {
    Section(attrs = { classes("step") }) {
        StepHeader("02", "Pick your fighters", "Corners are drawn at random and stay secret")
        Div(attrs = { classes("corners") }) {
            FighterPicker(view, "fighterOne", "Fighter A")
            Div(attrs = { classes("vs") }) { Text("VS") }
            FighterPicker(view, "fighterTwo", "Fighter B")
        }
    }
}

@Composable
private fun FighterPicker(view: LobbyView, field: String, title: String) {
    Div(attrs = { classes("corner-pick") }) {
        H3 { Text(title) }
        Div(attrs = { classes("chips") }) {
            Label(forId = "$field-random", attrs = { classes("chip", "choice") }) {
                RadioInput(checked = true) {
                    id("$field-random")
                    name(field)
                    value("random")
                }
                Text("🎲 Random")
            }
            view.fighters().forEach { fighter ->
                Label(forId = "$field-${fighter.id()}", attrs = {
                    classes("chip", "choice")
                    if (!fighter.enabled()) classes("off")
                }) {
                    RadioInput(checked = false) {
                        id("$field-${fighter.id()}")
                        name(field)
                        value(fighter.id())
                        if (!fighter.enabled()) disabled()
                    }
                    Text(fighter.name())
                    if (!fighter.enabled()) Small { Text("no API key") }
                }
            }
        }
    }
}

@Composable
private fun ChallengeStep(view: LobbyView) {
    Section(attrs = { classes("step") }) {
        StepHeader("03", "Choose the challenge", "Seeded library · tests must pass on the original")
        Div(attrs = { classes("challenges") }) {
            view.challenges().forEachIndexed { index, challenge ->
                Label(forId = "challenge-${challenge.id()}", attrs = {
                    classes("challenge-card", "choice")
                    attr("data-mode", challenge.mode())
                }) {
                    RadioInput(checked = index == 0) {
                        id("challenge-${challenge.id()}")
                        name("challengeId")
                        value(challenge.id())
                    }
                    B { Text(challenge.title()) }
                    P { Text(challenge.description()) }
                    Footer {
                        Code { Text(challenge.fileName()) }
                        Heat(challenge.heat())
                    }
                }
            }
        }
    }
}

@Composable
private fun Bell(view: LobbyView) {
    Div(attrs = { classes("bell") }) {
        if (view.canStart()) {
            Matchup(view)
        } else {
            P(attrs = { classes("notice") }) {
                Text("Fewer than two contestants have an API key. Set ANTHROPIC_API_KEY, MOONSHOT_API_KEY, DEEPSEEK_API_KEY or GROQ_API_KEY and restart.")
            }
        }
        Button(attrs = {
            classes("btn")
            type(ButtonType.Submit)
            if (!view.canStart()) disabled()
        }) {
            Span(attrs = { classes("ding") }) { Text("🔔") }
            Span(attrs = { classes("long") }) { Text("Ring the bell") }
            Span(attrs = { classes("short") }) { Text("Fight!") }
        }
    }
}

/**
 * Shows the current picks without JavaScript: every option is rendered hidden, and one generated
 * rule per radio button reveals the option whose radio is checked.
 */
@Composable
private fun Matchup(view: LobbyView) {
    val fighterOptions = listOf("random" to "Random") + view.fighters().filter { it.enabled() }.map { it.id() to it.name() }
    val challengeOptions = view.challenges().map { "challenge-${it.id()}" to it.title() }
    Style {
        (listOf("fighterOne", "fighterTwo").flatMap { field -> fighterOptions.map { "$field-${it.first}" } } +
            challengeOptions.map { it.first }).forEach { radioId ->
            ".lobby:has(#$radioId:checked) .matchup [data-for=$radioId]" style { display(DisplayStyle.Inline) }
        }
    }
    Div(attrs = {
        classes("matchup")
        attr("aria-live", "polite")
    }) {
        Span(attrs = { classes("kicker") }) { Text("Tonight's card") }
        B {
            Options("fighterOne", fighterOptions)
            Em { Text(" vs ") }
            Options("fighterTwo", fighterOptions)
        }
        Small { challengeOptions.forEach { (radioId, title) -> Span(attrs = { attr("data-for", radioId) }) { Text(title) } } }
    }
}

@Composable
private fun Options(field: String, options: List<Pair<String, String>>) {
    options.forEach { (id, name) -> Span(attrs = { attr("data-for", "$field-$id") }) { Text(name) } }
}

@Composable
private fun RecentFights(view: LobbyView) {
    Section(attrs = { attr("style", "margin-top:46px") }) {
        Span(attrs = { classes("kicker") }) { Text("Recent fights") }
        Div(attrs = { classes("recent") }) {
            view.recent().forEach { match ->
                val target = if (match.status().isOver) "/matches/${match.id()}/reveal" else "/matches/${match.id()}"
                A(href = target) {
                    Span(attrs = { classes("score") }) {
                        Span(attrs = { classes("r") }) { Text(match.redRounds().toString()) }
                        Text("–")
                        Span(attrs = { classes("b") }) { Text(match.blueRounds().toString()) }
                    }
                    Div {
                        B { Text(match.billing()) }
                        Small { Text("${match.modeLabel()} · ${match.challengeTitle()}") }
                    }
                    val live = !match.status().isOver && match.status().name != "FAILED"
                    Span(attrs = {
                        classes("status")
                        if (live) classes("live")
                    }) { Text(match.status().name.replace('_', ' ')) }
                }
            }
        }
    }
}

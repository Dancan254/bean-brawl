package com.yourjavaguy.beanbrawl.web.page

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.*

enum class Section { LOBBY, ARENA, SCOREBOARD }

/** The document shell of every page: fonts, stylesheet, the enhancement script, top bar and rules sheet. */
@Composable
fun BrawlDocument(title: String, section: Section, content: @Composable () -> Unit) {
    Html(attrs = { lang("en") }) {
        Head {
            Meta(attrs = { attr("charset", "utf-8") })
            Meta(attrs = {
                attr("name", "viewport")
                attr("content", "width=device-width, initial-scale=1, viewport-fit=cover")
            })
            Meta(attrs = {
                attr("name", "theme-color")
                attr("content", "#12121f")
            })
            Link(attrs = {
                attr("rel", "icon")
                attr("href", "/img/bean.svg")
            })
            Link(attrs = {
                attr("rel", "stylesheet")
                attr("href", "/css/brawl.css")
            })
            Script(attrs = {
                attr("src", "/js/brawl.js")
                attr("defer", "")
            })
            Title { Text("$title · Bean Brawl") }
        }
        Body {
            TopBar(section)
            content()
            Rules()
            Mixer()
        }
    }
}

@Composable
private fun TopBar(section: Section) {
    Header(attrs = { classes("topbar") }) {
        A(href = "/", attrs = { classes("brand") }) {
            Img(src = "/img/bean.svg", alt = "")
            Span {
                Text("Bean ")
                B { Text("Brawl") }
            }
        }
        Nav(attrs = {
            classes("nav")
            attr("aria-label", "Main")
        }) {
            NavLink("/", "🥊", "New match", section == Section.LOBBY)
            NavLink("/scoreboard", "🏆", "Scoreboard", section == Section.SCOREBOARD)
        }
        Div(attrs = { classes("tools") }) {
            Button(attrs = {
                classes("tool", "sfx")
                type(ButtonType.Button)
                attr("hidden", "")
                attr("popovertarget", "mixer")
                attr("aria-label", "Sound and music")
            }) { Span { Text("🔇") } }
            Button(attrs = {
                classes("tool")
                type(ButtonType.Button)
                attr("popovertarget", "rules")
                attr("aria-label", "How it works")
            }) { Text("?") }
        }
    }
}

@Composable
private fun NavLink(href: String, icon: String, label: String, current: Boolean) {
    A(href = href, attrs = {
        if (current) {
            classes("on")
            attr("aria-current", "page")
        }
    }) {
        I(attrs = { attr("aria-hidden", "true") }) { Text(icon) }
        Span { Text(label) }
    }
}

@Composable
private fun Rules() {
    Div(attrs = {
        id("rules")
        classes("rules")
        attr("popover", "auto")
    }) {
        Header {
            H2 { Text("How a brawl works") }
            Button(attrs = {
                classes("tool")
                type(ButtonType.Button)
                attr("popovertarget", "rules")
                attr("popovertargetaction", "hide")
                attr("aria-label", "Close")
            }) { Text("✕") }
        }
        Ol {
            Li { B { Text("Blind corners. ") }; Text("Two models are drawn into Red and Blue. You don't know who is who until the reveal.") }
            Li { B { Text("Best of three. ") }; Text("Corners swap who opens each round. Two round wins take the match.") }
            Li { B { Text("Refactor Relay. ") }; Text("The models pass one class back and forth. You approve every run; the real JUnit suite runs in a sealed sandbox. Break the build or a test and you lose the round. If nobody breaks it by the turn cap, you vote.") }
            Li { B { Text("Roast My Code. ") }; Text("Two roasts each of a bad class. You vote for the best one, and can mark a roast inaccurate: a corner whose roasts are all inaccurate can't win.") }
            Li { B { Text("The reveal. ") }; Text("Pull the curtain to see the names. Results feed the Elo scoreboard.") }
        }
        P(attrs = { classes("muted") }) { Text("Tip: tap 🔇 in the top bar for the fight music, the bell, the buzzer and the crowd.") }
    }
}

/** Music, effects and volume. Hidden with its button until the sound script runs, since only it can play anything. */
@Composable
private fun Mixer() {
    Div(attrs = {
        id("mixer")
        classes("mixer")
        attr("popover", "auto")
    }) {
        H2 { Text("Sound") }
        MixerSwitch("mix-music", "Music", "A beat that follows the fight")
        MixerSwitch("mix-sfx", "Effects", "Bell, buzzer, typing and the crowd")
        Label(forId = "mix-volume", attrs = { classes("volume") }) {
            Span { Text("Volume") }
            Input(type = InputType.Range) {
                id("mix-volume")
                attr("min", "0")
                attr("max", "100")
                attr("step", "5")
                attr("value", "70")
            }
        }
    }
}

@Composable
private fun MixerSwitch(inputId: String, label: String, hint: String) {
    Label(forId = inputId, attrs = { classes("switch") }) {
        Input(type = InputType.Checkbox) { id(inputId) }
        Span {
            B { Text(label) }
            Small { Text(hint) }
        }
        I(attrs = { attr("aria-hidden", "true") })
    }
}

@Composable
fun Heat(level: Int) {
    Span(attrs = {
        classes("heat")
        attr("aria-label", "Difficulty $level of 3")
    }) {
        repeat(3) { index -> I(attrs = { if (index < level) classes("on") }) }
    }
}

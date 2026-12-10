@file:JvmName("ErrorPage")

package com.yourjavaguy.beanbrawl.web.page

import org.jetbrains.compose.web.dom.*
import org.springframework.experimental.compose.servlet.composeDocument
import org.springframework.web.servlet.View

fun errorView(status: Int, title: String, detail: String): View = composeDocument(key = "error") {
    BrawlDocument(title, Section.LOBBY) {
        Main(attrs = { classes("page", "error-page") }) {
            Div {
                H1 { Text(status.toString()) }
                Span(attrs = { classes("kicker") }) { Text(title) }
                P { Text(detail) }
                A(href = "/", attrs = { classes("btn") }) { Text("Back to the lobby") }
            }
        }
    }
}

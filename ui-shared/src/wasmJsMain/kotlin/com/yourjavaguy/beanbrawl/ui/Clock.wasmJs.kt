package com.yourjavaguy.beanbrawl.ui

private fun dateNow(): Double = js("Date.now()")

actual fun nowMillis(): Long = dateNow().toLong()

package com.lydicrest.app.data

import kotlin.math.round

/** Keep an entered weight's physical value when its displayed unit changes. */
fun convertWeight(value: Double, from: String, to: String): Double {
    require(value.isFinite() && value >= 0)
    require(from == "kg" || from == "lb")
    require(to == "kg" || to == "lb")
    if (from == to) return value
    val converted = if (from == "kg") value * 2.2046226218 else value / 2.2046226218
    return round(converted * 100) / 100
}

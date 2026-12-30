package com.lightlauncher.app.model

data class RadioState(
    val band: String,
    val freq: String,
    val stationName: String? = null
) {
    val isAm: Boolean get() = band.equals("AM", ignoreCase = true)
}

package com.airpodsx

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object AirPodsState {
    var left by mutableStateOf(-1); var right by mutableStateOf(-1); var case by mutableStateOf(-1)
    var leftChg by mutableStateOf(false); var rightChg by mutableStateOf(false); var caseChg by mutableStateOf(false)
    var lastLat by mutableStateOf(0.0); var lastLon by mutableStateOf(0.0); var lastTime by mutableStateOf(0L)
    var rssi by mutableStateOf(-127); var seen by mutableStateOf(0L)
}

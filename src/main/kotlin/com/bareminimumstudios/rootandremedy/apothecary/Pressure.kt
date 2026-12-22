package com.bareminimumstudios.rootandremedy.apothecary

/** Shared by the server and the needle on the workstation. All times are server ticks. */
object Pressure {
    const val SWEEP = 20
    const val WIDTH = 8

    fun start(cue: Long) = 5 + (cue % 4).toInt()
    fun hit(cue: Long, now: Long) = cue >= 0 && now - cue in start(cue) until start(cue) + WIDTH
    fun expired(cue: Long, now: Long) = cue >= 0 && now - cue >= start(cue) + WIDTH
}

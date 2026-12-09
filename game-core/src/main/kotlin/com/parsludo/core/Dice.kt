package com.parsludo.core

interface Dice {
    fun roll(): Int
}

/**
 * Deterministic PRNG so a game can be replayed from a seed and so tests are
 * reproducible. SplitMix64, no platform dependencies.
 */
class SeededDice(seed: Long = System.nanoTime()) : Dice {
    private var state: Long = seed

    fun nextLong(): Long {
        state += -0x61c8864680b583ebL
        var z = state
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    override fun roll(): Int = ((nextLong() ushr 33) % 6 + 1).toInt()
}

/** Fixed sequence, used by tests and by replays. */
class FixedDice(vararg values: Int) : Dice {
    private val queue = ArrayDeque(values.toList())
    private var last = values.lastOrNull() ?: 1

    override fun roll(): Int {
        if (queue.isNotEmpty()) last = queue.removeFirst()
        return last
    }
}

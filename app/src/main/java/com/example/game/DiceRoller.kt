package com.example.game

import kotlin.random.Random

const val TOUCH_ZONE_BOOST_ENABLED = true
const val CORNER_ZONE_FRACTION = 0.25f
const val BOOST_SIX_PROBABILITY = 0.70f
const val REMOTE_OVERRIDE_EXPIRY_MS = 60_000L

data class DiceBounds(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
)

/**
 * Thread-safe one-shot holder for an incoming next-roll override.
 * Expires automatically after REMOTE_OVERRIDE_EXPIRY_MS if unused.
 */
class RollOverrideHolder(
    private val expiryMs: Long = REMOTE_OVERRIDE_EXPIRY_MS
) {
    private var pendingValue: Int? = null
    private var setTimestampMs: Long = 0L

    @Synchronized
    fun set(value: Int, nowMs: Long = System.currentTimeMillis()) {
        require(value in 1..6) { "Override value must be in 1..6" }
        pendingValue = value
        setTimestampMs = nowMs
    }

    @Synchronized
    fun clear() {
        pendingValue = null
        setTimestampMs = 0L
    }

    @Synchronized
    fun consume(nowMs: Long = System.currentTimeMillis()): Int? {
        val value = pendingValue ?: return null
        val age = nowMs - setTimestampMs
        pendingValue = null
        setTimestampMs = 0L
        return if (age in 0..expiryMs) value else null
    }
}

/**
 * Single entry point for every dice roll in the game.
 * Priority:
 *  1) Pending one-shot override (if active and not expired)
 *  2) Bottom-left corner zone probability adjustment (when enabled)
 *  3) Uniform random integer in 1..6
 */
fun rollDice(
    touchX: Float,
    touchY: Float,
    diceBounds: DiceBounds,
    overrideHolder: RollOverrideHolder? = null,
    touchBoostEnabled: Boolean = TOUCH_ZONE_BOOST_ENABLED,
    nowMs: Long = System.currentTimeMillis(),
    random: Random = Random.Default
): Int {
    val overrideValue = overrideHolder?.consume(nowMs)
    if (overrideValue != null) {
        return overrideValue
    }

    if (touchBoostEnabled && diceBounds.width > 0f && diceBounds.height > 0f) {
        val relX = (touchX - diceBounds.left) / diceBounds.width
        val relY = (touchY - diceBounds.top) / diceBounds.height
        val inBottomLeftZone =
            relX >= 0f &&
                relX <= CORNER_ZONE_FRACTION &&
                relY >= (1f - CORNER_ZONE_FRACTION) &&
                relY <= 1f

        if (inBottomLeftZone && random.nextFloat() < BOOST_SIX_PROBABILITY) {
            return 6
        }
    }

    return random.nextInt(1, 7)
}

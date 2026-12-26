package app.schweizerle.patches.beeper.bubbles

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.methodCall

/**
 * Builds the style of a message bubble: (variant, default background, default text color, composer).
 * The variant says whether the message is one's own. Colors the user picked in Appearance replace
 * the defaults inside this method.
 */
internal object BubbleStyleFingerprint : Fingerprint(
    returnType = "L",
    parameters = listOf("L", "J", "J", "L"),
    filters = listOf(
        methodCall(definingClass = "/MessageBubbleShapeType;", name = "valueOf"),
        methodCall(definingClass = "/MessageBubbleStrokeType;", name = "valueOf"),
    ),
)

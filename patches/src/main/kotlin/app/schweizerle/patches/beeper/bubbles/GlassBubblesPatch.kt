package app.schweizerle.patches.beeper.bubbles

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.schweizerle.patches.beeper.settings.EXTENSION_PACKAGE
import app.schweizerle.patches.beeper.settings.settingsPatch
import app.schweizerle.patches.shared.Constants.COMPATIBILITY_BEEPER

private const val BUBBLES_CLASS = "${EXTENSION_PACKAGE}Bubbles;"

@Suppress("unused")
val glassBubblesPatch = patch(
    name = "Glass bubbles",
    description = "Choose the tint and opacity of outgoing bubbles. Explicit bubble colors in Beeper take precedence.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_BEEPER)

    dependsOn(settingsPatch)

    extendWith("extensions/extension.mpe")

    execute {
        // p0 variant, p1/p2 default background, p3/p4 default text color. Both defaults are
        // replaced before the method reads them. The text color call uses the variant of the
        // background call right before it.
        BubbleStyleFingerprint.method.addInstructions(
            0,
            """
                invoke-static/range { p0 .. p2 }, $BUBBLES_CLASS->background(Ljava/lang/Object;J)J
                move-result-wide p1
                invoke-static/range { p3 .. p4 }, $BUBBLES_CLASS->text(J)J
                move-result-wide p3
            """,
        )
    }
}

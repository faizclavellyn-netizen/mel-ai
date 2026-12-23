package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Modern thin-stroke rounded Lucide-inspired vector icons (24x24, rounded caps/joins)
 * replacing legacy blocky Material glyphs across Mel AI.
 */
object MelIcons {

    private fun strokeIcon(
        name: String,
        strokeWidth: Float = 1.75f,
        builder: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(builder).build()

    private fun ImageVector.Builder.strokePath(
        strokeWidth: Float = 1.75f,
        body: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit
    ) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = body
        )
    }

    /** Sleek asymmetric 2-line menu icon */
    val Menu: ImageVector by lazy {
        strokeIcon("MelMenu") {
            strokePath {
                moveTo(4f, 8.5f); lineTo(20f, 8.5f)
                moveTo(4f, 15.5f); lineTo(14f, 15.5f)
            }
        }
    }

    /** Modern sidebar collapse icon */
    val SidebarClose: ImageVector by lazy {
        strokeIcon("MelSidebarClose") {
            strokePath {
                moveTo(5f, 4f); lineTo(19f, 4f)
                quadTo(21f, 4f, 21f, 6f); lineTo(21f, 18f)
                quadTo(21f, 20f, 19f, 20f); lineTo(5f, 20f)
                quadTo(3f, 20f, 3f, 18f); lineTo(3f, 6f)
                quadTo(3f, 4f, 5f, 4f); close()
                moveTo(9.5f, 4f); lineTo(9.5f, 20f)
                moveTo(16f, 10f); lineTo(13.5f, 12f); lineTo(16f, 14f)
            }
        }
    }

    /** Sleek square-pen new chat glyph */
    val NewChat: ImageVector by lazy {
        strokeIcon("MelNewChat") {
            strokePath {
                moveTo(12f, 4f); lineTo(6.5f, 4f)
                quadTo(4f, 4f, 4f, 6.5f); lineTo(4f, 17.5f)
                quadTo(4f, 20f, 6.5f, 20f); lineTo(17.5f, 20f)
                quadTo(20f, 20f, 20f, 17.5f); lineTo(20f, 12f)
            }
            strokePath {
                moveTo(18.2f, 3.8f)
                quadTo(19.5f, 2.5f, 20.8f, 3.8f)
                quadTo(22.1f, 5.1f, 20.8f, 6.4f)
                lineTo(12.2f, 15f); lineTo(9f, 15.8f); lineTo(9.8f, 12.6f); close()
            }
        }
    }

    /** Rounded minimal terminal prompt box */
    val Terminal: ImageVector by lazy {
        strokeIcon("MelTerminal") {
            strokePath {
                moveTo(5.5f, 4f); lineTo(18.5f, 4f)
                quadTo(21f, 4f, 21f, 6.5f); lineTo(21f, 17.5f)
                quadTo(21f, 20f, 18.5f, 20f); lineTo(5.5f, 20f)
                quadTo(3f, 20f, 3f, 17.5f); lineTo(3f, 6.5f)
                quadTo(3f, 4f, 5.5f, 4f); close()
            }
            strokePath {
                moveTo(7.5f, 9.5f); lineTo(10.5f, 12f); lineTo(7.5f, 14.5f)
                moveTo(12.5f, 14.5f); lineTo(16.5f, 14.5f)
            }
        }
    }

    /** Minimal thin plus icon */
    val Plus: ImageVector by lazy {
        strokeIcon("MelPlus") {
            strokePath(1.9f) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    /** Modern chat bubble */
    val ChatBubble: ImageVector by lazy {
        strokeIcon("MelChatBubble") {
            strokePath {
                moveTo(20f, 11.5f)
                curveTo(20f, 15.64f, 16.42f, 19f, 12f, 19f)
                curveTo(10.6f, 19f, 9.28f, 18.67f, 8.12f, 18.1f)
                lineTo(4f, 19.5f); lineTo(5.1f, 15.6f)
                curveTo(4.4f, 14.4f, 4f, 13f, 4f, 11.5f)
                curveTo(4f, 7.36f, 7.58f, 4f, 12f, 4f)
                curveTo(16.42f, 4f, 20f, 7.36f, 20f, 11.5f); close()
            }
        }
    }

    /** Sleek spark/orbit glyph for Agent & Mel Quantum */
    val Sparkle: ImageVector by lazy {
        strokeIcon("MelSparkle") {
            strokePath {
                moveTo(12f, 3f)
                curveTo(12.6f, 8.2f, 15.8f, 11.4f, 21f, 12f)
                curveTo(15.8f, 12.6f, 12.6f, 15.8f, 12f, 21f)
                curveTo(11.4f, 15.8f, 8.2f, 12.6f, 3f, 12f)
                curveTo(8.2f, 11.4f, 11.4f, 8.2f, 12f, 3f); close()
            }
        }
    }

    /** Lightning bolt for Fast model */
    val Bolt: ImageVector by lazy {
        strokeIcon("MelBolt") {
            strokePath {
                moveTo(13f, 2.8f); lineTo(5f, 13.4f); lineTo(11.6f, 13.4f)
                lineTo(10.8f, 21.2f); lineTo(19f, 10.6f); lineTo(12.4f, 10.6f); close()
            }
        }
    }

    /** Layers glyph for Coding model */
    val Layers: ImageVector by lazy {
        strokeIcon("MelLayers") {
            strokePath {
                moveTo(12f, 3.5f); lineTo(20.5f, 8f); lineTo(12f, 12.5f); lineTo(3.5f, 8f); close()
                moveTo(3.5f, 12f); lineTo(12f, 16.5f); lineTo(20.5f, 12f)
                moveTo(3.5f, 16f); lineTo(12f, 20.5f); lineTo(20.5f, 16f)
            }
        }
    }

    /** Rounded camera lens icon */
    val Camera: ImageVector by lazy {
        strokeIcon("MelCamera") {
            strokePath {
                moveTo(4f, 9f); quadTo(4f, 7f, 6f, 7f)
                lineTo(8.2f, 7f); lineTo(9.8f, 4.8f); lineTo(14.2f, 4.8f); lineTo(15.8f, 7f)
                lineTo(18f, 7f); quadTo(20f, 7f, 20f, 9f)
                lineTo(20f, 17f); quadTo(20f, 19f, 18f, 19f)
                lineTo(6f, 19f); quadTo(4f, 19f, 4f, 17f); close()
            }
            strokePath {
                moveTo(15.2f, 13f)
                curveTo(15.2f, 14.77f, 13.77f, 16.2f, 12f, 16.2f)
                curveTo(10.23f, 16.2f, 8.8f, 14.77f, 8.8f, 13f)
                curveTo(8.8f, 11.23f, 10.23f, 9.8f, 12f, 9.8f)
                curveTo(13.77f, 9.8f, 15.2f, 11.23f, 15.2f, 13f); close()
            }
        }
    }

    /** Modern gallery photo frame */
    val Gallery: ImageVector by lazy {
        strokeIcon("MelGallery") {
            strokePath {
                moveTo(5.5f, 4f); lineTo(18.5f, 4f)
                quadTo(20.5f, 4f, 20.5f, 6f); lineTo(20.5f, 18f)
                quadTo(20.5f, 20f, 18.5f, 20f); lineTo(5.5f, 20f)
                quadTo(3.5f, 20f, 3.5f, 18f); lineTo(3.5f, 6f)
                quadTo(3.5f, 4f, 5.5f, 4f); close()
            }
            strokePath {
                moveTo(4f, 16.2f); lineTo(9f, 11.5f); lineTo(13.2f, 15.2f)
                lineTo(16f, 12.6f); lineTo(20f, 16.4f)
                moveTo(9.2f, 9f)
                curveTo(9.2f, 9.66f, 8.66f, 10.2f, 8f, 10.2f)
                curveTo(7.34f, 10.2f, 6.8f, 9.66f, 6.8f, 9f)
                curveTo(6.8f, 8.34f, 7.34f, 7.8f, 8f, 7.8f)
                curveTo(8.66f, 7.8f, 9.2f, 8.34f, 9.2f, 9f); close()
            }
        }
    }

    /** Modern document/file icon */
    val FileDoc: ImageVector by lazy {
        strokeIcon("MelFileDoc") {
            strokePath {
                moveTo(14f, 3.5f); lineTo(7.5f, 3.5f)
                quadTo(5.5f, 3.5f, 5.5f, 5.5f); lineTo(5.5f, 18.5f)
                quadTo(5.5f, 20.5f, 7.5f, 20.5f); lineTo(16.5f, 20.5f)
                quadTo(18.5f, 20.5f, 18.5f, 18.5f); lineTo(18.5f, 8f); close()
            }
            strokePath {
                moveTo(14f, 3.5f); lineTo(14f, 8f); lineTo(18.5f, 8f)
                moveTo(9f, 13f); lineTo(15f, 13f)
                moveTo(9f, 16.5f); lineTo(13f, 16.5f)
            }
        }
    }

    /** Modern search lens */
    val Search: ImageVector by lazy {
        strokeIcon("MelSearch") {
            strokePath {
                moveTo(17.5f, 11f)
                curveTo(17.5f, 14.59f, 14.59f, 17.5f, 11f, 17.5f)
                curveTo(7.41f, 17.5f, 4.5f, 14.59f, 4.5f, 11f)
                curveTo(4.5f, 7.41f, 7.41f, 4.5f, 11f, 4.5f)
                curveTo(14.59f, 4.5f, 17.5f, 7.41f, 17.5f, 11f); close()
                moveTo(19.8f, 19.8f); lineTo(16f, 16f)
            }
        }
    }

    /** Minimal thin microphone */
    val Mic: ImageVector by lazy {
        strokeIcon("MelMic") {
            strokePath {
                moveTo(12f, 3.5f)
                curveTo(10.34f, 3.5f, 9f, 4.84f, 9f, 6.5f)
                lineTo(9f, 11.5f)
                curveTo(9f, 13.16f, 10.34f, 14.5f, 12f, 14.5f)
                curveTo(13.66f, 14.5f, 15f, 13.16f, 15f, 11.5f)
                lineTo(15f, 6.5f)
                curveTo(15f, 4.84f, 13.66f, 3.5f, 12f, 3.5f); close()
            }
            strokePath {
                moveTo(6f, 11.5f)
                curveTo(6f, 14.81f, 8.69f, 17.5f, 12f, 17.5f)
                curveTo(15.31f, 17.5f, 18f, 14.81f, 18f, 11.5f)
                moveTo(12f, 17.5f); lineTo(12f, 20.5f)
                moveTo(9f, 20.5f); lineTo(15f, 20.5f)
            }
        }
    }

    /** Crisp sun icon */
    val Sun: ImageVector by lazy {
        strokeIcon("MelSun") {
            strokePath {
                moveTo(16f, 12f)
                curveTo(16f, 14.21f, 14.21f, 16f, 12f, 16f)
                curveTo(9.79f, 16f, 8f, 14.21f, 8f, 12f)
                curveTo(8f, 9.79f, 9.79f, 8f, 12f, 8f)
                curveTo(14.21f, 8f, 16f, 9.79f, 16f, 12f); close()
            }
            strokePath {
                moveTo(12f, 2.8f); lineTo(12f, 4.6f)
                moveTo(12f, 19.4f); lineTo(12f, 21.2f)
                moveTo(2.8f, 12f); lineTo(4.6f, 12f)
                moveTo(19.4f, 12f); lineTo(21.2f, 12f)
                moveTo(5.5f, 5.5f); lineTo(6.8f, 6.8f)
                moveTo(17.2f, 17.2f); lineTo(18.5f, 18.5f)
                moveTo(18.5f, 5.5f); lineTo(17.2f, 6.8f)
                moveTo(6.8f, 17.2f); lineTo(5.5f, 18.5f)
            }
        }
    }

    /** Crisp crescent moon */
    val Moon: ImageVector by lazy {
        strokeIcon("MelMoon") {
            strokePath {
                moveTo(19.8f, 14.6f)
                curveTo(18.6f, 15.1f, 17.2f, 15.3f, 15.8f, 15.1f)
                curveTo(11.9f, 14.5f, 9f, 11.2f, 9f, 7.2f)
                curveTo(9f, 5.8f, 9.4f, 4.5f, 10f, 3.4f)
                curveTo(6.3f, 4.3f, 3.6f, 7.6f, 3.6f, 11.6f)
                curveTo(3.6f, 16.3f, 7.4f, 20.1f, 12.1f, 20.1f)
                curveTo(15.6f, 20.1f, 18.6f, 17.9f, 19.8f, 14.6f); close()
            }
        }
    }

    /** Minimal thin pin icon */
    val Pin: ImageVector by lazy {
        strokeIcon("MelPin") {
            strokePath {
                moveTo(12f, 17f); lineTo(12f, 21.5f)
                moveTo(6.5f, 17f); lineTo(17.5f, 17f)
                lineTo(15.5f, 13.5f); lineTo(15.5f, 7f)
                lineTo(17f, 4.5f); lineTo(7f, 4.5f)
                lineTo(8.5f, 7f); lineTo(8.5f, 13.5f); close()
            }
        }
    }

    /** Minimal pencil edit icon */
    val Edit: ImageVector by lazy {
        strokeIcon("MelEdit") {
            strokePath {
                moveTo(16.8f, 4.2f)
                quadTo(18.1f, 2.9f, 19.4f, 4.2f)
                quadTo(20.7f, 5.5f, 19.4f, 6.8f)
                lineTo(8.2f, 18f); lineTo(4f, 19.2f); lineTo(5.2f, 15f); close()
            }
        }
    }

    /** Minimal trash icon */
    val Trash: ImageVector by lazy {
        strokeIcon("MelTrash") {
            strokePath {
                moveTo(4.5f, 6.5f); lineTo(19.5f, 6.5f)
                moveTo(9.2f, 6.5f); lineTo(9.8f, 4.2f); lineTo(14.2f, 4.2f); lineTo(14.8f, 6.5f)
                moveTo(6.8f, 6.5f); lineTo(7.6f, 18.8f)
                quadTo(7.8f, 20.2f, 9.2f, 20.2f); lineTo(14.8f, 20.2f)
                quadTo(16.2f, 20.2f, 16.4f, 18.8f); lineTo(17.2f, 6.5f)
                moveTo(10.2f, 10.5f); lineTo(10.2f, 16.2f)
                moveTo(13.8f, 10.5f); lineTo(13.8f, 16.2f)
            }
        }
    }

    /** Minimal horizontal 3-dot more menu */
    val MoreHorizontal: ImageVector by lazy {
        strokeIcon("MelMoreH", 2.4f) {
            strokePath(2.4f) {
                moveTo(5.5f, 12f); lineTo(5.55f, 12f)
                moveTo(12f, 12f); lineTo(12.05f, 12f)
                moveTo(18.5f, 12f); lineTo(18.55f, 12f)
            }
        }
    }

    /** Modern shield check for policy consent */
    val ShieldCheck: ImageVector by lazy {
        strokeIcon("MelShieldCheck") {
            strokePath {
                moveTo(12f, 3f); lineTo(19f, 6f); lineTo(19f, 11.4f)
                curveTo(19f, 16.1f, 15.9f, 19.6f, 12f, 21f)
                curveTo(8.1f, 19.6f, 5f, 16.1f, 5f, 11.4f)
                lineTo(5f, 6f); close()
            }
            strokePath {
                moveTo(8.8f, 12.1f); lineTo(11f, 14.3f); lineTo(15.4f, 9.7f)
            }
        }
    }

    /** Modern rounded calendar for birth date */
    val Calendar: ImageVector by lazy {
        strokeIcon("MelCalendar") {
            strokePath {
                moveTo(5.5f, 5.5f); lineTo(18.5f, 5.5f)
                quadTo(20.5f, 5.5f, 20.5f, 7.5f); lineTo(20.5f, 18.5f)
                quadTo(20.5f, 20.5f, 18.5f, 20.5f); lineTo(5.5f, 20.5f)
                quadTo(3.5f, 20.5f, 3.5f, 18.5f); lineTo(3.5f, 7.5f)
                quadTo(3.5f, 5.5f, 5.5f, 5.5f); close()
                moveTo(3.5f, 10f); lineTo(20.5f, 10f)
                moveTo(8.2f, 3.4f); lineTo(8.2f, 6.4f)
                moveTo(15.8f, 3.4f); lineTo(15.8f, 6.4f)
            }
        }
    }

    /** Sleek upward chevron */
    val ChevronUp: ImageVector by lazy {
        strokeIcon("MelChevronUp") {
            strokePath(1.9f) {
                moveTo(6.5f, 14.5f); lineTo(12f, 9f); lineTo(17.5f, 14.5f)
            }
        }
    }

    /** Sleek downward chevron */
    val ChevronDown: ImageVector by lazy {
        strokeIcon("MelChevronDown") {
            strokePath(1.9f) {
                moveTo(6.5f, 9.5f); lineTo(12f, 15f); lineTo(17.5f, 9.5f)
            }
        }
    }

    /** Crisp checkmark */
    val Check: ImageVector by lazy {
        strokeIcon("MelCheck") {
            strokePath(2.0f) {
                moveTo(5.2f, 12.6f); lineTo(9.8f, 17.1f); lineTo(18.8f, 7.2f)
            }
        }
    }

    /** Crisp rounded X close icon */
    val Close: ImageVector by lazy {
        strokeIcon("MelClose") {
            strokePath(1.85f) {
                moveTo(6.5f, 6.5f); lineTo(17.5f, 17.5f)
                moveTo(17.5f, 6.5f); lineTo(6.5f, 17.5f)
            }
        }
    }

    /** Hexagon nut icon for Agent Tools (matches attached reference) */
    val Tools: ImageVector by lazy {
        strokeIcon("MelTools") {
            strokePath(1.75f) {
                moveTo(12f, 3.2f)
                lineTo(19.6f, 7.6f)
                lineTo(19.6f, 16.4f)
                lineTo(12f, 20.8f)
                lineTo(4.4f, 16.4f)
                lineTo(4.4f, 7.6f); close()
            }
            strokePath(1.75f) {
                moveTo(15.2f, 12f)
                curveTo(15.2f, 13.77f, 13.77f, 15.2f, 12f, 15.2f)
                curveTo(10.23f, 15.2f, 8.8f, 13.77f, 8.8f, 12f)
                curveTo(8.8f, 10.23f, 10.23f, 8.8f, 12f, 8.8f)
                curveTo(13.77f, 8.8f, 15.2f, 10.23f, 15.2f, 12f); close()
            }
        }
    }

    /** Scroll / document skill glyph for Keahlian */
    val SkillDoc: ImageVector by lazy {
        strokeIcon("MelSkillDoc") {
            strokePath(1.7f) {
                moveTo(8f, 4.5f); lineTo(17f, 4.5f)
                quadTo(19f, 4.5f, 19f, 6.5f); lineTo(19f, 16f)
                quadTo(19f, 18.5f, 16.5f, 18.5f); lineTo(7.5f, 18.5f)
                quadTo(5f, 18.5f, 5f, 16f); lineTo(5f, 15f)
                lineTo(14.5f, 15f)
                moveTo(8f, 4.5f); quadTo(6f, 4.5f, 6f, 6.5f); lineTo(6f, 15f)
                moveTo(9.5f, 8.5f); lineTo(15.5f, 8.5f)
                moveTo(9.5f, 11.5f); lineTo(13.5f, 11.5f)
            }
        }
    }

    /** Sleek connector plug icon */
    val Connector: ImageVector by lazy {
        strokeIcon("MelConnector") {
            strokePath(1.75f) {
                moveTo(9f, 3.5f); lineTo(9f, 7.5f)
                moveTo(15f, 3.5f); lineTo(15f, 7.5f)
                moveTo(6.5f, 7.5f); lineTo(17.5f, 7.5f)
                lineTo(17.5f, 11f)
                curveTo(17.5f, 14.04f, 15.04f, 16.5f, 12f, 16.5f)
                curveTo(8.96f, 16.5f, 6.5f, 14.04f, 6.5f, 11f); close()
                moveTo(12f, 16.5f); lineTo(12f, 20.5f)
            }
        }
    }

    /** Clean rounded back arrow */
    val ArrowBack: ImageVector by lazy {
        strokeIcon("MelArrowBack") {
            strokePath(1.85f) {
                moveTo(15f, 5.5f); lineTo(8.5f, 12f); lineTo(15f, 18.5f)
            }
        }
    }

    /** Two users silhouette for MelChat social */
    val Users: ImageVector by lazy {
        strokeIcon("MelUsers") {
            strokePath(1.75f) {
                moveTo(12.2f, 8.2f)
                curveTo(12.2f, 10.08f, 10.68f, 11.6f, 8.8f, 11.6f)
                curveTo(6.92f, 11.6f, 5.4f, 10.08f, 5.4f, 8.2f)
                curveTo(5.4f, 6.32f, 6.92f, 4.8f, 8.8f, 4.8f)
                curveTo(10.68f, 4.8f, 12.2f, 6.32f, 12.2f, 8.2f); close()
                moveTo(2.8f, 19.2f)
                curveTo(2.8f, 15.9f, 5.4f, 14f, 8.8f, 14f)
                curveTo(12.2f, 14f, 14.8f, 15.9f, 14.8f, 19.2f)
            }
            strokePath(1.7f) {
                moveTo(15.5f, 5.2f)
                curveTo(17.1f, 5.6f, 18.2f, 6.8f, 18.2f, 8.3f)
                curveTo(18.2f, 9.8f, 17.1f, 11f, 15.5f, 11.4f)
                moveTo(17.2f, 14.3f)
                curveTo(19.6f, 14.8f, 21.2f, 16.5f, 21.2f, 19.2f)
            }
        }
    }

    /** Crisp paper-plane send icon for DMs */
    val SendPlane: ImageVector by lazy {
        strokeIcon("MelSendPlane") {
            strokePath(1.8f) {
                moveTo(20.5f, 3.8f); lineTo(10.2f, 14.1f)
                moveTo(20.5f, 3.8f); lineTo(14.1f, 20.5f); lineTo(10.2f, 14.1f); lineTo(3.5f, 10.2f); close()
            }
        }
    }

    /** Minimal vertical 3-dot menu */
    val MoreVertical: ImageVector by lazy {
        strokeIcon("MelMoreV", 2.4f) {
            strokePath(2.4f) {
                moveTo(12f, 5.5f); lineTo(12f, 5.55f)
                moveTo(12f, 12f); lineTo(12f, 12.05f)
                moveTo(12f, 18.5f); lineTo(12f, 18.55f)
            }
        }
    }

    /** Shield alert icon for reporting users */
    val ShieldAlert: ImageVector by lazy {
        strokeIcon("MelShieldAlert") {
            strokePath(1.75f) {
                moveTo(12f, 3f); lineTo(19f, 6f); lineTo(19f, 11.4f)
                curveTo(19f, 16.1f, 15.9f, 19.6f, 12f, 21f)
                curveTo(8.1f, 19.6f, 5f, 16.1f, 5f, 11.4f)
                lineTo(5f, 6f); close()
            }
            strokePath(1.85f) {
                moveTo(12f, 8.2f); lineTo(12f, 12.6f)
                moveTo(12f, 15.8f); lineTo(12f, 15.9f)
            }
        }
    }

    /** Minimal ban / block icon */
    val Ban: ImageVector by lazy {
        strokeIcon("MelBan") {
            strokePath(1.75f) {
                moveTo(20.5f, 12f)
                curveTo(20.5f, 16.69f, 16.69f, 20.5f, 12f, 20.5f)
                curveTo(7.31f, 20.5f, 3.5f, 16.69f, 3.5f, 12f)
                curveTo(3.5f, 7.31f, 7.31f, 3.5f, 12f, 3.5f)
                curveTo(16.69f, 3.5f, 20.5f, 7.31f, 20.5f, 12f); close()
                moveTo(6.1f, 6.1f); lineTo(17.9f, 17.9f)
            }
        }
    }

    /** Sleek notification bell */
    val Bell: ImageVector by lazy {
        strokeIcon("MelBell") {
            strokePath(1.75f) {
                moveTo(18f, 9f)
                curveTo(18f, 5.69f, 15.31f, 3f, 12f, 3f)
                curveTo(8.69f, 3f, 6f, 5.69f, 6f, 9f)
                curveTo(6f, 14.5f, 3.5f, 16.2f, 3.5f, 16.2f)
                lineTo(20.5f, 16.2f)
                curveTo(20.5f, 16.2f, 18f, 14.5f, 18f, 9f); close()
                moveTo(10.1f, 19.2f)
                curveTo(10.5f, 20.2f, 11.18f, 20.8f, 12f, 20.8f)
                curveTo(12.82f, 20.8f, 13.5f, 20.2f, 13.9f, 19.2f)
            }
        }
    }

    /** Owner broadcast megaphone */
    val Megaphone: ImageVector by lazy {
        strokeIcon("MelMegaphone") {
            strokePath(1.75f) {
                moveTo(3.5f, 10.2f); lineTo(3.5f, 13.8f)
                lineTo(7.2f, 13.8f); lineTo(16.8f, 18.2f); lineTo(16.8f, 5.8f)
                lineTo(7.2f, 10.2f); close()
                moveTo(7.2f, 13.8f); lineTo(8.5f, 19.2f)
                moveTo(19.5f, 9.2f); curveTo(20.8f, 10.2f, 20.8f, 13.8f, 19.5f, 14.8f)
            }
        }
    }

    /** Eye icon for profile view notification */
    val Eye: ImageVector by lazy {
        strokeIcon("MelEye") {
            strokePath(1.75f) {
                moveTo(2.5f, 12f)
                curveTo(4.7f, 7.6f, 8.1f, 5.5f, 12f, 5.5f)
                curveTo(15.9f, 5.5f, 19.3f, 7.6f, 21.5f, 12f)
                curveTo(19.3f, 16.4f, 15.9f, 18.5f, 12f, 18.5f)
                curveTo(8.1f, 18.5f, 4.7f, 16.4f, 2.5f, 12f); close()
            }
            strokePath(1.8f) {
                moveTo(14.8f, 12f)
                curveTo(14.8f, 13.55f, 13.55f, 14.8f, 12f, 14.8f)
                curveTo(10.45f, 14.8f, 9.2f, 13.55f, 9.2f, 12f)
                curveTo(9.2f, 10.45f, 10.45f, 9.2f, 12f, 9.2f)
                curveTo(13.55f, 9.2f, 14.8f, 10.45f, 14.8f, 12f); close()
            }
        }
    }

    /** User plus icon for join / follow notifications */
    val UserPlus: ImageVector by lazy {
        strokeIcon("MelUserPlus") {
            strokePath(1.75f) {
                moveTo(12.8f, 8.2f)
                curveTo(12.8f, 10.18f, 11.18f, 11.8f, 9.2f, 11.8f)
                curveTo(7.22f, 11.8f, 5.6f, 10.18f, 5.6f, 8.2f)
                curveTo(5.6f, 6.22f, 7.22f, 4.6f, 9.2f, 4.6f)
                curveTo(11.18f, 4.6f, 12.8f, 6.22f, 12.8f, 8.2f); close()
                moveTo(3f, 19.4f)
                curveTo(3f, 16.1f, 5.7f, 14.2f, 9.2f, 14.2f)
                curveTo(12.7f, 14.2f, 15.4f, 16.1f, 15.4f, 19.4f)
            }
            strokePath(1.85f) {
                moveTo(18.5f, 8.2f); lineTo(18.5f, 13.8f)
                moveTo(15.7f, 11f); lineTo(21.3f, 11f)
            }
        }
    }

    /** Minimal circle-i info icon for Tentang Mel AI */
    val Info: ImageVector by lazy {
        strokeIcon("MelInfo") {
            strokePath(1.75f) {
                moveTo(21f, 12f)
                curveTo(21f, 16.97f, 16.97f, 21f, 12f, 21f)
                curveTo(7.03f, 21f, 3f, 16.97f, 3f, 12f)
                curveTo(3f, 7.03f, 7.03f, 3f, 12f, 3f)
                curveTo(16.97f, 3f, 21f, 7.03f, 21f, 12f); close()
            }
            strokePath(1.85f) {
                moveTo(12f, 11.2f); lineTo(12f, 16.2f)
                moveTo(12f, 8f); lineTo(12f, 8.05f)
            }
        }
    }

    /** Minimal code brackets icon */
    val CodeBrackets: ImageVector by lazy {
        strokeIcon("MelCodeBrackets") {
            strokePath(1.8f) {
                moveTo(8.5f, 7.5f); lineTo(4f, 12f); lineTo(8.5f, 16.5f)
                moveTo(15.5f, 7.5f); lineTo(20f, 12f); lineTo(15.5f, 16.5f)
                moveTo(13.2f, 5.5f); lineTo(10.8f, 18.5f)
            }
        }
    }

    /** Minimal lock icon for privacy/security */
    val Lock: ImageVector by lazy {
        strokeIcon("MelLock") {
            strokePath(1.75f) {
                moveTo(7f, 10.5f); lineTo(17f, 10.5f)
                quadTo(19f, 10.5f, 19f, 12.5f); lineTo(19f, 18.5f)
                quadTo(19f, 20.5f, 17f, 20.5f); lineTo(7f, 20.5f)
                quadTo(5f, 20.5f, 5f, 18.5f); lineTo(5f, 12.5f)
                quadTo(5f, 10.5f, 7f, 10.5f); close()
            }
            strokePath(1.75f) {
                moveTo(8.2f, 10.5f); lineTo(8.2f, 7.6f)
                curveTo(8.2f, 5.5f, 9.9f, 3.8f, 12f, 3.8f)
                curveTo(14.1f, 3.8f, 15.8f, 5.5f, 15.8f, 7.6f)
                lineTo(15.8f, 10.5f)
            }
        }
    }

    /** Crisp minimal gear icon for Pengaturan */
    val Settings: ImageVector by lazy {
        strokeIcon("MelSettings") {
            strokePath(1.75f) {
                moveTo(15f, 12f)
                curveTo(15f, 13.66f, 13.66f, 15f, 12f, 15f)
                curveTo(10.34f, 15f, 9f, 13.66f, 9f, 12f)
                curveTo(9f, 10.34f, 10.34f, 9f, 12f, 9f)
                curveTo(13.66f, 9f, 15f, 10.34f, 15f, 12f); close()
            }
            strokePath(1.7f) {
                moveTo(12f, 2.8f); lineTo(12f, 5.1f)
                moveTo(12f, 18.9f); lineTo(12f, 21.2f)
                moveTo(2.8f, 12f); lineTo(5.1f, 12f)
                moveTo(18.9f, 12f); lineTo(21.2f, 12f)
                moveTo(5.5f, 5.5f); lineTo(7.1f, 7.1f)
                moveTo(16.9f, 16.9f); lineTo(18.5f, 18.5f)
                moveTo(18.5f, 5.5f); lineTo(16.9f, 7.1f)
                moveTo(7.1f, 16.9f); lineTo(5.5f, 18.5f)
            }
        }
    }
}

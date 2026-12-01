package dev.anchess.app.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import dev.anchess.app.chess.Pc

/**
 * The chess pieces, drawn from path data on a 100 x 100 grid: a body that is outlined and filled
 * as one silhouette, plus a few thin detail lines. Original artwork, no image files.
 */
object PieceArt {

    private class Art(val body: List<Path>, val details: List<Path>, val dots: List<Triple<Float, Float, Float>> = emptyList())

    private fun p(d: String): Path = PathParser().parsePathString(d).toPath()

    private val arts: Map<Int, Art> by lazy {
        mapOf(
            Pc.P to Art(
                listOf(
                    p("M38,30 a12,12 0 1,0 24,0 a12,12 0 1,0 -24,0 Z"),
                    p("M41,42 L59,42 C58,52 64,58 66,70 L34,70 C36,58 42,52 41,42 Z"),
                    p("M26,86 L74,86 L74,78 C74,72 68,70 64,70 L36,70 C32,70 26,72 26,78 Z"),
                ),
                emptyList(),
            ),
            Pc.R to Art(
                listOf(
                    p("M30,16 L40,16 L40,24 L46,24 L46,16 L54,16 L54,24 L60,24 L60,16 L70,16 L70,34 L64,40 L64,66 L72,72 L72,80 L28,80 L28,72 L36,66 L36,40 L30,34 Z"),
                    p("M24,88 L76,88 L76,80 L24,80 Z"),
                ),
                listOf(p("M30,34 L70,34"), p("M36,40 L64,40"), p("M36,66 L64,66")),
            ),
            Pc.B to Art(
                listOf(
                    p("M50,14 C60,22 64,32 62,42 C61,48 57,52 54,56 L54,60 L46,60 L46,56 C43,52 39,48 38,42 C36,32 40,22 50,14 Z"),
                    p("M46,12 a4,4 0 1,0 8,0 a4,4 0 1,0 -8,0 Z"),
                    p("M36,60 L64,60 L66,67 L34,67 Z"),
                    p("M40,67 L60,67 C60,73 64,77 70,81 L70,88 L30,88 L30,81 C36,77 40,73 40,67 Z"),
                ),
                listOf(p("M50,24 L50,38"), p("M44,31 L56,31")),
            ),
            Pc.N to Art(
                listOf(
                    p("M28,88 C26,72 34,62 42,54 C34,54 30,58 24,58 C21,54 25,46 31,40 C33,36 35,30 35,24 L42,28 L46,19 L52,27 C70,29 78,44 76,62 C76,72 74,80 74,88 Z"),
                ),
                listOf(p("M30,52 C36,50 40,46 42,42")),
                listOf(Triple(44f, 38f, 2.6f)),
            ),
            Pc.Q to Art(
                listOf(
                    p("M22,30 L34,60 L38,32 L50,58 L62,32 L66,60 L78,30 L74,72 L26,72 Z"),
                    p("M17,26 a5,5 0 1,0 10,0 a5,5 0 1,0 -10,0 Z"),
                    p("M31,20 a5,5 0 1,0 10,0 a5,5 0 1,0 -10,0 Z"),
                    p("M45,16 a5,5 0 1,0 10,0 a5,5 0 1,0 -10,0 Z"),
                    p("M59,20 a5,5 0 1,0 10,0 a5,5 0 1,0 -10,0 Z"),
                    p("M73,26 a5,5 0 1,0 10,0 a5,5 0 1,0 -10,0 Z"),
                    p("M24,88 L76,88 L76,80 C76,74 70,72 66,72 L34,72 C30,72 24,74 24,80 Z"),
                ),
                listOf(p("M30,64 L70,64")),
            ),
            Pc.K to Art(
                listOf(
                    p("M46,8 L54,8 L54,14 L60,14 L60,21 L54,21 L54,28 L46,28 L46,21 L40,21 L40,14 L46,14 Z"),
                    p("M50,28 C62,28 76,38 76,52 C76,60 68,64 64,66 L64,72 L36,72 L36,66 C32,64 24,60 24,52 C24,38 38,28 50,28 Z"),
                    p("M24,88 L76,88 L76,80 C76,74 70,72 66,72 L34,72 C30,72 24,74 24,80 Z"),
                ),
                listOf(p("M50,34 L50,64")),
            ),
        )
    }

    private val WHITE_FILL = Color(0xFFF4F1E8)
    private val WHITE_LINE = Color(0xFF1D1D20)
    private val BLACK_FILL = Color(0xFF3B3B40)
    private val BLACK_LINE = Color(0xFF0C0C0E)
    private val BLACK_DETAIL = Color(0xFFC9C9CF)

    /** Draws [piece] (see [Pc]) into the square whose top left corner is [topLeft] and whose side is [size] pixels. */
    fun DrawScope.drawPiece(piece: Int, topLeft: Offset, size: Float, alpha: Float = 1f) {
        val art = arts[Pc.type(piece)] ?: return
        val white = Pc.isWhite(piece)
        val fill = (if (white) WHITE_FILL else BLACK_FILL).copy(alpha = alpha)
        val line = (if (white) WHITE_LINE else BLACK_LINE).copy(alpha = alpha)
        val detail = (if (white) WHITE_LINE else BLACK_DETAIL).copy(alpha = alpha)
        val k = size / 100f
        withTransform({
            translate(topLeft.x, topLeft.y)
            scale(k, k, Offset.Zero)
        }) {
            for (b in art.body) drawPath(b, line, style = Stroke(width = 7f, join = StrokeJoin.Round))
            for (b in art.body) drawPath(b, fill)
            for (d in art.details) drawPath(d, detail, style = Stroke(width = 2.2f, cap = StrokeCap.Round))
            for ((x, y, r) in art.dots) drawCircle(detail, r, Offset(x, y))
        }
    }
}

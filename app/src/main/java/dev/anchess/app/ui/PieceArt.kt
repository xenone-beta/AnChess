package dev.anchess.app.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.geometry.Size
import dev.anchess.app.chess.Pc

/**
 * The chess pieces, drawn from path data on a 100 x 100 grid: a soft ground shadow, a body that is
 * outlined and filled with a gradient as one silhouette, thin detail lines and a highlight.
 * Original artwork, no image files.
 */
object PieceArt {

    private class Art(
        val body: List<Path>,
        val details: List<Path>,
        val shines: List<Path>,
        val dots: List<Triple<Float, Float, Float>>,
    )

    private fun p(d: String): Path = PathParser().parsePathString(d).toPath()

    private val arts: Map<Int, Art> by lazy {
        mapOf(
            Pc.P to Art(
                listOf(
                    p("M37,30 a13,13 0 1,0 26,0 a13,13 0 1,0 -26,0 Z"),
                    p("M35,42 Q35,38 39,38 L61,38 Q65,38 65,42 Q65,46 61,46 L39,46 Q35,46 35,42 Z"),
                    p("M41,45 C41,55 36,62 30,72 L70,72 C64,62 59,55 59,45 Z"),
                    p("M23,87 L77,87 Q79,87 79,84 L79,80 Q79,74 72,73 L28,73 Q21,74 21,80 L21,84 Q21,87 23,87 Z"),
                ),
                listOf(
                    p("M31,74 L69,74"),
                ),
                listOf(
                    p("M43,24 C44,21 47,19 50,19"),
                ),
                listOf(),
            ),
            Pc.R to Art(
                listOf(
                    p("M27,13 L38,13 L38,20 L44,20 L44,13 L56,13 L56,20 L62,20 L62,13 L73,13 L73,32 L66,38 L65,62 L72,69 L72,74 L28,74 L28,69 L35,62 L34,38 L27,32 Z"),
                    p("M22,88 Q22,87 23,87 L77,87 Q78,87 78,88 L78,80 Q78,74 72,74 L28,74 Q22,74 22,80 Z"),
                ),
                listOf(
                    p("M28,32 L72,32"),
                    p("M34,38 L66,38"),
                    p("M35,62 L65,62"),
                ),
                listOf(
                    p("M32,17 L32,29"),
                    p("M39,43 L39,59"),
                ),
                listOf(),
            ),
            Pc.B to Art(
                listOf(
                    p("M50,16 C65,26 69,38 65,48 C63,54 59,56 57,58 L57,62 L43,62 L43,58 C41,56 37,54 35,48 C31,38 35,26 50,16 Z"),
                    p("M44,11 a6,6 0 1,0 12,0 a6,6 0 1,0 -12,0 Z"),
                    p("M33,62 L67,62 Q69,62 69,64 L69,67 Q69,69 67,69 L33,69 Q31,69 31,67 L31,64 Q31,62 33,62 Z"),
                    p("M38,69 L62,69 C62,75 66,78 73,81 L73,87 L27,87 L27,81 C34,78 38,75 38,69 Z"),
                ),
                listOf(
                    p("M47,29 L58,42"),
                    p("M52,25 L63,38"),
                ),
                listOf(
                    p("M41,40 C39,32 42,26 46,22"),
                ),
                listOf(),
            ),
            Pc.N to Art(
                listOf(
                    p("M28,88 C26,75 29,65 37,57 C31,57 26,60 20,64 C18,58 21,51 26,45 C29,41 30,36 30,30 C31,26 34,24 37,23 L40,13 L47,21 C51,20 56,21 61,23 C73,29 80,44 78,62 C77,72 75,80 76,88 Z"),
                ),
                listOf(
                    p("M26,53 C32,51 37,47 39,42"),
                    p("M50,26 C56,30 61,36 62,44"),
                    p("M52,44 C56,48 58,54 57,62"),
                ),
                listOf(
                    p("M58,26 C67,31 72,40 72,50"),
                ),
                listOf(Triple(44f, 33f, 3f)),
            ),
            Pc.Q to Art(
                listOf(
                    p("M28,68 L18,30 L34,50 L36,24 L45,48 L50,18 L55,48 L64,24 L66,50 L82,30 L72,68 Z"),
                    p("M17,27 a5.2,5.2 0 1,0 10.4,0 a5.2,5.2 0 1,0 -10.4,0 Z"),
                    p("M31,20 a5.2,5.2 0 1,0 10.4,0 a5.2,5.2 0 1,0 -10.4,0 Z"),
                    p("M44.8,14 a5.2,5.2 0 1,0 10.4,0 a5.2,5.2 0 1,0 -10.4,0 Z"),
                    p("M58.6,20 a5.2,5.2 0 1,0 10.4,0 a5.2,5.2 0 1,0 -10.4,0 Z"),
                    p("M72.6,27 a5.2,5.2 0 1,0 10.4,0 a5.2,5.2 0 1,0 -10.4,0 Z"),
                    p("M28,68 L72,68 C72,72 76,74 77,78 L77,84 Q77,87 74,87 L26,87 Q23,87 23,84 L23,78 C24,74 28,72 28,68 Z"),
                ),
                listOf(
                    p("M30,70 L70,70"),
                    p("M30,76 L70,76"),
                ),
                listOf(
                    p("M26,38 L33,56"),
                    p("M20,26 C20,23 22,22 24,22"),
                ),
                listOf(),
            ),
            Pc.K to Art(
                listOf(
                    p("M46,4 L54,4 L54,10 L60,10 L60,17 L54,17 L54,24 L46,24 L46,17 L40,17 L40,10 L46,10 Z"),
                    p("M50,24 C66,24 80,34 80,50 C80,58 73,62 68,64 L68,70 L32,70 L32,64 C27,62 20,58 20,50 C20,34 34,24 50,24 Z"),
                    p("M23,87 L77,87 Q79,87 79,84 L79,79 Q79,73 72,72 L28,72 Q21,73 21,79 L21,84 Q21,87 23,87 Z"),
                    p("M30,64 L70,64 L70,72 L30,72 Z"),
                ),
                listOf(
                    p("M50,30 L50,62"),
                    p("M31,64 L69,64"),
                ),
                listOf(
                    p("M28,46 C30,38 36,33 43,31"),
                ),
                listOf(),
            ),
        )
    }

    private val WHITE_TOP = Color(0xFFFFFFFF)
    private val WHITE_BOTTOM = Color(0xFFD6D6DA)
    private val WHITE_LINE = Color(0xFF4B4B52)
    private val WHITE_DETAIL = Color(0xFF7D7D86)
    private val BLACK_TOP = Color(0xFF64646B)
    private val BLACK_BOTTOM = Color(0xFF26262B)
    private val BLACK_LINE = Color(0xFF0C0C0E)
    private val BLACK_DETAIL = Color(0xFF9A9AA4)

    /** Draws [piece] (see [Pc]) into the square whose top left corner is [topLeft] and whose side is [size] pixels. */
    fun DrawScope.drawPiece(piece: Int, topLeft: Offset, size: Float, alpha: Float = 1f) {
        val art = arts[Pc.type(piece)] ?: return
        val white = Pc.isWhite(piece)
        val top = (if (white) WHITE_TOP else BLACK_TOP).copy(alpha = alpha)
        val bottom = (if (white) WHITE_BOTTOM else BLACK_BOTTOM).copy(alpha = alpha)
        val line = (if (white) WHITE_LINE else BLACK_LINE).copy(alpha = alpha)
        val detail = (if (white) WHITE_DETAIL else BLACK_DETAIL).copy(alpha = alpha)
        val shine = Color.White.copy(alpha = (if (white) 0.9f else 0.30f) * alpha)
        val brush = Brush.linearGradient(listOf(top, bottom), start = Offset(20f, 10f), end = Offset(80f, 90f))
        val k = size / 100f
        withTransform({
            translate(topLeft.x, topLeft.y)
            scale(k, k, Offset.Zero)
        }) {
            drawOval(Color.Black.copy(alpha = 0.28f * alpha), Offset(20f, 86f), Size(60f, 8f))
            for (b in art.body) drawPath(b, line, style = Stroke(width = 4.6f, join = StrokeJoin.Round))
            for (b in art.body) drawPath(b, brush)
            for (d in art.details) drawPath(d, detail, style = Stroke(width = 2f, cap = StrokeCap.Round))
            for (s in art.shines) drawPath(s, shine, style = Stroke(width = 2.6f, cap = StrokeCap.Round))
            for ((x, y, r) in art.dots) drawCircle(if (white) line else Color(0xFFD8D8E0).copy(alpha = alpha), r, Offset(x, y))
        }
    }
}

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
                    p("M37,31 a13,13 0 1,0 26,0 a13,13 0 1,0 -26,0 Z"),
                    p("M42,42 L58,42 C58,50 62,55 66,62 C67,65 67,68 66,71 L34,71 C33,68 33,65 34,62 C38,55 42,50 42,42 Z"),
                    p("M25,87 L75,87 L75,79 C75,73 69,71 65,71 L35,71 C31,71 25,73 25,79 Z"),
                ),
                listOf(
                    p("M36,73 L64,73"),
                ),
                listOf(
                    p("M42,26 C43,22 47,20 51,21"),
                ),
                listOf(),
            ),
            Pc.R to Art(
                listOf(
                    p("M29,15 L40,15 L40,23 L45,23 L45,15 L55,15 L55,23 L60,23 L60,15 L71,15 L71,34 L65,40 L64,65 L72,71 L72,79 L28,79 L28,71 L36,65 L35,40 L29,34 Z"),
                    p("M23,88 L77,88 L77,79 L23,79 Z"),
                ),
                listOf(
                    p("M29,34 L71,34"),
                    p("M35,40 L65,40"),
                    p("M36,65 L64,65"),
                ),
                listOf(
                    p("M33,19 L33,31"),
                    p("M39,45 L39,62"),
                ),
                listOf(),
            ),
            Pc.B to Art(
                listOf(
                    p("M50,12 C61,21 66,31 63,41 C62,47 58,51 55,55 L55,59 L45,59 L45,55 C42,51 38,47 37,41 C34,31 39,21 50,12 Z"),
                    p("M45,11 a5,5 0 1,0 10,0 a5,5 0 1,0 -10,0 Z"),
                    p("M35,59 L65,59 L67,66 L33,66 Z"),
                    p("M39,66 L61,66 C61,72 65,76 71,80 L71,88 L29,88 L29,80 C35,76 39,72 39,66 Z"),
                ),
                listOf(
                    p("M50,22 L50,36"),
                    p("M43,29 L57,29"),
                ),
                listOf(
                    p("M43,28 C42,23 45,19 48,17"),
                ),
                listOf(),
            ),
            Pc.N to Art(
                listOf(
                    p("M29,88 C27,75 30,65 37,57 C31,57 26,60 21,63 C19,58 22,51 27,45 C30,41 31,36 31,30 C32,26 35,24 38,23 L41,14 L47,21 C51,20 56,21 61,23 C73,29 79,44 77,62 C76,72 74,80 75,88 Z"),
                ),
                listOf(
                    p("M27,52 C33,50 38,46 40,41"),
                    p("M50,26 C56,30 60,36 61,44"),
                ),
                listOf(
                    p("M56,27 C65,31 70,40 70,50"),
                ),
                listOf(Triple(45f, 34f, 3f)),
            ),
            Pc.Q to Art(
                listOf(
                    p("M21,30 L33,61 L37,32 L50,59 L63,32 L67,61 L79,30 L75,73 L25,73 Z"),
                    p("M16,26 a5.5,5.5 0 1,0 11,0 a5.5,5.5 0 1,0 -11,0 Z"),
                    p("M30,19 a5.5,5.5 0 1,0 11,0 a5.5,5.5 0 1,0 -11,0 Z"),
                    p("M44.5,15 a5.5,5.5 0 1,0 11,0 a5.5,5.5 0 1,0 -11,0 Z"),
                    p("M59,19 a5.5,5.5 0 1,0 11,0 a5.5,5.5 0 1,0 -11,0 Z"),
                    p("M73,26 a5.5,5.5 0 1,0 11,0 a5.5,5.5 0 1,0 -11,0 Z"),
                    p("M23,88 L77,88 L77,80 C77,75 71,73 67,73 L33,73 C29,73 23,75 23,80 Z"),
                ),
                listOf(
                    p("M29,66 L71,66"),
                ),
                listOf(
                    p("M24,36 L32,56"),
                    p("M18,24 C18,21 20,20 22,20"),
                ),
                listOf(),
            ),
            Pc.K to Art(
                listOf(
                    p("M45,6 L55,6 L55,12 L61,12 L61,20 L55,20 L55,27 L45,27 L45,20 L39,20 L39,12 L45,12 Z"),
                    p("M50,27 C63,27 78,37 78,52 C78,60 70,64 65,66 L65,73 L35,73 L35,66 C30,64 22,60 22,52 C22,37 37,27 50,27 Z"),
                    p("M23,88 L77,88 L77,80 C77,75 71,73 67,73 L33,73 C29,73 23,75 23,80 Z"),
                ),
                listOf(
                    p("M50,32 L50,64"),
                    p("M30,66 L70,66"),
                ),
                listOf(
                    p("M30,44 C32,38 37,34 42,32"),
                ),
                listOf(),
            ),
        )
    }

    private val WHITE_TOP = Color(0xFFFFFFFF)
    private val WHITE_BOTTOM = Color(0xFFCDC7B4)
    private val WHITE_LINE = Color(0xFF26262A)
    private val WHITE_DETAIL = Color(0xFF8F8978)
    private val BLACK_TOP = Color(0xFF66666F)
    private val BLACK_BOTTOM = Color(0xFF1B1B1F)
    private val BLACK_LINE = Color(0xFF050507)
    private val BLACK_DETAIL = Color(0xFF8B8B96)

    /** Draws [piece] (see [Pc]) into the square whose top left corner is [topLeft] and whose side is [size] pixels. */
    fun DrawScope.drawPiece(piece: Int, topLeft: Offset, size: Float, alpha: Float = 1f) {
        val art = arts[Pc.type(piece)] ?: return
        val white = Pc.isWhite(piece)
        val top = (if (white) WHITE_TOP else BLACK_TOP).copy(alpha = alpha)
        val bottom = (if (white) WHITE_BOTTOM else BLACK_BOTTOM).copy(alpha = alpha)
        val line = (if (white) WHITE_LINE else BLACK_LINE).copy(alpha = alpha)
        val detail = (if (white) WHITE_DETAIL else BLACK_DETAIL).copy(alpha = alpha)
        val shine = Color.White.copy(alpha = (if (white) 0.7f else 0.28f) * alpha)
        val brush = Brush.linearGradient(listOf(top, bottom), start = Offset(20f, 10f), end = Offset(80f, 90f))
        val k = size / 100f
        withTransform({
            translate(topLeft.x, topLeft.y)
            scale(k, k, Offset.Zero)
        }) {
            drawOval(Color.Black.copy(alpha = 0.28f * alpha), Offset(20f, 86f), Size(60f, 8f))
            for (b in art.body) drawPath(b, line, style = Stroke(width = 6.5f, join = StrokeJoin.Round))
            for (b in art.body) drawPath(b, brush)
            for (d in art.details) drawPath(d, detail, style = Stroke(width = 2f, cap = StrokeCap.Round))
            for (s in art.shines) drawPath(s, shine, style = Stroke(width = 2.6f, cap = StrokeCap.Round))
            for ((x, y, r) in art.dots) drawCircle(if (white) line else Color(0xFFD8D8E0).copy(alpha = alpha), r, Offset(x, y))
        }
    }
}

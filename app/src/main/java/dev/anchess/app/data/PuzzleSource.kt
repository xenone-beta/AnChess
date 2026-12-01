package dev.anchess.app.data

import android.content.Context
import dev.anchess.app.R
import dev.anchess.app.chess.Puzzle

object PuzzleSource {
    private var cache: List<Puzzle>? = null

    fun all(context: Context): List<Puzzle> {
        cache?.let { return it }
        val text = context.resources.openRawResource(R.raw.puzzles).bufferedReader().use { it.readText() }
        return Puzzle.parseAll(text).also { cache = it }
    }
}

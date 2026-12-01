package dev.anchess.app.chess

class Opening(val name: String, val ru: String, val moves: List<String>) {
    val line: String get() = moves.mapIndexed { i, m -> if (i % 2 == 0) "${i / 2 + 1}. $m" else m }.joinToString(" ")
}

/** A small library of common openings, used to name the opening in a game and to browse lines. */
object Openings {

    private fun o(name: String, ru: String, moves: String) = Opening(name, ru, moves.split(" "))

    val ALL: List<Opening> = listOf(
        o("King's Pawn Game", "Королевская пешка", "e4"),
        o("Open Game", "Открытая партия", "e4 e5"),
        o("Italian Game", "Итальянская партия", "e4 e5 Nf3 Nc6 Bc4"),
        o("Giuoco Piano", "Джуоко пьяно", "e4 e5 Nf3 Nc6 Bc4 Bc5"),
        o("Evans Gambit", "Гамбит Эванса", "e4 e5 Nf3 Nc6 Bc4 Bc5 b4"),
        o("Two Knights Defense", "Защита двух коней", "e4 e5 Nf3 Nc6 Bc4 Nf6"),
        o("Ruy Lopez", "Испанская партия", "e4 e5 Nf3 Nc6 Bb5"),
        o("Ruy Lopez: Morphy Defense", "Испанская: защита Морфи", "e4 e5 Nf3 Nc6 Bb5 a6"),
        o("Ruy Lopez: Berlin Defense", "Испанская: Берлинская защита", "e4 e5 Nf3 Nc6 Bb5 Nf6"),
        o("Scotch Game", "Шотландская партия", "e4 e5 Nf3 Nc6 d4"),
        o("Four Knights Game", "Партия четырёх коней", "e4 e5 Nf3 Nc6 Nc3 Nf6"),
        o("Petrov's Defense", "Защита Петрова", "e4 e5 Nf3 Nf6"),
        o("Philidor Defense", "Защита Филидора", "e4 e5 Nf3 d6"),
        o("King's Gambit", "Королевский гамбит", "e4 e5 f4"),
        o("Vienna Game", "Венская партия", "e4 e5 Nc3"),
        o("Bishop's Opening", "Слоновая партия", "e4 e5 Bc4"),
        o("Sicilian Defense", "Сицилианская защита", "e4 c5"),
        o("Sicilian: Najdorf", "Сицилианская: Найдорф", "e4 c5 Nf3 d6 d4 cxd4 Nxd4 Nf6 Nc3 a6"),
        o("Sicilian: Dragon", "Сицилианская: Дракон", "e4 c5 Nf3 d6 d4 cxd4 Nxd4 Nf6 Nc3 g6"),
        o("Sicilian: Sveshnikov", "Сицилианская: Свешников", "e4 c5 Nf3 Nc6 d4 cxd4 Nxd4 Nf6 Nc3 e5"),
        o("Sicilian: Alapin", "Сицилианская: Алапин", "e4 c5 c3"),
        o("French Defense", "Французская защита", "e4 e6"),
        o("French: Advance", "Французская: вариант с e5", "e4 e6 d4 d5 e5"),
        o("French: Winawer", "Французская: Винавер", "e4 e6 d4 d5 Nc3 Bb4"),
        o("Caro-Kann Defense", "Защита Каро-Канн", "e4 c6"),
        o("Caro-Kann: Advance", "Каро-Канн: вариант с e5", "e4 c6 d4 d5 e5"),
        o("Scandinavian Defense", "Скандинавская защита", "e4 d5"),
        o("Pirc Defense", "Защита Пирца", "e4 d6 d4 Nf6 Nc3 g6"),
        o("Alekhine's Defense", "Защита Алёхина", "e4 Nf6"),
        o("Modern Defense", "Современная защита", "e4 g6"),
        o("Queen's Pawn Game", "Ферзевая пешка", "d4"),
        o("Queen's Gambit", "Ферзевый гамбит", "d4 d5 c4"),
        o("Queen's Gambit Accepted", "Принятый ферзевый гамбит", "d4 d5 c4 dxc4"),
        o("Queen's Gambit Declined", "Отказанный ферзевый гамбит", "d4 d5 c4 e6"),
        o("Slav Defense", "Славянская защита", "d4 d5 c4 c6"),
        o("Nimzo-Indian Defense", "Защита Нимцовича", "d4 Nf6 c4 e6 Nc3 Bb4"),
        o("Queen's Indian Defense", "Ферзевый индийская защита", "d4 Nf6 c4 e6 Nf3 b6"),
        o("King's Indian Defense", "Староиндийская защита", "d4 Nf6 c4 g6 Nc3 Bg7 e4 d6"),
        o("Grünfeld Defense", "Защита Грюнфельда", "d4 Nf6 c4 g6 Nc3 d5"),
        o("London System", "Лондонская система", "d4 d5 Nf3 Nf6 Bf4"),
        o("Catalan Opening", "Каталонское начало", "d4 Nf6 c4 e6 g3"),
        o("Dutch Defense", "Голландская защита", "d4 f5"),
        o("Benoni Defense", "Защита Бенони", "d4 Nf6 c4 c5 d5"),
        o("English Opening", "Английское начало", "c4"),
        o("Réti Opening", "Начало Рети", "Nf3"),
        o("Bird's Opening", "Начало Берда", "f4"),
        o("Larsen's Opening", "Начало Ларсена", "b3"),
    )

    /** The longest known opening that starts the [sans] of a game, or null. */
    fun detect(sans: List<String>): Opening? {
        var best: Opening? = null
        for (o in ALL) {
            if (o.moves.size <= sans.size && o.moves.indices.all { o.moves[it] == sans[it] } && (best == null || o.moves.size >= best.moves.size)) best = o
        }
        return best
    }

    /** How many plies of [sans] are still inside some known line. */
    fun bookDepth(sans: List<String>): Int {
        var n = 0
        while (n < sans.size && ALL.any { it.moves.size > n && it.moves.subList(0, n + 1) == sans.subList(0, n + 1) }) n++
        return n
    }
}

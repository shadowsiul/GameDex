package com.gamedex.learnset.data

import android.content.Context
import android.database.Cursor
import java.text.Normalizer

class DexRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db by lazy { DexDatabase(appContext).readable }

    fun games(): List<Game> =
        query("SELECT id, generation, name, sort_order FROM game ORDER BY sort_order", read = ::readGame)

    fun search(rawQuery: String, generation: Int, sort: DexSort): List<PokemonSummary> {
        val key = normalize(rawQuery)
        val generationClause = if (generation == 0) "" else "AND generation = ?"
        val orderBy = when (sort) {
            DexSort.National -> "species_id, id"
            DexSort.Species -> "dex_order, id"
        }
        val args = buildList {
            add(key)
            add(key)
            if (generation != 0) add(generation.toString())
        }
        return query(
            """
            SELECT id, species_id, name, generation, type1, type2
            FROM pokemon
            WHERE is_default = 1
              AND (? = '' OR name_search LIKE '%' || ? || '%')
            $generationClause
            ORDER BY $orderBy
            """.trimIndent(),
            *args.toTypedArray(),
            read = ::readPokemon,
        )
    }

    fun pokemon(id: Int): PokemonSummary? =
        query(
            """
            SELECT id, species_id, name, generation, type1, type2
            FROM pokemon WHERE id = ?
            """.trimIndent(),
            id.toString(),
            read = ::readPokemon,
        ).firstOrNull()

    fun variants(speciesId: Int): List<PokemonSummary> =
        query(
            """
            SELECT id, species_id, name, generation, type1, type2
            FROM pokemon
            WHERE species_id = ?
            ORDER BY dex_order, id
            """.trimIndent(),
            speciesId.toString(),
            read = ::readPokemon,
        )

    fun gamesFor(pokemonId: Int): List<Game> =
        query(
            """
            SELECT g.id, g.generation, g.name, g.sort_order
            FROM game g
            WHERE EXISTS (SELECT 1 FROM learn l WHERE l.pokemon_id = ? AND l.game_id = g.id)
            ORDER BY g.sort_order
            """.trimIndent(),
            pokemonId.toString(),
            read = ::readGame,
        )

    fun learnset(pokemonId: Int, gameId: Int): List<LearnedMove> =
        query(
            """
            SELECT m.name, m.type, l.level
            FROM learn l
            JOIN move m ON m.id = l.move_id
            WHERE l.pokemon_id = ? AND l.game_id = ?
            ORDER BY CASE WHEN l.level = 0 THEN 1 ELSE 0 END, l.level, m.name
            """.trimIndent(),
            pokemonId.toString(),
            gameId.toString(),
        ) { cursor ->
            LearnedMove(
                name = cursor.getString(0),
                type = cursor.getString(1),
                level = cursor.getInt(2),
            )
        }

    /** Runs [sql] and turns each row into an object. */
    private fun <T> query(sql: String, vararg args: String, read: (Cursor) -> T): List<T> =
        db.rawQuery(sql, args).use { cursor ->
            buildList(cursor.count) {
                while (cursor.moveToNext()) add(read(cursor))
            }
        }

    private fun readGame(cursor: Cursor) = Game(
        id = cursor.getInt(0),
        generation = cursor.getInt(1),
        name = cursor.getString(2),
        sortOrder = cursor.getInt(3),
    )

    private fun readPokemon(cursor: Cursor) = PokemonSummary(
        id = cursor.getInt(0),
        speciesId = cursor.getInt(1),
        name = cursor.getString(2),
        generation = cursor.getInt(3),
        type1 = cursor.getString(4),
        type2 = cursor.getString(5)?.takeIf { it.isNotEmpty() },
    )

    companion object {
        fun normalize(raw: String): String {
            val decomposed = Normalizer.normalize(raw, Normalizer.Form.NFKD)
            return buildString {
                for (char in decomposed) {
                    if (char.code in 0x0300..0x036F) continue
                    if (char.isLetterOrDigit()) append(char.lowercaseChar())
                }
            }
        }
    }
}

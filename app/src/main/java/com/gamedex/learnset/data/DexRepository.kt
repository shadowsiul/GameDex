package com.gamedex.learnset.data

import android.content.Context
import java.text.Normalizer

class DexRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db by lazy { DexDatabase(appContext).readable }

    fun games(): List<Game> {
        val games = mutableListOf<Game>()
        db.rawQuery(
            "SELECT id, generation, name, sort_order FROM game ORDER BY sort_order",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                games += Game(
                    id = cursor.getInt(0),
                    generation = cursor.getInt(1),
                    name = cursor.getString(2),
                    sortOrder = cursor.getInt(3),
                )
            }
        }
        return games
    }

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
        val results = mutableListOf<PokemonSummary>()
        db.rawQuery(
            """
            SELECT id, species_id, name, generation, type1, type2
            FROM pokemon
            WHERE is_default = 1
              AND (? = '' OR name_search LIKE '%' || ? || '%')
            $generationClause
            ORDER BY $orderBy
            """.trimIndent(),
            args.toTypedArray(),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                results += readPokemon(cursor)
            }
        }
        return results
    }

    fun pokemon(id: Int): PokemonSummary? {
        db.rawQuery(
            """
            SELECT id, species_id, name, generation, type1, type2
            FROM pokemon WHERE id = ?
            """.trimIndent(),
            arrayOf(id.toString()),
        ).use { cursor ->
            return if (cursor.moveToFirst()) readPokemon(cursor) else null
        }
    }

    fun variants(speciesId: Int): List<PokemonSummary> {
        val forms = mutableListOf<PokemonSummary>()
        db.rawQuery(
            """
            SELECT id, species_id, name, generation, type1, type2
            FROM pokemon
            WHERE species_id = ?
            ORDER BY dex_order, id
            """.trimIndent(),
            arrayOf(speciesId.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                forms += readPokemon(cursor)
            }
        }
        return forms
    }

    fun gamesFor(pokemonId: Int): List<Game> {
        val games = mutableListOf<Game>()
        db.rawQuery(
            """
            SELECT DISTINCT g.id, g.generation, g.name, g.sort_order
            FROM game g
            JOIN learn l ON l.game_id = g.id
            WHERE l.pokemon_id = ?
            ORDER BY g.sort_order
            """.trimIndent(),
            arrayOf(pokemonId.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                games += Game(
                    id = cursor.getInt(0),
                    generation = cursor.getInt(1),
                    name = cursor.getString(2),
                    sortOrder = cursor.getInt(3),
                )
            }
        }
        return games
    }

    fun learnset(pokemonId: Int, gameId: Int): List<LearnedMove> {
        val moves = mutableListOf<LearnedMove>()
        db.rawQuery(
            """
            SELECT m.name, m.type, l.level
            FROM learn l
            JOIN move m ON m.id = l.move_id
            WHERE l.pokemon_id = ? AND l.game_id = ?
            ORDER BY CASE WHEN l.level = 0 THEN 1 ELSE 0 END, l.level, m.name
            """.trimIndent(),
            arrayOf(pokemonId.toString(), gameId.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                moves += LearnedMove(
                    name = cursor.getString(0),
                    type = cursor.getString(1),
                    level = cursor.getInt(2),
                )
            }
        }
        return moves
    }

    private fun readPokemon(cursor: android.database.Cursor): PokemonSummary {
        return PokemonSummary(
            id = cursor.getInt(0),
            speciesId = cursor.getInt(1),
            name = cursor.getString(2),
            generation = cursor.getInt(3),
            type1 = cursor.getString(4),
            type2 = cursor.getString(5)?.takeIf { it.isNotEmpty() },
        )
    }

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

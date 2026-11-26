"""Build the GameDex learnset database from PokéAPI CSV dumps.

Put the PokéAPI CSVs in tools/data, then run:  py -3 tools/build_db.py

Source files (https://github.com/PokeAPI/pokeapi/tree/master/data/v2/csv):
  pokemon.csv, pokemon_species.csv, pokemon_species_names.csv,
  pokemon_types.csv, types.csv, type_names.csv, moves.csv, move_names.csv,
  pokemon_moves.csv, version_groups.csv, pokemon_forms.csv, pokemon_form_names.csv
"""

from __future__ import annotations

import csv
import re
import sqlite3
import unicodedata
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / "tools" / "data"
OUT = ROOT / "app" / "src" / "main" / "assets" / "gamedex.db"

# version_group_id, generation, display name. Spin-offs and duplicate dumps
# (Colosseum, XD, Japanese Gen I, DLC groups with no level-up rows) are omitted.
GAMES = [
    (1, 1, "Red & Blue"),
    (2, 1, "Yellow"),
    (3, 2, "Gold & Silver"),
    (4, 2, "Crystal"),
    (5, 3, "Ruby & Sapphire"),
    (6, 3, "Emerald"),
    (7, 3, "FireRed & LeafGreen"),
    (8, 4, "Diamond & Pearl"),
    (9, 4, "Platinum"),
    (10, 4, "HeartGold & SoulSilver"),
    (11, 5, "Black & White"),
    (14, 5, "Black 2 & White 2"),
    (15, 6, "X & Y"),
    (16, 6, "Omega Ruby & Alpha Sapphire"),
    (17, 7, "Sun & Moon"),
    (18, 7, "Ultra Sun & Ultra Moon"),
    (19, 7, "Let's Go, Pikachu & Eevee"),
    (20, 8, "Sword & Shield"),
    (23, 8, "Brilliant Diamond & Shining Pearl"),
    (24, 8, "Legends: Arceus"),
    (25, 9, "Scarlet & Violet"),
]

GAME_IDS = {game_id for game_id, _, _ in GAMES}
EN = "9"


def read_csv(name: str):
    with (DATA / name).open(encoding="utf-8", newline="") as handle:
        yield from csv.DictReader(handle)


def to_int(value: str | None, fallback: int = 0) -> int:
    if value is None or value == "":
        return fallback
    return int(value)


def search_key(name: str) -> str:
    decomposed = unicodedata.normalize("NFKD", name)
    stripped = "".join(ch for ch in decomposed if not unicodedata.combining(ch))
    return re.sub(r"[^a-z0-9]+", "", stripped.lower())


def main() -> None:
    version_generation = {
        to_int(row["id"]): to_int(row["generation_id"])
        for row in read_csv("version_groups.csv")
    }

    species_name: dict[int, str] = {}
    species_generation: dict[int, int] = {}
    species_order: dict[int, int] = {}
    for row in read_csv("pokemon_species.csv"):
        species_id = to_int(row["id"])
        species_generation[species_id] = to_int(row["generation_id"])
        species_order[species_id] = to_int(row["order"], species_id)
    for row in read_csv("pokemon_species_names.csv"):
        if row["local_language_id"] == EN:
            species_name[to_int(row["pokemon_species_id"])] = row["name"]

    type_name = {
        to_int(row["type_id"]): row["name"]
        for row in read_csv("type_names.csv")
        if row["local_language_id"] == EN
    }
    pokemon_types: dict[int, dict[int, str]] = defaultdict(dict)
    for row in read_csv("pokemon_types.csv"):
        pokemon_types[to_int(row["pokemon_id"])][to_int(row["slot"])] = type_name[
            to_int(row["type_id"])
        ]

    move_type = {
        to_int(row["id"]): type_name.get(to_int(row["type_id"]), "Normal")
        for row in read_csv("moves.csv")
    }
    move_name: dict[int, str] = {}
    for row in read_csv("move_names.csv"):
        if row["local_language_id"] == EN:
            move_name[to_int(row["move_id"])] = row["name"]

    form_names_en = {
        to_int(row["pokemon_form_id"]): row["pokemon_name"]
        for row in read_csv("pokemon_form_names.csv")
        if row["local_language_id"] == EN and row["pokemon_name"]
    }
    forms_by_pokemon: dict[int, list[dict[str, str]]] = defaultdict(list)
    for row in read_csv("pokemon_forms.csv"):
        forms_by_pokemon[to_int(row["pokemon_id"])].append(row)

    form_display: dict[int, str] = {}
    form_introduced_gen: dict[int, int] = {}
    form_order: dict[int, int] = {}
    for pokemon_id, forms in forms_by_pokemon.items():
        usable = [form for form in forms if form["is_mega"] != "1"]
        chosen = next((form for form in usable if form["is_default"] == "1"), None)
        if chosen is None and usable:
            chosen = usable[0]
        if chosen is None:
            continue
        if form_names_en.get(to_int(chosen["id"])):
            form_display[pokemon_id] = form_names_en[to_int(chosen["id"])]
        form_order[pokemon_id] = to_int(chosen["form_order"], 1)
        introduced = to_int(chosen["introduced_in_version_group_id"])
        if introduced in version_generation:
            form_introduced_gen[pokemon_id] = version_generation[introduced]

    learn: dict[int, set[tuple[int, int, int]]] = defaultdict(set)
    move_ids: set[int] = set()
    for row in read_csv("pokemon_moves.csv"):
        if row["pokemon_move_method_id"] != "1":
            continue
        game_id = to_int(row["version_group_id"])
        if game_id not in GAME_IDS:
            continue
        level_raw = row["level"]
        if level_raw is None or level_raw == "":
            continue
        pokemon_id = to_int(row["pokemon_id"])
        move_id = to_int(row["move_id"])
        learn[pokemon_id].add((game_id, move_id, int(level_raw)))
        move_ids.add(move_id)

    pokemon_rows = list(read_csv("pokemon.csv"))
    default_of_species: dict[int, int] = {}
    for row in pokemon_rows:
        if row["is_default"] == "1":
            default_of_species[to_int(row["species_id"])] = to_int(row["id"])

    def excluded(row: dict[str, str]) -> bool:
        identifier = row["identifier"]
        if identifier.endswith("-gmax") or "-totem" in identifier or "-mega" in identifier:
            return True
        forms = forms_by_pokemon.get(to_int(row["id"]), [])
        if not forms:
            return False
        if all(form["is_mega"] == "1" or form["is_battle_only"] == "1" for form in forms):
            return True
        return False

    def types_of(pokemon_id: int) -> tuple[str, str | None]:
        slots = pokemon_types.get(pokemon_id, {})
        primary = slots.get(1, "Normal")
        return primary, slots.get(2)

    kept: list[dict[str, str]] = []
    for row in pokemon_rows:
        pokemon_id = to_int(row["id"])
        if pokemon_id not in learn or excluded(row):
            continue
        species_id = to_int(row["species_id"])
        if row["is_default"] != "1":
            default_id = default_of_species.get(species_id)
            same_moves = default_id is not None and learn[pokemon_id] == learn.get(default_id)
            same_types = default_id is not None and types_of(pokemon_id) == types_of(default_id)
            if same_moves and same_types:
                continue
        kept.append(row)

    OUT.parent.mkdir(parents=True, exist_ok=True)
    if OUT.exists():
        OUT.unlink()

    connection = sqlite3.connect(OUT)
    connection.execute("PRAGMA journal_mode = DELETE")
    connection.executescript(
        """
        CREATE TABLE pokemon (
          id INTEGER PRIMARY KEY,
          species_id INTEGER NOT NULL,
          name TEXT NOT NULL,
          name_search TEXT NOT NULL,
          generation INTEGER NOT NULL,
          type1 TEXT NOT NULL,
          type2 TEXT,
          dex_order INTEGER NOT NULL,
          is_default INTEGER NOT NULL
        );
        CREATE TABLE game (
          id INTEGER PRIMARY KEY,
          generation INTEGER NOT NULL,
          name TEXT NOT NULL,
          sort_order INTEGER NOT NULL
        );
        CREATE TABLE move (
          id INTEGER PRIMARY KEY,
          name TEXT NOT NULL,
          name_search TEXT NOT NULL,
          type TEXT NOT NULL
        );
        CREATE TABLE learn (
          pokemon_id INTEGER NOT NULL,
          game_id INTEGER NOT NULL,
          move_id INTEGER NOT NULL,
          level INTEGER NOT NULL,
          PRIMARY KEY (pokemon_id, game_id, move_id, level)
        );
        """
    )

    connection.executemany(
        "INSERT INTO game (id, generation, name, sort_order) VALUES (?, ?, ?, ?)",
        [(game_id, generation, name, index) for index, (game_id, generation, name) in enumerate(GAMES)],
    )

    pokemon_insert = []
    for row in kept:
        pokemon_id = to_int(row["id"])
        species_id = to_int(row["species_id"])
        if row["is_default"] == "1":
            name = species_name.get(species_id) or form_display.get(pokemon_id) or row["identifier"]
            generation = species_generation[species_id]
            order_bias = 0
        else:
            name = form_display.get(pokemon_id) or row["identifier"]
            generation = form_introduced_gen.get(pokemon_id, species_generation[species_id])
            order_bias = form_order.get(pokemon_id, 1)
        primary, secondary = types_of(pokemon_id)
        dex_order = species_order.get(species_id, species_id) * 100 + order_bias
        is_default = 1 if row["is_default"] == "1" else 0
        pokemon_insert.append(
            (
                pokemon_id,
                species_id,
                name,
                search_key(name),
                generation,
                primary,
                secondary,
                dex_order,
                is_default,
            )
        )

    search_by_species: dict[int, str] = defaultdict(str)
    for record in pokemon_insert:
        search_by_species[record[1]] += record[3]
    pokemon_insert = [
        record[:3] + (search_by_species[record[1]],) + record[4:]
        if record[8] == 1
        else record
        for record in pokemon_insert
    ]
    connection.executemany(
        """
        INSERT INTO pokemon (
          id, species_id, name, name_search, generation, type1, type2, dex_order, is_default
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
        """,
        pokemon_insert,
    )

    kept_ids = {to_int(row["id"]) for row in kept}
    connection.executemany(
        "INSERT INTO move (id, name, name_search, type) VALUES (?, ?, ?, ?)",
        [
            (
                move_id,
                move_name.get(move_id, f"Move {move_id}"),
                search_key(move_name.get(move_id, "")),
                move_type.get(move_id, "Normal"),
            )
            for move_id in sorted(move_ids)
        ],
    )
    connection.executemany(
        "INSERT INTO learn (pokemon_id, game_id, move_id, level) VALUES (?, ?, ?, ?)",
        [
            (pokemon_id, game_id, move_id, level)
            for pokemon_id, rows in learn.items()
            if pokemon_id in kept_ids
            for game_id, move_id, level in rows
        ],
    )
    connection.executescript(
        """
        CREATE INDEX idx_pokemon_search ON pokemon (name_search);
        CREATE INDEX idx_pokemon_generation ON pokemon (generation, dex_order);
        CREATE INDEX idx_learn_pokemon_game ON learn (pokemon_id, game_id, level);
        """
    )
    connection.execute("PRAGMA user_version = 1")
    connection.commit()
    connection.execute("VACUUM")

    bulbasaur = connection.execute(
        """
        SELECT m.name, l.level FROM learn l
        JOIN move m ON m.id = l.move_id
        WHERE l.pokemon_id = 1 AND l.game_id = 1
        ORDER BY l.level, m.name
        """
    ).fetchall()
    expected = [
        ("Growl", 1),
        ("Tackle", 1),
        ("Leech Seed", 7),
        ("Vine Whip", 13),
    ]
    for pair in expected:
        if pair not in bulbasaur:
            raise SystemExit(f"Sanity check failed, missing {pair} in {bulbasaur}")

    pokemon_count = connection.execute("SELECT COUNT(*) FROM pokemon").fetchone()[0]
    learn_count = connection.execute("SELECT COUNT(*) FROM learn").fetchone()[0]
    connection.close()
    print(f"pokemon {pokemon_count}")
    print(f"learn rows {learn_count}")
    print(f"wrote {OUT} ({OUT.stat().st_size} bytes)")


if __name__ == "__main__":
    main()

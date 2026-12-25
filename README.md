# GameDex

An Android app that shows which moves each Pokémon learns by leveling up, in every main-series game from
Red & Blue to Scarlet & Violet.

## Compatibility

Android 8 and newer.

## Tested on

- OnePlus 8T
- Samsung Galaxy S20+

## Features

- Look up 1,025 Pokémon, plus their other forms
- Compare level-up moves across 21 games and paired versions, including Let's Go and Legends: Arceus
- See the level and type of each move, and which ones are learned on evolution
- Search Pokémon by name, and filter a Pokémon's moves
- Show only the Pokémon introduced in one generation
- Sort by National Dex number or species family
- Moves are stored in the app, so they work offline. Pictures need internet the first time

Moves from TMs, breeding and tutors aren't included.

## Install

Download the APK from [Releases](https://github.com/shadowsiul/GameDex/releases/latest) and open it on your phone.

## Updates

The app looks for a new version once a day. You can also tap **⋮**, then **Check for updates**.

To publish one, change `versionName` in `app/build.gradle.kts` and push to `main`. GitHub builds it and
posts the release. The commit message becomes the release notes.

## Building

Open the folder in Android Studio and press Run.

The move data is in `app/src/main/assets/gamedex.db`. To rebuild it, put the PokéAPI CSV files in
`tools/data` and run `py -3 tools/build_db.py`. If the data changes, raise `DB_VERSION` in `DexDatabase.kt`
so installed copies pick it up.

## Credits

Move data and pictures come from [PokéAPI](https://pokeapi.co). GameDex is fan-made and not affiliated with
Nintendo, Game Freak, or Creatures.

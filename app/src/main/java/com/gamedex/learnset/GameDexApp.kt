package com.gamedex.learnset

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory

class GameDexApp : Application(), ImageLoaderFactory {
    /**
     * The sprite host asks for a fresh check every five minutes, but sprites don't change.
     * Ignoring that lets saved images load straight from the phone, with no network use.
     */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .respectCacheHeaders(false)
            .crossfade(true)
            .build()
}

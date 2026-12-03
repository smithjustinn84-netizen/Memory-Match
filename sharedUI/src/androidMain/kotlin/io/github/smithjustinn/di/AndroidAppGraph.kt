package io.github.smithjustinn.di

import android.content.Context
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.createGraphFactory
import io.github.smithjustinn.services.ActivityProvider

/**
 * Android-specific concrete dependency graph.
 * The core, data and Android binding containers are contributed to AppScope, so Metro merges them in.
 * The current Activity reaches services through [ActivityProvider], not through the graph.
 */
@DependencyGraph(AppScope::class)
interface AndroidAppGraph : AppGraph {
    val activityProvider: ActivityProvider

    /** Takes the application [Context] as a runtime input for the Android providers. */
    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides context: Context,
        ): AndroidAppGraph
    }
}

/**
 * Creates the Android dependency graph using Metro's compile-time graph factory.
 */
fun createAndroidGraph(application: android.app.Application): AppGraph =
    createGraphFactory<AndroidAppGraph.Factory>().create(context = application)

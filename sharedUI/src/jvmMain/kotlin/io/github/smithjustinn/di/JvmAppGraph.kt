package io.github.smithjustinn.di

import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.createGraphFactory

/**
 * JVM/Desktop-specific concrete dependency graph.
 * The core, data and JVM binding containers are contributed to AppScope, so Metro merges them in.
 */
@DependencyGraph(AppScope::class)
interface JvmAppGraph : AppGraph {
    @DependencyGraph.Factory
    interface Factory {
        fun create(): JvmAppGraph
    }
}

/**
 * Creates the JVM/Desktop dependency graph using Metro's compile-time graph factory.
 */
fun createJvmGraph(): AppGraph = createGraphFactory<JvmAppGraph.Factory>().create()

package io.github.smithjustinn.di

import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.createGraph

/**
 * iOS-specific concrete dependency graph.
 * The core, data and iOS binding containers are contributed to AppScope, so Metro merges them in.
 */
@DependencyGraph(AppScope::class)
interface IosAppGraph : AppGraph

/**
 * Creates the iOS dependency graph using Metro's compile-time graph creator.
 * The graph takes no runtime inputs, so no @DependencyGraph.Factory is needed.
 */
fun createIosGraph(): AppGraph = createGraph<IosAppGraph>()

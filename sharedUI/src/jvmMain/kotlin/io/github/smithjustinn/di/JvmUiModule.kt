package io.github.smithjustinn.di

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.github.smithjustinn.data.local.AppDatabase
import io.github.smithjustinn.domain.services.AdService
import io.github.smithjustinn.services.AudioService
import io.github.smithjustinn.services.DesktopAdService
import io.github.smithjustinn.services.HapticsService
import io.github.smithjustinn.services.JvmAudioServiceImpl
import io.github.smithjustinn.services.JvmHapticsServiceImpl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File

/**
 * JVM/Desktop-specific providers for the development-only desktop harness.
 */
@BindingContainer
@ContributesTo(AppScope::class)
object JvmUiModule {
    @SingleIn(AppScope::class)
    @Provides
    fun provideApplicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    @SingleIn(AppScope::class)
    @Provides
    fun provideHapticsService(): HapticsService = JvmHapticsServiceImpl()

    @SingleIn(AppScope::class)
    @Provides
    fun provideAudioService(): AudioService = JvmAudioServiceImpl()

    @SingleIn(AppScope::class)
    @Provides
    fun provideAdService(): AdService = DesktopAdService()

    @SingleIn(AppScope::class)
    @Provides
    fun provideAppDatabase(): AppDatabase {
        val dbFile = File(System.getProperty("user.home"), ".memory_match.db")
        return Room
            .databaseBuilder<AppDatabase>(
                name = dbFile.absolutePath,
            ).setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            // Desktop is a development-only harness; drop and recreate on schema changes.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }
}

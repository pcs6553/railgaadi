package com.example.railtrackindia.di

import android.content.Context
import androidx.room.Room
import com.example.railtrackindia.data.local.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "railtrack_database"
        )
        .fallbackToDestructiveMigration()
        .build()
    }

    @Provides
    fun provideTrainStatusDao(database: AppDatabase): TrainStatusDao = database.trainStatusDao()

    @Provides
    fun provideStationDao(database: AppDatabase): StationDao = database.stationDao()

    @Provides
    fun provideTrainDao(database: AppDatabase): TrainDao = database.trainDao()

    @Provides
    fun provideRecentSearchDao(database: AppDatabase): RecentSearchDao = database.recentSearchDao()

    @Provides
    fun provideRouteGeometryDao(database: AppDatabase): RouteGeometryDao = database.routeGeometryDao()

    @Provides
    fun provideAppPreferencesDao(database: AppDatabase): AppPreferencesDao = database.appPreferencesDao()
}

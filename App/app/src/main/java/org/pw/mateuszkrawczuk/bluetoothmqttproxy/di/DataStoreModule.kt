package org.pw.mateuszkrawczuk.bluetoothmqttproxy.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.data.MqttConfigDataStore
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataStoreModule {

    @Provides
    @Singleton
    fun provideMqttConfigDataStore(@ApplicationContext context: Context): MqttConfigDataStore {
        return MqttConfigDataStore(context)
    }
}

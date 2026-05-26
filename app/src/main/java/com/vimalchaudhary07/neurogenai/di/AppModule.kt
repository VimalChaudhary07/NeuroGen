package com.vimalchaudhary07.neurogenai.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.vimalchaudhary07.neurogenai.interfaces.IAuthViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IChatViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IModelSetupViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IWearableViewModel
import com.vimalchaudhary07.neurogenai.viewmodel.AuthViewModel
import com.vimalchaudhary07.neurogenai.viewmodel.ChatViewModel
import com.vimalchaudhary07.neurogenai.viewmodel.ModelSetupViewModel
import com.vimalchaudhary07.neurogenai.viewmodel.WearableViewModel
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppBindingsModule {
    @Binds
    abstract fun bindAuthViewModel(viewModel: AuthViewModel): IAuthViewModel

    @Binds
    abstract fun bindChatViewModel(viewModel: ChatViewModel): IChatViewModel

    @Binds
    abstract fun bindModelSetupViewModel(viewModel: ModelSetupViewModel): IModelSetupViewModel

    @Binds
    abstract fun bindWearableViewModel(viewModel: WearableViewModel): IWearableViewModel
}

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create {
            context.preferencesDataStoreFile("neurogen_secure_preferences")
        }
    }
}

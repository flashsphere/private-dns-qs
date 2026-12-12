package com.flashsphere.privatednsqs.hilt

import android.content.Context
import coil3.ImageLoader
import coil3.request.CachePolicy
import coil3.svg.SvgDecoder
import com.flashsphere.privatednsqs.shortcut.ShortcutIdBuilder
import com.flashsphere.privatednsqs.shortcut.ShortcutIdBuilderImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

@Module
@InstallIn(SingletonComponent::class)
internal object ApplicationModule {
    @OptIn(ExperimentalSerializationApi::class)
    @Provides
    fun provideJson(): Json {
        return Json {
            ignoreUnknownKeys = true
            exceptionsWithDebugInfo = true
            encodeDefaults = true
        }
    }

    @Provides
    fun provideImageLoader(
        @ApplicationContext context: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): ImageLoader {
        return ImageLoader.Builder(context)
            .components { add(SvgDecoder.Factory()) }
            .diskCachePolicy(CachePolicy.DISABLED)
            .fetcherCoroutineContext(ioDispatcher)
            .decoderCoroutineContext(ioDispatcher)
            .build()
    }

    @Provides
    fun provideShortcutIdBuilder(): ShortcutIdBuilder {
        return ShortcutIdBuilderImpl()
    }
}

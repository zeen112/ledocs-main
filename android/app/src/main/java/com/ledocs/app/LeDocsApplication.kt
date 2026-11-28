package com.ledocs.app

import android.app.Application
import android.content.ComponentCallbacks2
import com.ledocs.app.engine.Engine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async

class LeDocsApplication : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** The engine, loaded once per process on a background thread and shared by the activities. */
    val engine: Deferred<Result<Engine>> by lazy { scope.async { runCatching { Engine.open() } } }

    override fun onCreate() {
        CrashReporter.install(this)
        instanceRef = this
        java.util.Locale.setDefault(java.util.Locale.forLanguageTag("id-ID")) // LeDocs: format tanggal dan angka Bahasa Indonesia
        super.onCreate()
        initText(this)
    }

    companion object {
        @Volatile private var instanceRef: LeDocsApplication? = null
        fun instance(): LeDocsApplication = instanceRef ?: throw IllegalStateException("LeDocsApplication not initialized")
        fun instanceOrNull(): LeDocsApplication? = instanceRef
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN && engine.isCompleted) {
            engine.getCompleted().getOrNull()?.trimMemory()
        }
    }
}

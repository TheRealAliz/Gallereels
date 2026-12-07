package com.tamadon.gallereels

import android.app.Application
import android.content.Context
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import coil.memory.MemoryCache
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GallereelsApp : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        installCrashHandler()
    }

    /**
     * کش تصاویر Coil به‌طور پیش‌فرض ۲۵٪ حافظهٔ برنامه را می‌گیرد. روی گوشی‌های
     * کم‌حافظه همین کش به‌همراه دیکودر ویدیو heap را پر می‌کرد؛ ۱۰٪ کافی است.
     */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .components {
                // استخراج فریم ویدیو برای کاور؛ بدون این، کاور ویدیوها خالی می‌ماند.
                add(VideoFrameDecoder.Factory())
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.10)
                    .build()
            }
            .build()

    /**
     * آخرین خطای مدیریت‌نشده را در فایل ذخیره می‌کند تا در اجرای بعدی
     * بتوان آن را دید و برای بررسی ارسال کرد.
     */
    private fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { writeCrash(this, thread, throwable) }
            if (previous != null) {
                previous.uncaughtException(thread, throwable)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
    }

    companion object {
        private const val FILE_NAME = "last_crash.txt"
        private const val MAX_CHARS = 16_000

        fun readCrash(context: Context): String? {
            val file = File(context.filesDir, FILE_NAME)
            return runCatching {
                if (file.exists()) file.readText().takeIf { it.isNotBlank() } else null
            }.getOrNull()
        }

        fun clearCrash(context: Context) {
            runCatching { File(context.filesDir, FILE_NAME).delete() }
        }

        private fun writeCrash(context: Context, thread: Thread, throwable: Throwable) {
            val stack = StringWriter().also { writer ->
                throwable.printStackTrace(PrintWriter(writer))
            }.toString()

            val header = buildString {
                appendLine("زمان: " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))
                appendLine("برنامه: ${context.packageName} ${versionName(context)}")
                appendLine("اندروید: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                appendLine("دستگاه: ${Build.MANUFACTURER} ${Build.MODEL}")
                appendLine("ریسه: ${thread.name}")
                appendLine()
            }

            File(context.filesDir, FILE_NAME).writeText((header + stack).take(MAX_CHARS))
        }

        private fun versionName(context: Context): String = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
        }.getOrDefault("?")
    }
}

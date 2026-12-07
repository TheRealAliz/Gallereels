package com.tamadon.gallereels

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

object MediaPermissions {
    fun required(): Array<String> = when {
        Build.VERSION.SDK_INT >= 34 -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )
        Build.VERSION.SDK_INT >= 33 -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_IMAGES,
        )
        else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    fun hasAccess(context: Context): Boolean =
        required().any {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
}

@Composable
fun Root(vm: AppViewModel) {
    val context = LocalContext.current
    val settings by vm.store.settings.collectAsState()
    val favorites by vm.store.favorites.collectAsState()

    var hasAccess by remember { mutableStateOf(MediaPermissions.hasAccess(context)) }
    var appActive by remember { mutableStateOf(true) }
    var showSettings by rememberSaveable { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasAccess = MediaPermissions.hasAccess(context)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { appActive = false }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        appActive = true
        hasAccess = MediaPermissions.hasAccess(context)
    }

    LaunchedEffect(hasAccess) {
        if (hasAccess) {
            if (!vm.loaded) vm.scan()
        } else {
            launcher.launch(MediaPermissions.required())
        }
    }

    val closeSettings: () -> Unit = {
        showSettings = false
        vm.onSettingsClosed()
    }
    BackHandler(enabled = showSettings, onBack = closeSettings)

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when {
            !hasAccess -> MessageScreen(
                title = "دسترسی به رسانه‌ها لازم است",
                body = "برای نمایش ویدیوها و تصاویر گوشی، برنامه باید اجازه خواندن آن‌ها را داشته باشد.",
                primaryLabel = "اجازه دسترسی",
                onPrimary = { launcher.launch(MediaPermissions.required()) },
                secondaryLabel = "باز کردن تنظیمات برنامه",
                onSecondary = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        )
                    )
                },
            )

            !vm.loaded -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White)
            }

            vm.feed.isEmpty() -> MessageScreen(
                title = "چیزی برای نمایش پیدا نشد",
                body = "با تنظیمات فعلی هیچ ویدیو یا تصویری در فید نیست. نوع محتوا، پوشه‌ها یا فیلترها را در تنظیمات عوض کنید. اگر دسترسی را فقط به چند فایل داده‌اید، از تنظیمات سیستم دسترسی کامل بدهید.",
                primaryLabel = "تنظیمات",
                onPrimary = { showSettings = true },
            )

            else -> key(vm.feedVersion) {
                FeedScreen(
                    items = vm.feed,
                    startIndex = vm.startIndex,
                    settings = settings,
                    favorites = favorites,
                    paused = showSettings || !appActive,
                    muted = vm.muted,
                    onToggleMute = { vm.muted = !vm.muted },
                    onPageSettled = { vm.onPageSettled(it) },
                    onLike = { vm.like(it) },
                    onToggleFavorite = { vm.toggleFavorite(it) },
                    onOpenSettings = { showSettings = true },
                )
            }
        }

        if (showSettings && hasAccess) {
            SettingsScreen(vm = vm, onClose = closeSettings)
        }

        CrashReportDialog(context)
    }
}

@Composable
private fun CrashReportDialog(context: Context) {
    var report by remember { mutableStateOf(GallereelsApp.readCrash(context)) }
    val text = report ?: return

    AlertDialog(
        onDismissRequest = { report = null },
        title = { Text("گزارش خطای قبلی") },
        text = {
            Column(
                Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    "برنامه در اجرای قبلی به‌طور غیرمنتظره بسته شد. متن زیر را برای بررسی ارسال کنید.",
                    fontSize = 14.sp,
                )
                Spacer(Modifier.height(12.dp))
                Text(text, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    runCatching {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Gallereels crash report")
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(send, "ارسال گزارش خطا"))
                    }
                    GallereelsApp.clearCrash(context)
                    report = null
                }
            ) { Text("ارسال گزارش") }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    GallereelsApp.clearCrash(context)
                    report = null
                }
            ) { Text("حذف") }
        },
    )
}

@Composable
private fun MessageScreen(
    title: String,
    body: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, color = Color.White, fontSize = 20.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Text(body, color = Color(0xCCFFFFFF), fontSize = 14.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onPrimary) { Text(primaryLabel) }
        if (secondaryLabel != null && onSecondary != null) {
            TextButton(onClick = onSecondary) { Text(secondaryLabel) }
        }
    }
}

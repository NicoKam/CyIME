package com.kingzcheung.xime.platform

import android.app.ActivityManager
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Process
import androidx.annotation.RequiresApi
import java.io.File

/** No post-API25 framework types in signatures used by the keyboard's startup path. */
internal object AndroidCompat {
    fun processName(context: Context): String {
        if (AndroidPlatform.processNameApi) return Api28.processName()
        // cmdline is local to this process; it also works before ActivityManager lists a new child.
        try {
            File("/proc/self/cmdline").inputStream().use { input ->
                val bytes = ByteArray(256)
                val count = input.read(bytes)
                if (count > 0) {
                    val name = String(bytes, 0, count, Charsets.UTF_8).substringBefore('\u0000')
                    if (name.isNotEmpty()) return name
                }
            }
        } catch (_: java.io.IOException) { /* Restricted procfs: use the process list below. */ }
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        return manager.runningAppProcesses?.firstOrNull { it.pid == Process.myPid() }?.processName ?: context.packageName
    }

    private val legacyClipboardClock = LegacyClipboardClock()

    /** API25: only a live notification or our own write establishes a copy time; passive unknown copies return 0. */
    @Synchronized
    fun clipboardTimestamp(manager: android.content.ClipboardManager, clip: android.content.ClipData? = null,
        newCopy: Boolean = false): Long {
        if (AndroidPlatform.clipboardTimestamp) return (clip?.description ?: manager.primaryClipDescription)?.timestamp ?: 0L
        val value = clip ?: manager.primaryClip ?: return 0L
        val digest = java.security.MessageDigest.getInstance("SHA-256").digest(value.toString().toByteArray(Charsets.UTF_8))
        return legacyClipboardClock.timestamp(digest, newCopy, System.currentTimeMillis())
    }

    fun clearClipboard(manager: android.content.ClipboardManager) {
        if (AndroidPlatform.clearPrimaryClip) manager.clearPrimaryClip()
        else manager.setPrimaryClip(android.content.ClipData.newPlainText("", ""))
    }

    fun animatorsEnabled(context: Context): Boolean = if (AndroidPlatform.animatorsEnabled) Api26.animatorsEnabled()
        else android.provider.Settings.Global.getFloat(context.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f

    fun ensureNotificationChannel(manager: NotificationManager?, id: String, name: String, description: String) {
        if (manager != null && AndroidPlatform.notificationChannel) Api26.ensureChannel(manager, id, name, description)
    }

    val signingFlags: Int get() = if (AndroidPlatform.signingInfo) PackageManager.GET_SIGNING_CERTIFICATES
        else @Suppress("DEPRECATION") PackageManager.GET_SIGNATURES

    fun signers(info: PackageInfo): Array<out Signature> = if (AndroidPlatform.signingInfo) Api28.signers(info)
        else @Suppress("DEPRECATION") info.signatures.orEmpty()

    fun signerHistory(info: PackageInfo): Array<out Signature> = if (AndroidPlatform.signingInfo) Api28.history(info) else emptyArray()

    fun versionCode(info: PackageInfo): Long = if (AndroidPlatform.signingInfo) Api28.versionCode(info)
        else @Suppress("DEPRECATION") info.versionCode.toLong()

    @RequiresApi(26)
    private object Api26 {
        fun animatorsEnabled(): Boolean = android.animation.ValueAnimator.areAnimatorsEnabled()
        fun ensureChannel(manager: NotificationManager, id: String, name: String, description: String) {
            if (manager.getNotificationChannel(id) != null) return
            manager.createNotificationChannel(NotificationChannel(id, name, NotificationManager.IMPORTANCE_LOW).apply {
                this.description = description
                setShowBadge(false)
            })
        }
    }

    @RequiresApi(28)
    private object Api28 {
        fun processName(): String = Application.getProcessName()
        fun signers(info: PackageInfo): Array<out Signature> = info.signingInfo?.apkContentsSigners.orEmpty()
        fun history(info: PackageInfo): Array<out Signature> = info.signingInfo?.let {
            if (it.hasMultipleSigners()) emptyArray() else it.signingCertificateHistory.orEmpty()
        }.orEmpty()
        fun versionCode(info: PackageInfo): Long = info.longVersionCode
    }
}

package com.example.data.update

import android.app.Activity
import android.app.PendingIntent
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AppUpdateInstaller {
    const val APK_MIME_TYPE = "application/vnd.android.package-archive"

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openUnknownSourcesSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        val appPackageUri = Uri.parse("package:${context.packageName}")
        val needsNewTask = context !is Activity
        val primaryIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, appPackageUri).apply {
            if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(primaryIntent) }.isSuccess) {
            return true
        }
        val appDetailsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, appPackageUri).apply {
            if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(appDetailsIntent) }.isSuccess) {
            return true
        }
        val fallbackIntent = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
            if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(fallbackIntent) }.isSuccess
    }

    suspend fun installViaPackageInstallerSession(
        context: Context,
        apkFile: File,
        statusAction: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(apkFile.exists() && apkFile.length() > 0L) {
                "ملف التحديث غير موجود"
            }
            val appContext = context.applicationContext
            val packageInstaller = appContext.packageManager.packageInstaller

            // Clean up any prior sessions owned by this app to prevent stale session conflicts
            runCatching {
                packageInstaller.mySessions.forEach { sessionInfo ->
                    runCatching { packageInstaller.abandonSession(sessionInfo.sessionId) }
                }
            }

            val params = PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL
            ).apply {
                setAppPackageName(appContext.packageName)
                setSize(apkFile.length())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                }
            }

            val sessionId = packageInstaller.createSession(params)
            val session = packageInstaller.openSession(sessionId)
            try {
                FileInputStream(apkFile).use { input ->
                    session.openWrite("car_launcher_update.apk", 0L, apkFile.length()).use { out ->
                        input.copyTo(out, bufferSize = 32 * 1024)
                        session.fsync(out)
                    }
                }
                val callbackIntent = Intent(appContext, ApkInstallStatusReceiver::class.java).apply {
                    setPackage(appContext.packageName)
                    action = statusAction
                }
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                val pendingIntent = PendingIntent.getBroadcast(
                    appContext,
                    sessionId,
                    callbackIntent,
                    flags
                )
                session.commit(pendingIntent.intentSender)
            } catch (t: Throwable) {
                runCatching { session.abandon() }
                throw t
            } finally {
                runCatching { session.close() }
            }
        }
    }

    @Suppress("DEPRECATION")
    fun installViaFileProviderIntent(
        context: Context,
        apkFile: File,
        launchContext: Context = context
    ): Result<Unit> {
        return runCatching {
            require(apkFile.exists() && apkFile.length() > 0L) {
                "ملف التحديث غير موجود في الذاكرة المؤقتة"
            }
            val appContext = context.applicationContext
            val authority = "${appContext.packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(appContext, authority, apkFile)
            val uriClipData = ClipData.newRawUri("car-launcher.apk", contentUri)

            fun grantReadToResolvers(targetIntent: Intent) {
                runCatching {
                    val handlers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        appContext.packageManager.queryIntentActivities(
                            targetIntent,
                            PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                        )
                    } else {
                        appContext.packageManager.queryIntentActivities(targetIntent, PackageManager.MATCH_DEFAULT_ONLY)
                    }
                    handlers.forEach { info ->
                        val pkg = info.activityInfo?.packageName
                        if (!pkg.isNullOrBlank()) {
                            runCatching {
                                appContext.grantUriPermission(pkg, contentUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                        }
                    }
                }
            }

            fun buildViewIntent(newTask: Boolean): Intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, APK_MIME_TYPE)
                clipData = uriClipData
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (newTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            val probeViewIntent = buildViewIntent(newTask = false)
            grantReadToResolvers(probeViewIntent)

            if (launchContext is Activity) {
                if (runCatching { launchContext.startActivity(probeViewIntent) }.isSuccess) {
                    return@runCatching
                }
            }
            if (runCatching { appContext.startActivity(buildViewIntent(newTask = true)) }.isSuccess) {
                return@runCatching
            }

            fun buildLegacyIntent(newTask: Boolean): Intent = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
                data = contentUri
                clipData = uriClipData
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (newTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
            }

            val probeLegacyIntent = buildLegacyIntent(newTask = false)
            grantReadToResolvers(probeLegacyIntent)

            if (launchContext is Activity) {
                if (runCatching { launchContext.startActivity(probeLegacyIntent) }.isSuccess) {
                    return@runCatching
                }
            }
            appContext.startActivity(buildLegacyIntent(newTask = true))
        }
    }

    fun isSignatureConflictStatus(status: Int, rawMessage: String?): Boolean {
        val msgLower = rawMessage.orEmpty().lowercase()
        return status == PackageInstaller.STATUS_FAILURE_CONFLICT ||
            msgLower.contains("signatures do not match") ||
            msgLower.contains("update_incompatible") ||
            msgLower.contains("conflict")
    }

    internal fun sanitizeExportFileName(rawName: String): String {
        val base = File(rawName).name
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('.')
            .ifEmpty { "car-launcher-update" }
        return if (base.endsWith(".apk", ignoreCase = true)) {
            base
        } else {
            "$base.apk"
        }
    }

    fun isSafePackageInstallerPromptIntent(context: Context, intent: Intent): Boolean {
        val scheme = intent.data?.scheme
        if (scheme != null && scheme.equals("file", ignoreCase = true)) {
            return false
        }
        val pm = context.packageManager
        val resolveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(0L))
                ?: pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(intent, 0)
                ?: pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }

        val activityInfo = resolveInfo?.activityInfo
        if (activityInfo != null) {
            val pkgName = activityInfo.packageName?.trim().orEmpty()
            if (pkgName.isNotEmpty()) {
                val appFlags = activityInfo.applicationInfo?.flags ?: 0
                if ((appFlags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0) {
                    return true
                }
            }
        }

        // Fallback for explicit system installer component intents restricted by package visibility
        val explicitPkg = intent.component?.packageName?.trim()
            ?: intent.`package`?.trim()
        if (!explicitPkg.isNullOrEmpty()) {
            val appInfo = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(explicitPkg, PackageManager.ApplicationInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(explicitPkg, 0)
                }
            }.getOrNull()
            if (appInfo != null &&
                (appInfo.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0
            ) {
                return true
            }
        }
        return false
    }

    suspend fun exportApkToDownloads(
        context: Context,
        apkFile: File,
        displayFileName: String
    ): String? = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext null
        if (!apkFile.exists() || apkFile.length() <= 0L) return@withContext null
        val resolver = context.applicationContext.contentResolver
        var pendingUri: Uri? = null
        runCatching {
            val safeName = sanitizeExportFileName(displayFileName)
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                put(MediaStore.Downloads.MIME_TYPE, APK_MIME_TYPE)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching null
            pendingUri = uri
            val outStream = resolver.openOutputStream(uri)
                ?: throw IllegalStateException("Unable to open Downloads output stream")
            outStream.use { out ->
                FileInputStream(apkFile).use { input ->
                    input.copyTo(out, bufferSize = 32 * 1024)
                }
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            pendingUri = null
            safeName
        }.getOrElse {
            pendingUri?.let { orphanUri ->
                runCatching { resolver.delete(orphanUri, null, null) }
            }
            null
        }
    }

    fun requestAppUninstall(context: Context): Boolean {
        val needsNewTask = context !is Activity
        val uninstallIntent = Intent(Intent.ACTION_DELETE, Uri.parse("package:${context.packageName}")).apply {
            if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(uninstallIntent) }.isSuccess
    }

    fun mapPackageInstallerStatusToMessageAr(status: Int, rawMessage: String?): String {
        val msgLower = rawMessage.orEmpty().lowercase()
        return when {
            isSignatureConflictStatus(status, rawMessage) ->
                "تعارض في التوقيع الرقمي: النسخة المثبتة على الشاشة موقّعة بمفتاح مختلف عن التحديث. احذف التطبيق المثبت حالياً مرة واحدة ثم ثبّت الملف المحفوظ في التنزيلات، وبعدها سيتثبت كل تحديث مباشرة بدون حذف."

            status == PackageInstaller.STATUS_FAILURE_INCOMPATIBLE ||
                msgLower.contains("downgrade") ||
                msgLower.contains("version_downgrade") ->
                "إصدار التحديث أقدم من أو غير متوافق مع النسخة المثبتة حالياً على الشاشة (${rawMessage ?: "عدم توافق"})."

            status == PackageInstaller.STATUS_FAILURE_INVALID ->
                "ملف التحديث المحمّل غير مكتمل أو تالف. أعد تحميل التحديث مرة أخرى."

            status == PackageInstaller.STATUS_FAILURE_STORAGE ->
                "مساحة التخزين في شاشة السيارة غير كافية لتثبيت التحديث."

            status == PackageInstaller.STATUS_FAILURE_ABORTED ->
                "تم إلغاء تثبيت التحديث من قِبل النظام أو المستخدم."

            else ->
                "تعذر التثبيت المباشر (${rawMessage ?: "رمز $status"}). جرّب زر (المثبّت البديل) أدناه."
        }
    }
}

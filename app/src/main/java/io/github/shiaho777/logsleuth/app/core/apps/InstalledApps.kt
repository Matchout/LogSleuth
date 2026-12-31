package io.github.shiaho777.logsleuth.app.core.apps

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.core.content.pm.PackageInfoCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** A launchable app on the device, for pickers and per-app filters. */
data class AppChoice(val packageName: String, val label: String)

/** Name and version of an installed package, captured when a crash lands. */
data class AppIdentity(
    val label: String,
    val versionName: String?,
    val versionCode: Long,
)

/** Loads the list of user-launchable apps (cached after first read). */
@Singleton
class InstalledApps @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private class Catalog(val revision: Long, val apps: List<AppChoice>) {
        val names = apps.mapTo(HashSet()) { it.packageName }
    }

    @Volatile
    internal var revision = 0L
        private set

    private val loading = Mutex()

    @Volatile
    private var cached: Catalog? = null

    init {
        // This singleton and its receiver share the application's lifetime.
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(context, object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                revision++
            }
        }, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    suspend fun load(refresh: Boolean = false): List<AppChoice> = loading.withLock {
        val revisionAtStart = revision
        if (!refresh) cached?.takeIf { it.revision == revisionAtStart }?.let { return@withLock it.apps }
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val apps = runCatching {
                pm.queryIntentActivities(intent, PackageManager.MATCH_ALL).mapNotNull { ri ->
                    val info: ApplicationInfo = ri.activityInfo.applicationInfo
                    AppChoice(
                        packageName = info.packageName,
                        label = runCatching { pm.getApplicationLabel(info).toString() }
                            .getOrDefault(info.packageName),
                    )
                }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
            }.getOrDefault(emptyList())
            cached = Catalog(revisionAtStart, apps)
            apps
        }
    }

    suspend fun loadForCapture(remotePackages: Map<Int, String>?): List<AppChoice> =
        remotePackages?.values?.distinct()?.sorted()?.map { AppChoice(it, it) } ?: load()

    /** Null when the package is already gone. */
    fun identity(packageName: String): AppIdentity? = runCatching {
        val pm = context.packageManager
        val info = pm.getPackageInfo(packageName, 0)
        val appInfo = info.applicationInfo
        val label = if (appInfo != null) {
            pm.getApplicationLabel(appInfo).toString()
        } else {
            packageName
        }
        AppIdentity(
            label = label.ifBlank { packageName },
            versionName = info.versionName,
            versionCode = PackageInfoCompat.getLongVersionCode(info),
        )
    }.getOrNull()

    fun resolveUid(packageName: String?): Int? {
        if (packageName == null) return null
        return runCatching {
            context.packageManager.getApplicationInfo(packageName, 0).uid
        }.getOrNull()
    }

    /**
     * Launchable package for [uid] when several share it; otherwise the
     * first package Android lists. Null when the uid maps nowhere.
     */
    fun packageForUid(uid: Int?): String? {
        if (uid == null) return null
        val pkgs = runCatching {
            context.packageManager.getPackagesForUid(uid)?.toList()
        }.getOrNull().orEmpty()
        // PackageManager supplies current membership. Keep using the last
        // completed launcher ranking while the next catalog is loading.
        return preferredPackage(pkgs, cached?.names)
    }
}

internal fun preferredPackage(current: List<String>, launchable: Set<String>?): String? {
    if (current.size <= 1 || launchable == null) return current.firstOrNull()
    return current.firstOrNull { it in launchable } ?: current.first()
}

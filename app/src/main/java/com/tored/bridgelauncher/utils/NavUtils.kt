package com.tored.bridgelauncher.utils

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.tored.bridgelauncher.services.apps.InstalledApp
import com.tored.bridgelauncher.services.system.BridgeNotificationListenerService
import com.tored.bridgelauncher.ui2.appdrawer.AppDrawerActivity
import com.tored.bridgelauncher.ui2.devconsole.DevConsoleActivity
import com.tored.bridgelauncher.ui2.settings.SettingsScreenActivity

// UTILS

fun Context.tryStartActivity(intent: Intent) = tryOrShowErrorToast {
    startActivity(intent)
}

fun Context.tryOrShowErrorToast(action: Context.() -> Unit)
{
    try
    {
        action()
    }
    catch (ex: Exception)
    {
        showErrorToast(ex)
    }
}

suspend fun Context.suspendTryOrShowErrorToast(action: suspend Context.() -> Unit)
{
    try
    {
        action()
    }
    catch (ex: Exception)
    {
        showErrorToast(ex)
    }
}


// BRIDGE ACTIVITIES

fun Context.startBridgeSettingsActivity() = startActivity(Intent(this, SettingsScreenActivity::class.java))
fun Context.tryStartBridgeSettingsActivity() = tryOrShowErrorToast { startBridgeSettingsActivity() }

fun Context.startBridgeAppDrawerActivity() = startActivity(Intent(this, AppDrawerActivity::class.java))
fun Context.tryStartBridgeAppDrawerActivity() = tryOrShowErrorToast { startBridgeAppDrawerActivity() }

fun Context.startDevConsoleActivity() = startActivity(Intent(this, DevConsoleActivity::class.java))
fun Context.tryStartDevConsoleActivity() = tryOrShowErrorToast { startDevConsoleActivity() }


// APPLICATIONS

fun Context.tryOpenAppInfo(packageName: String) = tryOrShowErrorToast { openAppInfo(packageName) }
fun Context.openAppInfo(packageName: String)
{
    startActivity(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${packageName}")
        )
    )
}

fun Context.tryRequestAppUninstall(packageName: String) = tryOrShowErrorToast { requestAppUninstall(packageName) }
fun Context.requestAppUninstall(packageName: String)
{
    val packageURI = Uri.parse("package:${packageName}")
    val uninstallIntent = Intent(Intent.ACTION_DELETE, packageURI)
    startActivity(uninstallIntent)
}

fun Context.tryLaunchApp(app: InstalledApp) = tryOrShowErrorToast { launchApp(app) }
fun Context.launchApp(app: InstalledApp) = launchApp(packageName)

fun Context.tryLaunchApp(packageName: String) = tryOrShowErrorToast { launchApp(packageName) }
fun Context.launchApp(packageName: String, flags: Int = 0)
{
    val intent = packageManager.getLaunchIntentForPackage(packageName)
    if (intent != null)
        startActivity(intent.addFlags(flags))
    else
        throw Exception("Launch intent not found.")
}


private val openableUrlSchemes = listOf("http", "https", "tel", "mailto", "sms", "smsto", "geo")

/** Open a URL in the app that handles it (browser, dialer, mail...) */
fun Context.openUrl(url: String)
{
    val uri = Uri.parse(url)
    val scheme = uri.scheme?.lowercase()

    if (scheme !in openableUrlSchemes)
        throw Exception("URL scheme must be one of ${openableUrlSchemes.joinToString { q(it) }} (got ${q(scheme)}).")

    startActivity(Intent(Intent.ACTION_VIEW, uri))
}


// SYSTEM

/** Open Android settings */
fun Context.tryStartAndroidSettingsActivity() = tryOrShowErrorToast { startAndroidSettingsActivity() }
fun Context.startAndroidSettingsActivity()
{
    startActivity(Intent(Settings.ACTION_SETTINGS))
}

/** Change system wallpaper*/
fun Context.tryStartWallpaperPickerActivity() = tryOrShowErrorToast { startWallpaperPickerActivity() }
fun Context.startWallpaperPickerActivity()
{
    startActivity(Intent(Intent.ACTION_SET_WALLPAPER))
}

/** Switch away from Bridge */
fun Context.tryStartAndroidHomeSettingsActivity() = tryOrShowErrorToast { startAndroidHomeSettingsActivity() }
fun Context.startAndroidHomeSettingsActivity()
{
    startActivity(
        Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    )
}

fun Context.tryStartExtStorageManagerPermissionActivity() = tryOrShowErrorToast { startExtStorageManagerPermissionActivity() }
fun Context.startExtStorageManagerPermissionActivity()
{
    if (CurrentAndroidVersion.supportsScopedStorage())
    {
        startActivity(
            Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${packageName}")
            )
        )
    }
}

/** Opens Bridge's page in the notification access settings, or the whole list where that page doesn't exist. */
fun Context.startNotificationAccessSettingsActivity()
{
    if (CurrentAndroidVersion.supportsNotificationListenerDetailSettings())
    {
        val component = ComponentName(this, BridgeNotificationListenerService::class.java)
        try
        {
            startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                    .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component.flattenToString())
            )
            return
        }
        catch (_: ActivityNotFoundException)
        {
            // fall back to the list below
        }
    }

    startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
}

/** Where the user gives Bridge usage access: its own page where supported, otherwise the whole list. */
fun Context.startUsageAccessSettingsActivity()
{
    try
    {
        startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.parse("package:$packageName")))
    }
    catch (_: ActivityNotFoundException)
    {
        startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }
}

/** Where the user lets Bridge "modify system settings" (brightness, auto-rotate). */
fun Context.startWriteSystemSettingsPermissionActivity()
{
    startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:$packageName")))
}

/** The list of apps with "Do Not Disturb access"; Android has no per-app deep link for this one. */
fun Context.startNotificationPolicyAccessSettingsActivity()
{
    startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
}

fun Context.tryStartAndroidAccessibilitySettingsActivity() = tryOrShowErrorToast { startAndroidAccessiblitySettingsActivity() }
fun Context.startAndroidAccessiblitySettingsActivity()
{
    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
}

fun Context.tryStartAndroidAddDeviceAdminActivity()
{
    tryStartActivity(
        Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(
                DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                bridgeLauncherApplication.adminReceiverComponentName
            )
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Bridge Launcher needs this permission so projects can request the screen to be locked."
            )
        }
    )
}

fun Context.launchViewURIActivity(uriString: String) = launchViewURIActivity(Uri.parse(uriString))
fun Context.launchViewURIActivity(uri: Uri) = startActivity(Intent(Intent.ACTION_VIEW, uri))

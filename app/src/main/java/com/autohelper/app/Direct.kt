package com.autohelper.app

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.net.wifi.WifiManager

/**
 * Shizuku olmadan yapılabilenler. targetSdk 28 olduğu için WiFi ve Bluetooth
 * normal API ile doğrudan açılıp kapanabiliyor (diğer "WiFi açan" uygulamalar da böyle yapıyor).
 */
object Direct {

    @Suppress("DEPRECATION")
    fun wifi(ctx: Context, on: Boolean): Boolean =
        (ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager).setWifiEnabled(on)

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun bluetooth(on: Boolean): Boolean {
        val adapter = BluetoothAdapter.getDefaultAdapter() ?: return false
        if (adapter.isEnabled == on) return true
        return if (on) adapter.enable() else adapter.disable()
    }

    /** Arka plandaki süreçleri öldürür. Ön plan servisi olan (ör. çalan VLC) uygulamaları durduramaz. */
    fun killBackground(ctx: Context, pkg: String) =
        (ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).killBackgroundProcesses(pkg)
}

/** Kalıcı izin (WRITE_SECURE_SETTINGS) ile Konum'u sessizce aç/kapat. İzin Shizuku ile bir kez verilir, yeniden başlatmada kaybolmaz. */
object Location {
    const val PERMISSION = "android.permission.WRITE_SECURE_SETTINGS"

    fun hasPermission(ctx: Context) =
        ctx.checkSelfPermission(PERMISSION) == android.content.pm.PackageManager.PERMISSION_GRANTED

    fun isEnabled(ctx: Context): Boolean =
        if (android.os.Build.VERSION.SDK_INT >= 28)
            (ctx.getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager).isLocationEnabled
        else @Suppress("DEPRECATION") android.provider.Settings.Secure.getInt(
            ctx.contentResolver, android.provider.Settings.Secure.LOCATION_MODE, 0) != 0

    /** true: istenen duruma geldi. */
    @Suppress("DEPRECATION")
    fun set(ctx: Context, on: Boolean): Boolean {
        if (isEnabled(ctx) == on) return true
        if (!hasPermission(ctx)) return false
        return try {
            android.provider.Settings.Secure.putInt(
                ctx.contentResolver,
                android.provider.Settings.Secure.LOCATION_MODE,
                if (on) android.provider.Settings.Secure.LOCATION_MODE_HIGH_ACCURACY
                else android.provider.Settings.Secure.LOCATION_MODE_OFF,
            )
            Thread.sleep(400)
            isEnabled(ctx) == on
        } catch (t: Throwable) {
            false
        }
    }
}

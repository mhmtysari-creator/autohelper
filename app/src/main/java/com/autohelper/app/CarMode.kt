package com.autohelper.app

import android.os.Build

/** "Araba modu" aç / kapat adımları. Her adım Shizuku ile shell komutu olarak çalışır. */
object CarMode {

    val DEFAULT_APPS = setOf(
        "com.google.android.apps.maps", // Google Haritalar
        "org.videolan.vlc",             // VLC
    )

    private fun wifi(on: Boolean) =
        if (Build.VERSION.SDK_INT >= 30) "cmd wifi set-wifi-enabled ${if (on) "enabled" else "disabled"}"
        else "svc wifi ${if (on) "enable" else "disable"}"

    private fun bluetooth(on: Boolean) =
        if (Build.VERSION.SDK_INT >= 33) "cmd bluetooth_manager ${if (on) "enable" else "disable"}"
        else "svc bluetooth ${if (on) "enable" else "disable"}"

    private fun location(on: Boolean) =
        if (Build.VERSION.SDK_INT >= 30) "cmd location set-location-enabled $on"
        else "settings put secure location_mode ${if (on) 3 else 0}"

    /** Uygulamayı "Kısıtlamasız" pil moduna alır (arka planda serbest, pil optimizasyonu yok). */
    private fun wakeApp(pkg: String) = listOf(
        "cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow",
        "cmd appops set $pkg RUN_IN_BACKGROUND allow",
        "cmd deviceidle whitelist +$pkg",
    )

    /** Uygulamayı durdurur ve "Kısıtlı" pil moduna alır (arka planda çalışamaz). */
    private fun sleepApp(pkg: String) = listOf(
        "am force-stop $pkg",
        "cmd deviceidle whitelist -$pkg",
        "cmd appops set $pkg RUN_IN_BACKGROUND ignore",
        "cmd appops set $pkg RUN_ANY_IN_BACKGROUND ignore",
    )

    fun enableSteps(apps: Collection<String>): List<Pair<String, String>> =
        listOf(
            "WiFi aç" to wifi(true),
            "Bluetooth aç" to bluetooth(true),
            "Konum aç" to location(true),
        ) + apps.flatMap { pkg -> wakeApp(pkg).map { "Uyandır $pkg" to it } }

    fun disableSteps(apps: Collection<String>): List<Pair<String, String>> =
        apps.flatMap { pkg -> sleepApp(pkg).map { "Uyut $pkg" to it } } +
            listOf(
                "Konum kapat" to location(false),
                "Bluetooth kapat" to bluetooth(false),
                "WiFi kapat" to wifi(false),
            )

    /** Adımları sırayla çalıştırır, her adım için bir log satırı üretir. */
    fun run(steps: List<Pair<String, String>>, log: (String) -> Unit): Boolean {
        var allOk = true
        for ((label, cmd) in steps) {
            val r = Shell.run(cmd)
            if (!r.ok) allOk = false
            log(buildString {
                append(if (r.ok) "✓ " else "✗ ")
                append(label)
                if (!r.ok || r.output.isNotEmpty()) append("  [").append(cmd).append("] ").append(r.output)
            })
        }
        return allOk
    }
}

package com.autohelper.app

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent

/**
 * "Araba modu" aç / kapat adımları.
 *  - Shizuku çalışıyorsa: her şey shell komutuyla (tam mod, uygulama pil ayarları dahil).
 *  - Çalışmıyorsa (ör. telefon yeniden başladı): WiFi / BT doğrudan, Konum kalıcı izinle,
 *    uygulamalar için medya durdurma + arka plan süreçlerini öldürme (temel mod).
 */
object CarMode {

    val DEFAULT_APPS = setOf(
        "com.google.android.apps.maps", // Google Haritalar
        "org.videolan.vlc",             // VLC
    )

    class Step(val label: String, val action: () -> Shell.Result)

    private fun sh(label: String, cmd: String) = Step(label) { Shell.run(cmd) }
    private fun direct(label: String, failMsg: String = "", block: () -> Boolean) =
        Step(label) { if (block()) Shell.Result(0, "") else Shell.Result(1, failMsg) }

    // ---- shell komutları (Shizuku)
    private fun wifiCmd(on: Boolean) =
        if (Build.VERSION.SDK_INT >= 30) "cmd wifi set-wifi-enabled ${if (on) "enabled" else "disabled"}"
        else "svc wifi ${if (on) "enable" else "disable"}"

    private fun btCmd(on: Boolean) =
        if (Build.VERSION.SDK_INT >= 33) "cmd bluetooth_manager ${if (on) "enable" else "disable"}"
        else "svc bluetooth ${if (on) "enable" else "disable"}"

    private fun locCmd(on: Boolean) =
        if (Build.VERSION.SDK_INT >= 30) "cmd location set-location-enabled $on"
        else "settings put secure location_mode ${if (on) 3 else 0}"

    /** "Kısıtlamasız" pil modu. */
    private fun wakeCmds(pkg: String) = listOf(
        "cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow",
        "cmd appops set $pkg RUN_IN_BACKGROUND allow",
        "cmd deviceidle whitelist +$pkg",
    )

    /** Durdur + "Kısıtlı" pil modu. */
    private fun sleepCmds(pkg: String) = listOf(
        "am force-stop $pkg",
        "cmd deviceidle whitelist -$pkg",
        "cmd appops set $pkg RUN_IN_BACKGROUND ignore",
        "cmd appops set $pkg RUN_ANY_IN_BACKGROUND ignore",
    )

    fun enableSteps(ctx: Context, apps: Collection<String>, shizuku: Boolean): List<Step> =
        if (shizuku) listOf(
            sh("WiFi aç", wifiCmd(true)),
            sh("Bluetooth aç", btCmd(true)),
            sh("Konum aç", locCmd(true)),
        ) + apps.flatMap { pkg -> wakeCmds(pkg).map { sh("Uyandır $pkg", it) } }
        else listOf(
            direct("WiFi aç") { Direct.wifi(ctx, true) },
            direct("Bluetooth aç") { Direct.bluetooth(true) },
            direct("Konum aç", "kalıcı izin yok") { Location.set(ctx, true) },
        )

    fun disableSteps(ctx: Context, apps: Collection<String>, shizuku: Boolean): List<Step> =
        listOf(direct("Müziği durdur") { stopMedia(ctx); true }) +
            if (shizuku) apps.flatMap { pkg -> sleepCmds(pkg).map { sh("Uyut $pkg", it) } } + listOf(
                sh("Konum kapat", locCmd(false)),
                sh("Bluetooth kapat", btCmd(false)),
                sh("WiFi kapat", wifiCmd(false)),
            )
            else apps.map { pkg ->
                direct("Arka planı temizle $pkg") { Thread.sleep(300); Direct.killBackground(ctx, pkg); true }
            } + listOf(
                direct("Konum kapat", "kalıcı izin yok") { Location.set(ctx, false) },
                direct("Bluetooth kapat") { Direct.bluetooth(false) },
                direct("WiFi kapat") { Direct.wifi(ctx, false) },
            )

    /** Çalan medyayı (VLC vb.) durdurur ki ön plan servisi kapansın. */
    private fun stopMedia(ctx: Context) {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (!am.isMusicActive) return
        val t = SystemClock.uptimeMillis()
        for (code in listOf(KeyEvent.KEYCODE_MEDIA_PAUSE, KeyEvent.KEYCODE_MEDIA_STOP)) {
            am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0))
            am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0))
        }
    }

    /** Adımları sırayla çalıştırır, her adım için bir log satırı üretir. Başarısız etiketleri döner. */
    fun run(steps: List<Step>, log: (String) -> Unit): List<String> {
        val failed = mutableListOf<String>()
        for (step in steps) {
            val r = step.action()
            if (!r.ok) failed += step.label
            log((if (r.ok) "✓ " else "✗ ") + step.label + if (r.output.isNotEmpty()) "  " + r.output else "")
        }
        return failed
    }
}

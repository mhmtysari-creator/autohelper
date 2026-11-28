package com.autohelper.app

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

/**
 * Komutları Shizuku üzerinden "shell" (ADB) yetkisiyle çalıştırır.
 * Normal bir uygulama Android 10+ üzerinde WiFi / Bluetooth / Konum'u
 * açıp kapatamaz ve başka uygulamaların pil ayarlarını değiştiremez;
 * shell kullanıcısı ise bunların hepsini yapabilir.
 */
object Shell {

    data class Result(val code: Int, val output: String) {
        val ok get() = code == 0
    }

    enum class State { NOT_RUNNING, NO_PERMISSION, READY }

    fun state(): State = try {
        when {
            !Shizuku.pingBinder() || Shizuku.isPreV11() -> State.NOT_RUNNING
            Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED -> State.NO_PERMISSION
            else -> State.READY
        }
    } catch (t: Throwable) {
        State.NOT_RUNNING
    }

    // Shizuku.newProcess API 13'te gizlendi ama hâlâ mevcut; yansıma ile erişiyoruz.
    private val newProcess by lazy {
        Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java,
        ).apply { isAccessible = true }
    }

    fun run(command: String): Result = try {
        val process = newProcess.invoke(null, arrayOf("sh", "-c", "$command 2>&1"), null, null) as Process
        val out = process.inputStream.bufferedReader().use { it.readText() }.trim()
        Result(process.waitFor(), out)
    } catch (t: Throwable) {
        Result(-1, (t.cause ?: t).toString())
    }
}

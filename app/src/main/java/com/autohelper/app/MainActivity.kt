package com.autohelper.app

import android.app.Activity
import android.app.AlertDialog
import android.bluetooth.BluetoothManager
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import rikka.shizuku.Shizuku
import java.util.concurrent.Executors

class MainActivity : Activity() {

    companion object {
        const val ACTION_ENABLE = "com.autohelper.app.ENABLE"
        const val ACTION_DISABLE = "com.autohelper.app.DISABLE"
        private const val SHIZUKU_REQ = 42
        private const val PREFS = "prefs"
        private const val KEY_APPS = "apps"
    }

    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    private lateinit var shizukuStatus: TextView
    private lateinit var deviceStatus: TextView
    private lateinit var appsList: TextView
    private lateinit var logView: TextView
    private lateinit var btnShizuku: Button
    private lateinit var btnOn: Button
    private lateinit var btnOff: Button

    /** Kısayoldan gelindi ama Shizuku henüz bağlanmamışsa, bağlanınca çalıştırılacak eylem. */
    private var pendingAction: String? = null

    private val binderListener = Shizuku.OnBinderReceivedListener { main.post { onShizukuChanged() } }
    private val binderDeadListener = Shizuku.OnBinderDeadListener { main.post { onShizukuChanged() } }
    private val permListener = Shizuku.OnRequestPermissionResultListener { _, _ -> main.post { onShizukuChanged() } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        shizukuStatus = findViewById(R.id.shizukuStatus)
        deviceStatus = findViewById(R.id.deviceStatus)
        appsList = findViewById(R.id.appsList)
        logView = findViewById(R.id.log)
        btnShizuku = findViewById(R.id.btnShizuku)
        btnOn = findViewById(R.id.btnOn)
        btnOff = findViewById(R.id.btnOff)

        btnOn.setOnClickListener { perform(true) }
        btnOff.setOnClickListener { perform(false) }
        btnApps().setOnClickListener { pickApps() }
        btnShizuku.setOnClickListener { fixShizuku() }

        Shizuku.addBinderReceivedListenerSticky(binderListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permListener)

        handleIntent(intent)
    }

    private fun btnApps(): Button = findViewById(R.id.btnApps)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onDestroy() {
        Shizuku.removeBinderReceivedListener(binderListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(permListener)
        worker.shutdown()
        super.onDestroy()
    }

    private fun handleIntent(intent: Intent?) {
        val action = intent?.action
        if (action == ACTION_ENABLE || action == ACTION_DISABLE) {
            pendingAction = action
            intent.action = Intent.ACTION_MAIN // döndürmede tekrar çalışmasın
            tryPending()
        }
    }

    private fun tryPending() {
        val action = pendingAction ?: return
        if (Shell.state() == Shell.State.READY) {
            pendingAction = null
            perform(action == ACTION_ENABLE)
        }
    }

    private fun onShizukuChanged() {
        refresh()
        tryPending()
    }

    // ---------------------------------------------------------------- eylemler

    private fun perform(enable: Boolean) {
        when (Shell.state()) {
            Shell.State.READY -> Unit
            else -> {
                fixShizuku(); return
            }
        }
        val apps = selectedApps()
        val steps = if (enable) CarMode.enableSteps(apps) else CarMode.disableSteps(apps)
        setBusy(true)
        logView.text = if (enable) "▶ Araba modu açılıyor…\n" else "■ Araba modu kapatılıyor…\n"
        worker.execute {
            val ok = CarMode.run(steps) { line -> main.post { logView.append(line + "\n") } }
            main.post {
                logView.append(if (ok) "\nTamamlandı." else "\nBazı adımlar başarısız oldu (yukarıya bak).")
                Toast.makeText(this, if (enable) "Araba modu AÇIK" else "Araba modu KAPALI", Toast.LENGTH_SHORT).show()
                setBusy(false)
                // Durum değişikliklerinin yansıması bir an sürebilir.
                main.postDelayed({ refresh() }, 1500)
            }
        }
    }

    private fun setBusy(busy: Boolean) {
        btnOn.isEnabled = !busy
        btnOff.isEnabled = !busy
    }

    private fun fixShizuku() {
        when (Shell.state()) {
            Shell.State.NO_PERMISSION -> Shizuku.requestPermission(SHIZUKU_REQ)
            Shell.State.NOT_RUNNING -> showShizukuHelp()
            Shell.State.READY -> refresh()
        }
    }

    private fun showShizukuHelp() {
        val installed = isInstalled("moe.shizuku.privileged.api")
        AlertDialog.Builder(this)
            .setTitle("Shizuku gerekli")
            .setMessage(
                "Android, normal uygulamaların WiFi / Bluetooth / Konum'u açıp kapatmasına ve " +
                    "başka uygulamaların pil ayarlarını değiştirmesine izin vermiyor. Bunun için root " +
                    "gerektirmeyen Shizuku kullanılıyor.\n\n" +
                    "1) Shizuku'yu Play Store'dan kur.\n" +
                    "2) Ayarlar > Telefon hakkında > Yapım numarasına 7 kez dokun (Geliştirici seçenekleri).\n" +
                    "3) Geliştirici seçenekleri > Kablosuz hata ayıklama'yı aç.\n" +
                    "4) Shizuku'yu aç > \"Kablosuz hata ayıklama ile başlat\" > Eşleştir.\n" +
                    "5) Bu uygulamaya dön ve izni ver.\n\n" +
                    "Not: Telefon yeniden başlatılınca Shizuku'yu tekrar başlatman gerekir."
            )
            .setPositiveButton(if (installed) "Shizuku'yu aç" else "Play Store'da aç") { _, _ ->
                if (installed) {
                    packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")?.let(::startActivity)
                } else {
                    openUrl("market://details?id=moe.shizuku.privileged.api",
                        "https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api")
                }
            }
            .setNegativeButton("Kapat", null)
            .show()
    }

    private fun openUrl(primary: String, fallback: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(primary)))
        } catch (e: Exception) {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fallback)))
        }
    }

    // ---------------------------------------------------------------- uygulama seçimi

    private fun prefs() = getSharedPreferences(PREFS, MODE_PRIVATE)

    private fun selectedApps(): Set<String> =
        prefs().getStringSet(KEY_APPS, null) ?: CarMode.DEFAULT_APPS

    private fun pickApps() {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(launcher, 0)
            .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }
            .filter { it.first != packageName }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
        val selected = selectedApps().toMutableSet()
        val checked = BooleanArray(apps.size) { apps[it].first in selected }
        AlertDialog.Builder(this)
            .setTitle("Araba modunda yönetilecek uygulamalar")
            .setMultiChoiceItems(apps.map { it.second }.toTypedArray(), checked) { _, i, isChecked ->
                if (isChecked) selected += apps[i].first else selected -= apps[i].first
            }
            .setPositiveButton("Kaydet") { _, _ ->
                prefs().edit().putStringSet(KEY_APPS, selected).apply()
                refresh()
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    // ---------------------------------------------------------------- durum

    private fun refresh() {
        when (Shell.state()) {
            Shell.State.READY -> {
                shizukuStatus.text = "Shizuku: hazır ✓"
                btnShizuku.visibility = View.GONE
            }
            Shell.State.NO_PERMISSION -> {
                shizukuStatus.text = "Shizuku çalışıyor ama izin verilmedi"
                btnShizuku.text = "Shizuku izni ver"
                btnShizuku.visibility = View.VISIBLE
            }
            Shell.State.NOT_RUNNING -> {
                shizukuStatus.text = "Shizuku çalışmıyor ✗ (gerekli)"
                btnShizuku.text = "Shizuku nasıl kurulur?"
                btnShizuku.visibility = View.VISIBLE
            }
        }

        val wifi = (applicationContext.getSystemService(WIFI_SERVICE) as WifiManager).isWifiEnabled
        val bt = try {
            (getSystemService(BLUETOOTH_SERVICE) as BluetoothManager).adapter?.isEnabled == true
        } catch (e: SecurityException) {
            null
        }
        val loc = if (Build.VERSION.SDK_INT >= 28)
            (getSystemService(LOCATION_SERVICE) as LocationManager).isLocationEnabled else null

        fun s(v: Boolean?) = when (v) { true -> "AÇIK"; false -> "kapalı"; null -> "?" }
        deviceStatus.text = "WiFi: ${s(wifi)}    Bluetooth: ${s(bt)}    Konum: ${s(loc)}"

        val names = selectedApps().map { pkg ->
            val label = try {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
            } catch (e: PackageManager.NameNotFoundException) {
                "$pkg (yüklü değil)"
            }
            "• $label"
        }
        appsList.text = if (names.isEmpty()) "Uygulama seçilmedi" else names.joinToString("\n")
    }

    private fun isInstalled(pkg: String) = try {
        packageManager.getPackageInfo(pkg, 0); true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }
}

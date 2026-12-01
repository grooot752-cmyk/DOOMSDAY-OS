package com.eshwar.glasslauncher

import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Bundle
import android.provider.Settings
import android.util.Base64
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebView
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

@Suppress("DEPRECATION")
class MainActivity : Activity() {
    private lateinit var web: WebView

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        web = WebView(this)
        web.setBackgroundColor(Color.BLACK)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.addJavascriptInterface(Bridge(), "Android")
        web.loadUrl("file:///android_asset/index.html")
        setContentView(web)
    }

    private fun bars() {
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
    }

    override fun onWindowFocusChanged(f: Boolean) { super.onWindowFocusChanged(f); if (f) bars() }
    override fun onBackPressed() = js("window.onBack&&onBack()")
    override fun onNewIntent(i: Intent?) { super.onNewIntent(i); js("window.onBack&&onBack(true)") }
    private fun js(s: String) { web.post { web.evaluateJavascript(s, null) } }

    private fun png(d: Drawable): String {
        val s = 96
        val bm = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, s, s)
        d.draw(Canvas(bm))
        val o = ByteArrayOutputStream()
        bm.compress(Bitmap.CompressFormat.PNG, 100, o)
        return "data:image/png;base64," + Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP)
    }

    inner class Bridge {
        @JavascriptInterface fun apps(): String {
            val pm = packageManager
            val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val out = JSONArray()
            for (r in pm.queryIntentActivities(q, 0)) {
                val p = r.activityInfo.packageName
                if (p == packageName) continue
                out.put(JSONObject().put("pkg", p).put("name", r.loadLabel(pm).toString()).put("icon", png(r.loadIcon(pm))))
            }
            return out.toString()
        }

        @JavascriptInterface fun launch(p: String) {
            packageManager.getLaunchIntentForPackage(p)?.let { startActivity(it) }
        }

        @JavascriptInterface fun battery(): Int {
            val i = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val l = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
            val s = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            return l * 100 / s
        }

        @JavascriptInterface fun hasAccess(): Boolean =
            (Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: "").contains(packageName)

        @JavascriptInterface fun access() { startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")) }
        @JavascriptInterface fun settings() { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        @JavascriptInterface fun notifs(): String = JSONArray(NotifService.items).toString()
        @JavascriptInterface fun dismiss(k: String) { NotifService.inst?.cancelNotification(k) }
        @JavascriptInterface fun clear() { NotifService.inst?.cancelAllNotifications() }

        @JavascriptInterface fun toggle(k: String, on: Boolean) {
            try {
                when (k) {
                    "wifi" -> (applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager).isWifiEnabled = on
                    "bt" -> BluetoothAdapter.getDefaultAdapter()?.let { if (on) it.enable() else it.disable() }
                    "fl" -> {
                        val m = getSystemService(Context.CAMERA_SERVICE) as CameraManager
                        m.setTorchMode(m.cameraIdList[0], on)
                    }
                }
            } catch (e: Exception) { }
        }

        @JavascriptInterface fun brightness(v: Int) {
            runOnUiThread {
                val a = window.attributes
                a.screenBrightness = v.coerceIn(5, 100) / 100f
                window.attributes = a
            }
        }

        @JavascriptInterface fun volume(v: Int) {
            val a = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            a.setStreamVolume(AudioManager.STREAM_MUSIC, a.getStreamMaxVolume(AudioManager.STREAM_MUSIC) * v / 100, 0)
        }
    }
}

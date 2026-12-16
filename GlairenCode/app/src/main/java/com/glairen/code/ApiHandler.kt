package com.glairen.code

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.MediaStore
import android.telephony.SmsManager
import android.widget.Toast
import androidx.core.content.ContextCompat

object ApiHandler {

    private val mainHandler = Handler(Looper.getMainLooper())

    fun handle(context: Context, args: List<String>): String {
        if (args.isEmpty()) return usage()
        return when (args[0]) {
            "vibrate"   -> vibrate(context, args.getOrNull(1)?.toLongOrNull() ?: 500)
            "toast"     -> toast(context, args.drop(1).joinToString(" "))
            "battery"   -> battery(context)
            "clipboard" -> clipboard(context, args.drop(1))
            "location"  -> location(context)
            "torch"     -> torch(context, args.getOrNull(1) ?: "on")
            "sms"       -> sms(context, args)
            "camera"    -> camera(context)
            "share"     -> share(context, args.drop(1).joinToString(" "))
            "wifi"      -> wifiInfo(context)
            else        -> "Naməlum əmr: ${args[0]}\n${usage()}"
        }
    }

    private fun usage(): String = """
glairen-api — Android funksiyaları
  glairen-api vibrate [ms]
  glairen-api toast <mesaj>
  glairen-api battery
  glairen-api clipboard get|set <text>
  glairen-api location
  glairen-api torch on|off
  glairen-api sms <nömrə> <mətn>
  glairen-api camera
  glairen-api share <mətn>
  glairen-api wifi
""".trimIndent()

    private fun vibrate(context: Context, ms: Long): String {
        val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION") v.vibrate(ms)
        }
        return "Titrədi: ${ms}ms"
    }

    private fun toast(context: Context, msg: String): String {
        mainHandler.post {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
        return "Toast: $msg"
    }

    private fun battery(context: Context): String {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                       status == BatteryManager.BATTERY_STATUS_FULL
        val temp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        return "Səviyyə: $level%\nŞarj: ${if (charging) "bəli" else "xeyr"}\nTemperatur: ${temp / 10.0}°C"
    }

    private fun clipboard(context: Context, args: List<String>): String {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        return when (args.firstOrNull()) {
            "get" -> cm.primaryClip?.getItemAt(0)?.text?.toString() ?: "(boş)"
            "set" -> {
                val text = args.drop(1).joinToString(" ")
                cm.setPrimaryClip(ClipData.newPlainText("glairen", text))
                "Clipboard yazıldı"
            }
            else -> "İstifadə: glairen-api clipboard get|set <text>"
        }
    }

    private fun location(context: Context): String {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) return "Location icazəsi yoxdur"
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            ?: return "Location əlçatan deyil"
        return "Lat: ${loc.latitude}\nLon: ${loc.longitude}\nAccuracy: ${loc.accuracy}m"
    }

    private fun torch(context: Context, mode: String): String {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        return try {
            val id = cm.cameraIdList.firstOrNull() ?: return "Kamera yoxdur"
            cm.setTorchMode(id, mode == "on")
            "Torch: $mode"
        } catch (e: Exception) {
            "Torch xətası: ${e.message}"
        }
    }

    private fun sms(context: Context, args: List<String>): String {
        if (args.size < 3) return "İstifadə: glairen-api sms <nömrə> <mətn>"
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS)
            != PackageManager.PERMISSION_GRANTED) return "SMS icazəsi yoxdur"
        val number = args[1]
        val text = args.drop(2).joinToString(" ")
        return try {
            val sm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION") SmsManager.getDefault()
            }
            sm.sendTextMessage(number, null, text, null, null)
            "SMS göndərildi: $number"
        } catch (e: Exception) {
            "SMS xətası: ${e.message}"
        }
    }

    private fun camera(context: Context): String {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            "Kamera açıldı"
        } catch (e: Exception) {
            "Kamera xətası: ${e.message}"
        }
    }

    private fun share(context: Context, text: String): String {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Paylaş"))
        return "Paylaşma açıldı"
    }

    private fun wifiInfo(context: Context): String {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return "Şəbəkə yoxdur"
            val caps = cm.getNetworkCapabilities(network) ?: return "Şəbəkə yoxdur"
            val wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            "Şəbəkə: ${if (wifi) "WiFi" else "Mobil"}"
        } catch (e: Exception) {
            "WiFi xətası: ${e.message}"
        }
    }
}

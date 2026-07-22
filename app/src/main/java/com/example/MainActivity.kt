package com.example

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.NotificationCompat
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  var webView: WebView? = null
  private var isNetworkConnected = true

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    createNotificationChannel()
    enableEdgeToEdge()
    
    val connectivityManager = getSystemService(ConnectivityManager::class.java)
    val networkRequest = NetworkRequest.Builder()
        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        .build()
    
    connectivityManager.registerNetworkCallback(networkRequest, object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            isNetworkConnected = true
            webView?.post { webView?.evaluateJavascript("window.onConnectivityChanged(true)", null) }
        }
        override fun onLost(network: Network) {
            isNetworkConnected = false
            webView?.post { webView?.evaluateJavascript("window.onConnectivityChanged(false)", null) }
        }
    })

    setContent {
      MyApplicationTheme {
        DashboardWebView(url = "file:///android_asset/index.html")
      }
    }
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val name = "Alerts"
      val descriptionText = "Danger Alerts"
      val importance = NotificationManager.IMPORTANCE_HIGH
      val channel = NotificationChannel("DANGER_ALERTS", name, importance).apply {
        description = descriptionText
      }
      val notificationManager: NotificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      notificationManager.createNotificationChannel(channel)
    }
  }

  inner class WebAppInterface(private val context: Context) {
    @JavascriptInterface
    fun showNotification(title: String, message: String) {
      val builder = NotificationCompat.Builder(context, "DANGER_ALERTS")
        .setSmallIcon(android.R.drawable.ic_dialog_alert)
        .setContentTitle(title)
        .setContentText(message)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
      
      val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      notificationManager.notify(System.currentTimeMillis().toInt(), builder.build())
    }
  }
}

@Composable
fun DashboardWebView(url: String, modifier: Modifier = Modifier) {
  val context = androidx.compose.ui.platform.LocalContext.current
  AndroidView(
    factory = { ctx ->
      WebView(ctx).apply {
        layoutParams = ViewGroup.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT,
          ViewGroup.LayoutParams.MATCH_PARENT
        )
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        webViewClient = WebViewClient()
        (ctx as MainActivity).webView = this
        addJavascriptInterface((ctx as MainActivity).WebAppInterface(ctx), "AndroidBridge")
        loadUrl(url)
      }
    },
    modifier = modifier.fillMaxSize()
  )
}

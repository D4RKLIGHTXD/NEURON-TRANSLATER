package com.example.webtranslator

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.*
import org.json.JSONObject
import java.io.IOException

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private val client = OkHttpClient()
    private val translateEndpoint = "https://libretranslate.com/translate"
    private val apiKey = ""

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest
                ): Boolean {
                    view.loadUrl(request.url.toString())
                    return true
                }
            }
        }
        setContentView(webView)
        webView.loadUrl("https://www.example.com")
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) {
                super.onPageFinished(view, url)
                translatePage("en", "es")
            }
        }
    }

    private fun translatePage(srcLang: String, targetLang: String) {
        webView.evaluateJavascript(
            "(function() { return document.documentElement.outerHTML; })();"
        ) { html ->
            val cleanHtml = html.trim('"')
            CoroutineScope(Dispatchers.IO).launch {
                val translated = translateHtml(cleanHtml, srcLang, targetLang)
                withContext(Dispatchers.Main) {
                    webView.loadDataWithBaseURL(
                        null,
                        translated,
                        "text/html",
                        "UTF-8",
                        null
                    )
                }
            }
        }
    }

    private suspend fun translateHtml(
        html: String,
        srcLang: String,
        targetLang: String
    ): String {
        val requestBody = FormBody.Builder()
            .add("q", html)
            .add("source", srcLang)
            .add("target", targetLang)
            .add("format", "html")
            .apply {
                if (apiKey.isNotEmpty()) add("api_key", apiKey)
            }
            .build()

        val request = Request.Builder()
            .url(translateEndpoint)
            .post(requestBody)
            .build()

        return try {
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                html
            } else {
                val json = JSONObject(response.body!!.string())
                json.getString("translatedText")
            }
        } catch (e: IOException) {
            html
        }
    }
}

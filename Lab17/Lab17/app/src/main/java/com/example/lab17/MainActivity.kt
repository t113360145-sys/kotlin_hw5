package com.example.lab17

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.lab17.databinding.ActivityMainBinding
import com.google.gson.Gson
import com.google.gson.JsonParseException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // 設定按鈕點擊事件
        binding.btnQuery.setOnClickListener { queryAirQuality() }
    }

    // 以協程發送請求：原本用 Callback 加 runOnUiThread，
    // 現在流程由上往下寫，Activity 關閉時 lifecycleScope 也會自動取消，
    // 不會對已經關掉的畫面顯示對話框
    private fun queryAirQuality() {
        setLoading(true) // 關閉按鈕避免重複點擊
        lifecycleScope.launch {
            try {
                val records = fetchRecords()
                if (records.isEmpty()) showToast("目前查無空氣品質資料")
                else showDialog(records)
            } catch (e: IOException) {
                // 沒有網路、逾時、伺服器回傳錯誤狀態碼
                showToast("查詢失敗，請確認網路連線後再試一次")
            } catch (e: JsonParseException) {
                // 伺服器回傳的不是預期的 JSON（原本這種情況 App 會閃退）
                showToast("資料格式錯誤，請稍後再試")
            } finally {
                setLoading(false) // 開啟按鈕可再次查詢
            }
        }
    }

    // 在 IO 執行緒發送請求並解析 JSON，完成後自動回到主執行緒
    private suspend fun fetchRecords(): List<MyObject.Result.Record> =
        withContext(Dispatchers.IO) {
            val request = Request.Builder().url(API_URL).build()
            // use{} 會在讀完後自動關閉 Response
            client.newCall(request).execute().use { response ->
                // 原本沒有檢查狀態碼，伺服器錯誤時也會拿去解析
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                val json = response.body?.string() ?: throw IOException("沒有回傳內容")
                gson.fromJson(json, MyObject::class.java)?.result?.records.orEmpty()
            }
        }

    // 顯示結果
    private fun showDialog(records: List<MyObject.Result.Record>) {
        val items = records.map {
            "地區：${it.siteName ?: "未知"}，狀態：${it.status ?: "無資料"}"
        }
        AlertDialog.Builder(this)
            .setTitle("臺北市空氣品質")
            .setItems(items.toTypedArray(), null)
            .setPositiveButton("關閉", null)
            .show()
    }

    // 查詢中停用按鈕並顯示狀態
    private fun setLoading(loading: Boolean) {
        binding.btnQuery.isEnabled = !loading
        binding.btnQuery.text = if (loading) "查詢中…" else "查詢空氣品質"
    }

    private fun showToast(msg: String) =
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    companion object {
        // 空氣品質指標 API
        private const val API_URL = "https://api.italkutalk.com/api/air"

        // OkHttp 官方建議整個 App 共用一個 OkHttpClient（原本每次查詢都 new 一個），
        // 並設定逾時時間，網路不穩時不會一直卡住
        private val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()

        private val gson = Gson()
    }
}

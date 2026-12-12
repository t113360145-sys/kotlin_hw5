package com.example.lab16_2

import android.content.ContentValues
import android.database.ContentObserver
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.lab16_2.BookContract.COL_BOOK
import com.example.lab16_2.BookContract.COL_PRICE
import com.example.lab16_2.BookContract.CONTENT_URI
import com.example.lab16_2.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val items = ArrayList<String>()
    private lateinit var adapter: ArrayAdapter<String>
    private var isObserving = false

    // 監聽主系統的資料變動：主系統新增、修改、刪除時，子系統的清單自動更新
    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            query(null, showCount = false)
        }
    }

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

        // 宣告 Adapter 並連結 ListView
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, items)
        binding.listView.adapter = adapter
        setListener()

        // 註冊監聽並顯示目前所有書籍；主系統沒安裝時只顯示提示，不會閃退
        isObserving = withProvider {
            contentResolver.registerContentObserver(CONTENT_URI, true, observer)
            true
        } ?: false
        if (isObserving) query(null, showCount = false)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isObserving) contentResolver.unregisterContentObserver(observer)
    }

    private fun setListener() {
        binding.btnInsert.setOnClickListener {
            val name = readName() ?: return@setOnClickListener
            val price = readPrice() ?: return@setOnClickListener
            val values = ContentValues().apply {
                put(COL_BOOK, name)
                put(COL_PRICE, price)
            }
            // 透過 Resolver 向 Provider 新增一筆書籍紀錄，失敗時回傳 null
            val result = withProvider { contentResolver.insert(CONTENT_URI, values) }
            if (result != null) {
                showToast("新增：$name，價格：$price")
                cleanEditText()
            } else if (providerReady) {
                showToast("新增失敗：書名「$name」已存在")
            }
        }

        binding.btnUpdate.setOnClickListener {
            val name = readName() ?: return@setOnClickListener
            val price = readPrice() ?: return@setOnClickListener
            val values = ContentValues().apply { put(COL_PRICE, price) }
            // 條件用「?」佔位，書名放在 selectionArgs
            val count = withProvider {
                contentResolver.update(CONTENT_URI, values, "$COL_BOOK = ?", arrayOf(name))
            } ?: return@setOnClickListener
            if (count > 0) {
                showToast("更新：$name，價格：$price")
                cleanEditText()
            } else {
                showToast("找不到書名「$name」")
            }
        }

        binding.btnDelete.setOnClickListener {
            val name = readName() ?: return@setOnClickListener
            val count = withProvider {
                contentResolver.delete(CONTENT_URI, "$COL_BOOK = ?", arrayOf(name))
            } ?: return@setOnClickListener
            if (count > 0) {
                showToast("刪除：$name")
                cleanEditText()
            } else {
                showToast("找不到書名「$name」")
            }
        }

        binding.btnQuery.setOnClickListener {
            // 沒輸入書名就查詢全部，有輸入就查詢書名包含關鍵字的書
            query(binding.edBook.text.toString().trim().ifEmpty { null }, showCount = true)
        }
    }

    // 透過 Resolver 向 Provider 查詢書籍並顯示在清單
    private fun query(keyword: String?, showCount: Boolean) {
        val selection = if (keyword == null) null else "$COL_BOOK LIKE ?"
        val args = if (keyword == null) null else arrayOf("%$keyword%")
        val cursor = withProvider {
            contentResolver.query(CONTENT_URI, null, selection, args, null)
        }
        if (cursor == null) {
            if (providerReady) showToast("找不到主系統，請先安裝並開啟 Lab16_1")
            return
        }
        items.clear()
        // use{} 會在用完後自動關閉 Cursor
        cursor.use { c ->
            val bookIndex = c.getColumnIndexOrThrow(COL_BOOK)
            val priceIndex = c.getColumnIndexOrThrow(COL_PRICE)
            while (c.moveToNext()) {
                items.add("書名：${c.getString(bookIndex)}　　價格：${c.getInt(priceIndex)}")
            }
        }
        adapter.notifyDataSetChanged()
        if (showCount) showToast("共有${items.size}筆資料")
    }

    // 上一次呼叫 Provider 是否成功連線
    private var providerReady = true

    // 統一處理主系統沒安裝或沒有權限的情況；原本這時 App 會直接閃退
    private inline fun <T> withProvider(block: () -> T): T? =
        try {
            block().also { providerReady = true }
        } catch (e: SecurityException) {
            providerReady = false
            showToast("沒有存取權限：請先安裝 Lab16_1，再重新安裝 Lab16_2")
            null
        } catch (e: IllegalArgumentException) {
            providerReady = false
            showToast("找不到主系統，請先安裝並開啟 Lab16_1")
            null
        }

    private fun readName(): String? =
        binding.edBook.text.toString().trim().ifEmpty {
            showToast("書名請勿留空")
            null
        }

    private fun readPrice(): Int? =
        binding.edPrice.text.toString().trim().toIntOrNull() ?: run {
            showToast("請輸入正確的價格")
            null
        }

    // 建立 showToast 方法顯示 Toast 訊息
    private fun showToast(text: String) =
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    // 清空輸入的書名與價格
    private fun cleanEditText() {
        binding.edBook.setText("")
        binding.edPrice.setText("")
    }
}

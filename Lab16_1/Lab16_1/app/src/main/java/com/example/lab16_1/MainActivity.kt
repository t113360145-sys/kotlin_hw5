package com.example.lab16_1

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.lab16_1.databinding.ActivityMainBinding
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var dbHelper: MyDBHelper
    private val items = ArrayList<String>()
    private lateinit var adapter: ArrayAdapter<String>

    // 監聽 ContentProvider 的資料變動：子系統修改資料時，主系統的清單自動更新
    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = refresh()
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

        dbHelper = MyDBHelper(this)
        // 宣告 Adapter 並連結 ListView
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, items)
        binding.listView.adapter = adapter
        // 設定監聽器
        setListener()
        // 一打開就顯示目前所有書籍（原本要按查詢才看得到）
        refresh()
        contentResolver.registerContentObserver(BookContract.CONTENT_URI, true, observer)
    }

    override fun onDestroy() {
        super.onDestroy()
        contentResolver.unregisterContentObserver(observer)
        dbHelper.close() // 關閉資料庫
    }

    private fun setListener() {
        binding.btnInsert.setOnClickListener {
            val name = readName() ?: return@setOnClickListener
            val price = readPrice() ?: return@setOnClickListener
            // 原本書名重複時會把例外訊息直接顯示給使用者
            if (dbHelper.insertBook(Book(name, price))) {
                showToast("新增：$name，價格：$price")
                onDataChanged()
            } else {
                showToast("新增失敗：書名「$name」已存在")
            }
        }

        binding.btnUpdate.setOnClickListener {
            val name = readName() ?: return@setOnClickListener
            val price = readPrice() ?: return@setOnClickListener
            // 原本 execSQL() 不會回傳筆數，書名不存在也會顯示「更新成功」
            if (dbHelper.updatePrice(name, price) > 0) {
                showToast("更新：$name，價格：$price")
                onDataChanged()
            } else {
                showToast("找不到書名「$name」")
            }
        }

        binding.btnDelete.setOnClickListener {
            val name = readName() ?: return@setOnClickListener
            if (dbHelper.deleteBook(name) > 0) {
                showToast("刪除：$name")
                onDataChanged()
            } else {
                showToast("找不到書名「$name」")
            }
        }

        binding.btnQuery.setOnClickListener {
            // 沒輸入書名就查詢全部，有輸入就查詢書名包含關鍵字的書
            val keyword = binding.edBook.text.toString().trim().ifEmpty { null }
            val books = dbHelper.queryBooks(keyword)
            showBooks(books)
            showToast("共有${books.size}筆資料")
        }
    }

    // 資料有變動：清空輸入框並重新整理清單
    private fun onDataChanged() {
        cleanEditText()
        refresh()
        // 通知所有監聽這個 Uri 的程式（例如子系統）資料已變動
        contentResolver.notifyChange(BookContract.CONTENT_URI, null)
    }

    private fun refresh() = showBooks(dbHelper.queryBooks())

    private fun showBooks(books: List<Book>) {
        items.clear() // 清空舊資料
        books.mapTo(items) { "書名：${it.name}　　價格：${it.price}" }
        adapter.notifyDataSetChanged() // 更新列表資料
    }

    // 讀取書名；trim() 去掉前後空白，只輸入空白也算沒輸入
    private fun readName(): String? =
        binding.edBook.text.toString().trim().ifEmpty {
            showToast("書名請勿留空")
            null
        }

    // 讀取價格；不是整數就提示，不讓程式出錯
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

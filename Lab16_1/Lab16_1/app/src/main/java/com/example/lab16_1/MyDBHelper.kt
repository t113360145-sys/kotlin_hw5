package com.example.lab16_1

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

// 繼承 SQLiteOpenHelper，並把新增、修改、刪除、查詢集中寫在這裡，
// MainActivity 只負責畫面，不直接寫 SQL
class MyDBHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        // 建立 myTable 資料表，表內有 book 字串欄位和 price 整數欄位
        db.execSQL("CREATE TABLE $TABLE($COL_BOOK TEXT PRIMARY KEY, $COL_PRICE INTEGER NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // 升級資料庫版本時，刪除舊資料表，並重新執行 onCreate()，建立新資料表
        db.execSQL("DROP TABLE IF EXISTS $TABLE")
        onCreate(db)
    }

    // 新增一本書；書名重複時 insert() 會回傳 -1
    fun insertBook(book: Book): Boolean {
        val values = ContentValues().apply {
            put(COL_BOOK, book.name)
            put(COL_PRICE, book.price)
        }
        return writableDatabase.insert(TABLE, null, values) != -1L
    }

    // 修改價格，回傳被修改的筆數（0 代表找不到這本書）
    // 用「?」佔位符傳入書名，避免 SQL Injection
    fun updatePrice(name: String, price: Int): Int {
        val values = ContentValues().apply { put(COL_PRICE, price) }
        return writableDatabase.update(TABLE, values, "$COL_BOOK = ?", arrayOf(name))
    }

    // 刪除一本書，回傳被刪除的筆數（0 代表找不到這本書）
    fun deleteBook(name: String): Int =
        writableDatabase.delete(TABLE, "$COL_BOOK = ?", arrayOf(name))

    // 查詢書籍；keyword 為 null 時查詢全部，否則查詢書名包含關鍵字的書
    fun queryBooks(keyword: String? = null): List<Book> {
        val selection = if (keyword == null) null else "$COL_BOOK LIKE ?"
        val args = if (keyword == null) null else arrayOf("%$keyword%")
        // use{} 會在用完後自動關閉 Cursor
        readableDatabase.query(TABLE, null, selection, args, null, null, COL_BOOK).use { c ->
            // 用欄位名稱取得索引，不寫死 0、1
            val bookIndex = c.getColumnIndexOrThrow(COL_BOOK)
            val priceIndex = c.getColumnIndexOrThrow(COL_PRICE)
            val books = mutableListOf<Book>()
            while (c.moveToNext()) {
                books += Book(c.getString(bookIndex), c.getInt(priceIndex))
            }
            return books
        }
    }

    companion object {
        private const val DB_NAME = "myDatabase" // 資料庫名稱
        private const val VERSION = 1 // 資料庫版本
        // 資料表與欄位名稱
        const val TABLE = "myTable"
        const val COL_BOOK = "book"
        const val COL_PRICE = "price"
    }
}

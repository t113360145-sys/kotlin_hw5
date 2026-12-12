package com.example.lab16_1

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri

// 依照 ContentProvider 的標準用法：selection 是 WHERE 條件（例如 "book = ?"），
// selectionArgs 是條件裡「?」對應的值。原本把書名當成 selection、
// 再自己串成 "book='書名'"，書名有單引號就會出錯，也會被 SQL Injection
class MyContentProvider : ContentProvider() {
    private lateinit var dbHelper: MyDBHelper

    override fun onCreate(): Boolean {
        val context = context ?: return false
        dbHelper = MyDBHelper(context)
        return true
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        values ?: return null
        val rowId = dbHelper.writableDatabase.insert(MyDBHelper.TABLE, null, values)
        // 原本新增失敗（rowId = -1）也會回傳 Uri，子系統會誤以為新增成功
        if (rowId == -1L) return null
        notifyChange()
        // 回傳此筆紀錄的 Uri
        return ContentUris.withAppendedId(BookContract.CONTENT_URI, rowId)
    }

    override fun update(
        uri: Uri, values: ContentValues?, selection: String?,
        selectionArgs: Array<String>?
    ): Int {
        values ?: return 0
        // 沒有條件時拒絕執行，避免一次改到所有書
        if (selection.isNullOrBlank()) return 0
        val count = dbHelper.writableDatabase.update(MyDBHelper.TABLE, values, selection, selectionArgs)
        if (count > 0) notifyChange()
        return count
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int {
        // 沒有條件時拒絕執行，避免一次刪掉所有書
        if (selection.isNullOrBlank()) return 0
        val count = dbHelper.writableDatabase.delete(MyDBHelper.TABLE, selection, selectionArgs)
        if (count > 0) notifyChange()
        return count
    }

    override fun query(
        uri: Uri, projection: Array<String>?, selection: String?,
        selectionArgs: Array<String>?, sortOrder: String?
    ): Cursor? =
        dbHelper.readableDatabase.query(
            MyDBHelper.TABLE, projection, selection, selectionArgs,
            null, null, sortOrder ?: MyDBHelper.COL_BOOK
        )

    override fun getType(uri: Uri): String? = null

    // 通知監聽此 Uri 的程式（主系統、子系統）資料已變動
    private fun notifyChange() =
        context?.contentResolver?.notifyChange(BookContract.CONTENT_URI, null)
}

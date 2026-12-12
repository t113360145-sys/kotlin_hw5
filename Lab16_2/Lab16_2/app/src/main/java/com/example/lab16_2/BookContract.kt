package com.example.lab16_2

import android.net.Uri

// 與主系統（Lab16_1）約定的 Provider 位址與欄位名稱，兩邊必須一致
object BookContract {
    const val AUTHORITY = "com.example.lab16"
    val CONTENT_URI: Uri = Uri.parse("content://$AUTHORITY")
    const val COL_BOOK = "book"
    const val COL_PRICE = "price"
}

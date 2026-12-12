package com.example.lab16_1

import android.net.Uri

// 主系統與子系統共用的約定：Provider 的位址與欄位名稱
object BookContract {
    const val AUTHORITY = "com.example.lab16"
    val CONTENT_URI: Uri = Uri.parse("content://$AUTHORITY")
}

package com.example.lab17

import com.google.gson.annotations.SerializedName

// API 回傳的 JSON 結構。
// Gson 會略過 Kotlin 的非空檢查，欄位缺少時非空型別也可能是 null，
// 所以全部宣告成可為 null，使用時再處理，避免閃退。
// @SerializedName 對應 JSON 的欄位名稱，程式裡就能用 Kotlin 慣用的小寫駝峰命名。
data class MyObject(
    val result: Result? = null
) {
    data class Result(
        val records: List<Record>? = null
    ) {
        data class Record(
            @SerializedName("SiteName") val siteName: String? = null,
            @SerializedName("Status") val status: String? = null,
        )
    }
}

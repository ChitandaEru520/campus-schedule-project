package com.xingheyuzhuan.shiguangschedule.data.db.main

import androidx.room.TypeConverter
import kotlinx.serialization.json.Json

class Converters {

    // --------------- Set<String> 转换器 ---------------

    @TypeConverter
    fun fromStringSet(setOfStrings: Set<String>?): String? {
        if (setOfStrings == null) return null
        return Json.encodeToString(setOfStrings)
    }

    @TypeConverter
    fun toStringSet(data: String?): Set<String>? {
        if (data == null) return null
        return try {
            Json.decodeFromString<Set<String>>(data)
        } catch (e: Exception) {
            null
        }
    }

    // --------------- List<String> 转换器（供 ActivityEntity.tags 使用）---------------

    @TypeConverter
    fun fromTagList(list: List<String>?): String? {
        if (list == null) return null
        return Json.encodeToString(list)
    }

    @TypeConverter
    fun toTagList(json: String?): List<String> {
        if (json == null) return emptyList()
        return try {
            Json.decodeFromString<List<String>>(json)
        } catch (e: Exception) {
            emptyList()
        }
    }
}
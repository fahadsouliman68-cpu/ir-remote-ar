package com.irremote.ar.core.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "devices")
data class DeviceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,
    val brand: String,
    val model: String,
    val codesetId: String,
    val acProtocol: String? = null,
    val favorite: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

/** كود مخصّص لزر واحد في جهاز معيّن (NEC hex أو Pronto أو IRP). */
@Entity(tableName = "custom_codes", primaryKeys = ["deviceId", "button"])
data class CustomCodeEntity(
    val deviceId: Long,
    val button: String,
    val format: String,
    val code: String,
)

/** أكواد مستوردة من ملف CSV محلي، تُدمج مع قاعدة irdb في الذاكرة. */
@Entity(
    tableName = "imported_codes",
    indices = [Index("type"), Index(value = ["type", "brand", "model"])],
)
data class ImportedCodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val brand: String,
    val model: String,
    val button: String,
    val protocol: String,
    val device: Int,
    val subdevice: Int,
    val function: Int,
)

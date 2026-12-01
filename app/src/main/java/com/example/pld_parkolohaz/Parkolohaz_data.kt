package com.example.pld_parkolohaz

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class ParkingRecord(
    val id: Long,
    val plate: String,
    val arrivalTime: Long,
    val departureTime: Long?,
    val fee: Int?
)

class ParkingDbHelper(context: Context) :
    SQLiteOpenHelper(context, "parking.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE parking (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                plate TEXT NOT NULL,
                arrival_time INTEGER NOT NULL,
                departure_time INTEGER,
                fee INTEGER
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS parking")
        onCreate(db)
    }

    fun insertArrival(plate: String, arrivalTime: Long): Long {
        val values = ContentValues().apply {
            put("plate", plate)
            put("arrival_time", arrivalTime)
            putNull("departure_time")
            putNull("fee")
        }
        return writableDatabase.insert("parking", null, values)
    }

    fun isPlateActive(plate: String): Boolean {
        readableDatabase.rawQuery(
            "SELECT 1 FROM parking WHERE UPPER(plate) = UPPER(?) AND departure_time IS NULL",
            arrayOf(plate)
        ).use { return it.moveToFirst() }
    }

    fun countActive(): Int {
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM parking WHERE departure_time IS NULL", null
        ).use {
            return if (it.moveToFirst()) it.getInt(0) else 0
        }
    }

    fun getActive(): List<ParkingRecord> = query(
        "SELECT id, plate, arrival_time, departure_time, fee FROM parking " +
                "WHERE departure_time IS NULL ORDER BY arrival_time DESC"
    )

    fun getHistory(): List<ParkingRecord> = query(
        "SELECT id, plate, arrival_time, departure_time, fee FROM parking " +
                "WHERE departure_time IS NOT NULL ORDER BY departure_time DESC"
    )

    fun registerDeparture(id: Long, departureTime: Long, fee: Int) {
        val values = ContentValues().apply {
            put("departure_time", departureTime)
            put("fee", fee)
        }
        writableDatabase.update("parking", values, "id = ?", arrayOf(id.toString()))
    }


    fun deleteHistory(id: Long): Boolean =
        writableDatabase.delete(
            "parking",
            "id = ? AND departure_time IS NOT NULL",
            arrayOf(id.toString())
        ) > 0


    fun totalRevenue(): Long {
        readableDatabase.rawQuery(
            "SELECT COALESCE(SUM(fee), 0) FROM parking WHERE departure_time IS NOT NULL", null
        ).use {
            return if (it.moveToFirst()) it.getLong(0) else 0L
        }
    }

    private fun query(sql: String): List<ParkingRecord> {
        val list = mutableListOf<ParkingRecord>()
        readableDatabase.rawQuery(sql, null).use { c ->
            while (c.moveToNext()) list.add(c.toRecord())
        }
        return list
    }

    private fun Cursor.toRecord(): ParkingRecord {
        val depIdx = getColumnIndexOrThrow("departure_time")
        val feeIdx = getColumnIndexOrThrow("fee")
        return ParkingRecord(
            id = getLong(getColumnIndexOrThrow("id")),
            plate = getString(getColumnIndexOrThrow("plate")),
            arrivalTime = getLong(getColumnIndexOrThrow("arrival_time")),
            departureTime = if (isNull(depIdx)) null else getLong(depIdx),
            fee = if (isNull(feeIdx)) null else getInt(feeIdx)
        )
    }
}
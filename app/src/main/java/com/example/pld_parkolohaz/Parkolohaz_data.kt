package com.example.pld_parkolohaz

import android.R
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.icu.text.CaseMap

data class Parkoltak(
    val id: Int,
    val plate: String,
    val arrival_time: Int,
    val departure_time: Int,
    val fee: Int
)


class Parkolohaz_data(context: Context) :
    SQLiteOpenHelper(context,"parkolo.db",null,1) {

    override fun onCreate(db: SQLiteDatabase?) {
        db?.execSQL(
            """
                CREATE TABLE parkolok (
                Id INTEGER PRIMARY KEY AUTOINCREMENT,
                plate TEXT NOT NULL,
                arrival_time INT NOT NULL,
                departure_time INT,
                fee INT
                )        
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {
        db?.execSQL("DROP TABLE IF EXISTS parkolok")
        onCreate(db)
    }

    fun addNewCar(plate: String, arrival_time: Int, departure_time: Int, fee: Int) {
        val values = ContentValues().apply {
            put("plate", plate)
            put("arrival_time", arrival_time)
            put("departure_time", departure_time)
            put("fee", fee)
        }
        writableDatabase.insert(
            "parkolok", null, values
        )
    }

    fun getAllParked(): List<Parkoltak> {
        val cars = mutableListOf<Parkoltak>()
        val cursor = readableDatabase.rawQuery(
            "SELECT id, plate, arrival_time, departure_time, fee FROM parkolok ORDER BY id DESC",
            null
        )
        cursor.use {
            while (it.moveToNext()){
                val car = Parkoltak(
                    id = it.getInt(it.getColumnIndexOrThrow("id")),
                    plate = it.getString(it.getColumnIndexOrThrow("plate")),
                    arrival_time = it.getInt(it.getColumnIndexOrThrow("arrival_time")),
                    departure_time = it.getInt((it.getColumnIndexOrThrow("departure_time"))),
                    fee = it.getInt(it.getColumnIndexOrThrow("fee"))
                )
                cars.add(car)
            }
        }
        return cars
    }

    fun updateParking(id:Int, plate: String,arrival_time: Int,departure_time: Int,fee: Int)
    {
        val values = ContentValues().apply {
            put("plate", plate)
            put("arrival_time", arrival_time)
            put("departure_time", departure_time)
            put("fee", fee)
        }
        writableDatabase.update(
            "parkolok",values,"id=?",
            arrayOf(id.toString())
        )
    }

    fun deleteFilms(id:Int)
    {
        writableDatabase.delete(
            "parkolok", "id=?",
            arrayOf(id.toString())
        )
    }
}
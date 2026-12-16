package com.ferdi.concertx.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.ferdi.concertx.data.ConcertXContract.ConcertEntry
import com.ferdi.concertx.data.ConcertXContract.TransactionEntry
import com.ferdi.concertx.data.ConcertXContract.UserEntry
import com.ferdi.concertx.model.Concert
import com.ferdi.concertx.model.TransactionItem
import com.ferdi.concertx.model.User

private const val SQL_CREATE_USERS =
    "CREATE TABLE ${UserEntry.TABLE_NAME} (" +
        "${UserEntry.COLUMN_USER_ID} INTEGER PRIMARY KEY AUTOINCREMENT," +
        "${UserEntry.COLUMN_EMAIL} TEXT NOT NULL," +
        "${UserEntry.COLUMN_USERNAME} TEXT NOT NULL UNIQUE," +
        "${UserEntry.COLUMN_PHONE_NUMBER} TEXT NOT NULL," +
        "${UserEntry.COLUMN_PASSWORD} TEXT NOT NULL)"

private const val SQL_CREATE_CONCERTS =
    "CREATE TABLE ${ConcertEntry.TABLE_NAME} (" +
        "${ConcertEntry.COLUMN_CONCERT_ID} INTEGER PRIMARY KEY," +
        "${ConcertEntry.COLUMN_TITLE} TEXT NOT NULL," +
        "${ConcertEntry.COLUMN_ARTIST} TEXT NOT NULL," +
        "${ConcertEntry.COLUMN_VENUE} TEXT NOT NULL," +
        "${ConcertEntry.COLUMN_CITY} TEXT NOT NULL," +
        "${ConcertEntry.COLUMN_LATITUDE} REAL NOT NULL," +
        "${ConcertEntry.COLUMN_LONGITUDE} REAL NOT NULL," +
        "${ConcertEntry.COLUMN_DATE} TEXT NOT NULL," +
        "${ConcertEntry.COLUMN_PRICE} INTEGER NOT NULL," +
        "${ConcertEntry.COLUMN_IMAGE} TEXT NOT NULL," +
        "${ConcertEntry.COLUMN_DESCRIPTION} TEXT NOT NULL," +
        "${ConcertEntry.COLUMN_STOCK} INTEGER NOT NULL)"

private const val SQL_CREATE_TRANSACTIONS =
    "CREATE TABLE ${TransactionEntry.TABLE_NAME} (" +
        "${TransactionEntry.COLUMN_TRANSACTION_ID} INTEGER PRIMARY KEY AUTOINCREMENT," +
        "${TransactionEntry.COLUMN_USER_ID} INTEGER NOT NULL," +
        "${TransactionEntry.COLUMN_CONCERT_ID} INTEGER NOT NULL," +
        "${TransactionEntry.COLUMN_QUANTITY} INTEGER NOT NULL," +
        "FOREIGN KEY (${TransactionEntry.COLUMN_USER_ID}) REFERENCES ${UserEntry.TABLE_NAME}(${UserEntry.COLUMN_USER_ID})," +
        "FOREIGN KEY (${TransactionEntry.COLUMN_CONCERT_ID}) REFERENCES ${ConcertEntry.TABLE_NAME}(${ConcertEntry.COLUMN_CONCERT_ID}))"

private const val SQL_DELETE_TRANSACTIONS = "DROP TABLE IF EXISTS ${TransactionEntry.TABLE_NAME}"
private const val SQL_DELETE_CONCERTS = "DROP TABLE IF EXISTS ${ConcertEntry.TABLE_NAME}"
private const val SQL_DELETE_USERS = "DROP TABLE IF EXISTS ${UserEntry.TABLE_NAME}"

class ConcertXDbHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(SQL_CREATE_USERS)
        db.execSQL(SQL_CREATE_CONCERTS)
        db.execSQL(SQL_CREATE_TRANSACTIONS)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL(SQL_DELETE_TRANSACTIONS)
        db.execSQL(SQL_DELETE_CONCERTS)
        db.execSQL(SQL_DELETE_USERS)
        onCreate(db)
    }

    // --- Users CRUD ---

    fun isUsernameExists(username: String): Boolean {
        val db = readableDatabase
        val cursor = db.query(
            UserEntry.TABLE_NAME,
            arrayOf(UserEntry.COLUMN_USER_ID),
            "LOWER(${UserEntry.COLUMN_USERNAME}) = LOWER(?)",
            arrayOf(username),
            null,
            null,
            null
        )
        val exists = cursor.use { it.moveToFirst() }
        return exists
    }

    fun insertUser(email: String, username: String, phoneNumber: String, password: String): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(UserEntry.COLUMN_EMAIL, email)
            put(UserEntry.COLUMN_USERNAME, username)
            put(UserEntry.COLUMN_PHONE_NUMBER, phoneNumber)
            put(UserEntry.COLUMN_PASSWORD, password)
        }
        return db.insert(UserEntry.TABLE_NAME, null, values)
    }

    fun authenticateUser(username: String, password: String): User? {
        val db = readableDatabase
        val cursor = db.query(
            UserEntry.TABLE_NAME,
            null,
            "${UserEntry.COLUMN_USERNAME} = ? AND ${UserEntry.COLUMN_PASSWORD} = ?",
            arrayOf(username, password),
            null,
            null,
            null
        )
        return cursor.use {
            if (it.moveToFirst()) readUserFromCursor(it) else null
        }
    }

    fun getUserById(userId: Int): User? {
        val db = readableDatabase
        val cursor = db.query(
            UserEntry.TABLE_NAME,
            null,
            "${UserEntry.COLUMN_USER_ID} = ?",
            arrayOf(userId.toString()),
            null,
            null,
            null
        )
        return cursor.use {
            if (it.moveToFirst()) readUserFromCursor(it) else null
        }
    }

    private fun readUserFromCursor(cursor: Cursor): User {
        return User(
            userId = cursor.getInt(cursor.getColumnIndexOrThrow(UserEntry.COLUMN_USER_ID)),
            email = cursor.getString(cursor.getColumnIndexOrThrow(UserEntry.COLUMN_EMAIL)),
            username = cursor.getString(cursor.getColumnIndexOrThrow(UserEntry.COLUMN_USERNAME)),
            phoneNumber = cursor.getString(cursor.getColumnIndexOrThrow(UserEntry.COLUMN_PHONE_NUMBER)),
            password = cursor.getString(cursor.getColumnIndexOrThrow(UserEntry.COLUMN_PASSWORD))
        )
    }

    // --- Concerts CRUD ---

    fun insertOrSyncConcerts(concerts: List<Concert>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (concert in concerts) {
                val existing = getConcertByIdInternal(db, concert.concertId)
                if (existing == null) {
                    val values = ContentValues().apply {
                        put(ConcertEntry.COLUMN_CONCERT_ID, concert.concertId)
                        put(ConcertEntry.COLUMN_TITLE, concert.title)
                        put(ConcertEntry.COLUMN_ARTIST, concert.artist)
                        put(ConcertEntry.COLUMN_VENUE, concert.venue)
                        put(ConcertEntry.COLUMN_CITY, concert.city)
                        put(ConcertEntry.COLUMN_LATITUDE, concert.latitude)
                        put(ConcertEntry.COLUMN_LONGITUDE, concert.longitude)
                        put(ConcertEntry.COLUMN_DATE, concert.date)
                        put(ConcertEntry.COLUMN_PRICE, concert.price)
                        put(ConcertEntry.COLUMN_IMAGE, concert.image)
                        put(ConcertEntry.COLUMN_DESCRIPTION, concert.description)
                        put(ConcertEntry.COLUMN_STOCK, concert.stock)
                    }
                    db.insert(ConcertEntry.TABLE_NAME, null, values)
                } else {
                    // Sync metadata while preserving locally decremented ticket stock
                    val values = ContentValues().apply {
                        put(ConcertEntry.COLUMN_TITLE, concert.title)
                        put(ConcertEntry.COLUMN_ARTIST, concert.artist)
                        put(ConcertEntry.COLUMN_VENUE, concert.venue)
                        put(ConcertEntry.COLUMN_CITY, concert.city)
                        put(ConcertEntry.COLUMN_LATITUDE, concert.latitude)
                        put(ConcertEntry.COLUMN_LONGITUDE, concert.longitude)
                        put(ConcertEntry.COLUMN_DATE, concert.date)
                        put(ConcertEntry.COLUMN_PRICE, concert.price)
                        put(ConcertEntry.COLUMN_IMAGE, concert.image)
                        put(ConcertEntry.COLUMN_DESCRIPTION, concert.description)
                    }
                    db.update(
                        ConcertEntry.TABLE_NAME,
                        values,
                        "${ConcertEntry.COLUMN_CONCERT_ID} = ?",
                        arrayOf(concert.concertId.toString())
                    )
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getAllConcerts(): List<Concert> {
        val db = readableDatabase
        val list = mutableListOf<Concert>()
        val cursor = db.query(
            ConcertEntry.TABLE_NAME,
            null,
            null,
            null,
            null,
            null,
            "${ConcertEntry.COLUMN_CONCERT_ID} ASC"
        )
        cursor.use {
            while (it.moveToNext()) {
                list.add(readConcertFromCursor(it))
            }
        }
        return list
    }

    fun getConcertById(concertId: Int): Concert? {
        return getConcertByIdInternal(readableDatabase, concertId)
    }

    private fun getConcertByIdInternal(db: SQLiteDatabase, concertId: Int): Concert? {
        val cursor = db.query(
            ConcertEntry.TABLE_NAME,
            null,
            "${ConcertEntry.COLUMN_CONCERT_ID} = ?",
            arrayOf(concertId.toString()),
            null,
            null,
            null
        )
        return cursor.use {
            if (it.moveToFirst()) readConcertFromCursor(it) else null
        }
    }

    fun searchConcerts(keyword: String): List<Concert> {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) {
            return getAllConcerts()
        }
        val db = readableDatabase
        val list = mutableListOf<Concert>()
        val pattern = "%${trimmed.lowercase()}%"
        val selection =
            "LOWER(${ConcertEntry.COLUMN_TITLE}) LIKE ? OR " +
                "LOWER(${ConcertEntry.COLUMN_ARTIST}) LIKE ? OR " +
                "LOWER(${ConcertEntry.COLUMN_CITY}) LIKE ?"
        val cursor = db.query(
            ConcertEntry.TABLE_NAME,
            null,
            selection,
            arrayOf(pattern, pattern, pattern),
            null,
            null,
            "${ConcertEntry.COLUMN_CONCERT_ID} ASC"
        )
        cursor.use {
            while (it.moveToNext()) {
                list.add(readConcertFromCursor(it))
            }
        }
        return list
    }

    private fun readConcertFromCursor(cursor: Cursor): Concert {
        return Concert(
            concertId = cursor.getInt(cursor.getColumnIndexOrThrow(ConcertEntry.COLUMN_CONCERT_ID)),
            title = cursor.getString(cursor.getColumnIndexOrThrow(ConcertEntry.COLUMN_TITLE)),
            artist = cursor.getString(cursor.getColumnIndexOrThrow(ConcertEntry.COLUMN_ARTIST)),
            venue = cursor.getString(cursor.getColumnIndexOrThrow(ConcertEntry.COLUMN_VENUE)),
            city = cursor.getString(cursor.getColumnIndexOrThrow(ConcertEntry.COLUMN_CITY)),
            latitude = cursor.getDouble(cursor.getColumnIndexOrThrow(ConcertEntry.COLUMN_LATITUDE)),
            longitude = cursor.getDouble(cursor.getColumnIndexOrThrow(ConcertEntry.COLUMN_LONGITUDE)),
            date = cursor.getString(cursor.getColumnIndexOrThrow(ConcertEntry.COLUMN_DATE)),
            price = cursor.getInt(cursor.getColumnIndexOrThrow(ConcertEntry.COLUMN_PRICE)),
            image = cursor.getString(cursor.getColumnIndexOrThrow(ConcertEntry.COLUMN_IMAGE)),
            description = cursor.getString(cursor.getColumnIndexOrThrow(ConcertEntry.COLUMN_DESCRIPTION)),
            stock = cursor.getInt(cursor.getColumnIndexOrThrow(ConcertEntry.COLUMN_STOCK))
        )
    }

    // --- Transactions CRUD ---

    fun purchaseTicket(userId: Int, concertId: Int, quantity: Int): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val concert = getConcertByIdInternal(db, concertId) ?: return false
            if (quantity <= 0 || quantity > concert.stock) {
                return false
            }

            val txValues = ContentValues().apply {
                put(TransactionEntry.COLUMN_USER_ID, userId)
                put(TransactionEntry.COLUMN_CONCERT_ID, concertId)
                put(TransactionEntry.COLUMN_QUANTITY, quantity)
            }
            val newRowId = db.insert(TransactionEntry.TABLE_NAME, null, txValues)
            if (newRowId == -1L) {
                return false
            }

            val stockValues = ContentValues().apply {
                put(ConcertEntry.COLUMN_STOCK, concert.stock - quantity)
            }
            val updated = db.update(
                ConcertEntry.TABLE_NAME,
                stockValues,
                "${ConcertEntry.COLUMN_CONCERT_ID} = ?",
                arrayOf(concertId.toString())
            )
            if (updated <= 0) {
                return false
            }

            db.setTransactionSuccessful()
            return true
        } finally {
            db.endTransaction()
        }
    }

    fun getTransactionsByUser(userId: Int): List<TransactionItem> {
        val db = readableDatabase
        val list = mutableListOf<TransactionItem>()
        val query = """
            SELECT
                t.${TransactionEntry.COLUMN_TRANSACTION_ID},
                t.${TransactionEntry.COLUMN_USER_ID},
                t.${TransactionEntry.COLUMN_CONCERT_ID},
                t.${TransactionEntry.COLUMN_QUANTITY},
                c.${ConcertEntry.COLUMN_TITLE},
                c.${ConcertEntry.COLUMN_VENUE},
                c.${ConcertEntry.COLUMN_DATE},
                c.${ConcertEntry.COLUMN_IMAGE},
                c.${ConcertEntry.COLUMN_PRICE},
                c.${ConcertEntry.COLUMN_STOCK}
            FROM ${TransactionEntry.TABLE_NAME} t
            INNER JOIN ${ConcertEntry.TABLE_NAME} c
                ON t.${TransactionEntry.COLUMN_CONCERT_ID} = c.${ConcertEntry.COLUMN_CONCERT_ID}
            WHERE t.${TransactionEntry.COLUMN_USER_ID} = ?
            ORDER BY t.${TransactionEntry.COLUMN_TRANSACTION_ID} DESC
        """.trimIndent()

        val cursor = db.rawQuery(query, arrayOf(userId.toString()))
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    TransactionItem(
                        transactionId = it.getInt(0),
                        userId = it.getInt(1),
                        concertId = it.getInt(2),
                        quantity = it.getInt(3),
                        concertTitle = it.getString(4),
                        concertVenue = it.getString(5),
                        concertDate = it.getString(6),
                        concertImage = it.getString(7),
                        concertPrice = it.getInt(8),
                        concertStock = it.getInt(9)
                    )
                )
            }
        }
        return list
    }

    fun updateTransactionQuantity(transactionId: Int, newQuantity: Int): Boolean {
        if (newQuantity <= 0) return false
        val db = writableDatabase
        db.beginTransaction()
        try {
            val cursor = db.query(
                TransactionEntry.TABLE_NAME,
                arrayOf(TransactionEntry.COLUMN_CONCERT_ID, TransactionEntry.COLUMN_QUANTITY),
                "${TransactionEntry.COLUMN_TRANSACTION_ID} = ?",
                arrayOf(transactionId.toString()),
                null,
                null,
                null
            )
            var concertId = -1
            var oldQuantity = 0
            cursor.use {
                if (it.moveToFirst()) {
                    concertId = it.getInt(0)
                    oldQuantity = it.getInt(1)
                }
            }
            if (concertId == -1) return false

            val concert = getConcertByIdInternal(db, concertId) ?: return false
            val maxAllowed = concert.stock + oldQuantity
            if (newQuantity > maxAllowed) {
                return false
            }

            val values = ContentValues().apply {
                put(TransactionEntry.COLUMN_QUANTITY, newQuantity)
            }
            val rows = db.update(
                TransactionEntry.TABLE_NAME,
                values,
                "${TransactionEntry.COLUMN_TRANSACTION_ID} = ?",
                arrayOf(transactionId.toString())
            )
            if (rows <= 0) return false

            val adjustedStock = maxAllowed - newQuantity
            val stockValues = ContentValues().apply {
                put(ConcertEntry.COLUMN_STOCK, adjustedStock)
            }
            db.update(
                ConcertEntry.TABLE_NAME,
                stockValues,
                "${ConcertEntry.COLUMN_CONCERT_ID} = ?",
                arrayOf(concertId.toString())
            )

            db.setTransactionSuccessful()
            return true
        } finally {
            db.endTransaction()
        }
    }

    fun deleteTransaction(transactionId: Int): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val cursor = db.query(
                TransactionEntry.TABLE_NAME,
                arrayOf(TransactionEntry.COLUMN_CONCERT_ID, TransactionEntry.COLUMN_QUANTITY),
                "${TransactionEntry.COLUMN_TRANSACTION_ID} = ?",
                arrayOf(transactionId.toString()),
                null,
                null,
                null
            )
            var concertId = -1
            var oldQuantity = 0
            cursor.use {
                if (it.moveToFirst()) {
                    concertId = it.getInt(0)
                    oldQuantity = it.getInt(1)
                }
            }
            if (concertId == -1) return false

            val rows = db.delete(
                TransactionEntry.TABLE_NAME,
                "${TransactionEntry.COLUMN_TRANSACTION_ID} = ?",
                arrayOf(transactionId.toString())
            )
            if (rows <= 0) return false

            val concert = getConcertByIdInternal(db, concertId)
            if (concert != null) {
                val stockValues = ContentValues().apply {
                    put(ConcertEntry.COLUMN_STOCK, concert.stock + oldQuantity)
                }
                db.update(
                    ConcertEntry.TABLE_NAME,
                    stockValues,
                    "${ConcertEntry.COLUMN_CONCERT_ID} = ?",
                    arrayOf(concertId.toString())
                )
            }

            db.setTransactionSuccessful()
            return true
        } finally {
            db.endTransaction()
        }
    }

    companion object {
        const val DATABASE_VERSION = 1
        const val DATABASE_NAME = "ConcertX.db"
    }
}

package com.ferdi.concertx.data

object ConcertXContract {

    object UserEntry {
        const val TABLE_NAME = "Users"
        const val COLUMN_USER_ID = "UserID"
        const val COLUMN_EMAIL = "Email"
        const val COLUMN_USERNAME = "Username"
        const val COLUMN_PHONE_NUMBER = "PhoneNumber"
        const val COLUMN_PASSWORD = "Password"
    }

    object ConcertEntry {
        const val TABLE_NAME = "Concerts"
        const val COLUMN_CONCERT_ID = "ConcertID"
        const val COLUMN_TITLE = "Title"
        const val COLUMN_ARTIST = "Artist"
        const val COLUMN_VENUE = "Venue"
        const val COLUMN_CITY = "City"
        const val COLUMN_LATITUDE = "Latitude"
        const val COLUMN_LONGITUDE = "Longitude"
        const val COLUMN_DATE = "Date"
        const val COLUMN_PRICE = "Price"
        const val COLUMN_IMAGE = "Image"
        const val COLUMN_DESCRIPTION = "Description"
        const val COLUMN_STOCK = "Stock"
    }

    object TransactionEntry {
        // Quoted because "Transaction" is a reserved keyword in SQLite
        const val TABLE_NAME = "\"Transaction\""
        const val COLUMN_TRANSACTION_ID = "TransactionID"
        const val COLUMN_USER_ID = "UserId"
        const val COLUMN_CONCERT_ID = "ConcertId"
        const val COLUMN_QUANTITY = "Quantity"
    }
}

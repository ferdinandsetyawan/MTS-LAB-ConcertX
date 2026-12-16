package com.ferdi.concertx

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ferdi.concertx.data.ConcertXDbHelper
import com.ferdi.concertx.model.Concert
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ConcertXDbHelperTest {

    private lateinit var dbHelper: ConcertXDbHelper

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(ConcertXDbHelper.DATABASE_NAME)
        dbHelper = ConcertXDbHelper(context)
    }

    @After
    fun tearDown() {
        dbHelper.close()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(ConcertXDbHelper.DATABASE_NAME)
    }

    @Test
    fun fullCrudWorkflow_succeeds() {
        // 1. User registration & auth
        assertFalse(dbHelper.isUsernameExists("alice"))
        val userId = dbHelper.insertUser("alice@mail.com", "alice", "15555215554", "secret1").toInt()
        assertTrue(userId > 0)
        assertTrue(dbHelper.isUsernameExists("alice"))
        assertNotNull(dbHelper.authenticateUser("alice", "secret1"))
        assertNull(dbHelper.authenticateUser("alice", "wrong"))

        // 2. Concert sync & search
        val concerts = listOf(
            Concert(1, "Lany: A Beautiful Blur World Tour", "Lany", "Indonesia Arena", "Jakarta", -6.2153, 106.8036, "2026-10-29", 1500000, "lany", "Desc", 200),
            Concert(2, "NIKI: Buzz World Tour", "NIKI", "Jogja Expo Center", "Jogjakarta", -7.7956, 110.3865, "2026-07-04", 950000, "niki", "Desc", 150)
        )
        dbHelper.insertOrSyncConcerts(concerts)
        assertEquals(2, dbHelper.getAllConcerts().size)
        assertEquals(1, dbHelper.searchConcerts("jakarta").size)
        assertEquals(1, dbHelper.searchConcerts("niki").size)
        assertEquals(0, dbHelper.searchConcerts("bandung").size)

        // 3. Purchase ticket & stock decrement
        assertTrue(dbHelper.purchaseTicket(userId, 1, 3))
        assertEquals(197, dbHelper.getConcertById(1)?.stock)

        // Re-sync from API must not overwrite decremented stock
        dbHelper.insertOrSyncConcerts(concerts)
        assertEquals(197, dbHelper.getConcertById(1)?.stock)

        val txs = dbHelper.getTransactionsByUser(userId)
        assertEquals(1, txs.size)
        assertEquals(3, txs[0].quantity)

        // 4. Update transaction quantity & reject exceeding stock
        assertFalse(dbHelper.updateTransactionQuantity(txs[0].transactionId, 500))
        assertEquals(197, dbHelper.getConcertById(1)?.stock)
        assertTrue(dbHelper.updateTransactionQuantity(txs[0].transactionId, 5))
        assertEquals(5, dbHelper.getTransactionsByUser(userId)[0].quantity)
        assertEquals(195, dbHelper.getConcertById(1)?.stock)

        // 5. Delete transaction
        assertTrue(dbHelper.deleteTransaction(txs[0].transactionId))
        assertTrue(dbHelper.getTransactionsByUser(userId).isEmpty())
        assertEquals(200, dbHelper.getConcertById(1)?.stock)
    }
}

package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ErpRepository
import com.example.data.local.MarketErpDatabase
import com.example.data.local.SeedData
import com.example.i18n.ShiftFormatter
import com.example.i18n.WeekDay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("MarketERP", appName)
    }

    @Test
    fun `seed data populates 7 departments and exact 10 employees`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MarketErpDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ErpRepository(db)
            repo.ensureSeededIfEmpty()

            val settings = repo.settings.first()
            val depts = repo.departments.first()
            val products = repo.products.first()
            val employees = repo.employees.first()

            assertEquals("AED", settings.currencyEn)
            assertEquals("د.إ", settings.currencyAr)
            assertEquals(7, depts.size)
            assertTrue(products.size >= 25)
            assertEquals(10, employees.size)

            val waheed = employees.first { it.nameEn == "Ahmed Waheed" }
            assertEquals("8:00 PM to 7:00 AM", waheed.monShift)
            assertTrue(ShiftFormatter.isDayModified(waheed, WeekDay.MON))
            assertEquals("7:00 AM to 7:00 PM", waheed.wedShift)
            assertTrue(ShiftFormatter.isDayModified(waheed, WeekDay.WED))
            assertEquals("11:00 AM to 10:00 PM", waheed.tueShift)
            assertFalse(ShiftFormatter.isDayModified(waheed, WeekDay.TUE))
            assertEquals("11:00 AM to 10:00 PM", waheed.thuShift)
            assertFalse(ShiftFormatter.isDayModified(waheed, WeekDay.THU))

            assertEquals("من 8 مساءً إلى 7 صباحًا", ShiftFormatter.localizeShift("8:00 PM to 7:00 AM", true))
            assertEquals("إجازة", ShiftFormatter.localizeShift("OFF", true))
        } finally {
            db.close()
        }
    }

    @Test
    fun `json backup and restore preserves data`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MarketErpDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ErpRepository(db)
            repo.ensureSeededIfEmpty()
            val backupJson = repo.exportFullBackupJson()
            repo.importFullBackupJson(backupJson)

            assertEquals(7, repo.departments.first().size)
            assertEquals(10, repo.employees.first().size)
            assertEquals(SeedData.defaultEmployees().size, repo.employees.first().size)
        } finally {
            db.close()
        }
    }
}

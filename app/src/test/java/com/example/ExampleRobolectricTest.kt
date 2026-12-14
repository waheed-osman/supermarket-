package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ErpRepository
import com.example.data.local.MarketErpDatabase
import com.example.data.local.SeedData
import com.example.data.local.entity.PresetShiftEntity
import com.example.data.local.entity.SyncStatus
import com.example.i18n.FormatUtils
import com.example.i18n.ShiftFormatter
import com.example.i18n.WeekDay
import com.example.i18n.arabicStrings
import com.example.i18n.englishStrings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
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
    fun `seed data populates 7 departments, 10 employees, and preset shifts`() = runTest {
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
            val presets = repo.presetShifts.first()

            assertEquals("AED", settings.currencyEn)
            assertEquals("د.إ", settings.currencyAr)
            assertEquals(7, depts.size)
            assertTrue(products.size >= 25)
            assertEquals(10, employees.size)
            assertTrue(presets.size >= 14)

            val waheed = employees.first { it.nameEn == "Ahmed Waheed" }
            assertEquals("8:00 PM to 7:00 AM", waheed.monShift)
            assertTrue(ShiftFormatter.isDayModified(waheed, WeekDay.MON))
            assertEquals("7:00 AM to 7:00 PM", waheed.wedShift)
            assertTrue(ShiftFormatter.isDayModified(waheed, WeekDay.WED))
            assertEquals("11:00 AM to 10:00 PM", waheed.tueShift)
            assertFalse(ShiftFormatter.isDayModified(waheed, WeekDay.TUE))
            assertEquals("11:00 AM to 10:00 PM", waheed.thuShift)
            assertFalse(ShiftFormatter.isDayModified(waheed, WeekDay.THU))

            assertEquals("من 8 مساءً إلى 7 صباحًا", ShiftFormatter.localizeShift("8:00 PM to 7:00 AM", true, presets))
            assertEquals("من 4 عصرًا إلى 3 فجرًا", ShiftFormatter.localizeShift("4:00 PM to 3:00 AM", true, presets))
            assertEquals("من 4 عصرًا إلى 3 فجرًا", ShiftFormatter.localizeShift("4:00 PM to 3:00 AM", true))
            assertEquals("إجازة", ShiftFormatter.localizeShift("OFF", true, presets))
        } finally {
            db.close()
        }
    }

    @Test
    fun `preset shifts CRUD and fast shift tools update schedule accurately`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MarketErpDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ErpRepository(db)
            repo.ensureSeededIfEmpty()

            // Add custom preset shift and verify Arabic label resolution
            repo.savePresetShift(
                PresetShiftEntity(
                    canonicalShift = "2:00 PM to 11:00 PM",
                    labelAr = "من 2 ظهرًا إلى 11 مساءً",
                    sortOrder = 99
                )
            )
            val presets = repo.presetShifts.first()
            assertEquals("من 2 ظهرًا إلى 11 مساءً", ShiftFormatter.localizeShift("2:00 PM to 11:00 PM", true, presets))

            val waheed = repo.employees.first().first { it.nameEn == "Ahmed Waheed" }
            repo.applyShiftToEmployeeDays(waheed, setOf(WeekDay.SAT, WeekDay.SUN), "OFF", false)
            val afterApply = repo.employees.first().first { it.id == waheed.id }
            assertEquals("OFF", afterApply.satShift)
            assertEquals("OFF", afterApply.sunShift)
            assertEquals(5, ShiftFormatter.countWorkDays(afterApply))
            assertEquals(2, ShiftFormatter.countDaysOff(afterApply))

            repo.swapEmployeeDays(afterApply, WeekDay.SAT, WeekDay.FRI)
            val afterSwap = repo.employees.first().first { it.id == waheed.id }
            assertEquals("OFF", afterSwap.friShift)
            assertEquals(waheed.regularShift, afterSwap.satShift)

            repo.resetEmployeeWeekToRegular(afterSwap)
            val afterReset = repo.employees.first().first { it.id == waheed.id }
            assertEquals(7, ShiftFormatter.countWorkDays(afterReset))
            assertFalse(ShiftFormatter.hasAnyModifiedDay(afterReset))
        } finally {
            db.close()
        }
    }

    @Test
    fun `weekly stats and schedule exports work in AR and EN`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MarketErpDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ErpRepository(db)
            repo.ensureSeededIfEmpty()
            val employees = repo.employees.first()
            val presets = repo.presetShifts.first()

            val stats = ShiftFormatter.computeWeeklyStats(employees)
            assertEquals(10, stats.totalEmployees)
            assertEquals(63, stats.totalWorkDays)
            assertEquals(7, stats.totalDaysOff)

            val csvAr = FormatUtils.buildScheduleCsv(employees, arabicStrings(), presets)
            assertTrue(csvAr.contains("أحمد وحيد"))
            assertTrue(csvAr.contains("من 4 عصرًا إلى 3 فجرًا"))

            val jsonEn = FormatUtils.buildScheduleJson(employees, englishStrings(), presets)
            val parsed = JSONObject(jsonEn)
            assertEquals("en", parsed.getString("language"))
            assertEquals(63, parsed.getJSONObject("summary").getInt("totalWorkDays"))
        } finally {
            db.close()
        }
    }

    @Test
    fun `json backup, v2 payload, and last-write-wins merge resolve conflicts`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MarketErpDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ErpRepository(db)
            repo.ensureSeededIfEmpty()
            assertEquals(0, repo.pendingSyncCount.first())

            // Modify a product locally -> pendingSyncCount increases
            val firstProduct = repo.products.first().first()
            repo.saveProduct(firstProduct.copy(sellingPrice = 99.5))
            assertEquals(1, repo.pendingSyncCount.first())

            // Build remote payload where the same product has a NEWER updatedAt -> remote wins conflict
            val remoteJson = JSONObject(repo.exportFullBackupJson())
            val productsArr = remoteJson.getJSONArray("products")
            val futureTs = System.currentTimeMillis() + 60_000L
            for (i in 0 until productsArr.length()) {
                val obj = productsArr.getJSONObject(i)
                if (obj.getString("syncId") == firstProduct.syncId) {
                    obj.put("sellingPrice", 105.0)
                    obj.put("updatedAt", futureTs)
                    break
                }
            }

            val mergeRes = repo.mergeSyncPayload(remoteJson.toString(), markLocalSynced = true)
            assertTrue(mergeRes.recordsPulled >= 1)
            assertTrue(mergeRes.conflictsResolved >= 1)
            assertEquals(0, repo.pendingSyncCount.first())

            val updatedLocal = repo.products.first().first { it.syncId == firstProduct.syncId }
            assertEquals(105.0, updatedLocal.sellingPrice, 0.01)
            assertEquals(SyncStatus.SYNCED, updatedLocal.syncStatus)

            // Also verify full replace restore preserves counts
            repo.importFullBackupJson(repo.exportFullBackupJson())
            assertEquals(7, repo.departments.first().size)
            assertEquals(10, repo.employees.first().size)
            assertEquals(SeedData.defaultPresetShifts().size, repo.presetShifts.first().size)
        } finally {
            db.close()
        }
    }
}

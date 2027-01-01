package com.xixi.subscription

import com.xixi.subscription.data.AppSettings
import com.xixi.subscription.data.Asset
import com.xixi.subscription.data.AssetCategory
import com.xixi.subscription.data.BackupCodec
import com.xixi.subscription.data.BackupFile
import com.xixi.subscription.data.PaymentRecord
import com.xixi.subscription.data.RateTable
import com.xixi.subscription.data.Subscription
import com.xixi.subscription.domain.Billing
import com.xixi.subscription.domain.Features
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** 试用 / 预退订 / 闲置 / 月预算 / 涨价 与备份兼容的纯逻辑自测 */
class FeaturesTest {
    private val today = LocalDate.of(2026, 12, 28)
    private fun sub(
        amount: Double = 15.0,
        trialEnd: Long? = null,
        pendingCancel: Boolean = false,
        lastUsed: Long? = null,
        createdAt: Long = today.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(),
        nextDay: Long = today.plusMonths(1).toEpochDay(),
    ) = Subscription(
        id = 1, name = "测试订阅", amount = amount, currency = "CNY",
        nextBillingDay = nextDay, anchorDay = 28,
        trialEndDay = trialEnd, pendingCancel = pendingCancel, lastUsedDay = lastUsed,
        createdAt = createdAt,
    )

    @Test
    fun trialRemindsAt3And1Days_thenConvertsToPaid() {
        val s = sub(trialEnd = today.plusDays(3).toEpochDay())
        assertTrue(Features.isTrial(s, today))
        assertEquals(3L, Features.trialDaysLeft(s, today))
        assertTrue(Features.shouldTrialRemind(s, today))
        assertFalse(Features.shouldTrialRemind(s.copy(trialNotifiedDay = today.toEpochDay()), today))
        assertFalse(Features.shouldTrialRemind(s.copy(trialEndDay = today.plusDays(2).toEpochDay()), today))
        assertTrue(Features.shouldTrialRemind(s.copy(trialEndDay = today.plusDays(1).toEpochDay()), today))

        val paid = Features.convertTrialToPaid(s, today)
        assertNull(paid.trialEndDay)
        assertTrue(paid.active)
        assertEquals(s.trialEndDay, paid.firstBillingDay)
        assertFalse(Features.isTrial(paid, today))
        assertFalse(com.xixi.subscription.domain.RenewalProcessor.shouldRemind(paid, today, true))
    }

    @Test
    fun cancelTrial_archivesWithoutPaying() {
        val s = sub(trialEnd = today.plusDays(1).toEpochDay())
        val canceled = Features.cancelTrial(s)
        assertFalse(canceled.active)
        assertNull(canceled.trialEndDay)
    }

    @Test
    fun pendingCancel_remindsToTurnOffAutoRenew_thenArchives() {
        val due = today.plusDays(2)
        val s = sub(pendingCancel = true, nextDay = due.toEpochDay())
        assertTrue(Features.shouldPendingCancelRemind(s, today))
        assertFalse(com.xixi.subscription.domain.RenewalProcessor.shouldRemind(s, today, true))
        assertNull(Features.archiveIfCancelDue(s, today))

        val archived = Features.archiveIfCancelDue(s.copy(nextBillingDay = today.minusDays(1).toEpochDay()), today)
        assertNotNull(archived)
        assertFalse(archived!!.active)
        assertTrue(archived.pendingCancel) // 保留标记，列表显示「已归档 · 预退订」，记录不删
    }

    @Test
    fun idleDetection_usesLastUsedOrDefaultCreated() {
        val old = sub(lastUsed = today.minusDays(400).toEpochDay())
        assertTrue(Features.isIdle(old, today))
        assertEquals(400L, Features.idleDays(old, today))
        val used = old.copy(lastUsedDay = today.minusDays(10).toEpochDay())
        assertFalse(Features.isIdle(used, today))

        val oldCreated = today.minusDays(500).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertTrue(Features.isIdle(sub(createdAt = oldCreated), today))
        assertEquals(today.minusDays(500), Features.lastUsedDate(sub(createdAt = oldCreated), today))
    }

    @Test
    fun monthlyBudget_detectsOverspend() {
        val p = PaymentRecord(
            subscriptionId = 1, billingDay = today.plusMonths(1).toEpochDay(), amount = 120.0,
            currency = "CNY", auto = false,
            recordedAt = today.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(),
        )
        val paid = Features.monthPaid(listOf(p), RateTable(emptyMap(), 0), "CNY", YearMonth.from(today))
        assertEquals(120.0, paid, 0.001)
        assertTrue(Features.isOverBudget(paid, 100.0))
        assertFalse(Features.isOverBudget(paid, 0.0))
        assertFalse(Features.isOverBudget(80.0, 100.0))
    }

    @Test
    fun priceIncrease_comparesWithPreviousPayment() {
        val first = PaymentRecord(id = 1, subscriptionId = 1, billingDay = today.minusMonths(1).toEpochDay(), amount = 15.0, currency = "CNY", auto = false)
        val second = PaymentRecord(id = 2, subscriptionId = 1, billingDay = today.toEpochDay(), amount = 18.0, currency = "CNY", auto = false)
        assertEquals(3.0, Features.priceIncreaseOf(listOf(first), second)!!, 0.001)
        assertNull(Features.priceIncreaseOf(listOf(first, second), second.copy(amount = 15.0)))
        assertEquals("测试订阅从15涨到18（人民币）", Features.priceIncreaseText("测试订阅", 15.0, 18.0, "CNY"))
        val jumps = Features.priceJumps(listOf(first, second), listOf(sub()))
        assertEquals(1, jumps.size)
        assertEquals(15.0, jumps[0].from, 0.001)
        assertEquals(18.0, jumps[0].to, 0.001)
    }

    @Test
    fun backup_roundTripsNewFields_andAcceptsOldJson() {
        val s = sub(trialEnd = today.plusDays(5).toEpochDay(), pendingCancel = true, lastUsed = today.minusDays(3).toEpochDay())
        val asset = Asset(name = "MacBook", category = AssetCategory.DIGITAL, value = 9800.0, currency = "CNY")
        val data = BackupFile(settings = AppSettings(monthlyBudget = 250.0), subscriptions = listOf(s), assets = listOf(asset))
        val back = BackupCodec.decode(BackupCodec.encode(data))
        assertEquals(250.0, back.settings.monthlyBudget, 0.001)
        assertEquals("MacBook", back.assets.single().name)
        assertEquals(9800.0, back.assets.single().value, 0.001)
        assertEquals(s.trialEndDay, back.subscriptions.single().trialEndDay)
        assertTrue(back.subscriptions.single().pendingCancel)
        assertEquals(s.lastUsedDay, back.subscriptions.single().lastUsedDay)

        val legacy = """{"app":"Subnook","version":2,"subscriptions":[{"name":"老订阅","amount":10.0,"currency":"CNY","nextBillingDay":20000,"anchorDay":1}]}"""
        val old = BackupCodec.decode(legacy)
        assertEquals("老订阅", old.subscriptions.single().name)
        assertNull(old.subscriptions.single().trialEndDay)
        assertFalse(old.subscriptions.single().pendingCancel)
        assertEquals(0.0, old.settings.monthlyBudget, 0.001)
    }
}

package com.xixi.subscription.domain

import com.xixi.subscription.data.Currencies
import com.xixi.subscription.data.PaymentRecord
import com.xixi.subscription.data.RateTable
import com.xixi.subscription.data.Subscription
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * 订阅管家扩展能力（纯逻辑，方便单元测试）：
 * 免费试用 / 预退订 / 闲置检测 / 月预算 / 涨价检测。
 */
object Features {

    // ---- 免费试用 ----

    /** 距离试用结束还有几天；负数=已过期，null=非试用订阅 */
    fun trialDaysLeft(sub: Subscription, today: LocalDate = Billing.today()): Long? =
        sub.trialEndDay?.let { ChronoUnit.DAYS.between(today, LocalDate.ofEpochDay(it)) }

    /** 是否处于试用中（未过期、启用中、非分期） */
    fun isTrial(sub: Subscription, today: LocalDate = Billing.today()): Boolean {
        val left = trialDaysLeft(sub, today) ?: return false
        return sub.active && !sub.isInstallment && left >= 0
    }

    /** 试用结束前 3 天和 1 天强提醒「取消还是转付费」，每天最多一次 */
    fun shouldTrialRemind(sub: Subscription, today: LocalDate = Billing.today(), timeReached: Boolean = true): Boolean {
        if (!sub.active || sub.isInstallment || !timeReached || !sub.remindEnabled) return false
        val left = trialDaysLeft(sub, today) ?: return false
        if (sub.trialNotifiedDay == today.toEpochDay()) return false
        return left == 3L || left == 1L
    }

    /** 转付费：清掉试用信息，从试用结束日按原周期开始正常计费（首个计费日不早于今天） */
    fun convertTrialToPaid(sub: Subscription, today: LocalDate = Billing.today()): Subscription {
        val end = sub.trialEndDay?.let(LocalDate::ofEpochDay) ?: return sub
        val from = maxOf(today, end.plusDays(1))
        var next = Billing.shift(end, sub.cycleCount, sub.cycleUnit, sub.anchorDay)
        var guard = 0
        while (next < from && guard++ < 1000) next = Billing.next(sub, next)
        return sub.copy(
            trialEndDay = null,
            trialNotifiedDay = null,
            firstBillingDay = end.toEpochDay(),
            nextBillingDay = next.toEpochDay(),
            remindedForDay = null,
            active = true,
            pendingCancel = false,
        )
    }

    /** 取消试用：直接归档（不删记录） */
    fun cancelTrial(sub: Subscription): Subscription = sub.copy(
        active = false,
        trialEndDay = null,
        trialNotifiedDay = null,
        remindedForDay = null,
    )

    // ---- 预退订（到期不续） ----

    /** 到期前提醒「去平台关自动续费」，而不是提醒付款；沿用用户设的提前天数 */
    fun shouldPendingCancelRemind(sub: Subscription, today: LocalDate = Billing.today(), timeReached: Boolean = true): Boolean {
        if (!sub.active || !sub.pendingCancel || !sub.remindEnabled || !timeReached) return false
        if (sub.remindedForDay == today.toEpochDay()) return false
        val due = LocalDate.ofEpochDay(sub.nextBillingDay)
        return today >= due.minusDays(sub.remindDaysBefore.toLong()) && today < due
    }

    /** 预退订已到期：自动归档（active=false），保留订阅与全部付款记录 */
    fun archiveIfCancelDue(sub: Subscription, today: LocalDate = Billing.today()): Subscription? {
        if (!sub.active || !sub.pendingCancel) return null
        if (LocalDate.ofEpochDay(sub.nextBillingDay) > today) return null
        return sub.copy(active = false, remindedForDay = null, overdueNotifiedDay = null)
    }

    // ---- 闲置检测 ----

    /** 最近使用日：没标记过就按创建日算 */
    fun lastUsedDate(sub: Subscription, today: LocalDate = Billing.today()): LocalDate {
        val marked = sub.lastUsedDay?.let(LocalDate::ofEpochDay)
        if (marked != null) return minOf(marked, today)
        val created = Instant.ofEpochMilli(sub.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
        return minOf(created, today)
    }

    /** 一年（365 天）没标记使用过 */
    fun isIdle(sub: Subscription, today: LocalDate = Billing.today(), days: Long = 365): Boolean =
        sub.active && ChronoUnit.DAYS.between(lastUsedDate(sub, today), today) >= days

    fun idleDays(sub: Subscription, today: LocalDate = Billing.today()): Long =
        ChronoUnit.DAYS.between(lastUsedDate(sub, today), today)

    // ---- 月预算 ----

    /**
     * 本月实际已付（折算成显示币种），用于首页预算超额提醒。
     * 按付款实际发生时间 recordedAt 归月（不是账单日）：今天点了「我已付款」立刻计入本月预算，
     * 补记上个月账单时也不会错算进这个月。
     */
    fun monthPaid(payments: List<PaymentRecord>, rates: RateTable, currency: String, ym: YearMonth = YearMonth.from(Billing.today())): Double =
        payments.filter { !it.prepay && YearMonth.from(
            Instant.ofEpochMilli(it.recordedAt).atZone(ZoneId.systemDefault()).toLocalDate()
        ) == ym }.sumOf { rates.convert(it.amount, it.currency, currency) }

    fun isOverBudget(paid: Double, budget: Double): Boolean = budget > 0.0 && paid > budget + 0.005

    // ---- 涨价记录 ----

    data class PriceJump(
        val subId: Long,
        val name: String,
        val from: Double,
        val to: Double,
        val currency: String,
        val day: Long,
        val count: Int,
        val totalIncrease: Double,
    ) {
        val increase: Double get() = to - from
    }

    /** 一条新付款相对上期的涨价金额（同订阅、同币种、非提前还款）；没涨返回 null */
    fun priceIncreaseOf(history: List<PaymentRecord>, current: PaymentRecord): Double? {
        if (current.prepay) return null
        val prev = history.filter { it.subscriptionId == current.subscriptionId && !it.prepay && it.currency == current.currency }
            .filter { it.billingDay < current.billingDay || (it.billingDay == current.billingDay && it.id < current.id) }
            .maxWith(compareBy<PaymentRecord> { it.billingDay }.thenBy { it.id }) ?: return null
        return if (current.amount > prev.amount + 0.005) round2(current.amount - prev.amount) else null
    }

    /** 涨价提示文案：「XX从15涨到18」 */
    fun priceIncreaseText(name: String, from: Double, to: Double, currency: String): String =
        "${name}从${plain(from)}涨到${plain(to)}（${Currencies.name(currency)}）"

    /** 统计页涨价榜：按订阅聚合所有涨价记录，按最近一次涨幅降序 */
    fun priceJumps(payments: List<PaymentRecord>, subs: List<Subscription>): List<PriceJump> {
        val byId = subs.associateBy { it.id }
        val out = mutableMapOf<Long, PriceJump>()
        payments.filter { !it.prepay }.groupBy { it.subscriptionId }.forEach { (subId, list) ->
            val sorted = list.sortedWith(compareBy<PaymentRecord> { it.billingDay }.thenBy { it.id })
            var prev: PaymentRecord? = null
            for (p in sorted) {
                val last = prev
                if (last != null && p.currency == last.currency && p.amount > last.amount + 0.005) {
                    val old = out[subId]
                    val inc = round2(p.amount - last.amount)
                    out[subId] = PriceJump(
                        subId = subId,
                        name = byId[subId]?.name ?: old?.name ?: "已删除订阅",
                        from = last.amount, to = p.amount, currency = p.currency, day = p.billingDay,
                        count = (old?.count ?: 0) + 1,
                        totalIncrease = round2((old?.totalIncrease ?: 0.0) + inc),
                    )
                }
                prev = p
            }
        }
        return out.values.sortedByDescending { it.increase }
    }

    private fun round2(v: Double) = kotlin.math.round(v * 100) / 100.0
    private fun plain(v: Double) = round2(v).toBigDecimal().stripTrailingZeros().toPlainString()
}

package com.xixi.subscription.domain

import com.xixi.subscription.data.PaymentRecord
import com.xixi.subscription.data.SettingsRepository
import com.xixi.subscription.data.Subscription
import com.xixi.subscription.data.SubscriptionDao
import com.xixi.subscription.notify.Notifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * 每日处理：
 * 1. 试用中：不自动扣款，结束前 3 天 / 1 天强提醒「取消还是转付费」
 * 2. 预退订（到期不续）：到期前提醒去平台关自动续费，到期后自动归档不删记录
 * 3. 自动续费的订阅，账单日已过 -> 记一笔付款并滚动到下一个账单日
 * 4. 手动付款的订阅，保持不动，等待用户确认
 * 5. 发送"即将扣款/逾期未付"通知；每次记账和上期比涨了就提示「XX从15涨到18」
 */
class RenewalProcessor(
    private val dao: SubscriptionDao,
    private val settings: SettingsRepository,
    private val notifier: Notifier,
) {
    private val mutex = Mutex()

    /** 前台涨价/试用结果提示（由 App.onCreate 注入，走主线程 AppToast） */
    var onPriceUp: ((String) -> Unit)? = null

    data class PriceAlert(val sub: Subscription, val from: Double, val to: Double)

    suspend fun run(now: LocalDateTime = LocalDateTime.now()) = mutex.withLock {
        val today = now.toLocalDate()
        val s = settings.get()
        val notifyTimeReached = now.toLocalTime() >= LocalTime.of(s.notifyHour, s.notifyMinute)
        val alerts = mutableListOf<PriceAlert>()
        for (orig in dao.getAll()) {
            if (!orig.active) continue
            var sub = orig

            // ① 免费试用：只提醒决定，不扣款、不发扣款提醒
            if (Features.isTrial(sub, today)) {
                val left = Features.trialDaysLeft(sub, today) ?: 0L
                if (Features.shouldTrialRemind(sub, today, notifyTimeReached) ||
                    (left <= 0L && sub.trialNotifiedDay != today.toEpochDay())
                ) {
                    notifier.trialDecision(sub, left)
                    sub = sub.copy(trialNotifiedDay = today.toEpochDay())
                }
                if (sub != orig) dao.upsert(sub)
                continue
            }

            // ② 预退订已到期：自动归档，保留订阅与全部付款记录
            val archived = Features.archiveIfCancelDue(sub, today)
            if (archived != null) {
                dao.upsert(archived)
                notifier.cancel(sub.id)
                continue
            }

            // ③ 预退订未到期：提醒去平台关自动续费，而不是提醒付款
            if (Features.shouldPendingCancelRemind(sub, today, notifyTimeReached)) {
                notifier.pendingCancel(sub, today)
                if (sub.remindedForDay != today.toEpochDay()) {
                    sub = sub.copy(remindedForDay = today.toEpochDay())
                    dao.upsert(sub)
                }
                continue
            }

            sub = Installments.normalize(rollAutoRenew(sub, today, alerts))
            // 分期还完最后一期会被停用，不再提醒
            if (sub.active) sub = remind(sub, today, notifyTimeReached)
            if (sub != orig) dao.upsert(sub)
        }
        emitPriceAlerts(alerts)
    }

    /** 记账并检测涨价（与上期普通付款金额相比） */
    private suspend fun recordPayment(
        sub: Subscription,
        billingDay: Long,
        amount: Double,
        auto: Boolean,
        term: Int?,
        balanceUsed: Double,
        alerts: MutableList<PriceAlert>,
    ) {
        val prev = dao.lastPayment(sub.id)
        dao.insertPayment(
            PaymentRecord(
                subscriptionId = sub.id, billingDay = billingDay, amount = amount, currency = sub.currency,
                auto = auto, term = term, balanceUsed = balanceUsed,
            ),
        )
        if (prev != null && prev.currency == sub.currency && amount > prev.amount + 0.005) {
            alerts += PriceAlert(sub, prev.amount, amount)
        }
    }

    private suspend fun emitPriceAlerts(alerts: List<PriceAlert>) {
        alerts.forEach { a ->
            notifier.priceUp(a.sub, a.from, a.to)
            val text = Features.priceIncreaseText(a.sub.name, a.from, a.to, a.sub.currency)
            withContext(Dispatchers.Main) { onPriceUp?.invoke(text) }
        }
    }

    private suspend fun rollAutoRenew(sub: Subscription, today: LocalDate, alerts: MutableList<PriceAlert>): Subscription {
        if (!sub.autoRenew) return sub
        var next = LocalDate.ofEpochDay(sub.nextBillingDay)
        var guard = 0
        // 分期还完最后一期就停，不再往后记账
        val last = if (sub.isInstallment) Installments.endDate(sub) else LocalDate.MAX
        var balance = sub.balance
        while (next < today && next <= last && guard++ < 1000) {
            val amount = Billing.amountOn(sub, next)
            // 余额付款：余额不够就扣不了款，停在这一期（变成逾期，提醒充值后手动确认），不假装已付
            if (Balance.usesBalance(sub) && !Balance.canPay(sub, amount, balance)) break
            val used = Balance.deduction(sub, amount, balance)
            recordPayment(sub, next.toEpochDay(), amount, true, termOf(sub, next), used, alerts)
            balance = com.xixi.subscription.data.roundMoney(balance - used)
            next = Billing.next(sub, next)
        }
        return if (next.toEpochDay() == sub.nextBillingDay) sub else sub.copy(nextBillingDay = next.toEpochDay(), balance = balance)
    }

    /** 自动扣款的余额付款，因为余额不足卡在了已经过去的账单日 */
    private fun stuckOnBalance(sub: Subscription, today: LocalDate): Boolean =
        sub.autoRenew && Balance.usesBalance(sub) && LocalDate.ofEpochDay(sub.nextBillingDay) < today

    private fun remind(sub: Subscription, today: LocalDate, timeReached: Boolean): Subscription {
        var out = sub
        val due = LocalDate.ofEpochDay(sub.nextBillingDay)
        if (shouldRemind(sub, today, timeReached)) {
            notifier.upcoming(sub, today)
            out = out.copy(remindedForDay = today.toEpochDay())
        }
        // 手动付款逾期 / 余额不足没扣成：每天提醒一次
        if ((!sub.autoRenew || stuckOnBalance(sub, today)) && sub.remindEnabled && due < today && timeReached &&
            sub.overdueNotifiedDay != today.toEpochDay()
        ) {
            notifier.overdue(sub, today)
            out = out.copy(overdueNotifiedDay = today.toEpochDay())
        }
        return out
    }

    companion object {
        /** 从账单日前 N 天开始，到账单日当天，每天到点提醒一次（remindedForDay 记录最后一次提醒的日期） */
        fun shouldRemind(sub: Subscription, today: LocalDate, timeReached: Boolean): Boolean {
            if (!sub.active || !sub.remindEnabled || !timeReached || sub.pendingCancel) return false
            if (sub.trialEndDay != null) return false
            if (sub.remindedForDay == today.toEpochDay()) return false
            val due = LocalDate.ofEpochDay(sub.nextBillingDay)
            return today >= due.minusDays(sub.remindDaysBefore.toLong()) && today <= due
        }
    }

    /**
     * 用户确认付款：记账并推进一个周期。
     * 余额付款会从余额里扣；余额不够时扣到 0，返回还差的钱（用户确认已付，说明差额用别的方式付了）。
     */
    suspend fun confirmPaid(id: Long): Double = mutex.withLock {
        val sub = dao.get(id) ?: return@withLock 0.0
        if (Installments.isFinished(sub) || sub.pendingCancel || Features.isTrial(sub)) return@withLock 0.0
        val due = LocalDate.ofEpochDay(sub.nextBillingDay)
        val amount = Billing.amountOn(sub, due)
        val used = Balance.deduction(sub, amount)
        val alerts = mutableListOf<PriceAlert>()
        recordPayment(sub, sub.nextBillingDay, amount, false, termOf(sub, due), used, alerts)
        val next = Billing.next(sub)
        dao.upsert(
            Installments.normalize(
                sub.copy(nextBillingDay = next.toEpochDay(), overdueNotifiedDay = null, balance = com.xixi.subscription.data.roundMoney(sub.balance - used)),
            ),
        )
        notifier.cancel(sub.id)
        emitPriceAlerts(alerts)
        if (Balance.usesBalance(sub)) com.xixi.subscription.data.roundMoney(amount - used) else 0.0
    }

    /** 试用通知直达按钮「转付费」：自动变普通订阅 */
    suspend fun convertTrial(id: Long) = mutex.withLock {
        val sub = dao.get(id) ?: return@withLock
        val next = Features.convertTrialToPaid(sub)
        dao.upsert(next)
        notifier.cancel(id)
        val text = "「${sub.name}」已转为付费订阅"
        withContext(Dispatchers.Main) { onPriceUp?.invoke(text) }
    }

    /** 试用通知直达按钮「取消试用」：归档，不删记录 */
    suspend fun cancelTrial(id: Long) = mutex.withLock {
        val sub = dao.get(id) ?: return@withLock
        dao.upsert(Features.cancelTrial(sub))
        notifier.cancel(id)
        val text = "已取消「${sub.name}」的免费试用"
        withContext(Dispatchers.Main) { onPriceUp?.invoke(text) }
    }

    /** 标记今天用过（闲置检测） */
    suspend fun markUsed(id: Long, today: LocalDate = LocalDate.now()) = mutex.withLock {
        val sub = dao.get(id) ?: return@withLock
        if (sub.lastUsedDay == today.toEpochDay()) return@withLock
        dao.upsert(sub.copy(lastUsedDay = today.toEpochDay()))
        withContext(Dispatchers.Main) { onPriceUp?.invoke("已记录「${sub.name}」今天使用过") }
    }

    // ---- 余额：和每日处理用同一把锁，避免后台扣款和充值同时改余额时互相覆盖 ----

    suspend fun topUp(subId: Long, amount: Double, day: LocalDate = LocalDate.now()) = mutex.withLock {
        val sub = dao.get(subId) ?: return@withLock
        dao.topUp(com.xixi.subscription.data.TopUp(subscriptionId = sub.id, day = day.toEpochDay(), amount = amount, currency = sub.currency))
    }

    suspend fun deleteTopUp(t: com.xixi.subscription.data.TopUp) = mutex.withLock { dao.deleteTopUpWithRevert(t) }

    /** 删除付款记录：余额付款的钱退回余额；删的是最近一笔（比如误点了「我已付款」）时，下次账单日退回这笔的账单日 */
    suspend fun deletePayment(p: PaymentRecord) = mutex.withLock {
        val rolled = dao.get(p.subscriptionId)?.let { Billing.rollbackOnDelete(it, p, dao.latestBillingDay(it.id)) }
        dao.deletePaymentWithRefund(p, rolled)
        if (rolled != null) notifier.cancel(rolled.id)
    }

    /** 跳过本期（例如这期没续），不记账直接推进 */
    suspend fun skip(id: Long) = mutex.withLock {
        val sub = dao.get(id) ?: return@withLock
        if (Installments.isFinished(sub)) return@withLock
        dao.upsert(Installments.normalize(sub.copy(nextBillingDay = Billing.next(sub).toEpochDay(), overdueNotifiedDay = null)))
        notifier.cancel(sub.id)
    }

    /** 分期提前还款：记一笔「提前还款」，分期按剩余部分重新计算（或直接还清） */
    suspend fun prepay(id: Long, amount: Double, mode: Installments.PrepayMode, today: LocalDate = LocalDate.now()): Installments.PrepayResult? =
        mutex.withLock {
            val sub = dao.get(id) ?: return@withLock null
            if (!sub.isInstallment || Installments.isFinished(sub)) return@withLock null
            val r = Installments.prepay(sub, amount, mode, today)
            dao.insertPayment(
                PaymentRecord(subscriptionId = sub.id, billingDay = today.toEpochDay(), amount = amount, currency = sub.currency, auto = false,
                    prepay = true, undo = Installments.snapshot(sub)),
            )
            dao.upsert(r.sub)
            notifier.cancel(sub.id)
            r
        }

    sealed interface UndoResult {
        data object Restored : UndoResult
        /** 这笔提前还款之后又记过账：要先删掉后面的记录，否则恢复后进度对不上 */
        data class LaterPayments(val count: Int) : UndoResult
        /** 旧版本（1.2.4 / 1.2.5 调试版）记的提前还款没有快照，只能删记录 */
        data object NoSnapshot : UndoResult
        data object NotFound : UndoResult
    }

    /** 删除一条提前还款记录，并把分期恢复成提前还款之前的样子 */
    suspend fun undoPrepay(paymentId: Long, deleteWithoutSnapshot: Boolean = false): UndoResult = mutex.withLock {
        val p = dao.getPayment(paymentId) ?: return@withLock UndoResult.NotFound
        val sub = dao.get(p.subscriptionId) ?: return@withLock UndoResult.NotFound
        val later = dao.countPaymentsAfter(sub.id, p.recordedAt, p.id)
        if (later > 0) return@withLock UndoResult.LaterPayments(later)
        val restored = p.undo?.let { Installments.restoreFrom(sub, it) }
        if (restored == null) {
            if (deleteWithoutSnapshot) dao.deletePayment(p)
            return@withLock UndoResult.NoSnapshot
        }
        dao.undoPrepay(p, restored)
        UndoResult.Restored
    }

    /** 分期的付款记录写上是第几期（显示用的期数，提前还款后也连续） */
    private fun termOf(sub: Subscription, date: LocalDate): Int? =
        if (sub.isInstallment) Installments.displayTerm(sub, date) else null
}

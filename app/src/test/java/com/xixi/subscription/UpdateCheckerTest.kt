package com.xixi.subscription

import com.xixi.subscription.data.Updater
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 版本比较测试（UpdateChecker 已被照搬徒步小记的 Updater 取代，这里测新的四段式比较逻辑） */
class UpdateCheckerTest {
    @Test fun isNewer_basic() {
        assertTrue(Updater.isNewer("v1.2.0", "1.1.0"))
        assertTrue(Updater.isNewer("1.10.0", "1.9.3"))
        assertTrue(Updater.isNewer("v1.0.1.1", "1.0.1.0"))
    }

    @Test fun isNewer_fourSegment() {
        // 四段式：第四段 0~10 逐段比，1.0.1.0 < 1.0.1.1
        assertTrue(Updater.isNewer("v1.0.1.1", "1.0.1.0"))
        assertTrue(Updater.isNewer("v1.0.0.10", "1.0.0.9"))
        assertFalse(Updater.isNewer("v1.0.1.0", "1.0.1.0"))
        assertFalse(Updater.isNewer("v1.0.0.9", "1.0.0.10"))
    }

    @Test fun isNewer_equalAndOlder() {
        assertFalse(Updater.isNewer("1.1.0", "1.1.0"))
        assertFalse(Updater.isNewer("1.1.0", "1.2.0"))
        assertFalse(Updater.isNewer("bad-tag", "1.0.0.0")) // 无数字的 tag 不能误判成更新
    }
}

package com.yeamin.jolpai.platform

import platform.Foundation.NSDate
import platform.Foundation.NSRecursiveLock
import platform.Foundation.timeIntervalSince1970

actual fun currentTimeMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()

actual class EngineLock actual constructor() {
    private val lock = NSRecursiveLock()

    actual fun lock() = lock.lock()

    actual fun unlock() = lock.unlock()
}

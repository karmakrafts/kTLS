/*
 * Copyright 2026 Karma Krafts
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

@file:OptIn(ExperimentalNativeApi::class)

package dev.karmakrafts.ktls

import kotlinx.atomicfu.locks.ReentrantLock
import kotlinx.atomicfu.locks.withLock
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.ref.WeakReference
import kotlin.native.concurrent.ThreadLocal as KNThreadLocal

@PublishedApi
internal val tlsFactories: HashMap<WeakReference<Any>, () -> Any?> = HashMap()

@PublishedApi
internal val tlsFactoriesLock: ReentrantLock = ReentrantLock()

@PublishedApi
@KNThreadLocal
internal val tls: HashMap<WeakReference<Any>, Any?> = HashMap()

@PublishedApi
internal fun cleanDeadRefs() {
    tls -= tls.keys.filter { ref -> ref.get() == null }.toSet()
    tlsFactoriesLock.withLock {
        tlsFactories -= tlsFactories.keys.filter { ref -> ref.get() == null }.toSet()
    }
}

@PublishedApi
internal class NativeThreadLocal<T> : ThreadLocal<T> {
    private val refObject: Any = Any()
    val ref: WeakReference<Any> = WeakReference(refObject)

    @Suppress("UNCHECKED_CAST")
    override var value: T
        get() {
            if (ref in tls) return tls[ref] as T
            val factory = tlsFactoriesLock.withLock {
                checkNotNull(tlsFactories[ref]) {
                    "Missing thread local factory for default value"
                }
            }
            val value = factory()
            tls[ref] = value
            return value as T
        }
        set(value) {
            tls[ref] = value
        }
}

@Suppress("NOTHING_TO_INLINE")
public actual inline fun <T> ThreadLocal(): ThreadLocal<T> {
    cleanDeadRefs()
    return NativeThreadLocal()
}

public actual inline fun <T> ThreadLocal(crossinline initialValue: () -> T): ThreadLocal<T> {
    cleanDeadRefs()
    val local = NativeThreadLocal<T>()
    tlsFactoriesLock.withLock {
        tlsFactories[local.ref] = {
            initialValue()
        }
    }
    return local
}
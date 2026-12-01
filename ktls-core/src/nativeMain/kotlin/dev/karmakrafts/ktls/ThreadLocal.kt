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

import kotlin.contracts.InvocationKind
import kotlin.contracts.contract
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.ref.WeakReference
import kotlin.native.concurrent.ThreadLocal as KNThreadLocal

@KNThreadLocal
private val tls: HashMap<WeakReference<Any>, Any?> = HashMap()

@PublishedApi
internal fun cleanDeadRefs() {
    tls -= tls.keys.filter { ref -> ref.get() == null }.toSet()
}

@PublishedApi
internal value class NativeThreadLocal<T>(
    val ref: WeakReference<Any> = WeakReference(Any())
) : ThreadLocal<T> {
    @Suppress("UNCHECKED_CAST")
    override var value: T
        get() = tls[ref] as T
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
    contract {
        callsInPlace(initialValue, InvocationKind.EXACTLY_ONCE)
    }
    cleanDeadRefs()
    return NativeThreadLocal<T>().apply {
        value = initialValue()
    }
}
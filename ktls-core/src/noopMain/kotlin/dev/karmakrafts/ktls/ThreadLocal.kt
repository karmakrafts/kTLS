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

package dev.karmakrafts.ktls

import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

@PublishedApi
internal class NoopThreadLocal<T> : ThreadLocal<T> {
    private var _value: T? = null

    override var value: T
        get() = requireNotNull(_value) {
            "Thread local value not initialized"
        }
        set(value) {
            _value = value
        }
}

@Suppress("NOTHING_TO_INLINE")
public actual inline fun <T> ThreadLocal(): ThreadLocal<T> = NoopThreadLocal()

public actual inline fun <T> ThreadLocal(crossinline initialValue: () -> T): ThreadLocal<T> {
    contract {
        callsInPlace(initialValue, InvocationKind.EXACTLY_ONCE)
    }
    return NoopThreadLocal<T>().apply {
        value = initialValue()
    }
}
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

import kotlin.reflect.KProperty

/**
 * Reads [ThreadLocal.value] when this container is used as a property delegate.
 *
 * @param T the type of the delegated value.
 * @receiver the container from which to read the value.
 * @param thisRef the owner of the delegated property, or `null` for a top-level or local property; unused.
 * @param property metadata for the delegated property; unused.
 * @return the container's current value, with the same initialization requirements as [ThreadLocal.value].
 */
@Suppress("NOTHING_TO_INLINE")
public inline operator fun <T> ThreadLocal<T>.getValue(thisRef: Any?, property: KProperty<*>): T = value

/**
 * Assigns [ThreadLocal.value] when this container is used as a mutable property delegate.
 *
 * @param T the type of the delegated value.
 * @receiver the container in which to store the value.
 * @param thisRef the owner of the delegated property, or `null` for a top-level or local property; unused.
 * @param property metadata for the delegated property; unused.
 * @param value the new value to store for the current thread, or for the container on JavaScript and WebAssembly.
 */
@Suppress("NOTHING_TO_INLINE")
public inline operator fun <T> ThreadLocal<T>.setValue(thisRef: Any?, property: KProperty<*>, value: T) {
    this.value = value
}
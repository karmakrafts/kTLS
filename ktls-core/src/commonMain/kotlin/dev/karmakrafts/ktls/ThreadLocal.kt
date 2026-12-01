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

/**
 * A container whose [value] is stored separately for each thread on JVM, Android and Kotlin/Native.
 *
 * On JavaScript and WebAssembly, this is a single-value container without thread-local isolation.
 * Instances can also be used as property delegates through [getValue] and [setValue].
 *
 * @param T the type of value stored in the container.
 */
public interface ThreadLocal<T> {
    /**
     * The value associated with the current thread, or the single stored value on JavaScript and WebAssembly.
     *
     * Assigning a value does not change the values associated with other threads. Reading before
     * initialization has platform-dependent behavior; initialize the value before reading it.
     * On JavaScript and WebAssembly, reading a stored `null` also throws [IllegalArgumentException].
     */
    public var value: T
}

/**
 * Creates a thread-local container without an initial value.
 *
 * Assign [ThreadLocal.value] on each thread before reading it; this factory does not guarantee a
 * usable default value, even when [T] is nullable.
 *
 * @param T the type of value to store.
 * @return a new, uninitialized container.
 */
public expect inline fun <T> ThreadLocal(): ThreadLocal<T>

/**
 * Creates a thread-local container initialized using [initialValue].
 *
 * On JVM and Android, [initialValue] is invoked lazily for each thread when its value is first read,
 * unless a value has already been assigned on that thread. On Kotlin/Native, it is invoked immediately
 * and initializes only the creating thread's value; other threads must assign their own value before
 * reading it. On JavaScript and WebAssembly, it is invoked immediately to initialize the single stored value.
 *
 * @param T the type of value to store.
 * @param initialValue supplies the initial value according to the platform's initialization behavior.
 * @return a new container using the supplied initializer.
 */
public expect inline fun <T> ThreadLocal(crossinline initialValue: () -> T): ThreadLocal<T>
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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame

class ThreadLocalExtensionsTest {
    @Test
    fun readOnlyLocalDelegateReadsCurrentValue() {
        val local = ThreadLocal { "initial" }
        val value by local

        assertEquals("initial", value)
        local.value = "replacement"
        assertEquals("replacement", value)
    }

    @Test
    fun mutableLocalDelegateReadsAndWritesContainer() {
        val local = ThreadLocal<Int>()
        var value by local

        value = 42
        assertEquals(42, local.value)
        local.value = 100
        assertEquals(100, value)
        value = 200
        assertEquals(200, value)
        assertEquals(200, local.value)
    }

    @Test
    fun memberDelegatesShareTheirBackingContainer() {
        val local = ThreadLocal { "initial" }
        val first = DelegatedValue(local)
        val second = DelegatedValue(local)

        assertEquals("initial", first.value)
        first.value = "replacement"

        assertEquals("replacement", local.value)
        assertEquals("replacement", second.value)
    }

    @Test
    fun delegateOperatorsSupportCustomImplementationsAndNullValues() {
        val local = object : ThreadLocal<String?> {
            override var value: String? = "initial"
        }
        var value by local

        assertEquals("initial", value)
        value = null
        assertNull(local.value)
        assertNull(value)
        local.value = "replacement"
        assertEquals("replacement", value)
    }

    @Test
    fun delegateOperatorsForwardEveryAccessExactlyOnce() {
        var reads = 0
        var writes = 0
        var stored = 1
        val local = object : ThreadLocal<Int> {
            override var value: Int
                get() {
                    reads++
                    return stored
                }
                set(value) {
                    writes++
                    stored = value
                }
        }
        var value by local

        assertEquals(0, reads)
        assertEquals(0, writes)
        value = 42
        assertEquals(42, stored)
        assertEquals(0, reads)
        assertEquals(1, writes)
        assertEquals(42, value)
        stored = 100
        assertEquals(100, value)
        assertEquals(2, reads)
        assertEquals(1, writes)
    }

    @Test
    fun delegateOperatorsPropagateAccessorFailures() {
        val readFailure = IllegalStateException("read failed")
        val writeFailure = IllegalArgumentException("write failed")
        val local = object : ThreadLocal<Int> {
            override var value: Int
                get() = throw readFailure
                set(value) {
                    throw writeFailure
                }
        }
        var value by local

        assertSame(readFailure, assertFailsWith<IllegalStateException> { value })
        assertSame(writeFailure, assertFailsWith<IllegalArgumentException> { value = 42 })
    }

    private class DelegatedValue(local: ThreadLocal<String>) {
        var value: String by local
    }
}
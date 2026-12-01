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
import kotlin.test.assertNull
import kotlin.test.assertSame

class ThreadLocalTest {
    @Test
    fun uninitializedContainerStoresAssignedValue() {
        val local = ThreadLocal<Int>()

        local.value = 42

        assertEquals(42, local.value)
    }

    @Test
    fun assignedValueCanBeReplacedRepeatedly() {
        val local = ThreadLocal<String>()

        for (value in listOf("first", "", "last")) {
            local.value = value
            assertEquals(value, local.value)
            assertEquals(value, local.value)
        }
    }

    @Test
    fun initializedContainerReturnsAndReplacesInitialValue() {
        val local = ThreadLocal { 42 }

        assertEquals(42, local.value)
        assertEquals(42, local.value)
        local.value = 100
        assertEquals(100, local.value)
    }

    @Test
    fun containersWithoutInitializersAreIndependent() {
        val first = ThreadLocal<Int>()
        val second = ThreadLocal<Int>()

        first.value = 1
        second.value = 2
        first.value = 3

        assertEquals(3, first.value)
        assertEquals(2, second.value)
    }

    @Test
    fun containersWithInitializersAreIndependent() {
        val first = ThreadLocal { 1 }
        val second = ThreadLocal { 2 }

        assertEquals(1, first.value)
        assertEquals(2, second.value)
        first.value = 3
        assertEquals(3, first.value)
        assertEquals(2, second.value)
    }

    @Test
    fun valuesPreserveObjectIdentity() {
        val initial = mutableListOf(1)
        val replacement = mutableListOf(2)
        val local = ThreadLocal { initial }

        assertSame(initial, local.value)
        initial += 3
        assertEquals(listOf(1, 3), local.value)
        local.value = replacement
        assertSame(replacement, local.value)
    }

    @Test
    fun nullableContainerStoresNonNullValue() {
        val local = ThreadLocal<String?>()

        local.value = "value"

        assertEquals("value", local.value)
    }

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

    private class DelegatedValue(local: ThreadLocal<String>) {
        var value: String by local
    }
}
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
import kotlin.test.assertSame

class NoopThreadLocalTest {
    @Test
    fun initializerRunsImmediatelyAndOnlyOnce() {
        var calls = 0
        val local = ThreadLocal { ++calls }

        assertEquals(1, calls)
        assertEquals(1, local.value)
        assertEquals(1, local.value)
        local.value = 42
        assertEquals(42, local.value)
        assertEquals(1, calls)
    }

    @Test
    fun initializerFailurePropagatesFromConstruction() {
        val failure = IllegalStateException("initialization failed")

        assertSame(failure, assertFailsWith<IllegalStateException> {
            ThreadLocal<String> { throw failure }
        })
    }

    @Test
    fun readBeforeAssignmentFailsAndContainerRemainsUsable() {
        val local = ThreadLocal<String>()

        assertFailsWith<IllegalArgumentException> { local.value }
        local.value = "assigned"
        assertEquals("assigned", local.value)
    }

    @Test
    fun nullInitializerRunsOnceButItsValueCannotBeRead() {
        var calls = 0
        val local = ThreadLocal<String?> {
            ++calls
            null
        }

        assertEquals(1, calls)
        assertFailsWith<IllegalArgumentException> { local.value }
        assertFailsWith<IllegalArgumentException> { local.value }
        assertEquals(1, calls)
        local.value = "replacement"
        assertEquals("replacement", local.value)
    }

    @Test
    fun assignedNullCannotBeReadEvenForNullableContainer() {
        val local = ThreadLocal<String?>()
        local.value = null

        assertFailsWith<IllegalArgumentException> { local.value }
        local.value = "replacement"
        assertEquals("replacement", local.value)
    }

    @Test
    fun nullAssignmentReplacesPreviousValue() {
        val local = ThreadLocal<String?> { "initial" }

        assertEquals("initial", local.value)
        local.value = null
        assertFailsWith<IllegalArgumentException> { local.value }
        local.value = "replacement"
        assertEquals("replacement", local.value)
    }

    @Test
    fun delegateReadPropagatesUninitializedAndNullFailures() {
        val local = ThreadLocal<String?>()
        var value by local

        assertFailsWith<IllegalArgumentException> { value }
        value = "assigned"
        assertEquals("assigned", local.value)
        value = null
        assertFailsWith<IllegalArgumentException> { value }
        value = "replacement"
        assertEquals("replacement", value)
    }
}
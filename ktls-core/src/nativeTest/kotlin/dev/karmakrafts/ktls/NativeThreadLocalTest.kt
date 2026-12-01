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

@file:OptIn(ObsoleteWorkersApi::class)

package dev.karmakrafts.ktls

import kotlin.native.concurrent.ObsoleteWorkersApi
import kotlin.native.concurrent.TransferMode
import kotlin.native.concurrent.Worker
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame

class NativeThreadLocalTest {
    @Test
    fun initializerRunsEagerlyExactlyOnce() {
        var calls = 0
        val local = ThreadLocal {
            calls++
            "initial"
        }

        assertEquals(1, calls)
        assertEquals("initial", local.value)
        assertEquals("initial", local.value)
        local.value = "updated"
        assertEquals("updated", local.value)
        assertEquals(1, calls)
    }

    @Test
    fun initializerExceptionPropagatesFromConstruction() {
        val failure = IllegalStateException("initializer failed")
        var calls = 0

        val thrown = assertFailsWith<IllegalStateException> {
            ThreadLocal<String> {
                calls++
                throw failure
            }
        }

        assertSame(failure, thrown)
        assertEquals(1, calls)
    }

    @Test
    fun nullableInitializerAndAssignmentsPreserveNull() {
        val local = ThreadLocal<String?> { null }

        assertNull(local.value)
        local.value = "value"
        assertEquals("value", local.value)
        local.value = null
        assertNull(local.value)
    }

    @Test
    fun nullableValueCanBeAssignedWithoutInitializer() {
        val local = ThreadLocal<String?>()

        local.value = null
        assertNull(local.value)
        local.value = "value"
        assertEquals("value", local.value)
        local.value = null
        assertNull(local.value)
    }

    @Test
    fun initializerOnlyInitializesCreatingThreadAndWorkerAssignsBeforeReading() {
        var calls = 0
        val local = ThreadLocal {
            calls++
            "creating-thread"
        }
        assertEquals(1, calls)
        val worker = Worker.start()
        try {
            val result = worker.execute(TransferMode.SAFE, { local }) {
                it.value = "worker"
                it.value
            }.result

            assertEquals("worker", result)
            assertEquals("creating-thread", local.value)
            assertEquals(1, calls)

            local.value = "creating-thread-updated"
            val workerValue = worker.execute(TransferMode.SAFE, { local }) {
                it.value
            }.result

            assertEquals("worker", workerValue)
            assertEquals("creating-thread-updated", local.value)
            assertEquals(1, calls)
        }
        finally {
            worker.requestTermination().result
        }
    }

    @Test
    fun assignedNullableValuesAreIsolatedAcrossThreads() {
        val local = ThreadLocal<String?>()
        local.value = "creating-thread"
        val worker = Worker.start()
        try {
            val result = worker.execute(TransferMode.SAFE, { local }) {
                it.value = null
                it.value
            }.result

            assertNull(result)
            assertEquals("creating-thread", local.value)

            local.value = null
            val workerValue = worker.execute(TransferMode.SAFE, { local }) {
                it.value = "worker"
                it.value
            }.result

            assertEquals("worker", workerValue)
            assertNull(local.value)
        }
        finally {
            worker.requestTermination().result
        }
    }

    @Test
    fun delegatedPropertyIsIsolatedAcrossThreads() {
        val holder = DelegatedValue()
        assertEquals("creating-thread", holder.value)
        val worker = Worker.start()
        try {
            val result = worker.execute(TransferMode.SAFE, { holder }) {
                it.value = "worker"
                it.value
            }.result

            assertEquals("worker", result)
            assertEquals("creating-thread", holder.value)

            holder.value = "creating-thread-updated"
            val workerValue = worker.execute(TransferMode.SAFE, { holder }) {
                it.value
            }.result

            assertEquals("worker", workerValue)
            assertEquals("creating-thread-updated", holder.value)
        }
        finally {
            worker.requestTermination().result
        }
    }

    private class DelegatedValue {
        var value: String by ThreadLocal { "creating-thread" }
    }
}
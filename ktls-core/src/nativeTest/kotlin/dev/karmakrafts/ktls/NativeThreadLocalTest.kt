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

@file:OptIn(NativeRuntimeApi::class, ObsoleteWorkersApi::class)

package dev.karmakrafts.ktls

import kotlin.native.concurrent.ObsoleteWorkersApi
import kotlin.native.concurrent.TransferMode
import kotlin.native.concurrent.Worker
import kotlin.native.runtime.GC
import kotlin.native.runtime.NativeRuntimeApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame

class NativeThreadLocalTest {
    @Test
    fun initializerIsLazyAndRunsOnlyOncePerThread() {
        var calls = 0
        val local = ThreadLocal {
            calls++
            "initial"
        }

        assertEquals(0, calls)
        assertEquals("initial", local.value)
        assertEquals("initial", local.value)
        local.value = "updated"
        assertEquals("updated", local.value)
        assertEquals(1, calls)
    }

    @Test
    fun failingInitializerIsRetriedOnNextRead() {
        val failure = IllegalStateException("initializer failed")
        var calls = 0
        val local = ThreadLocal {
            if (++calls == 1) throw failure
            "initialized"
        }

        assertEquals(0, calls)
        assertSame(failure, assertFailsWith<IllegalStateException> { local.value })
        assertEquals("initialized", local.value)
        assertEquals("initialized", local.value)
        assertEquals(2, calls)
    }

    @Test
    fun assignmentBeforeFirstReadSkipsInitializer() {
        var calls = 0
        val local = ThreadLocal { ++calls }

        local.value = 42

        assertEquals(42, local.value)
        assertEquals(0, calls)
    }

    @Test
    fun readBeforeAssignmentFailsAndContainerRemainsUsable() {
        val local = ThreadLocal<String>()

        assertFailsWith<IllegalStateException> { local.value }
        local.value = "assigned"
        assertEquals("assigned", local.value)
    }

    @Test
    fun nullInitialValueIsCached() {
        var calls = 0
        val local = ThreadLocal<String?> {
            ++calls
            null
        }

        assertNull(local.value)
        assertNull(local.value)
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
    fun nullAssignmentBeforeFirstReadSkipsInitializer() {
        var calls = 0
        val local = ThreadLocal<String?> {
            ++calls
            "initial"
        }

        local.value = null

        assertNull(local.value)
        assertNull(local.value)
        assertEquals(0, calls)
        local.value = "replacement"
        assertEquals("replacement", local.value)
    }

    @Test
    fun assignmentSkipsInitializationOnlyOnAssigningThread() = withWorker { worker ->
        val local = ThreadLocal { "initial" }
        local.value = "assigned"

        val workerValue = worker.execute(TransferMode.SAFE, { local }) {
            it.value
        }.result

        assertEquals("initial", workerValue)
        assertEquals("assigned", local.value)
    }

    @Test
    fun initializerCreatesAndCachesIndependentValuesOnEachThread() = withWorker { worker ->
        val local = ThreadLocal { Any() }
        val mainValue = local.value
        val workerValue = worker.execute(TransferMode.SAFE, { local }) {
            it.value
        }.result

        assertNotSame(mainValue, workerValue)
        assertSame(mainValue, local.value)
        assertSame(workerValue, worker.execute(TransferMode.SAFE, { local }) {
            it.value
        }.result)
    }

    @Test
    fun liveContainersRetainValuesAndInitializersAfterGarbageCollection() = withWorker { worker ->
        val assigned = ThreadLocal<Any>()
        val assignedValue = Any()
        assigned.value = assignedValue
        val initialized = ThreadLocal { Any() }
        val initialValue = initialized.value

        GC.collect()
        ThreadLocal<Int>()

        assertSame(assignedValue, assigned.value)
        assertSame(initialValue, initialized.value)
        val workerValue = worker.execute(TransferMode.SAFE, { initialized }) {
            it.value
        }.result
        assertNotSame(initialValue, workerValue)
    }

    @Test
    fun assignedNullableValuesAreIsolatedAcrossThreads() = withWorker { worker ->
        val local = ThreadLocal<String?>()
        local.value = "creating-thread"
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

    @Test
    fun delegatedPropertyIsIsolatedAcrossThreads() = withWorker { worker ->
        val holder = DelegatedValue()
        assertEquals("creating-thread", holder.value)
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

    private fun <T> withWorker(action: (Worker) -> T): T {
        val worker = Worker.start()
        return try {
            action(worker)
        }
        finally {
            worker.requestTermination().result
        }
    }

    private class DelegatedValue {
        var value: String by ThreadLocal { "creating-thread" }
    }
}
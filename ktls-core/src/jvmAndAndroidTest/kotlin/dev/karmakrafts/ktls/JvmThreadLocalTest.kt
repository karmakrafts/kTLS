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

import java.util.concurrent.Callable
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame

class JvmThreadLocalTest {
    @Test
    fun initializerIsLazyAndRunsOnlyOncePerThread() {
        var calls = 0
        val local = ThreadLocal { ++calls }

        assertEquals(0, calls)
        assertEquals(1, local.value)
        assertEquals(1, local.value)
        local.value = 42
        assertEquals(42, local.value)
        assertEquals(1, calls)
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
    fun failingInitializerIsRetriedOnNextRead() {
        val failure = IllegalStateException("initialization failed")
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
    fun nullInitialValueIsCached() {
        var calls = 0
        val local = ThreadLocal<String?> {
            ++calls
            null
        }

        assertNull(local.value)
        assertNull(local.value)
        assertEquals(1, calls)
        local.value = "replacement"
        assertEquals("replacement", local.value)
    }

    @Test
    fun nullAssignmentSkipsInitializerAndCanBeReplaced() {
        var calls = 0
        val local = ThreadLocal<String?> {
            ++calls
            "initial"
        }

        local.value = null

        assertNull(local.value)
        assertEquals(0, calls)
        local.value = "replacement"
        assertEquals("replacement", local.value)
        local.value = null
        assertNull(local.value)
    }

    @Test
    fun uninitializedContainerSupportsNullAssignment() {
        val local = ThreadLocal<String?>()

        local.value = null

        assertNull(local.value)
    }

    @Test
    fun assignedValuesAreIsolatedBetweenThreads() = withWorker { worker ->
        val local = ThreadLocal<String>()
        local.value = "main"

        assertEquals("worker", worker.call {
            local.value = "worker"
            local.value
        })
        assertEquals("main", local.value)
        local.value = "main updated"
        assertEquals("worker", worker.call { local.value })
        assertEquals("main updated", local.value)
    }

    @Test
    fun initializerCreatesAndCachesIndependentValuesOnEachThread() = withWorker { worker ->
        val local = ThreadLocal { Any() }
        val mainValue = local.value
        val workerValue = worker.call { local.value }

        assertNotSame(mainValue, workerValue)
        assertSame(mainValue, local.value)
        assertSame(workerValue, worker.call { local.value })
        val replacement = Any()
        worker.call { local.value = replacement }
        assertSame(replacement, worker.call { local.value })
        assertSame(mainValue, local.value)
    }

    @Test
    fun assignmentSkipsInitializationOnlyOnAssigningThread() = withWorker { worker ->
        val local = ThreadLocal { "initial" }
        local.value = "assigned"

        assertEquals("initial", worker.call { local.value })
        assertEquals("assigned", local.value)
    }

    @Test
    fun delegatedPropertiesAreIsolatedBetweenThreads() = withWorker { worker ->
        val local = ThreadLocal { "initial" }
        val owner = DelegatedValue(local)
        owner.value = "main"

        assertEquals("initial", worker.call { owner.value })
        worker.call { owner.value = "worker" }

        assertEquals("main", owner.value)
        assertEquals("worker", worker.call { owner.value })
    }

    private fun <T> withWorker(action: (ExecutorService) -> T): T {
        val worker = Executors.newSingleThreadExecutor()
        return try {
            action(worker)
        }
        finally {
            worker.shutdownNow()
        }
    }

    private fun <T> ExecutorService.call(action: () -> T): T = submit(Callable { action() }).get(10, TimeUnit.SECONDS)

    private class DelegatedValue(local: ThreadLocal<String>) {
        var value: String by local
    }
}
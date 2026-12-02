package org.alexandriebackendjava.service;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnowFlakeTest {

    private static final long EPOCH = 1700000000000L;

    @Test
    void uniquenessAndMonotonicOrderingInLoop() {
        SnowFlake generator = new SnowFlake(EPOCH, 1L, 1L);
        int count = 20_000;
        Set<Long> ids = new HashSet<>(count);

        long previousId = Long.MIN_VALUE;
        for (int i = 0; i < count; i++) {
            long id = generator.generate();
            assertTrue(id > previousId, "Expected ID to be strictly greater than previous ID");
            assertTrue(ids.add(id), "Duplicate ID generated: " + id);
            previousId = id;
        }

        assertEquals(count, ids.size());
    }

    @Test
    void multiThreadStressTestProducesUniqueIds() throws InterruptedException, ExecutionException {
        SnowFlake generator = new SnowFlake(EPOCH, 2L, 3L);
        int threads = 8;
        int idsPerThread = 5_000;
        int expectedTotal = threads * idsPerThread;

        Set<Long> collectedIds = ConcurrentHashMap.newKeySet();

        try (ExecutorService executor = Executors.newFixedThreadPool(threads)) {
            var tasks = new java.util.ArrayList<Callable<Void>>(threads);
            for (int t = 0; t < threads; t++) {
                tasks.add(() -> {
                    for (int i = 0; i < idsPerThread; i++) {
                        long id = generator.generate();
                        assertTrue(collectedIds.add(id), "Duplicate ID across threads: " + id);
                    }
                    return null;
                });
            }

            for (Future<Void> future : executor.invokeAll(tasks)) {
                future.get();
            }
        }

        assertEquals(expectedTotal, collectedIds.size());
    }

    @Test
    void futureEpochThrowsIllegalStateException() {
        long futureEpoch = System.currentTimeMillis() + 60_000L;
        SnowFlake generator = new SnowFlake(futureEpoch, 0L, 0L);

        assertThrows(IllegalStateException.class, generator::generate);
    }
}
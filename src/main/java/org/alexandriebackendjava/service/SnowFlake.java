package org.alexandriebackendjava.service;

import org.springframework.stereotype.Component;

import java.util.concurrent.locks.ReentrantLock;

public class SnowFlake {

    private static final long WORKER_ID_BITS = 5L;
    private static final long PROCESS_ID_BITS = 5L;
    private static final long INCREMENT_BITS = 12L;

    private static final long TIMESTAMP_SHIFT = WORKER_ID_BITS + PROCESS_ID_BITS + INCREMENT_BITS;
    private static final long WORKER_ID_SHIFT = PROCESS_ID_BITS + INCREMENT_BITS;
    private static final long PROCESS_ID_SHIFT = INCREMENT_BITS;

    private static final long MAX_WORKER_ID = (1L << WORKER_ID_BITS) - 1L;
    private static final long MAX_PROCESS_ID = (1L << PROCESS_ID_BITS) - 1L;
    private static final long MAX_INCREMENT = (1L << INCREMENT_BITS) - 1L;

    private final long epoch;
    private final long workerId;
    private final long processId;
    private final ReentrantLock lock = new ReentrantLock();

    private long increment = 0L;

    public SnowFlake(long epoch) {
        this(epoch, ProcessHandle.current().pid(), ProcessHandle.current().parent()
                .map(ProcessHandle::pid).orElse(0L));
    }

    public SnowFlake(long epoch, long workerId, long processId) {
        this.epoch = epoch;
        this.workerId = workerId & MAX_WORKER_ID;
        this.processId = processId & MAX_PROCESS_ID;
        this.increment = 0L;
    }

    public long generate() {
        lock.lock();
        try {
            long timestamp = System.currentTimeMillis();

            if (timestamp < epoch) {
                throw new IllegalStateException("Clock moved backwards or current timestamp is before epoch");
            }

            increment = (increment + 1L) & MAX_INCREMENT;
            if (increment == 0L) {
                long next = System.currentTimeMillis();
                while (next <= timestamp) {
                    Thread.onSpinWait();
                    next = System.currentTimeMillis();
                }
                timestamp = next;
            }

            return ((timestamp - epoch) << TIMESTAMP_SHIFT)
                    | (workerId << WORKER_ID_SHIFT)
                    | (processId << PROCESS_ID_SHIFT)
                    | increment;
        } finally {
            lock.unlock();
        }
    }

    public SnowflakeInfo deconstruct(long id) {
        return new SnowflakeInfo(
                id,
                (id >> TIMESTAMP_SHIFT) + epoch,
                (id >> WORKER_ID_SHIFT) & MAX_WORKER_ID,
                (id >> PROCESS_ID_SHIFT) & MAX_PROCESS_ID,
                id & MAX_INCREMENT,
                epoch
        );
    }

    public record SnowflakeInfo(
            long id,
            long timestamp,
            long workerId,
            long processId,
            long increment,
            long epoch
    ) {}
}
package com.example.priceparser.metrics;

import io.micrometer.context.ContextSnapshotFactory;

/**
 * Трейс хранится в ThreadLocal, поэтому в новый поток сам не попадает.
 * wrap() запоминает трейс текущего потока и восстанавливает его в том, который выполнит задачу.
 */
public class TraceContext {

    private static final ContextSnapshotFactory SNAPSHOTS = ContextSnapshotFactory.builder().build();

    public static Runnable wrap(Runnable task) {
        return SNAPSHOTS.captureAll().wrap(task);
    }
}

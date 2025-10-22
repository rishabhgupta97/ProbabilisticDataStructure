package com.bloomfilter.monitoring;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

/**
 * Thread-safe metrics collection for Bloom Filter operations.
 * Tracks performance metrics, operation counts, and timing statistics.
 */
public class BloomFilterMetrics {
    // Operation counters
    private final LongAdder addOperations = new LongAdder();
    private final LongAdder containsOperations = new LongAdder();
    private final LongAdder mergeOperations = new LongAdder();
    private final LongAdder clearOperations = new LongAdder();

    // Timing statistics (in nanoseconds)
    private final AtomicLong totalAddTime = new AtomicLong(0);
    private final AtomicLong totalContainsTime = new AtomicLong(0);
    private final AtomicLong maxAddTime = new AtomicLong(0);
    private final AtomicLong maxContainsTime = new AtomicLong(0);

    // Results tracking
    private final LongAdder positiveContainsResults = new LongAdder();
    private final LongAdder negativeContainsResults = new LongAdder();

    private final long creationTime = System.currentTimeMillis();

    /**
     * Records an add operation timing
     */
    public void recordAdd(long durationNanos) {
        addOperations.increment();
        totalAddTime.addAndGet(durationNanos);
        updateMax(maxAddTime, durationNanos);
    }

    /**
     * Records a contains operation timing and result
     */
    public void recordContains(long durationNanos, boolean result) {
        containsOperations.increment();
        totalContainsTime.addAndGet(durationNanos);
        updateMax(maxContainsTime, durationNanos);

        if (result) {
            positiveContainsResults.increment();
        } else {
            negativeContainsResults.increment();
        }
    }

    /**
     * Records a merge operation
     */
    public void recordMerge() {
        mergeOperations.increment();
    }

    /**
     * Records a clear operation
     */
    public void recordClear() {
        clearOperations.increment();
    }

    private void updateMax(AtomicLong maxValue, long newValue) {
        long currentMax;
        do {
            currentMax = maxValue.get();
            if (newValue <= currentMax) {
                break;
            }
        } while (!maxValue.compareAndSet(currentMax, newValue));
    }

    // Getters for metrics
    public long getAddOperations() {
        return addOperations.sum();
    }

    public long getContainsOperations() {
        return containsOperations.sum();
    }

    public long getMergeOperations() {
        return mergeOperations.sum();
    }

    public long getClearOperations() {
        return clearOperations.sum();
    }

    public long getTotalOperations() {
        return getAddOperations() + getContainsOperations() + getMergeOperations() + getClearOperations();
    }

    public double getAverageAddTimeNanos() {
        long ops = getAddOperations();
        return ops > 0 ? (double) totalAddTime.get() / ops : 0.0;
    }

    public double getAverageContainsTimeNanos() {
        long ops = getContainsOperations();
        return ops > 0 ? (double) totalContainsTime.get() / ops : 0.0;
    }

    public long getMaxAddTimeNanos() {
        return maxAddTime.get();
    }

    public long getMaxContainsTimeNanos() {
        return maxContainsTime.get();
    }

    public long getPositiveContainsResults() {
        return positiveContainsResults.sum();
    }

    public long getNegativeContainsResults() {
        return negativeContainsResults.sum();
    }

    public double getPositiveResultRatio() {
        long total = getContainsOperations();
        return total > 0 ? (double) getPositiveContainsResults() / total : 0.0;
    }

    public long getUptimeMillis() {
        return System.currentTimeMillis() - creationTime;
    }

    /**
     * Returns operations per second based on uptime
     */
    public double getOperationsPerSecond() {
        long uptimeMs = getUptimeMillis();
        if (uptimeMs == 0)
            return 0.0;
        return (double) getTotalOperations() * 1000.0 / uptimeMs;
    }

    @Override
    public String toString() {
        return String.format(
                "BloomFilterMetrics{adds=%d, contains=%d, merges=%d, clears=%d, " +
                        "avgAddTime=%.2fμs, avgContainsTime=%.2fμs, positiveRatio=%.3f, ops/sec=%.2f}",
                getAddOperations(), getContainsOperations(), getMergeOperations(), getClearOperations(),
                getAverageAddTimeNanos() / 1000.0, getAverageContainsTimeNanos() / 1000.0,
                getPositiveResultRatio(), getOperationsPerSecond());
    }
}
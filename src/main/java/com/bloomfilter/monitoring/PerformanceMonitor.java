package com.bloomfilter.monitoring;

/**
 * Performance monitoring and profiling utilities for Bloom Filter operations.
 * Provides detailed insights into system performance and bottlenecks.
 */
public class PerformanceMonitor {

    public static class BenchmarkResult {
        private final String operation;
        private final long iterations;
        private final long totalTimeNanos;
        private final long memoryUsedBytes;
        private final double throughputOpsPerSec;

        public BenchmarkResult(String operation, long iterations, long totalTimeNanos, long memoryUsedBytes) {
            this.operation = operation;
            this.iterations = iterations;
            this.totalTimeNanos = totalTimeNanos;
            this.memoryUsedBytes = memoryUsedBytes;
            this.throughputOpsPerSec = iterations / (totalTimeNanos / 1_000_000_000.0);
        }

        public String getOperation() {
            return operation;
        }

        public long getIterations() {
            return iterations;
        }

        public long getTotalTimeNanos() {
            return totalTimeNanos;
        }

        public long getMemoryUsedBytes() {
            return memoryUsedBytes;
        }

        public double getThroughputOpsPerSec() {
            return throughputOpsPerSec;
        }

        public double getAverageTimeNanos() {
            return iterations > 0 ? (double) totalTimeNanos / iterations : 0.0;
        }

        public double getAverageTimeMicros() {
            return getAverageTimeNanos() / 1000.0;
        }

        @Override
        public String toString() {
            return String.format(
                    "BenchmarkResult{op='%s', iterations=%d, avgTime=%.2fμs, throughput=%.0f ops/sec, memory=%d bytes}",
                    operation, iterations, getAverageTimeMicros(), throughputOpsPerSec, memoryUsedBytes);
        }
    }

    /**
     * Measures memory usage using runtime information
     */
    public static long measureMemoryUsage() {
        Runtime runtime = Runtime.getRuntime();
        return runtime.totalMemory() - runtime.freeMemory();
    }

    /**
     * Forces garbage collection and returns memory usage
     */
    public static long measureMemoryUsageWithGC() {
        System.gc();
        try {
            Thread.sleep(100); // Allow GC to complete
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return measureMemoryUsage();
    }

    /**
     * Warms up JVM for more accurate benchmarks
     */
    public static void warmup(Runnable operation, int iterations) {
        for (int i = 0; i < iterations; i++) {
            operation.run();
        }
    }
}
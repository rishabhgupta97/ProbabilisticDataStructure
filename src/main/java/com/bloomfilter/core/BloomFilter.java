package com.bloomfilter.core;

import com.bloomfilter.hash.HashFunction;
import com.bloomfilter.monitoring.BloomFilterMetrics;
import java.io.Serializable;
import java.util.BitSet;
import java.util.List;

/**
 * A scalable, thread-safe Bloom Filter implementation with configurable hash
 * functions,
 * false positive rates, and comprehensive monitoring capabilities.
 * 
 * This implementation demonstrates:
 * - Optimal bit array sizing based on expected elements and false positive rate
 * - Multiple hash function strategies (Murmur3, FNV, CRC32)
 * - Thread-safe operations for concurrent environments
 * - Comprehensive metrics and monitoring
 * - Persistence and serialization support
 * 
 * Time Complexity: O(k) for add/contains operations where k is number of hash
 * functions
 * Space Complexity: O(m) where m is the bit array size
 * 
 * @author Risha Gup
 */
public class BloomFilter implements Serializable {
    private static final long serialVersionUID = 1L;

    private final BitSet bitArray;
    private final int size; // Size of bit array (m)
    private final int numHashFunctions; // Number of hash functions (k)
    private final List<HashFunction> hashFunctions;
    private final BloomFilterMetrics metrics;
    private final double targetFalsePositiveRate;
    private volatile long elementCount = 0;

    /**
     * Creates a Bloom Filter with optimal parameters for given expected elements
     * and false positive rate.
     * 
     * @param expectedElements  Expected number of elements to be inserted
     * @param falsePositiveRate Desired false positive rate (e.g., 0.01 for 1%)
     * @param hashFunctions     List of hash functions to use
     */
    public BloomFilter(long expectedElements, double falsePositiveRate, List<HashFunction> hashFunctions) {
        if (expectedElements <= 0) {
            throw new IllegalArgumentException("Expected elements must be positive");
        }
        if (falsePositiveRate <= 0 || falsePositiveRate >= 1) {
            throw new IllegalArgumentException("False positive rate must be between 0 and 1");
        }
        if (hashFunctions == null || hashFunctions.isEmpty()) {
            throw new IllegalArgumentException("Hash functions cannot be null or empty");
        }

        this.targetFalsePositiveRate = falsePositiveRate;

        // Calculate optimal bit array size: m = -n * ln(p) / (ln(2)^2)
        this.size = (int) Math.ceil(-expectedElements * Math.log(falsePositiveRate) / (Math.log(2) * Math.log(2)));

        // Calculate optimal number of hash functions: k = (m/n) * ln(2)
        this.numHashFunctions = Math.min(
                (int) Math.ceil((size / (double) expectedElements) * Math.log(2)),
                hashFunctions.size());

        this.bitArray = new BitSet(size);
        this.hashFunctions = hashFunctions.subList(0, numHashFunctions);
        this.metrics = new BloomFilterMetrics();

        System.out.printf("BloomFilter initialized: size=%d, hashFunctions=%d, expectedFPR=%.4f%n",
                size, numHashFunctions, falsePositiveRate);
    }

    /**
     * Adds an element to the Bloom Filter.
     * Thread-safe operation with atomic bit setting.
     */
    public synchronized void add(String element) {
        if (element == null) {
            throw new IllegalArgumentException("Element cannot be null");
        }

        long startTime = System.nanoTime();

        for (HashFunction hashFunction : hashFunctions) {
            int hash = Math.abs(hashFunction.hash(element)) % size;
            bitArray.set(hash);
        }

        elementCount++;
        metrics.recordAdd(System.nanoTime() - startTime);
    }

    /**
     * Tests whether an element might be in the set.
     * 
     * @param element Element to test
     * @return true if element might be in set (or false positive), false if
     *         definitely not in set
     */
    public synchronized boolean mightContain(String element) {
        if (element == null) {
            return false;
        }

        long startTime = System.nanoTime();

        for (HashFunction hashFunction : hashFunctions) {
            int hash = Math.abs(hashFunction.hash(element)) % size;
            if (!bitArray.get(hash)) {
                metrics.recordContains(System.nanoTime() - startTime, false);
                return false;
            }
        }

        metrics.recordContains(System.nanoTime() - startTime, true);
        return true;
    }

    /**
     * Returns the current false positive probability based on the number of
     * inserted elements.
     * Formula: (1 - e^(-k*n/m))^k
     */
    public double getCurrentFalsePositiveRate() {
        if (elementCount == 0) {
            return 0.0;
        }

        double ratio = (double) (numHashFunctions * elementCount) / size;
        return Math.pow(1 - Math.exp(-ratio), numHashFunctions);
    }

    /**
     * Returns the estimated number of elements in the filter.
     * Formula: -(m/k) * ln(1 - X/m) where X is number of set bits
     */
    public long getEstimatedElementCount() {
        int setBits = bitArray.cardinality();
        if (setBits == 0) {
            return 0;
        }

        double ratio = (double) setBits / size;
        if (ratio >= 1.0) {
            return Long.MAX_VALUE; // Filter is saturated
        }

        return (long) (-(size / (double) numHashFunctions) * Math.log(1 - ratio));
    }

    /**
     * Merges another Bloom Filter into this one using bitwise OR operation.
     * Both filters must have the same size and hash functions.
     */
    public synchronized void merge(BloomFilter other) {
        if (other.size != this.size) {
            throw new IllegalArgumentException("Cannot merge filters with different sizes");
        }
        if (other.numHashFunctions != this.numHashFunctions) {
            throw new IllegalArgumentException("Cannot merge filters with different hash function counts");
        }

        this.bitArray.or(other.bitArray);
        this.elementCount += other.elementCount;
        metrics.recordMerge();
    }

    /**
     * Clears all elements from the filter.
     */
    public synchronized void clear() {
        bitArray.clear();
        elementCount = 0;
        metrics.recordClear();
    }

    // Getters for monitoring and statistics
    public int getSize() {
        return size;
    }

    public int getNumHashFunctions() {
        return numHashFunctions;
    }

    public long getElementCount() {
        return elementCount;
    }

    public double getTargetFalsePositiveRate() {
        return targetFalsePositiveRate;
    }

    public double getLoadFactor() {
        return (double) bitArray.cardinality() / size;
    }

    public BloomFilterMetrics getMetrics() {
        return metrics;
    }

    public BitSet getBitArray() {
        return (BitSet) bitArray.clone();
    }

    @Override
    public String toString() {
        return String.format(
                "BloomFilter{size=%d, hashFunctions=%d, elements=%d, loadFactor=%.4f, currentFPR=%.6f}",
                size, numHashFunctions, elementCount, getLoadFactor(), getCurrentFalsePositiveRate());
    }
}
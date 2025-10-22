package com.bloomfilter.hash;

import java.util.Arrays;
import java.util.List;

/**
 * Factory class for creating various hash function combinations
 */
public class HashFunctionFactory {

    /**
     * Creates a standard set of hash functions for general-purpose use
     */
    public static List<HashFunction> createStandardHashFunctions() {
        return Arrays.asList(
                new Murmur3HashFunction(0),
                new Murmur3HashFunction(1),
                new FNVHashFunction(0),
                new FNVHashFunction(1),
                new CRC32HashFunction(0),
                new CRC32HashFunction(1));
    }

    /**
     * Creates multiple Murmur3 hash functions with different seeds
     */
    public static List<HashFunction> createMurmur3HashFunctions(int count) {
        HashFunction[] functions = new HashFunction[count];
        for (int i = 0; i < count; i++) {
            functions[i] = new Murmur3HashFunction(i);
        }
        return Arrays.asList(functions);
    }

    /**
     * Creates a performance-optimized set of hash functions
     */
    public static List<HashFunction> createHighPerformanceHashFunctions() {
        return Arrays.asList(
                new Murmur3HashFunction(0),
                new Murmur3HashFunction(1),
                new Murmur3HashFunction(2),
                new Murmur3HashFunction(3));
    }
}
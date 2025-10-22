package com.bloomfilter.hash;

/**
 * FNV-1a hash function - simple, fast hash function
 */
public class FNVHashFunction implements HashFunction {
    private static final int FNV_PRIME = 16777619;
    private static final int FNV_OFFSET_BASIS = (int) 2166136261L;
    private final int variant;

    public FNVHashFunction(int variant) {
        this.variant = variant;
    }

    @Override
    public int hash(String input) {
        byte[] data = input.getBytes();
        int hash = FNV_OFFSET_BASIS;

        for (byte b : data) {
            hash ^= (b & 0xff);
            hash *= FNV_PRIME;
        }

        // Add variant for multiple hash functions
        return hash ^ variant;
    }

    @Override
    public String getName() {
        return "FNV1a-" + variant;
    }
}
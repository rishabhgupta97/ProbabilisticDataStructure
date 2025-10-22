package com.bloomfilter.hash;

/**
 * Murmur3 hash function implementation - fast, high-quality hash function
 * with excellent distribution properties for Bloom Filters.
 */
public class Murmur3HashFunction implements HashFunction {
    private final int seed;

    public Murmur3HashFunction(int seed) {
        this.seed = seed;
    }

    @Override
    public int hash(String input) {
        byte[] data = input.getBytes();
        return murmur3_32(data, seed);
    }

    @Override
    public String getName() {
        return "Murmur3-" + seed;
    }

    /**
     * Murmur3 32-bit hash implementation
     */
    private int murmur3_32(byte[] data, int seed) {
        final int c1 = 0xcc9e2d51;
        final int c2 = 0x1b873593;
        final int r1 = 15;
        final int r2 = 13;
        final int m = 5;
        final int n = 0xe6546b64;

        int hash = seed;

        int length = data.length;
        int roundedEnd = (length & 0xfffffffc); // round down to 4 byte block

        for (int i = 0; i < roundedEnd; i += 4) {
            int k1 = (data[i] & 0xff) | ((data[i + 1] & 0xff) << 8) |
                    ((data[i + 2] & 0xff) << 16) | (data[i + 3] << 24);
            k1 *= c1;
            k1 = Integer.rotateLeft(k1, r1);
            k1 *= c2;

            hash ^= k1;
            hash = Integer.rotateLeft(hash, r2) * m + n;
        }

        int k1 = 0;
        switch (length & 0x03) {
            case 3:
                k1 = (data[roundedEnd + 2] & 0xff) << 16;
                // fallthrough
            case 2:
                k1 |= (data[roundedEnd + 1] & 0xff) << 8;
                // fallthrough
            case 1:
                k1 |= (data[roundedEnd] & 0xff);
                k1 *= c1;
                k1 = Integer.rotateLeft(k1, r1);
                k1 *= c2;
                hash ^= k1;
        }

        hash ^= length;

        // finalization
        hash ^= (hash >>> 16);
        hash *= 0x85ebca6b;
        hash ^= (hash >>> 13);
        hash *= 0xc2b2ae35;
        hash ^= (hash >>> 16);

        return hash;
    }
}
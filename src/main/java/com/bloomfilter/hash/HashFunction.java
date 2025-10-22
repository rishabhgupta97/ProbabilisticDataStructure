package com.bloomfilter.hash;

/**
 * Interface for hash functions used in Bloom Filters.
 * Implementations should provide fast, uniform hash distribution.
 */
public interface HashFunction {
    /**
     * Computes hash value for the given input string.
     * 
     * @param input String to hash
     * @return Hash value
     */
    int hash(String input);

    /**
     * Returns the name of this hash function for identification.
     */
    String getName();
}
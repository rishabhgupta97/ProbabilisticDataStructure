package com.bloomfilter.hash;

import java.util.zip.CRC32;

/**
 * CRC32-based hash function
 */
public class CRC32HashFunction implements HashFunction {
    private final int variant;

    public CRC32HashFunction(int variant) {
        this.variant = variant;
    }

    @Override
    public int hash(String input) {
        CRC32 crc32 = new CRC32();
        crc32.update(input.getBytes());
        return (int) crc32.getValue() ^ variant;
    }

    @Override
    public String getName() {
        return "CRC32-" + variant;
    }
}
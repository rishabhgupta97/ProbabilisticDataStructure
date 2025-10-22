package com.bloomfilter.storage;

import com.bloomfilter.core.BloomFilter;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Persistence manager for Bloom Filters with compression and versioning
 * support.
 * Demonstrates production-ready persistence patterns and data integrity.
 */
public class BloomFilterPersistence {

    private static final String FILE_EXTENSION = ".bloom";
    private static final String COMPRESSED_EXTENSION = ".bloom.gz";
    private static final int CURRENT_VERSION = 1;

    private final Path storageDirectory;
    private final boolean enableCompression;

    public BloomFilterPersistence(String storageDir, boolean enableCompression) {
        this.storageDirectory = Paths.get(storageDir);
        this.enableCompression = enableCompression;

        // Create storage directory if it doesn't exist
        try {
            Files.createDirectories(this.storageDirectory);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create storage directory: " + storageDir, e);
        }
    }

    /**
     * Saves Bloom Filter to disk with optional compression
     */
    public void save(BloomFilter bloomFilter, String name) throws IOException {
        String fileName = name + (enableCompression ? COMPRESSED_EXTENSION : FILE_EXTENSION);
        Path filePath = storageDirectory.resolve(fileName);

        try (FileOutputStream fos = new FileOutputStream(filePath.toFile());
                OutputStream os = enableCompression ? new GZIPOutputStream(fos) : fos;
                ObjectOutputStream oos = new ObjectOutputStream(os)) {

            // Write version header
            oos.writeInt(CURRENT_VERSION);
            oos.writeLong(System.currentTimeMillis()); // timestamp

            // Write Bloom Filter
            oos.writeObject(bloomFilter);
            oos.flush();
        }
    }

    /**
     * Loads Bloom Filter from disk
     */
    public BloomFilter load(String name) throws IOException, ClassNotFoundException {
        String fileName = name + (enableCompression ? COMPRESSED_EXTENSION : FILE_EXTENSION);
        Path filePath = storageDirectory.resolve(fileName);

        if (!Files.exists(filePath)) {
            throw new FileNotFoundException("Bloom filter file not found: " + fileName);
        }

        try (FileInputStream fis = new FileInputStream(filePath.toFile());
                InputStream is = enableCompression ? new GZIPInputStream(fis) : fis;
                ObjectInputStream ois = new ObjectInputStream(is)) {

            // Read and validate version
            int version = ois.readInt();
            if (version != CURRENT_VERSION) {
                throw new IOException("Unsupported version: " + version);
            }

            long timestamp = ois.readLong(); // Read timestamp (for future use)

            return (BloomFilter) ois.readObject();
        }
    }

    /**
     * Lists all saved Bloom Filters
     */
    public String[] listSaved() throws IOException {
        return Files.list(storageDirectory)
                .filter(path -> path.toString().endsWith(FILE_EXTENSION) ||
                        path.toString().endsWith(COMPRESSED_EXTENSION))
                .map(path -> {
                    String name = path.getFileName().toString();
                    if (name.endsWith(COMPRESSED_EXTENSION)) {
                        return name.substring(0, name.length() - COMPRESSED_EXTENSION.length());
                    } else {
                        return name.substring(0, name.length() - FILE_EXTENSION.length());
                    }
                })
                .toArray(String[]::new);
    }

    /**
     * Deletes a saved Bloom Filter
     */
    public boolean delete(String name) throws IOException {
        String fileName = name + (enableCompression ? COMPRESSED_EXTENSION : FILE_EXTENSION);
        Path filePath = storageDirectory.resolve(fileName);
        return Files.deleteIfExists(filePath);
    }

    /**
     * Gets file info for a saved Bloom Filter
     */
    public FileInfo getFileInfo(String name) throws IOException {
        String fileName = name + (enableCompression ? COMPRESSED_EXTENSION : FILE_EXTENSION);
        Path filePath = storageDirectory.resolve(fileName);

        if (!Files.exists(filePath)) {
            return null;
        }

        long size = Files.size(filePath);
        long lastModified = Files.getLastModifiedTime(filePath).toMillis();

        return new FileInfo(fileName, size, lastModified, enableCompression);
    }

    public static class FileInfo {
        private final String fileName;
        private final long sizeBytes;
        private final long lastModified;
        private final boolean compressed;

        public FileInfo(String fileName, long sizeBytes, long lastModified, boolean compressed) {
            this.fileName = fileName;
            this.sizeBytes = sizeBytes;
            this.lastModified = lastModified;
            this.compressed = compressed;
        }

        public String getFileName() {
            return fileName;
        }

        public long getSizeBytes() {
            return sizeBytes;
        }

        public long getLastModified() {
            return lastModified;
        }

        public boolean isCompressed() {
            return compressed;
        }

        public String getFormattedSize() {
            if (sizeBytes < 1024)
                return sizeBytes + " B";
            if (sizeBytes < 1024 * 1024)
                return String.format("%.1f KB", sizeBytes / 1024.0);
            return String.format("%.1f MB", sizeBytes / (1024.0 * 1024.0));
        }

        @Override
        public String toString() {
            return String.format("FileInfo{name='%s', size=%s, compressed=%s}",
                    fileName, getFormattedSize(), compressed);
        }
    }
}
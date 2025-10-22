package com.bloomfilter.test;

import com.bloomfilter.core.BloomFilter;
import com.bloomfilter.hash.HashFunctionFactory;
import com.bloomfilter.applications.URLDeduplicationService;
import com.bloomfilter.server.BloomFilterServer;
import com.bloomfilter.config.BloomFilterConfig;

/**
 * Comprehensive test suite for Bloom Filter system.
 * Demonstrates testing best practices and edge case handling.
 */
public class BloomFilterTestSuite {

    public static void main(String[] args) {
        System.out.println("=== Bloom Filter Test Suite ===\n");

        runCoreBloomFilterTests();
        runURLDeduplicationTests();
        runServerTests();
        runPerformanceTests();
        runEdgeCaseTests();

        System.out.println("\n=== All Tests Completed ===");
    }

    /**
     * Tests core Bloom Filter functionality
     */
    private static void runCoreBloomFilterTests() {
        System.out.println("1. Core Bloom Filter Tests");
        System.out.println("==========================");

        // Test 1: Basic functionality
        testBasicFunctionality();

        // Test 2: False positive rate accuracy
        testFalsePositiveRate();

        // Test 3: Capacity and performance
        testCapacityAndPerformance();

        // Test 4: Merge functionality
        testMergeOperation();

        System.out.println();
    }

    private static void testBasicFunctionality() {
        System.out.print("Test 1.1 - Basic Add/Contains: ");

        BloomFilter filter = new BloomFilter(1000, 0.01,
                HashFunctionFactory.createStandardHashFunctions());

        String[] items = { "apple", "banana", "cherry", "date" };

        // Add items
        for (String item : items) {
            filter.add(item);
        }

        // Test contains for added items (should all return true)
        boolean allContained = true;
        for (String item : items) {
            if (!filter.mightContain(item)) {
                allContained = false;
                break;
            }
        }

        // Test contains for non-added items
        String[] nonItems = { "elephant", "fox", "giraffe" };
        int falsePositives = 0;
        for (String item : nonItems) {
            if (filter.mightContain(item)) {
                falsePositives++;
            }
        }

        if (allContained && falsePositives <= 1) { // Allow some false positives
            System.out.println("PASSED");
        } else {
            System.out.println("FAILED - allContained: " + allContained + ", falsePositives: " + falsePositives);
        }
    }

    private static void testFalsePositiveRate() {
        System.out.print("Test 1.2 - False Positive Rate: ");

        double targetFPR = 0.01; // 1%
        BloomFilter filter = new BloomFilter(10000, targetFPR,
                HashFunctionFactory.createHighPerformanceHashFunctions());

        // Add 5000 items
        for (int i = 0; i < 5000; i++) {
            filter.add("item-" + i);
        }

        // Test 10000 non-existent items
        int falsePositives = 0;
        for (int i = 5000; i < 15000; i++) {
            if (filter.mightContain("item-" + i)) {
                falsePositives++;
            }
        }

        double actualFPR = (double) falsePositives / 10000;
        double tolerance = 0.005; // 0.5% tolerance

        if (Math.abs(actualFPR - targetFPR) <= tolerance) {
            System.out.printf("PASSED (Target: %.2f%%, Actual: %.2f%%)%n", targetFPR * 100, actualFPR * 100);
        } else {
            System.out.printf("FAILED (Target: %.2f%%, Actual: %.2f%%)%n", targetFPR * 100, actualFPR * 100);
        }
    }

    private static void testCapacityAndPerformance() {
        System.out.print("Test 1.3 - Capacity and Performance: ");

        BloomFilter filter = new BloomFilter(100000, 0.01,
                HashFunctionFactory.createHighPerformanceHashFunctions());

        long startTime = System.nanoTime();

        // Add 50000 items
        for (int i = 0; i < 50000; i++) {
            filter.add("performance-test-item-" + i);
        }

        long addTime = System.nanoTime() - startTime;

        // Query 50000 items
        startTime = System.nanoTime();
        for (int i = 0; i < 50000; i++) {
            filter.mightContain("performance-test-item-" + i);
        }
        long queryTime = System.nanoTime() - startTime;

        double avgAddTime = addTime / (50000.0 * 1000); // microseconds
        double avgQueryTime = queryTime / (50000.0 * 1000); // microseconds

        // Performance should be under 10 microseconds per operation
        if (avgAddTime < 10 && avgQueryTime < 10) {
            System.out.printf("PASSED (Add: %.2fμs, Query: %.2fμs)%n", avgAddTime, avgQueryTime);
        } else {
            System.out.printf("FAILED (Add: %.2fμs, Query: %.2fμs)%n", avgAddTime, avgQueryTime);
        }
    }

    private static void testMergeOperation() {
        System.out.print("Test 1.4 - Merge Operation: ");

        BloomFilter filter1 = new BloomFilter(1000, 0.01,
                HashFunctionFactory.createStandardHashFunctions());
        BloomFilter filter2 = new BloomFilter(1000, 0.01,
                HashFunctionFactory.createStandardHashFunctions());

        // Add different items to each filter
        for (int i = 0; i < 100; i++) {
            filter1.add("filter1-item-" + i);
            filter2.add("filter2-item-" + i);
        }

        // Merge filter2 into filter1
        filter1.merge(filter2);

        // Test that both sets of items are now in filter1
        boolean allItemsPresent = true;
        for (int i = 0; i < 100; i++) {
            if (!filter1.mightContain("filter1-item-" + i) ||
                    !filter1.mightContain("filter2-item-" + i)) {
                allItemsPresent = false;
                break;
            }
        }

        if (allItemsPresent) {
            System.out.println("PASSED");
        } else {
            System.out.println("FAILED");
        }
    }

    /**
     * Tests URL deduplication service
     */
    private static void runURLDeduplicationTests() {
        System.out.println("2. URL Deduplication Tests");
        System.out.println("==========================");

        testURLNormalization();
        testURLValidation();
        testBatchProcessing();

        System.out.println();
    }

    private static void testURLNormalization() {
        System.out.print("Test 2.1 - URL Normalization: ");

        URLDeduplicationService service = new URLDeduplicationService(1000, 0.01);

        // Test various URL formats that should be normalized to the same thing
        String[] variants = {
                "http://example.com",
                "http://example.com/",
                "HTTP://EXAMPLE.COM",
                "http://example.com#fragment",
                "example.com"
        };

        URLDeduplicationService.URLProcessingResult firstResult = service.processUrl(variants[0]);

        int duplicates = 0;
        for (int i = 1; i < variants.length; i++) {
            URLDeduplicationService.URLProcessingResult result = service.processUrl(variants[i]);
            if (result.isDuplicate()) {
                duplicates++;
            }
        }

        if (duplicates >= 3) { // Most should be detected as duplicates
            System.out.println("PASSED");
        } else {
            System.out.println("FAILED - Only " + duplicates + " duplicates detected");
        }
    }

    private static void testURLValidation() {
        System.out.print("Test 2.2 - URL Validation: ");

        URLDeduplicationService service = new URLDeduplicationService(1000, 0.01, false, true);

        String[] validUrls = {
                "http://example.com",
                "https://test.org/path",
                "http://sub.domain.com/page?param=value"
        };

        String[] invalidUrls = {
                "",
                null,
                "not-a-url",
                "ftp://invalid-scheme.com"
        };

        int validCount = 0;
        for (String url : validUrls) {
            URLDeduplicationService.URLProcessingResult result = service.processUrl(url);
            if (result.isValid() && !result.isDuplicate()) {
                validCount++;
            }
        }

        int invalidCount = 0;
        for (String url : invalidUrls) {
            URLDeduplicationService.URLProcessingResult result = service.processUrl(url);
            if (!result.isValid()) {
                invalidCount++;
            }
        }

        if (validCount == validUrls.length && invalidCount == invalidUrls.length) {
            System.out.println("PASSED");
        } else {
            System.out.printf("FAILED (Valid: %d/%d, Invalid: %d/%d)%n",
                    validCount, validUrls.length, invalidCount, invalidUrls.length);
        }
    }

    private static void testBatchProcessing() {
        System.out.print("Test 2.3 - Batch Processing: ");

        URLDeduplicationService service = new URLDeduplicationService(1000, 0.01);

        String[] urls = new String[100];
        for (int i = 0; i < 50; i++) {
            urls[i] = "http://example.com/page" + i;
            urls[i + 50] = "http://example.com/page" + (i % 25); // Create some duplicates
        }

        long startTime = System.nanoTime();
        URLDeduplicationService.URLBatchResult result = service.processBatch(urls);
        long processingTime = System.nanoTime() - startTime;

        boolean correctCounts = result.getNewUrls() > 0 &&
                result.getDuplicates() > 0 &&
                result.getTotal() == urls.length;

        boolean goodPerformance = processingTime < 10_000_000; // Under 10ms

        if (correctCounts && goodPerformance) {
            System.out.printf("PASSED (New: %d, Duplicates: %d, Time: %.2fms)%n",
                    result.getNewUrls(), result.getDuplicates(), processingTime / 1_000_000.0);
        } else {
            System.out.println("FAILED");
        }
    }

    /**
     * Tests distributed server functionality
     */
    private static void runServerTests() {
        System.out.println("3. Server Tests");
        System.out.println("===============");

        testServerOperations();
        testMultiTenancy();

        System.out.println();
    }

    private static void testServerOperations() {
        System.out.print("Test 3.1 - Server Operations: ");

        BloomFilterServer server = new BloomFilterServer("/tmp/test_bloom_storage");
        server.start();

        try {
            // Create filter
            BloomFilterServer.ServiceResponse response = server.createFilter("test-filter", 1000, 0.01);
            boolean createSuccess = response.isSuccess();

            // Add elements
            boolean addSuccess = server.addElement("test-filter", "test-item").isSuccess();

            // Query elements
            response = server.mightContain("test-filter", "test-item");
            boolean querySuccess = response.isSuccess() &&
                    ((BloomFilterServer.ContainsResult) response.getData()).mightContain();

            // Test non-existent filter
            boolean errorHandling = !server.addElement("non-existent", "item").isSuccess();

            if (createSuccess && addSuccess && querySuccess && errorHandling) {
                System.out.println("PASSED");
            } else {
                System.out.println("FAILED");
            }

        } finally {
            server.stop();
        }
    }

    private static void testMultiTenancy() {
        System.out.print("Test 3.2 - Multi-Tenancy: ");

        BloomFilterServer server = new BloomFilterServer("/tmp/test_bloom_storage");
        server.start();

        try {
            // Create multiple services
            server.createFilter("service1", 1000, 0.01);
            server.createFilter("service2", 1000, 0.01);
            server.createURLService("url-service", 1000, 0.01);

            // Add different data to each
            server.addElement("service1", "service1-item");
            server.addElement("service2", "service2-item");
            server.processURL("url-service", "http://example.com");

            // Verify isolation
            boolean isolation1 = !((BloomFilterServer.ContainsResult) server.mightContain("service1", "service2-item")
                    .getData()).mightContain();

            boolean isolation2 = !((BloomFilterServer.ContainsResult) server.mightContain("service2", "service1-item")
                    .getData()).mightContain();

            if (isolation1 && isolation2) {
                System.out.println("PASSED");
            } else {
                System.out.println("FAILED");
            }

        } finally {
            server.stop();
        }
    }

    /**
     * Performance and stress tests
     */
    private static void runPerformanceTests() {
        System.out.println("4. Performance Tests");
        System.out.println("===================");

        testHighVolumeOperations();
        testMemoryEfficiency();

        System.out.println();
    }

    private static void testHighVolumeOperations() {
        System.out.print("Test 4.1 - High Volume Operations: ");

        BloomFilter filter = new BloomFilter(1_000_000, 0.01,
                HashFunctionFactory.createHighPerformanceHashFunctions());

        long startTime = System.nanoTime();

        // Add 100K elements
        for (int i = 0; i < 100_000; i++) {
            filter.add("high-volume-item-" + i);
        }

        long addTime = System.nanoTime() - startTime;

        // Query 100K elements
        startTime = System.nanoTime();
        for (int i = 0; i < 100_000; i++) {
            filter.mightContain("high-volume-item-" + i);
        }
        long queryTime = System.nanoTime() - startTime;

        double addThroughput = 100_000 / (addTime / 1_000_000_000.0);
        double queryThroughput = 100_000 / (queryTime / 1_000_000_000.0);

        // Should handle at least 100K ops/second
        if (addThroughput > 100_000 && queryThroughput > 100_000) {
            System.out.printf("PASSED (Add: %.0f ops/sec, Query: %.0f ops/sec)%n",
                    addThroughput, queryThroughput);
        } else {
            System.out.printf("FAILED (Add: %.0f ops/sec, Query: %.0f ops/sec)%n",
                    addThroughput, queryThroughput);
        }
    }

    private static void testMemoryEfficiency() {
        System.out.print("Test 4.2 - Memory Efficiency: ");

        long memoryBefore = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();

        BloomFilter filter = new BloomFilter(1_000_000, 0.01,
                HashFunctionFactory.createHighPerformanceHashFunctions());

        // Add 100K items
        for (int i = 0; i < 100_000; i++) {
            filter.add("memory-test-item-" + i);
        }

        long memoryAfter = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
        long memoryUsed = memoryAfter - memoryBefore;
        double bytesPerElement = (double) memoryUsed / 100_000;

        // Should be under 50 bytes per element (very generous limit)
        if (bytesPerElement < 50) {
            System.out.printf("PASSED (%.2f bytes/element)%n", bytesPerElement);
        } else {
            System.out.printf("FAILED (%.2f bytes/element)%n", bytesPerElement);
        }
    }

    /**
     * Edge case and error handling tests
     */
    private static void runEdgeCaseTests() {
        System.out.println("5. Edge Case Tests");
        System.out.println("==================");

        testInvalidParameters();
        testEmptyOperations();
        testConcurrency();

        System.out.println();
    }

    private static void testInvalidParameters() {
        System.out.print("Test 5.1 - Invalid Parameters: ");

        boolean caughtException = false;

        try {
            // Should throw exception for invalid parameters
            new BloomFilter(-1, 0.01, HashFunctionFactory.createStandardHashFunctions());
        } catch (IllegalArgumentException e) {
            caughtException = true;
        }

        try {
            new BloomFilter(1000, 1.5, HashFunctionFactory.createStandardHashFunctions());
            caughtException = false; // Should have thrown exception
        } catch (IllegalArgumentException e) {
            // Expected
        }

        if (caughtException) {
            System.out.println("PASSED");
        } else {
            System.out.println("FAILED");
        }
    }

    private static void testEmptyOperations() {
        System.out.print("Test 5.2 - Empty Operations: ");

        BloomFilter filter = new BloomFilter(1000, 0.01,
                HashFunctionFactory.createStandardHashFunctions());

        // Test operations on empty filter
        boolean emptyContains = !filter.mightContain("any-item");
        double emptyFPR = filter.getCurrentFalsePositiveRate();
        long emptyCount = filter.getElementCount();

        if (emptyContains && emptyFPR == 0.0 && emptyCount == 0) {
            System.out.println("PASSED");
        } else {
            System.out.println("FAILED");
        }
    }

    private static void testConcurrency() {
        System.out.print("Test 5.3 - Concurrency: ");

        BloomFilter filter = new BloomFilter(10000, 0.01,
                HashFunctionFactory.createHighPerformanceHashFunctions());

        // Create multiple threads for concurrent access
        Thread[] threads = new Thread[4];
        final boolean[] success = { true };

        for (int t = 0; t < 4; t++) {
            final int threadId = t;
            threads[t] = new Thread(() -> {
                try {
                    for (int i = 0; i < 1000; i++) {
                        filter.add("thread" + threadId + "-item" + i);
                        filter.mightContain("thread" + threadId + "-item" + i);
                    }
                } catch (Exception e) {
                    success[0] = false;
                }
            });
        }

        // Start all threads
        for (Thread thread : threads) {
            thread.start();
        }

        // Wait for completion
        try {
            for (Thread thread : threads) {
                thread.join();
            }
        } catch (InterruptedException e) {
            success[0] = false;
        }

        if (success[0] && filter.getElementCount() == 4000) {
            System.out.println("PASSED");
        } else {
            System.out.println("FAILED");
        }
    }
}
import com.bloomfilter.core.BloomFilter;
import com.bloomfilter.hash.HashFunctionFactory;
import com.bloomfilter.applications.URLDeduplicationService;
import com.bloomfilter.server.BloomFilterServer;
import com.bloomfilter.monitoring.PerformanceMonitor;
import java.util.Random;

/**
 * Comprehensive Bloom Filter System Demo
 * 
 * This demonstrates a production-ready Bloom Filter implementation with:
 * 
 * 1. SYSTEM DESIGN PRINCIPLES:
 * - Scalable architecture with pluggable components
 * - Separation of concerns (core, applications, storage, monitoring)
 * - Thread-safe concurrent operations
 * - Distributed service layer with REST-like API
 * 
 * 2. REAL-WORLD APPLICATIONS:
 * - Web crawler URL deduplication (handles millions of URLs)
 * - Distributed caching system (Redis-like functionality)
 * - Rate limiting and spam detection patterns
 * - Memory-efficient duplicate detection
 * 
 * 3. PRODUCTION FEATURES:
 * - Configurable false positive rates (0.1% to 5%)
 * - Multiple hash function strategies (Murmur3, FNV, CRC32)
 * - Persistence with compression
 * - Comprehensive monitoring and metrics
 * - Performance benchmarking tools
 * 
 * 4. INTERVIEW TALKING POINTS:
 * - Time/Space complexity analysis
 * - Trade-offs between memory usage and accuracy
 * - Scalability patterns for distributed systems
 * - Performance optimization techniques
 * - Real-world use cases at scale (Google, Facebook, etc.)
 * 
 * @author Risha Gup - Senior Software Engineer
 */
public class Main {

    public static void main(String[] args) {
        System.out.println("=== Comprehensive Bloom Filter System Demo ===\n");

        // Demo 1: Core Bloom Filter with performance analysis
        demonstrateCore();

        // Demo 2: URL Deduplication Service (Web Crawler use case)
        demonstrateURLDeduplication();

        // Demo 3: Distributed Service Layer
        demonstrateDistributedService();

        // Demo 4: Performance Benchmarks
        demonstratePerformanceBenchmarks();

        System.out.println("\n=== Demo Complete ===");
        System.out.println("\nThis project demonstrates:");
        System.out.println("✓ Advanced data structure implementation");
        System.out.println("✓ System design principles and patterns");
        System.out.println("✓ Production-ready code with monitoring");
        System.out.println("✓ Real-world scalability solutions");
        System.out.println("✓ Performance optimization techniques");
    }

    /**
     * Demonstrates core Bloom Filter functionality with mathematical analysis
     */
    private static void demonstrateCore() {
        System.out.println("1. CORE BLOOM FILTER DEMONSTRATION");
        System.out.println("===================================");

        // Create Bloom Filter for 100K elements with 1% false positive rate
        long expectedElements = 100_000;
        double targetFPR = 0.01; // 1%

        BloomFilter filter = new BloomFilter(expectedElements, targetFPR,
                HashFunctionFactory.createHighPerformanceHashFunctions());

        System.out.println("Configuration:");
        System.out.printf("- Expected elements: %,d%n", expectedElements);
        System.out.printf("- Target false positive rate: %.2f%%%n", targetFPR * 100);
        System.out.printf("- Bit array size: %,d bits (%.2f MB)%n",
                filter.getSize(), filter.getSize() / (8.0 * 1024 * 1024));
        System.out.printf("- Hash functions: %d%n", filter.getNumHashFunctions());

        // Add sample data
        System.out.println("\nAdding sample data...");
        String[] sampleData = generateSampleData(50000);

        long startTime = System.nanoTime();
        for (String item : sampleData) {
            filter.add(item);
        }
        long addTime = System.nanoTime() - startTime;

        // Test queries
        startTime = System.nanoTime();
        int truePositives = 0;
        for (String item : sampleData) {
            if (filter.mightContain(item)) {
                truePositives++;
            }
        }
        long queryTime = System.nanoTime() - startTime;

        // Test false positives
        String[] unknownData = generateSampleData(10000, "unknown_");
        int falsePositives = 0;
        for (String item : unknownData) {
            if (filter.mightContain(item)) {
                falsePositives++;
            }
        }

        System.out.println("\nPerformance Results:");
        System.out.printf("- Add operations: %.2f μs/op%n", addTime / (sampleData.length * 1000.0));
        System.out.printf("- Query operations: %.2f μs/op%n", queryTime / (sampleData.length * 1000.0));
        System.out.printf("- True positives: %d/%d (%.1f%%)%n", truePositives, sampleData.length,
                (truePositives * 100.0) / sampleData.length);
        System.out.printf("- False positives: %d/%d (%.2f%%)%n", falsePositives, unknownData.length,
                (falsePositives * 100.0) / unknownData.length);
        System.out.printf("- Actual FPR: %.4f%% (Target: %.2f%%)%n",
                filter.getCurrentFalsePositiveRate() * 100, targetFPR * 100);
        System.out.printf("- Memory efficiency: %.2f bytes/element%n",
                (filter.getSize() / 8.0) / filter.getElementCount());

        System.out.println(filter.getMetrics());
        System.out.println();
    }

    /**
     * Demonstrates URL deduplication service for web crawling
     */
    private static void demonstrateURLDeduplication() {
        System.out.println("2. URL DEDUPLICATION SERVICE (Web Crawler Use Case)");
        System.out.println("===================================================");

        URLDeduplicationService urlService = new URLDeduplicationService(1_000_000, 0.001);

        // Simulate web crawler discovering URLs
        System.out.println("Simulating web crawler processing URLs...\n");

        String[] domains = { "example.com", "test.org", "sample.net", "demo.io", "site.co" };
        String[] paths = { "/", "/about", "/contact", "/products", "/services", "/blog", "/news" };
        String[] params = { "", "?page=1", "?sort=date", "?category=tech", "?ref=home" };

        // Generate realistic URLs
        String[] urls = new String[5000];
        Random random = new Random(42); // Fixed seed for reproducible results

        for (int i = 0; i < urls.length; i++) {
            String domain = domains[random.nextInt(domains.length)];
            String path = paths[random.nextInt(paths.length)];
            String param = params[random.nextInt(params.length)];
            urls[i] = "https://" + domain + path + param;
        }

        // Add some duplicates intentionally
        for (int i = 0; i < 1000; i++) {
            urls[random.nextInt(urls.length)] = urls[random.nextInt(urls.length / 2)];
        }

        // Process URLs in batches
        long totalProcessingTime = 0;
        int batchSize = 100;

        for (int i = 0; i < urls.length; i += batchSize) {
            int endIndex = Math.min(i + batchSize, urls.length);
            String[] batch = new String[endIndex - i];
            System.arraycopy(urls, i, batch, 0, batch.length);

            long batchStart = System.nanoTime();
            URLDeduplicationService.URLBatchResult result = urlService.processBatch(batch);
            totalProcessingTime += System.nanoTime() - batchStart;

            if (i % (batchSize * 10) == 0) { // Print progress every 10 batches
                System.out.printf("Processed batch %d-%d: %s%n", i + 1, endIndex, result);
            }
        }

        // Final statistics
        URLDeduplicationService.ServiceStatistics stats = urlService.getStatistics();
        System.out.println("\nURL Processing Statistics:");
        System.out.println(stats);
        System.out.printf("Total processing time: %.2f ms%n", totalProcessingTime / 1_000_000.0);
        System.out.printf("Processing rate: %.0f URLs/second%n",
                urls.length / (totalProcessingTime / 1_000_000_000.0));

        // Show top domains
        System.out.println("\nTop domains by URL count:");
        urlService.getTopDomains(5).forEach((domain, count) -> System.out.printf("  %s: %d URLs%n", domain, count));

        System.out.println();
    }

    /**
     * Demonstrates distributed service functionality
     */
    private static void demonstrateDistributedService() {
        System.out.println("3. DISTRIBUTED BLOOM FILTER SERVICE");
        System.out.println("===================================");

        BloomFilterServer server = new BloomFilterServer("/tmp/bloom_storage");
        server.start();

        // Create multiple filters for different services
        System.out.println("Creating distributed filters...");

        // E-commerce product catalog filter
        BloomFilterServer.ServiceResponse response = server.createFilter("product-catalog", 1_000_000, 0.01);
        System.out.println("Product Catalog: " + response);

        // User session filter for rate limiting
        response = server.createFilter("rate-limiter", 100_000, 0.05);
        System.out.println("Rate Limiter: " + response);

        // URL deduplication service
        response = server.createURLService("web-crawler", 5_000_000, 0.001);
        System.out.println("Web Crawler Service: " + response);

        // Simulate API usage
        System.out.println("\nSimulating API requests...");

        // Add products to catalog
        String[] products = { "product-12345", "item-67890", "sku-abcdef", "product-xyz123" };
        for (String product : products) {
            server.addElement("product-catalog", product);
        }

        // Check for existing products
        response = server.mightContain("product-catalog", "product-12345");
        System.out.println("Product lookup (existing): " + response);

        response = server.mightContain("product-catalog", "nonexistent-product");
        System.out.println("Product lookup (new): " + response);

        // Process URLs through web crawler service
        String[] crawlerUrls = {
                "https://example.com/page1",
                "https://example.com/page2",
                "https://example.com/page1", // Duplicate
                "https://test.org/home"
        };

        response = server.processBatchURLs("web-crawler", crawlerUrls);
        System.out.println("URL batch processing: " + response);

        // Get server statistics
        BloomFilterServer.ServerStats serverStats = server.getStats();
        System.out.println("\nServer Statistics:");
        System.out.println(serverStats);

        server.stop();
        System.out.println();
    }

    /**
     * Demonstrates performance benchmarking
     */
    private static void demonstratePerformanceBenchmarks() {
        System.out.println("4. PERFORMANCE BENCHMARKS");
        System.out.println("=========================");

        System.out.println("Comparing different configurations...\n");

        // Benchmark different false positive rates
        double[] fpRates = { 0.001, 0.01, 0.05 }; // 0.1%, 1%, 5%

        for (double fpRate : fpRates) {
            System.out.printf("Benchmarking FPR %.3f%%:%n", fpRate * 100);

            BloomFilter filter = new BloomFilter(100_000, fpRate,
                    HashFunctionFactory.createHighPerformanceHashFunctions());

            // Benchmark add operations
            String[] testData = generateSampleData(10000);
            long memoryBefore = PerformanceMonitor.measureMemoryUsage();

            long startTime = System.nanoTime();
            for (String item : testData) {
                filter.add(item);
            }
            long addTime = System.nanoTime() - startTime;

            // Benchmark query operations
            startTime = System.nanoTime();
            for (String item : testData) {
                filter.mightContain(item);
            }
            long queryTime = System.nanoTime() - startTime;

            long memoryAfter = PerformanceMonitor.measureMemoryUsage();

            System.out.printf("  Bit array size: %,d bits (%.2f MB)%n",
                    filter.getSize(), filter.getSize() / (8.0 * 1024 * 1024));
            System.out.printf("  Hash functions: %d%n", filter.getNumHashFunctions());
            System.out.printf("  Add performance: %.2f μs/op%n", addTime / (testData.length * 1000.0));
            System.out.printf("  Query performance: %.2f μs/op%n", queryTime / (testData.length * 1000.0));
            System.out.printf("  Memory usage: %,d bytes%n", memoryAfter - memoryBefore);
            System.out.printf("  Actual FPR: %.4f%%%n", filter.getCurrentFalsePositiveRate() * 100);
            System.out.println();
        }

        System.out.println("Key Performance Insights:");
        System.out.println("• Lower FPR requires more memory but better accuracy");
        System.out.println("• Add/Query operations are O(k) where k = hash functions");
        System.out.println("• Memory usage is O(m) where m = bit array size");
        System.out.println("• Optimal for high-volume, low-latency scenarios");
    }

    /**
     * Generates sample data for testing
     */
    private static String[] generateSampleData(int count) {
        return generateSampleData(count, "item-");
    }

    private static String[] generateSampleData(int count, String prefix) {
        String[] data = new String[count];
        Random random = new Random(42); // Fixed seed for reproducible results

        for (int i = 0; i < count; i++) {
            data[i] = prefix + i + "-" + random.nextInt(1000000);
        }

        return data;
    }
}
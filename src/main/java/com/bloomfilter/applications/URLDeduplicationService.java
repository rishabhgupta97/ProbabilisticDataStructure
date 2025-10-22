package com.bloomfilter.applications;

import com.bloomfilter.core.BloomFilter;
import com.bloomfilter.hash.HashFunctionFactory;
import com.bloomfilter.monitoring.BloomFilterMetrics;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;
import java.net.URL;
import java.net.MalformedURLException;

/**
 * High-performance URL deduplication service using Bloom Filters.
 * 
 * This is a real-world application demonstrating:
 * - Web crawler URL deduplication at scale
 * - Memory-efficient duplicate detection
 * - Configurable false positive rates
 * - Performance monitoring and metrics
 * - URL normalization and validation
 * 
 * Use Cases:
 * - Web crawling systems (Google, Bing crawlers)
 * - Content aggregation services
 * - Link analysis systems
 * - SEO tools and website analyzers
 * 
 * Performance Characteristics:
 * - Memory: O(m) where m is bit array size
 * - Time: O(k) per operation where k is number of hash functions
 * - Scalability: Can handle millions of URLs with MB of memory
 * 
 * @author Risha Gup
 */
public class URLDeduplicationService {

    private final BloomFilter bloomFilter;
    private final ConcurrentHashMap<String, AtomicLong> domainCounts;
    private final AtomicLong totalUrlsProcessed;
    private final AtomicLong duplicatesDetected;
    private final AtomicLong invalidUrls;

    // URL validation patterns
    private static final Pattern VALID_SCHEME = Pattern.compile("^https?://.*", Pattern.CASE_INSENSITIVE);
    private static final Pattern VALID_DOMAIN = Pattern
            .compile("^[a-zA-Z0-9][a-zA-Z0-9-]{1,61}[a-zA-Z0-9]\\.[a-zA-Z]{2,}$");

    private final boolean enableDomainTracking;
    private final boolean strictValidation;

    /**
     * Creates URL deduplication service with specified parameters
     * 
     * @param expectedUrls         Expected number of unique URLs to process
     * @param falsePositiveRate    Acceptable false positive rate (e.g., 0.01 for
     *                             1%)
     * @param enableDomainTracking Whether to track URLs per domain
     * @param strictValidation     Whether to perform strict URL validation
     */
    public URLDeduplicationService(long expectedUrls, double falsePositiveRate,
            boolean enableDomainTracking, boolean strictValidation) {

        this.bloomFilter = new BloomFilter(expectedUrls, falsePositiveRate,
                HashFunctionFactory.createHighPerformanceHashFunctions());
        this.domainCounts = enableDomainTracking ? new ConcurrentHashMap<>() : null;
        this.totalUrlsProcessed = new AtomicLong(0);
        this.duplicatesDetected = new AtomicLong(0);
        this.invalidUrls = new AtomicLong(0);
        this.enableDomainTracking = enableDomainTracking;
        this.strictValidation = strictValidation;

        System.out.printf("URLDeduplicationService initialized: expectedUrls=%d, falsePositiveRate=%.4f%n",
                expectedUrls, falsePositiveRate);
    }

    /**
     * Convenience constructor with default settings
     */
    public URLDeduplicationService(long expectedUrls, double falsePositiveRate) {
        this(expectedUrls, falsePositiveRate, true, true);
    }

    /**
     * Processes a URL and determines if it's a duplicate.
     * 
     * @param url URL to check
     * @return URLProcessingResult with detailed information
     */
    public URLProcessingResult processUrl(String url) {
        totalUrlsProcessed.incrementAndGet();

        // Validate input
        if (url == null || url.trim().isEmpty()) {
            invalidUrls.incrementAndGet();
            return new URLProcessingResult(url, false, false, "URL is null or empty");
        }

        // Normalize URL
        String normalizedUrl = normalizeUrl(url.trim());

        // Validate URL format if strict validation is enabled
        if (strictValidation && !isValidUrl(normalizedUrl)) {
            invalidUrls.incrementAndGet();
            return new URLProcessingResult(url, false, false, "Invalid URL format");
        }

        // Check for duplicate
        boolean isDuplicate = bloomFilter.mightContain(normalizedUrl);

        if (isDuplicate) {
            duplicatesDetected.incrementAndGet();
            return new URLProcessingResult(normalizedUrl, true, true, "Potential duplicate detected");
        } else {
            // Add to bloom filter
            bloomFilter.add(normalizedUrl);

            // Track domain if enabled
            if (enableDomainTracking) {
                String domain = extractDomain(normalizedUrl);
                if (domain != null) {
                    domainCounts.computeIfAbsent(domain, k -> new AtomicLong(0)).incrementAndGet();
                }
            }

            return new URLProcessingResult(normalizedUrl, false, true, "New URL processed");
        }
    }

    /**
     * Batch processes multiple URLs for better performance
     */
    public URLBatchResult processBatch(String[] urls) {
        long startTime = System.nanoTime();

        URLBatchResult result = new URLBatchResult();

        for (String url : urls) {
            URLProcessingResult urlResult = processUrl(url);
            result.addResult(urlResult);
        }

        result.setProcessingTimeNanos(System.nanoTime() - startTime);
        return result;
    }

    /**
     * Normalizes URL for consistent processing
     */
    private String normalizeUrl(String url) {
        // Convert to lowercase
        url = url.toLowerCase();

        // Remove fragment (everything after #)
        int fragmentIndex = url.indexOf('#');
        if (fragmentIndex != -1) {
            url = url.substring(0, fragmentIndex);
        }

        // Remove trailing slash
        if (url.endsWith("/") && url.length() > 1) {
            url = url.substring(0, url.length() - 1);
        }

        // Add protocol if missing
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "http://" + url;
        }

        return url;
    }

    /**
     * Validates URL format
     */
    private boolean isValidUrl(String url) {
        if (!VALID_SCHEME.matcher(url).matches()) {
            return false;
        }

        try {
            URL urlObj = new URL(url);
            String host = urlObj.getHost();

            // Check if host is valid
            if (host == null || host.isEmpty()) {
                return false;
            }

            // Basic domain validation
            return host.contains(".") && !host.startsWith(".") && !host.endsWith(".");

        } catch (MalformedURLException e) {
            return false;
        }
    }

    /**
     * Extracts domain from URL
     */
    private String extractDomain(String url) {
        try {
            URL urlObj = new URL(url);
            return urlObj.getHost();
        } catch (MalformedURLException e) {
            return null;
        }
    }

    /**
     * Returns comprehensive service statistics
     */
    public ServiceStatistics getStatistics() {
        return new ServiceStatistics(
                totalUrlsProcessed.get(),
                duplicatesDetected.get(),
                invalidUrls.get(),
                bloomFilter.getElementCount(),
                bloomFilter.getCurrentFalsePositiveRate(),
                bloomFilter.getLoadFactor(),
                enableDomainTracking ? domainCounts.size() : 0,
                bloomFilter.getMetrics());
    }

    /**
     * Returns top domains by URL count (if domain tracking is enabled)
     */
    public java.util.Map<String, Long> getTopDomains(int limit) {
        if (!enableDomainTracking || domainCounts == null) {
            return java.util.Collections.emptyMap();
        }

        return domainCounts.entrySet().stream()
                .sorted(java.util.Map.Entry.<String, AtomicLong>comparingByValue(
                        (a, b) -> Long.compare(b.get(), a.get())))
                .limit(limit)
                .collect(java.util.stream.Collectors.toMap(
                        java.util.Map.Entry::getKey,
                        entry -> entry.getValue().get(),
                        (e1, e2) -> e1,
                        java.util.LinkedHashMap::new));
    }

    /**
     * Clears all data (for testing or reset)
     */
    public synchronized void clear() {
        bloomFilter.clear();
        if (domainCounts != null) {
            domainCounts.clear();
        }
        totalUrlsProcessed.set(0);
        duplicatesDetected.set(0);
        invalidUrls.set(0);
    }

    // Inner classes for results and statistics

    public static class URLProcessingResult {
        private final String originalUrl;
        private final String normalizedUrl;
        private final boolean isDuplicate;
        private final boolean isValid;
        private final String message;

        public URLProcessingResult(String url, boolean isDuplicate, boolean isValid, String message) {
            this.originalUrl = url;
            this.normalizedUrl = url;
            this.isDuplicate = isDuplicate;
            this.isValid = isValid;
            this.message = message;
        }

        // Getters
        public String getOriginalUrl() {
            return originalUrl;
        }

        public String getNormalizedUrl() {
            return normalizedUrl;
        }

        public boolean isDuplicate() {
            return isDuplicate;
        }

        public boolean isValid() {
            return isValid;
        }

        public String getMessage() {
            return message;
        }

        @Override
        public String toString() {
            return String.format("URLResult{url='%s', duplicate=%s, valid=%s, message='%s'}",
                    normalizedUrl, isDuplicate, isValid, message);
        }
    }

    public static class URLBatchResult {
        private long newUrls = 0;
        private long duplicates = 0;
        private long invalid = 0;
        private long processingTimeNanos = 0;

        void addResult(URLProcessingResult result) {
            if (!result.isValid()) {
                invalid++;
            } else if (result.isDuplicate()) {
                duplicates++;
            } else {
                newUrls++;
            }
        }

        void setProcessingTimeNanos(long nanos) {
            this.processingTimeNanos = nanos;
        }

        // Getters
        public long getNewUrls() {
            return newUrls;
        }

        public long getDuplicates() {
            return duplicates;
        }

        public long getInvalid() {
            return invalid;
        }

        public long getTotal() {
            return newUrls + duplicates + invalid;
        }

        public long getProcessingTimeNanos() {
            return processingTimeNanos;
        }

        public double getProcessingTimeMillis() {
            return processingTimeNanos / 1_000_000.0;
        }

        public double getUrlsPerSecond() {
            double seconds = processingTimeNanos / 1_000_000_000.0;
            return seconds > 0 ? getTotal() / seconds : 0.0;
        }

        @Override
        public String toString() {
            return String.format(
                    "BatchResult{total=%d, new=%d, duplicates=%d, invalid=%d, time=%.2fms, rate=%.0f urls/sec}",
                    getTotal(), newUrls, duplicates, invalid, getProcessingTimeMillis(), getUrlsPerSecond());
        }
    }

    public static class ServiceStatistics {
        private final long totalUrlsProcessed;
        private final long duplicatesDetected;
        private final long invalidUrls;
        private final long uniqueUrlsInFilter;
        private final double currentFalsePositiveRate;
        private final double loadFactor;
        private final int uniqueDomains;
        private final BloomFilterMetrics metrics;

        public ServiceStatistics(long totalUrls, long duplicates, long invalid, long unique,
                double fpRate, double loadFactor, int domains, BloomFilterMetrics metrics) {
            this.totalUrlsProcessed = totalUrls;
            this.duplicatesDetected = duplicates;
            this.invalidUrls = invalid;
            this.uniqueUrlsInFilter = unique;
            this.currentFalsePositiveRate = fpRate;
            this.loadFactor = loadFactor;
            this.uniqueDomains = domains;
            this.metrics = metrics;
        }

        // Getters
        public long getTotalUrlsProcessed() {
            return totalUrlsProcessed;
        }

        public long getDuplicatesDetected() {
            return duplicatesDetected;
        }

        public long getInvalidUrls() {
            return invalidUrls;
        }

        public long getUniqueUrlsInFilter() {
            return uniqueUrlsInFilter;
        }

        public double getCurrentFalsePositiveRate() {
            return currentFalsePositiveRate;
        }

        public double getLoadFactor() {
            return loadFactor;
        }

        public int getUniqueDomains() {
            return uniqueDomains;
        }

        public BloomFilterMetrics getMetrics() {
            return metrics;
        }

        public double getDuplicationRate() {
            return totalUrlsProcessed > 0 ? (double) duplicatesDetected / totalUrlsProcessed : 0.0;
        }

        public double getValidationRate() {
            return totalUrlsProcessed > 0 ? (double) (totalUrlsProcessed - invalidUrls) / totalUrlsProcessed : 0.0;
        }

        @Override
        public String toString() {
            return String.format(
                    "ServiceStats{processed=%d, duplicates=%d (%.2f%%), invalid=%d (%.2f%%), " +
                            "unique=%d, domains=%d, FPR=%.6f, load=%.4f}",
                    totalUrlsProcessed, duplicatesDetected, getDuplicationRate() * 100,
                    invalidUrls, (1.0 - getValidationRate()) * 100,
                    uniqueUrlsInFilter, uniqueDomains, currentFalsePositiveRate, loadFactor);
        }
    }
}
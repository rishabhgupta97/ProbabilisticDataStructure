package com.bloomfilter.server;

import com.bloomfilter.applications.URLDeduplicationService;
import com.bloomfilter.core.BloomFilter;
import com.bloomfilter.hash.HashFunctionFactory;
import com.bloomfilter.storage.BloomFilterPersistence;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.io.IOException;

/**
 * Distributed Bloom Filter Service - Redis-like distributed caching system
 * 
 * This demonstrates:
 * - Multi-tenant Bloom Filter management
 * - RESTful API design patterns
 * - Distributed caching principles
 * - Service discovery and load balancing concepts
 * - Production-ready error handling and monitoring
 * 
 * Use Cases:
 * - Distributed rate limiting
 * - Cache warming and invalidation
 * - Multi-service duplicate detection
 * - Microservices communication optimization
 * 
 * @author Risha Gup
 */
public class BloomFilterServer {

    private final ConcurrentHashMap<String, BloomFilter> activeFilters;
    private final ConcurrentHashMap<String, URLDeduplicationService> urlServices;
    private final BloomFilterPersistence persistence;
    private final AtomicLong requestCount;
    private final AtomicLong errorCount;

    private volatile boolean isRunning = false;
    private final long startTime;

    public BloomFilterServer(String storageDirectory) {
        this.activeFilters = new ConcurrentHashMap<>();
        this.urlServices = new ConcurrentHashMap<>();
        this.persistence = new BloomFilterPersistence(storageDirectory, true);
        this.requestCount = new AtomicLong(0);
        this.errorCount = new AtomicLong(0);
        this.startTime = System.currentTimeMillis();
    }

    /**
     * Creates a new Bloom Filter with specified parameters
     */
    public ServiceResponse createFilter(String filterId, long expectedElements, double falsePositiveRate) {
        try {
            requestCount.incrementAndGet();

            if (activeFilters.containsKey(filterId)) {
                return ServiceResponse.error("Filter already exists: " + filterId);
            }

            BloomFilter filter = new BloomFilter(expectedElements, falsePositiveRate,
                    HashFunctionFactory.createHighPerformanceHashFunctions());
            activeFilters.put(filterId, filter);

            return ServiceResponse.success("Filter created successfully",
                    new FilterInfo(filterId, expectedElements, falsePositiveRate, 0));

        } catch (Exception e) {
            errorCount.incrementAndGet();
            return ServiceResponse.error("Failed to create filter: " + e.getMessage());
        }
    }

    /**
     * Adds an element to the specified Bloom Filter
     */
    public ServiceResponse addElement(String filterId, String element) {
        try {
            requestCount.incrementAndGet();

            BloomFilter filter = activeFilters.get(filterId);
            if (filter == null) {
                return ServiceResponse.error("Filter not found: " + filterId);
            }

            filter.add(element);
            return ServiceResponse.success("Element added successfully");

        } catch (Exception e) {
            errorCount.incrementAndGet();
            return ServiceResponse.error("Failed to add element: " + e.getMessage());
        }
    }

    /**
     * Checks if an element might be in the Bloom Filter
     */
    public ServiceResponse mightContain(String filterId, String element) {
        try {
            requestCount.incrementAndGet();

            BloomFilter filter = activeFilters.get(filterId);
            if (filter == null) {
                return ServiceResponse.error("Filter not found: " + filterId);
            }

            boolean result = filter.mightContain(element);
            return ServiceResponse.success("Query completed", new ContainsResult(element, result));

        } catch (Exception e) {
            errorCount.incrementAndGet();
            return ServiceResponse.error("Failed to query element: " + e.getMessage());
        }
    }

    /**
     * Creates a URL deduplication service
     */
    public ServiceResponse createURLService(String serviceId, long expectedUrls, double falsePositiveRate) {
        try {
            requestCount.incrementAndGet();

            if (urlServices.containsKey(serviceId)) {
                return ServiceResponse.error("URL service already exists: " + serviceId);
            }

            URLDeduplicationService service = new URLDeduplicationService(expectedUrls, falsePositiveRate);
            urlServices.put(serviceId, service);

            return ServiceResponse.success("URL service created successfully",
                    new ServiceInfo(serviceId, expectedUrls, falsePositiveRate));

        } catch (Exception e) {
            errorCount.incrementAndGet();
            return ServiceResponse.error("Failed to create URL service: " + e.getMessage());
        }
    }

    /**
     * Processes a URL through the deduplication service
     */
    public ServiceResponse processURL(String serviceId, String url) {
        try {
            requestCount.incrementAndGet();

            URLDeduplicationService service = urlServices.get(serviceId);
            if (service == null) {
                return ServiceResponse.error("URL service not found: " + serviceId);
            }

            URLDeduplicationService.URLProcessingResult result = service.processUrl(url);
            return ServiceResponse.success("URL processed", result);

        } catch (Exception e) {
            errorCount.incrementAndGet();
            return ServiceResponse.error("Failed to process URL: " + e.getMessage());
        }
    }

    /**
     * Batch processes URLs
     */
    public ServiceResponse processBatchURLs(String serviceId, String[] urls) {
        try {
            requestCount.incrementAndGet();

            URLDeduplicationService service = urlServices.get(serviceId);
            if (service == null) {
                return ServiceResponse.error("URL service not found: " + serviceId);
            }

            URLDeduplicationService.URLBatchResult result = service.processBatch(urls);
            return ServiceResponse.success("Batch processed", result);

        } catch (Exception e) {
            errorCount.incrementAndGet();
            return ServiceResponse.error("Failed to process batch: " + e.getMessage());
        }
    }

    /**
     * Saves a Bloom Filter to persistent storage
     */
    public ServiceResponse saveFilter(String filterId) {
        try {
            requestCount.incrementAndGet();

            BloomFilter filter = activeFilters.get(filterId);
            if (filter == null) {
                return ServiceResponse.error("Filter not found: " + filterId);
            }

            persistence.save(filter, filterId);
            return ServiceResponse.success("Filter saved successfully");

        } catch (IOException e) {
            errorCount.incrementAndGet();
            return ServiceResponse.error("Failed to save filter: " + e.getMessage());
        }
    }

    /**
     * Loads a Bloom Filter from persistent storage
     */
    public ServiceResponse loadFilter(String filterId) {
        try {
            requestCount.incrementAndGet();

            BloomFilter filter = persistence.load(filterId);
            activeFilters.put(filterId, filter);

            FilterInfo info = new FilterInfo(filterId, 0, 0, filter.getElementCount());
            return ServiceResponse.success("Filter loaded successfully", info);

        } catch (IOException | ClassNotFoundException e) {
            errorCount.incrementAndGet();
            return ServiceResponse.error("Failed to load filter: " + e.getMessage());
        }
    }

    /**
     * Gets information about a specific filter
     */
    public ServiceResponse getFilterInfo(String filterId) {
        try {
            requestCount.incrementAndGet();

            BloomFilter filter = activeFilters.get(filterId);
            if (filter == null) {
                return ServiceResponse.error("Filter not found: " + filterId);
            }

            FilterInfo info = new FilterInfo(
                    filterId,
                    0, // We don't store original expected elements
                    filter.getTargetFalsePositiveRate(),
                    filter.getElementCount());
            info.setCurrentStats(filter.getCurrentFalsePositiveRate(), filter.getLoadFactor());

            return ServiceResponse.success("Filter info retrieved", info);

        } catch (Exception e) {
            errorCount.incrementAndGet();
            return ServiceResponse.error("Failed to get filter info: " + e.getMessage());
        }
    }

    /**
     * Lists all active filters
     */
    public ServiceResponse listFilters() {
        try {
            requestCount.incrementAndGet();

            String[] filterIds = activeFilters.keySet().toArray(new String[0]);
            return ServiceResponse.success("Filters listed", filterIds);

        } catch (Exception e) {
            errorCount.incrementAndGet();
            return ServiceResponse.error("Failed to list filters: " + e.getMessage());
        }
    }

    /**
     * Gets server statistics
     */
    public ServerStats getStats() {
        long uptime = System.currentTimeMillis() - startTime;
        return new ServerStats(
                activeFilters.size(),
                urlServices.size(),
                requestCount.get(),
                errorCount.get(),
                uptime,
                isRunning);
    }

    /**
     * Starts the server
     */
    public void start() {
        isRunning = true;
        System.out.println("BloomFilterServer started successfully");
    }

    /**
     * Stops the server and cleans up resources
     */
    public void stop() {
        isRunning = false;
        activeFilters.clear();
        urlServices.clear();
        System.out.println("BloomFilterServer stopped");
    }

    // Response and data classes

    public static class ServiceResponse {
        private final boolean success;
        private final String message;
        private final Object data;
        private final long timestamp;

        private ServiceResponse(boolean success, String message, Object data) {
            this.success = success;
            this.message = message;
            this.data = data;
            this.timestamp = System.currentTimeMillis();
        }

        public static ServiceResponse success(String message) {
            return new ServiceResponse(true, message, null);
        }

        public static ServiceResponse success(String message, Object data) {
            return new ServiceResponse(true, message, data);
        }

        public static ServiceResponse error(String message) {
            return new ServiceResponse(false, message, null);
        }

        public boolean isSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }

        public Object getData() {
            return data;
        }

        public long getTimestamp() {
            return timestamp;
        }

        @Override
        public String toString() {
            return String.format("ServiceResponse{success=%s, message='%s', data=%s}",
                    success, message, data);
        }
    }

    public static class FilterInfo {
        private final String filterId;
        private final long expectedElements;
        private final double targetFalsePositiveRate;
        private final long currentElementCount;
        private double currentFalsePositiveRate;
        private double loadFactor;

        public FilterInfo(String filterId, long expectedElements, double targetFPR, long currentElements) {
            this.filterId = filterId;
            this.expectedElements = expectedElements;
            this.targetFalsePositiveRate = targetFPR;
            this.currentElementCount = currentElements;
        }

        public void setCurrentStats(double currentFPR, double loadFactor) {
            this.currentFalsePositiveRate = currentFPR;
            this.loadFactor = loadFactor;
        }

        // Getters
        public String getFilterId() {
            return filterId;
        }

        public long getExpectedElements() {
            return expectedElements;
        }

        public double getTargetFalsePositiveRate() {
            return targetFalsePositiveRate;
        }

        public long getCurrentElementCount() {
            return currentElementCount;
        }

        public double getCurrentFalsePositiveRate() {
            return currentFalsePositiveRate;
        }

        public double getLoadFactor() {
            return loadFactor;
        }

        @Override
        public String toString() {
            return String.format("FilterInfo{id='%s', elements=%d, targetFPR=%.6f, currentFPR=%.6f, load=%.4f}",
                    filterId, currentElementCount, targetFalsePositiveRate,
                    currentFalsePositiveRate, loadFactor);
        }
    }

    public static class ContainsResult {
        private final String element;
        private final boolean mightContain;

        public ContainsResult(String element, boolean mightContain) {
            this.element = element;
            this.mightContain = mightContain;
        }

        public String getElement() {
            return element;
        }

        public boolean mightContain() {
            return mightContain;
        }

        @Override
        public String toString() {
            return String.format("ContainsResult{element='%s', mightContain=%s}", element, mightContain);
        }
    }

    public static class ServiceInfo {
        private final String serviceId;
        private final long expectedUrls;
        private final double falsePositiveRate;

        public ServiceInfo(String serviceId, long expectedUrls, double falsePositiveRate) {
            this.serviceId = serviceId;
            this.expectedUrls = expectedUrls;
            this.falsePositiveRate = falsePositiveRate;
        }

        public String getServiceId() {
            return serviceId;
        }

        public long getExpectedUrls() {
            return expectedUrls;
        }

        public double getFalsePositiveRate() {
            return falsePositiveRate;
        }

        @Override
        public String toString() {
            return String.format("ServiceInfo{id='%s', expectedUrls=%d, fpr=%.4f}",
                    serviceId, expectedUrls, falsePositiveRate);
        }
    }

    public static class ServerStats {
        private final int activeFilters;
        private final int urlServices;
        private final long totalRequests;
        private final long errorCount;
        private final long uptimeMs;
        private final boolean isRunning;

        public ServerStats(int activeFilters, int urlServices, long totalRequests,
                long errorCount, long uptimeMs, boolean isRunning) {
            this.activeFilters = activeFilters;
            this.urlServices = urlServices;
            this.totalRequests = totalRequests;
            this.errorCount = errorCount;
            this.uptimeMs = uptimeMs;
            this.isRunning = isRunning;
        }

        public int getActiveFilters() {
            return activeFilters;
        }

        public int getUrlServices() {
            return urlServices;
        }

        public long getTotalRequests() {
            return totalRequests;
        }

        public long getErrorCount() {
            return errorCount;
        }

        public long getUptimeMs() {
            return uptimeMs;
        }

        public boolean isRunning() {
            return isRunning;
        }

        public double getErrorRate() {
            return totalRequests > 0 ? (double) errorCount / totalRequests : 0.0;
        }

        public double getRequestsPerSecond() {
            double uptimeSeconds = uptimeMs / 1000.0;
            return uptimeSeconds > 0 ? totalRequests / uptimeSeconds : 0.0;
        }

        @Override
        public String toString() {
            return String.format(
                    "ServerStats{filters=%d, urlServices=%d, requests=%d, errors=%d (%.2f%%), " +
                            "uptime=%dms, rps=%.2f, running=%s}",
                    activeFilters, urlServices, totalRequests, errorCount,
                    getErrorRate() * 100, uptimeMs, getRequestsPerSecond(), isRunning);
        }
    }
}
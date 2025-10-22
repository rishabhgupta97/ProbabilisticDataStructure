package com.bloomfilter.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Configuration management for Bloom Filter system.
 * Supports environment-specific configurations and runtime adjustments.
 */
public class BloomFilterConfig {

    private final Properties properties;

    // Default configuration values
    private static final String DEFAULT_STORAGE_DIR = "/tmp/bloom_storage";
    private static final boolean DEFAULT_ENABLE_COMPRESSION = true;
    private static final int DEFAULT_HASH_FUNCTION_COUNT = 4;
    private static final double DEFAULT_FALSE_POSITIVE_RATE = 0.01;
    private static final long DEFAULT_EXPECTED_ELEMENTS = 1_000_000;
    private static final boolean DEFAULT_ENABLE_METRICS = true;
    private static final int DEFAULT_SERVER_PORT = 8080;

    public BloomFilterConfig() {
        this.properties = new Properties();
        loadDefaultConfig();
        loadConfigFromFile();
        loadConfigFromEnvironment();
    }

    /**
     * Load default configuration
     */
    private void loadDefaultConfig() {
        properties.setProperty("bloom.storage.directory", DEFAULT_STORAGE_DIR);
        properties.setProperty("bloom.storage.compression.enabled", String.valueOf(DEFAULT_ENABLE_COMPRESSION));
        properties.setProperty("bloom.hash.function.count", String.valueOf(DEFAULT_HASH_FUNCTION_COUNT));
        properties.setProperty("bloom.default.false.positive.rate", String.valueOf(DEFAULT_FALSE_POSITIVE_RATE));
        properties.setProperty("bloom.default.expected.elements", String.valueOf(DEFAULT_EXPECTED_ELEMENTS));
        properties.setProperty("bloom.metrics.enabled", String.valueOf(DEFAULT_ENABLE_METRICS));
        properties.setProperty("bloom.server.port", String.valueOf(DEFAULT_SERVER_PORT));
    }

    /**
     * Load configuration from application.properties file
     */
    private void loadConfigFromFile() {
        try (InputStream input = BloomFilterConfig.class.getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (input != null) {
                properties.load(input);
            }
        } catch (IOException e) {
            // Silently ignore if config file is not found
            System.err.println("Warning: Could not load application.properties: " + e.getMessage());
        }
    }

    /**
     * Override with environment variables (following 12-factor app principles)
     */
    private void loadConfigFromEnvironment() {
        overrideFromEnv("BLOOM_STORAGE_DIR", "bloom.storage.directory");
        overrideFromEnv("BLOOM_COMPRESSION_ENABLED", "bloom.storage.compression.enabled");
        overrideFromEnv("BLOOM_HASH_FUNCTIONS", "bloom.hash.function.count");
        overrideFromEnv("BLOOM_DEFAULT_FPR", "bloom.default.false.positive.rate");
        overrideFromEnv("BLOOM_DEFAULT_ELEMENTS", "bloom.default.expected.elements");
        overrideFromEnv("BLOOM_METRICS_ENABLED", "bloom.metrics.enabled");
        overrideFromEnv("BLOOM_SERVER_PORT", "bloom.server.port");
    }

    private void overrideFromEnv(String envVar, String propertyKey) {
        String envValue = System.getenv(envVar);
        if (envValue != null && !envValue.trim().isEmpty()) {
            properties.setProperty(propertyKey, envValue);
        }
    }

    // Configuration getters

    public String getStorageDirectory() {
        return properties.getProperty("bloom.storage.directory", DEFAULT_STORAGE_DIR);
    }

    public boolean isCompressionEnabled() {
        return Boolean.parseBoolean(properties.getProperty("bloom.storage.compression.enabled",
                String.valueOf(DEFAULT_ENABLE_COMPRESSION)));
    }

    public int getDefaultHashFunctionCount() {
        return Integer.parseInt(properties.getProperty("bloom.hash.function.count",
                String.valueOf(DEFAULT_HASH_FUNCTION_COUNT)));
    }

    public double getDefaultFalsePositiveRate() {
        return Double.parseDouble(properties.getProperty("bloom.default.false.positive.rate",
                String.valueOf(DEFAULT_FALSE_POSITIVE_RATE)));
    }

    public long getDefaultExpectedElements() {
        return Long.parseLong(properties.getProperty("bloom.default.expected.elements",
                String.valueOf(DEFAULT_EXPECTED_ELEMENTS)));
    }

    public boolean isMetricsEnabled() {
        return Boolean.parseBoolean(properties.getProperty("bloom.metrics.enabled",
                String.valueOf(DEFAULT_ENABLE_METRICS)));
    }

    public int getServerPort() {
        return Integer.parseInt(properties.getProperty("bloom.server.port",
                String.valueOf(DEFAULT_SERVER_PORT)));
    }

    /**
     * Runtime configuration updates
     */
    public void setProperty(String key, String value) {
        properties.setProperty(key, value);
    }

    public String getProperty(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }

    /**
     * Environment-specific configurations
     */
    public static BloomFilterConfig forEnvironment(Environment env) {
        BloomFilterConfig config = new BloomFilterConfig();

        switch (env) {
            case DEVELOPMENT:
                config.setProperty("bloom.default.expected.elements", "10000");
                config.setProperty("bloom.default.false.positive.rate", "0.05");
                config.setProperty("bloom.metrics.enabled", "true");
                break;

            case TESTING:
                config.setProperty("bloom.storage.directory", "/tmp/test_bloom_storage");
                config.setProperty("bloom.default.expected.elements", "1000");
                config.setProperty("bloom.metrics.enabled", "false");
                break;

            case PRODUCTION:
                config.setProperty("bloom.default.expected.elements", "10000000");
                config.setProperty("bloom.default.false.positive.rate", "0.001");
                config.setProperty("bloom.storage.compression.enabled", "true");
                config.setProperty("bloom.metrics.enabled", "true");
                break;
        }

        return config;
    }

    public enum Environment {
        DEVELOPMENT, TESTING, PRODUCTION
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("BloomFilterConfig{\n");
        properties.forEach((key, value) -> sb.append("  ").append(key).append(" = ").append(value).append("\n"));
        sb.append("}");
        return sb.toString();
    }
}
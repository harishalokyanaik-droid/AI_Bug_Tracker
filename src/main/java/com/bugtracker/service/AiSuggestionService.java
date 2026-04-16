package com.bugtracker.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.HashMap;
import java.util.Map;

/**
 * AI-based suggestion service that analyzes bug descriptions and suggests possible fixes.
 * Uses keyword-based heuristics as a lightweight alternative to a full AI API integration.
 * To integrate with a real LLM (e.g. OpenAI or Claude), replace generateSuggestion().
 */
@Slf4j
@Service
public class AiSuggestionService {

    private static final Map<String, String> KEYWORD_SUGGESTIONS = new HashMap<>();

    static {
        KEYWORD_SUGGESTIONS.put("null pointer", "Check for null values before dereferencing. Use Optional<T> or add null guards. Verify the object is initialized before use.");
        KEYWORD_SUGGESTIONS.put("nullpointerexception", "Add null checks or use Optional. Ensure object initialization before method calls.");
        KEYWORD_SUGGESTIONS.put("npe", "NullPointerException — inspect stack trace for the null reference. Add defensive null checks or use Objects.requireNonNull().");
        KEYWORD_SUGGESTIONS.put("timeout", "Check network latency and server response times. Consider increasing timeout thresholds, adding retry logic, or using async processing.");
        KEYWORD_SUGGESTIONS.put("performance", "Profile the application to identify bottlenecks. Consider caching, database query optimization, pagination, or async processing.");
        KEYWORD_SUGGESTIONS.put("slow", "Investigate query execution plans, add database indexes, enable caching (Redis/Ehcache), and review N+1 query problems.");
        KEYWORD_SUGGESTIONS.put("memory leak", "Use a memory profiler (VisualVM, JProfiler). Check for unclosed resources, listeners not being deregistered, or static references holding objects.");
        KEYWORD_SUGGESTIONS.put("out of memory", "Increase JVM heap size (-Xmx), optimize object creation, use streaming for large data sets, and check for memory leaks.");
        KEYWORD_SUGGESTIONS.put("database", "Check database connection pool settings, query optimization, indexes, and connection timeouts. Verify transactions are properly committed/rolled back.");
        KEYWORD_SUGGESTIONS.put("sql", "Review the SQL query for missing indexes, Cartesian joins, or inefficient subqueries. Use EXPLAIN to analyze the query plan.");
        KEYWORD_SUGGESTIONS.put("connection refused", "Verify the target service is running, check firewall/network rules, and confirm the port and host configuration.");
        KEYWORD_SUGGESTIONS.put("authentication", "Check credentials, token expiry, and session management. Verify OAuth scopes or JWT signing keys are correct.");
        KEYWORD_SUGGESTIONS.put("authorization", "Verify user roles and permissions. Check RBAC configuration and ensure the correct principal is being used for the request.");
        KEYWORD_SUGGESTIONS.put("login", "Check credential validation logic, session handling, and account status (locked/disabled). Review authentication provider configuration.");
        KEYWORD_SUGGESTIONS.put("ui", "Check browser console errors, verify API responses are correct, and test across different browsers. Use browser developer tools to inspect network requests.");
        KEYWORD_SUGGESTIONS.put("css", "Validate CSS specificity, check for conflicting styles, and verify responsive breakpoints. Test in multiple browsers.");
        KEYWORD_SUGGESTIONS.put("exception", "Review stack trace carefully, add try-catch with proper logging, and handle edge cases. Check input validation at entry points.");
        KEYWORD_SUGGESTIONS.put("500", "Internal server error — inspect server logs for the root cause. Common causes: unhandled exceptions, database errors, or misconfigurations.");
        KEYWORD_SUGGESTIONS.put("404", "Resource not found — verify the URL/endpoint path, check routing configuration, and confirm the resource exists in the database.");
        KEYWORD_SUGGESTIONS.put("cors", "Add the correct CORS headers in the server configuration. Ensure the allowed origins, methods, and headers match the client request.");
        KEYWORD_SUGGESTIONS.put("concurrent", "Use thread-safe data structures, add proper synchronization, or use Java's concurrent utilities (ConcurrentHashMap, AtomicInteger, etc.).");
        KEYWORD_SUGGESTIONS.put("race condition", "Protect shared state with synchronized blocks or locks. Consider using immutable objects or the java.util.concurrent package.");
        KEYWORD_SUGGESTIONS.put("deadlock", "Review lock acquisition order. Use tryLock with timeouts, avoid nested locks, and consider using higher-level concurrency abstractions.");
        KEYWORD_SUGGESTIONS.put("api", "Verify API endpoint URL, request headers (Content-Type, Authorization), payload format, and check API documentation for breaking changes.");
        KEYWORD_SUGGESTIONS.put("json", "Validate JSON structure and field names. Check for serialization/deserialization mismatches and ensure correct ObjectMapper configuration.");
        KEYWORD_SUGGESTIONS.put("file", "Check file permissions, verify the path exists, ensure the file is not locked by another process, and handle IOException properly.");
        KEYWORD_SUGGESTIONS.put("upload", "Verify multipart configuration, check file size limits (spring.servlet.multipart.max-file-size), and validate file type/content on the server.");
        KEYWORD_SUGGESTIONS.put("email", "Verify SMTP configuration, check spam filters, validate email addresses, and ensure the mail server is reachable from the application.");
        KEYWORD_SUGGESTIONS.put("deploy", "Check environment variables and configuration for the target environment, verify build artifacts are correct, and review deployment logs.");
        KEYWORD_SUGGESTIONS.put("config", "Review environment-specific configurations. Ensure all required properties are set and not overridden by a higher-priority source.");
    }

    /**
     * Generates a fix suggestion based on the bug title and description.
     */
    public String generateSuggestion(String title, String description) {
        log.debug("Generating AI suggestion for bug: {}", title);

        String combined = (title + " " + description).toLowerCase();

        // Find all matching suggestions
        StringBuilder suggestions = new StringBuilder();
        for (Map.Entry<String, String> entry : KEYWORD_SUGGESTIONS.entrySet()) {
            if (combined.contains(entry.getKey())) {
                if (suggestions.length() > 0) suggestions.append("\n\n");
                suggestions.append("• ").append(entry.getValue());
            }
        }

        if (suggestions.length() > 0) {
            log.info("AI suggestion generated for bug: {}", title);
            return "💡 Suggested Fixes Based on Analysis:\n\n" + suggestions;
        }

        // Generic fallback
        return generateGenericSuggestion(title, description);
    }

    private String generateGenericSuggestion(String title, String description) {
        return """
                💡 General Debugging Suggestions:

                • Review the full stack trace or error log to identify the exact line and cause.
                • Check recent code changes (git log/blame) that may have introduced the issue.
                • Reproduce the bug in a local/dev environment with detailed logging enabled.
                • Verify all input data is validated and edge cases are handled.
                • Check external dependencies (APIs, databases, services) for availability and version compatibility.
                • Write a unit test that reproduces the bug, then fix it (Test-Driven Bug Fixing).
                • Consult documentation or similar issues in the issue tracker for known workarounds.
                """;
    }
}

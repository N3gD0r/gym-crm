package org.n3gd0r.crm.gym.adapters.ports.in.web.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * REST call logging: endpoint, request, response status and response body of every API call, with secrets masked.
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class RestCallLoggingFilter extends OncePerRequestFilter {
    private static final int MAX_PAYLOAD = 10_000;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var cachedRequest = new ContentCachingRequestWrapper(request, MAX_PAYLOAD);
        var cachedResponse = new ContentCachingResponseWrapper(response);
        long start = System.nanoTime();
        try {
            chain.doFilter(cachedRequest, cachedResponse);
        } finally {
            long millis = (System.nanoTime() - start) / 1_000_000;
            int status = cachedResponse.getStatus();
            String endpoint = request.getMethod() + " " + request.getRequestURI()
                    + (request.getQueryString() == null ? "" : "?" + LogMasker.maskQuery(request.getQueryString()));
            String requestBody = LogMasker.maskJson(payload(cachedRequest.getContentAsByteArray()));
            String responseBody = LogMasker.maskJson(payload(cachedResponse.getContentAsByteArray()));
            if (status >= 400) {
                log.warn("REST call {} request={} -> status={} response={} ({} ms)",
                        endpoint, requestBody, status, responseBody, millis);
            } else {
                log.info("REST call {} request={} -> status={} response={} ({} ms)",
                        endpoint, requestBody, status, responseBody, millis);
            }
            cachedResponse.copyBodyToResponse();
        }
    }

    private static String payload(byte[] content) {
        if (content.length == 0) {
            return "<empty>";
        }
        int length = Math.min(content.length, MAX_PAYLOAD);
        String text = new String(content, 0, length, StandardCharsets.UTF_8).replaceAll("[\\r\\n]+", " ");
        return content.length > MAX_PAYLOAD ? text + "...(truncated)" : text;
    }
}

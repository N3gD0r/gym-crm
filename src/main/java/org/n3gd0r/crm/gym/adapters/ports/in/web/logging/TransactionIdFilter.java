package org.n3gd0r.crm.gym.adapters.ports.in.web.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Transaction level logging: every request gets a transaction ID that is stored in the MDC (so it is printed by every
 * log statement of the request) and returned in the {@value #HEADER} response header. A valid incoming header is
 * reused, so upstream callers can correlate, and the same value can be forwarded to downstream services.
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TransactionIdFilter extends OncePerRequestFilter {
    public static final String HEADER = "X-Transaction-Id";
    public static final String MDC_KEY = "transactionId";
    private static final Pattern VALID_ID = Pattern.compile("[A-Za-z0-9-]{1,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String transactionId = request.getHeader(HEADER);
        if (transactionId == null || !VALID_ID.matcher(transactionId).matches()) {
            transactionId = UUID.randomUUID().toString();
        }
        MDC.put(MDC_KEY, transactionId);
        response.setHeader(HEADER, transactionId);
        try {
            log.debug("Transaction started");
            chain.doFilter(request, response);
        } finally {
            log.debug("Transaction finished");
            MDC.remove(MDC_KEY);
        }
    }
}

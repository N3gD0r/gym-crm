package org.n3gd0r.crm.gym.adapters.ports.in.web.logging;

import java.util.regex.Pattern;

public final class LogMasker {
    private static final String MASK = "****";
    private static final Pattern JSON_SECRET = Pattern.compile(
            "(\"(?:password|oldPassword|newPassword|accessToken)\"\\s*:\\s*)\"(?:[^\"\\\\]|\\\\.)*\"",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern QUERY_SECRET = Pattern.compile("((?:^|&)password=)[^&]*", Pattern.CASE_INSENSITIVE);

    private LogMasker() {
    }

    public static String maskJson(String payload) {
        return payload == null ? null : JSON_SECRET.matcher(payload).replaceAll("$1\"" + MASK + "\"");
    }

    public static String maskQuery(String query) {
        return query == null ? null : QUERY_SECRET.matcher(query).replaceAll("$1" + MASK);
    }
}

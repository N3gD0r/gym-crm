package org.n3gd0r.crm.gym.adapters.ports.in.web.logging;

import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.HandlerMapping;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class RestCallLoggingFilterTest {
    @Test
    void logsOnlyTheMethodAndResolvedRoute(CapturedOutput output) throws Exception {
        var request = new MockHttpServletRequest("POST", "/api/1.0/users/login");
        request.setQueryString("username=private-user&password=private-password");
        request.setContent("{\"username\":\"private-user\",\"password\":\"private-password\"}".getBytes());
        request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/{version}/users/login");
        var response = new MockHttpServletResponse();

        new RestCallLoggingFilter().doFilter(request, response, (servletRequest, servletResponse) ->
                ((HttpServletResponse) servletResponse).setStatus(HttpServletResponse.SC_OK));

        assertThat(output).contains("method=POST", "route=/api/{version}/users/login", "status=200")
                .doesNotContain("private-user", "private-password");
    }
}

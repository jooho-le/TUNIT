package com.tunit.config;

import com.tunit.common.error.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.web.filter.OncePerRequestFilter;

final class AssessmentHttpFilter extends OncePerRequestFilter {
    private final AssessmentHttpPolicy policy;
    private final ApiErrorWriter errors;
    AssessmentHttpFilter(AssessmentHttpPolicy policy, ApiErrorWriter errors) { this.policy = policy; this.errors = errors; }
    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (request.getRequestURI().startsWith("/api/") && !policy.allowsRequest(request.getHeader("Host"), request.getHeader("Origin"))) {
            errors.write(request, response, ErrorCode.ACCESS_DENIED);
            return;
        }
        chain.doFilter(request, response);
    }
}

package org.jax.mgi.fewi.config;

import java.io.IOException;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

public class LegacyUrlNormalizationFilter implements Filter {

    private String normalize(String path) {
        if (path == null || path.isEmpty()) {
            return path;
        }

        // Remove duplicate slashes
        path = path.replaceAll("/{2,}", "/");

        // Remove trailing slash, except for root
        if (path.length() > 1 && path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }

        return path;
    }

    @Override
    public void doFilter(ServletRequest request,
                         ServletResponse response,
                         FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;

        HttpServletRequestWrapper wrapper = new HttpServletRequestWrapper(req) {

            @Override
            public String getRequestURI() {
                return normalize(super.getRequestURI());
            }

            @Override
            public StringBuffer getRequestURL() {
                String url = super.getRequestURL().toString();
                String uri = super.getRequestURI();
                return new StringBuffer(
                        url.substring(0, url.length() - uri.length())
                        + getRequestURI());
            }

            @Override
            public String getServletPath() {
                return normalize(super.getServletPath());
            }

            @Override
            public String getPathInfo() {
                return normalize(super.getPathInfo());
            }
        };

        chain.doFilter(wrapper, response);
    }
}
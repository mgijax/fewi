package org.jax.mgi.fewi.config;

import org.springframework.web.filter.UrlHandlerFilter;

public class LegacyTrailingSlashConfig {
    public static UrlHandlerFilter createFilter() {
        return UrlHandlerFilter
                .trailingSlashHandler("/**")
                .wrapRequest()
                .build();
    }
}
package org.jax.mgi.fewi.view;

import java.util.Locale;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.web.servlet.View;
import org.springframework.web.servlet.ViewResolver;

/** Resolves report names against a format-specific set of prototype beans. */
public class ReportViewResolver implements ViewResolver, ApplicationContextAware {
    private ApplicationContext applicationContext;
    private String beanPrefix;
    @Override
    public void setApplicationContext(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }
    public void setBeanPrefix(String beanPrefix) {
        this.beanPrefix = beanPrefix;
    }
    @Override
    public View resolveViewName(String viewName, Locale locale) {
        String beanName = beanPrefix + viewName;
        if (!applicationContext.containsBean(beanName) || !applicationContext.isTypeMatch(beanName, View.class)) {
            return null;
        }
        return applicationContext.getBean(beanName, View.class);
    }
}

package org.jax.mgi.fewi.config;

import java.io.File;
import java.io.IOException;
import java.util.Properties;

import jakarta.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PropertiesLoaderUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.context.ServletContextAware;

import jakarta.servlet.ServletContext;

@Component
public class ContextLoader implements ApplicationContextAware, ServletContextAware {
    private ApplicationContext ac;
    private ServletContext sc;
    private static Properties properties;
    private static Properties externalUrls;
    private static String webInfPath;
    private final Logger logger = LoggerFactory.getLogger(ContextLoader.class);

    @Autowired
    ServletContext servletContext;

    @PostConstruct
    public void init() {
        logger.debug("ContextLoader.init() PostConstruct");

        if (ac.containsBean("configBean")) {
            properties = (Properties) ac.getBean("configBean");
        }
        if (ac.containsBean("externalUrls")) {
            externalUrls = (Properties) ac.getBean("externalUrls");
        }
        if (properties == null) {
            properties = new Properties();
        }

        try {
            loadProperties("fewi.properties");
            loadProperties("common.fewi.properties");
            loadProperties("common.solr.properties");
            loadProperties("common.es.properties");
        } catch (IOException e) {
            logger.error("Error loading configuration files.", e);
        }

        String webInfRealPath = servletContext.getRealPath("/WEB-INF/");
        if (webInfRealPath != null) {
            webInfPath = new File(webInfRealPath).getAbsolutePath();
        }
    }

    private void loadProperties(String filename) throws IOException {
        Resource resource = ac.getResource("/WEB-INF/properties/" + filename);
        logger.info("Loading configuration: {}", resource.getDescription());
        Properties loaded = PropertiesLoaderUtils.loadProperties(resource);
        properties.putAll(loaded);
    }

    public static Properties getConfigBean() {
        if (properties == null) {
            System.out.println("---ContextLoader Error: Uninitialized getConfigBean");
            return new Properties();
        }
        return properties;
    }

    public static Properties getExternalUrls() {
        return externalUrls;
    }

    public static String getWebInfPath() {
        return webInfPath;
    }

    @Override
    public void setApplicationContext(ApplicationContext ac) throws BeansException {
        this.ac = ac;
    }

    @Override
    public void setServletContext(ServletContext sc) {
        this.sc = sc;
    }
}
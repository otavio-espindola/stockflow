package com.stockflow.config;

import java.io.IOException;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * Serve o build do Vue (src/main/resources/static) como aplicação de página única.
 * Rotas sem extensão e que não pertencem à API retornam index.html para que o
 * roteador do Vue resolva a navegação, inclusive em recarregamento direto.
 */
@Configuration
public class SpaWebConfig implements WebMvcConfigurer {

    private static final String INDEX = "index.html";

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location) throws IOException {
                        String cleanPath = StringUtils.cleanPath(resourcePath);
                        if (cleanPath.startsWith("../")) {
                            return null;
                        }
                        Resource requested = location.createRelative(cleanPath);
                        if (requested.exists() && requested.isReadable()) {
                            return requested;
                        }
                        if (isBackendPath(cleanPath)) {
                            return null;
                        }
                        Resource index = new ClassPathResource("static/" + INDEX);
                        return index.exists() ? index : null;
                    }
                });
    }

    private boolean isBackendPath(String path) {
        return path.startsWith("api/")
                || path.startsWith("actuator/")
                || path.startsWith("h2-console/")
                || path.startsWith("swagger-ui/")
                || path.startsWith("v3/")
                || path.equals("error");
    }
}

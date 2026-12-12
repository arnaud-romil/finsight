package com.finsight.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class DashboardConfiguration implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/dashboard").setViewName("forward:/dashboard/index.html");
        registry.addViewController("/dashboard/").setViewName("forward:/dashboard/index.html");
        registry.addViewController("/dashboard/symbols").setViewName("forward:/dashboard/symbols/index.html");
        registry.addViewController("/dashboard/symbols/").setViewName("forward:/dashboard/symbols/index.html");
        registry.addViewController("/dashboard/symbols/{id}/evolution")
                .setViewName("forward:/dashboard/symbols/evolution/index.html");
    }
}

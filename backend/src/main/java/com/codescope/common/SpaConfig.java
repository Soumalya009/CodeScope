package com.codescope.common;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Lets the React app handle its own page addresses after a refresh. */
@Configuration
public class SpaConfig implements WebMvcConfigurer {

    static final String[] PAGES = {"/login", "/register", "/forgot-password",
            "/reset-password", "/repositories", "/repositories/*",
            "/history", "/analysis/*", "/profile", "/admin", "/github/callback"};

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        for (String page : PAGES) {
            registry.addViewController(page).setViewName("forward:/index.html");
        }
    }
}

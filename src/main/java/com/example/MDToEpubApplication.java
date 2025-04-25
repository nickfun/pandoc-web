package com.example;

import io.dropwizard.Application;
import io.dropwizard.forms.MultiPartBundle;
import io.dropwizard.setup.Bootstrap;
import io.dropwizard.setup.Environment;
import io.dropwizard.views.ViewBundle;

import java.util.Map;

public class MDToEpubApplication extends Application<MDToEpubConfiguration> {
    public static void main(String[] args) throws Exception {
        new MDToEpubApplication().run(args);
    }

    @Override
    public String getName() {
        return "md-to-epub";
    }

    @Override
    public void initialize(Bootstrap<MDToEpubConfiguration> bootstrap) {
        bootstrap.addBundle(new MultiPartBundle());
        bootstrap.addBundle(new ViewBundle<MDToEpubConfiguration>() {
            @Override
            public Map<String, Map<String, String>> getViewConfiguration(MDToEpubConfiguration configuration) {
                return configuration.getViewRendererConfiguration();
            }
        });
    }

    @Override
    public void run(MDToEpubConfiguration configuration, Environment environment) {
        final String uploadDirectory = configuration.getUploadDirectory();

        System.out.println("Upload Directory: " + uploadDirectory);
        
        // Register resources
        environment.jersey().register(new MDToEpubResource(uploadDirectory));
        
        // Register health checks
        environment.healthChecks().register("pandoc", new PandocHealthCheck());

        // Register managed cleanup task
        environment.lifecycle().manage(new CleanupTask(uploadDirectory));
    }
}
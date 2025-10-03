package com.example;

import io.dropwizard.core.Application;
import io.dropwizard.configuration.EnvironmentVariableSubstitutor;
import io.dropwizard.configuration.SubstitutingSourceProvider;
import io.dropwizard.forms.MultiPartBundle;
import io.dropwizard.core.setup.Bootstrap;
import io.dropwizard.core.setup.Environment;
import io.dropwizard.views.common.ViewBundle;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MDToEpubApplication extends Application<MDToEpubConfiguration> {

  private static final Logger log = LoggerFactory.getLogger(MDToEpubApplication.class);

  public static void main(String[] args) throws Exception {
    new MDToEpubApplication().run(args);
  }

  @Override
  public String getName() {
    return "md-to-epub";
  }

  @Override
  public void initialize(Bootstrap<MDToEpubConfiguration> bootstrap) {
    // Enable variable substitution with environment variables
    bootstrap.setConfigurationSourceProvider(
        new SubstitutingSourceProvider(
            bootstrap.getConfigurationSourceProvider(), new EnvironmentVariableSubstitutor(false)));

    bootstrap.addBundle(new MultiPartBundle());
    bootstrap.addBundle(
        new ViewBundle<MDToEpubConfiguration>() {
          @Override
          public Map<String, Map<String, String>> getViewConfiguration(
              MDToEpubConfiguration configuration) {
            return configuration.getViewRendererConfiguration();
          }
        });
  }

  @Override
  public void run(MDToEpubConfiguration configuration, Environment environment) {
    final String uploadDirectory = configuration.getUploadDirectory();
    CleanupTask cleanupTask = new CleanupTask(uploadDirectory);

    log.info("Upload directory: {}", uploadDirectory);

    // Register resources
    environment.jersey().register(new MDToEpubResource(uploadDirectory, cleanupTask));

    // Register health checks
    environment.healthChecks().register("pandoc", new PandocHealthCheck());

    // Register managed cleanup task

    environment.lifecycle().manage(cleanupTask);
  }
}

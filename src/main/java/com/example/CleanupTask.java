package com.example;

import io.dropwizard.lifecycle.Managed;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

public class CleanupTask implements Managed {

    private static final Logger log = LoggerFactory.getLogger(CleanupTask.class);
    private final String uploadDirectory;
    private final ScheduledExecutorService scheduler;
    private final Duration maxAge = Duration.ofHours(2); // Files older than this will be deleted
    private final long runIntervalHours = 3; // Run every 3 hours

    public CleanupTask(String uploadDirectory) {
        this.uploadDirectory = uploadDirectory;
        // Use a daemon thread factory so the scheduler doesn't prevent JVM shutdown
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = Executors.defaultThreadFactory().newThread(r);
            thread.setDaemon(true);
            return thread;
        });
    }

    @Override
    public void start() throws Exception {
        log.info("Starting cleanup task for directory: {}. Task will run every {} hours, deleting files older than {}.",
                uploadDirectory, runIntervalHours, maxAge);

        Runnable cleanupRunnable = () -> {
            log.debug("Running cleanup task for directory: {}", uploadDirectory);
            Instant cutoffTime = Instant.now().minus(maxAge);
            Path dirPath = Paths.get(uploadDirectory);

            if (!Files.isDirectory(dirPath)) {
                log.warn("Upload directory does not exist or is not a directory: {}", uploadDirectory);
                return;
            }

            try (Stream<Path> stream = Files.list(dirPath)) {
                stream.filter(Files::isRegularFile) // Only consider files
                      .filter(path -> {
                          try {
                              FileTime lastModifiedTime = Files.getLastModifiedTime(path);
                              return lastModifiedTime.toInstant().isBefore(cutoffTime);
                          } catch (IOException e) {
                              log.error("Error getting last modified time for file: {}", path, e);
                              return false; // Don't delete if we can't determine age
                          }
                      })
                      .forEach(path -> {
                          try {
                              Files.delete(path);
                              log.info("Deleted old file: {}", path);
                          } catch (IOException e) {
                              log.error("Error deleting file: {}", path, e);
                          }
                      });
            } catch (IOException e) {
                log.error("Error listing files in directory: {}", uploadDirectory, e);
            }
            log.debug("Cleanup task finished for directory: {}", uploadDirectory);
        };

        // Schedule the task to run periodically
        scheduler.scheduleAtFixedRate(cleanupRunnable, runIntervalHours, runIntervalHours, TimeUnit.HOURS);
        log.info("Cleanup task scheduled successfully.");
    }

    @Override
    public void stop() throws Exception {
        log.info("Stopping cleanup task for directory: {}", uploadDirectory);
        scheduler.shutdown();
        try {
            // Wait a while for existing tasks to terminate
            if (!scheduler.awaitTermination(60, TimeUnit.SECONDS)) {
                scheduler.shutdownNow(); // Cancel currently executing tasks
                // Wait a while for tasks to respond to being cancelled
                if (!scheduler.awaitTermination(60, TimeUnit.SECONDS))
                    log.error("Cleanup scheduler did not terminate.");
            }
        } catch (InterruptedException ie) {
            // (Re-)Cancel if current thread also interrupted
            scheduler.shutdownNow();
            // Preserve interrupt status
            Thread.currentThread().interrupt();
        }
        log.info("Cleanup task stopped.");
    }
}

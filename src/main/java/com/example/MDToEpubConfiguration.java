package com.example;

import java.util.HashMap;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.dropwizard.core.Configuration;
import jakarta.validation.constraints.NotEmpty;

public class MDToEpubConfiguration extends Configuration {

  @NotEmpty private String uploadDirectory;

  @JsonProperty("uploadDirectory")
  public String getUploadDirectory() {
    return uploadDirectory;
  }

  @JsonProperty("uploadDirectory")
  public void setUploadDirectory(String uploadDirectory) {
    this.uploadDirectory = uploadDirectory;
  }

  @JsonProperty("views")
  public Map<String, Map<String, String>> getViewRendererConfiguration() {
    return new HashMap<>();
  }
}

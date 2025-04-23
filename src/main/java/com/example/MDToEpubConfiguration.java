package com.example;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.dropwizard.Configuration;

import javax.validation.constraints.NotEmpty;
import java.util.HashMap;
import java.util.Map;

public class MDToEpubConfiguration extends Configuration {
    
    @NotEmpty
    private String uploadDirectory;
    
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
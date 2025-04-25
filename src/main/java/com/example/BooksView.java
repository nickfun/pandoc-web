package com.example;

import io.dropwizard.views.View;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class BooksView extends View {
    private final List<String> filenames;

    public BooksView(List<String> filenames) {
        super("books.ftl", StandardCharsets.UTF_8); // Specify the template file name
        this.filenames = filenames;
    }

    public List<String> getFilenames() {
        return filenames;
    }
}
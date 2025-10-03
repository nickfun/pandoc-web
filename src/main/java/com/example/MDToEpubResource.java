package com.example;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;
import org.apache.commons.text.StringEscapeUtils; // For HTML escaping (add dependency if needed)
import org.glassfish.jersey.media.multipart.FormDataContentDisposition;
import org.glassfish.jersey.media.multipart.FormDataParam;

@Path("/")
public class MDToEpubResource {

  private final String uploadDirectory;
  private final CleanupTask cleanupTask;

  public MDToEpubResource(String uploadDirectory, CleanupTask cleanupTask) {
    this.uploadDirectory = uploadDirectory;
    this.cleanupTask = cleanupTask;

    // Ensure upload directory exists
    File directory = new File(uploadDirectory);
    if (!directory.exists()) {
      directory.mkdirs();
    }
  }

  @GET
  @Produces(MediaType.TEXT_HTML)
  public IndexView getIndex() {
    return new IndexView();
  }

  @GET
  @Path("/cleanup")
  public Response triggerCleanup() {
    cleanupTask.cleanupImpl(true);
    return Response.ok("Cleanup task triggered.")
        .header("HX-Trigger", "refreshBooksList") // Tell HTMX to trigger the refresh
        .build();
  }

  @GET
  @Path("/books")
  @Produces(MediaType.TEXT_HTML)
  public BooksView listBooks() {
    File directory = new File(uploadDirectory);
    List<String> epubFilenames = List.of(); // Default to empty list

    if (directory.exists() && directory.isDirectory()) {
      File[] epubFiles = directory.listFiles((dir, name) -> name.toLowerCase().endsWith(".epub"));

      if (epubFiles != null && epubFiles.length > 0) {
        // Sort files by name and extract filenames
        epubFilenames =
            Arrays.stream(epubFiles)
                .sorted(Comparator.comparing(File::getName))
                .map(File::getName)
                .collect(Collectors.toList());
      }
    } else {
      // Optionally log an error or handle the missing directory case
      System.err.println("Warning: Upload directory not found at " + uploadDirectory);
      // You could throw an exception or return an error view if preferred
    }

    // Create and return the BooksView, passing the list of filenames
    return new BooksView(epubFilenames);
  }

  @GET
  @Path("/books/{filename}")
  @Produces(MediaType.APPLICATION_OCTET_STREAM) // Standard EPUB MIME type
  public Response getBook(@PathParam("filename") String filename) {
    // Basic security check to prevent path traversal
    if (filename == null || filename.contains("..") || filename.contains("/")) {
      return Response.status(Status.BAD_REQUEST).entity("Invalid filename.").build();
    }

    File requestedFile = new File(uploadDirectory, filename);

    if (!requestedFile.exists()
        || !requestedFile.isFile()
        || !requestedFile.getName().toLowerCase().endsWith(".epub")) {
      return Response.status(Status.NOT_FOUND).entity("EPUB file not found.").build();
    }

    // Return the file for download or inline viewing
    return Response.ok(requestedFile)
        // Use 'inline' if you want browsers to try and display it, 'attachment' to force download
        .header("Content-Disposition", "inline; filename=\"" + requestedFile.getName() + "\"")
        .build();
  }

  @POST
  @Path("/convert")
  @Consumes(MediaType.MULTIPART_FORM_DATA)
  @Produces(MediaType.TEXT_HTML) // Change producer to HTML for messages
  public Response convertMarkdownToEpub(
      @FormDataParam("file") InputStream fileInputStream,
      @FormDataParam("file")
          FormDataContentDisposition fileMetaData) { // Removed throws Exception, handle internally

    String uniqueId = UUID.randomUUID().toString();
    String markdownFileName = uniqueId + ".md";
    String todayYYYYMMDD_HHMMSS =
        java.time.LocalDateTime.now()
            .format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
    String epubFileName =
        todayYYYYMMDD_HHMMSS
            + " "
            + fileMetaData.getFileName().replaceAll("\\.md$", "")
            + " "
            + ".epub";
    String markdownFilePath = uploadDirectory + File.separator + markdownFileName;
    String epubFilePath = uploadDirectory + File.separator + epubFileName;

    ProcessBuilder processBuilder = null; // Define outside try for error reporting
    String pandocCommandString = ""; // Define outside try for error reporting

    try {
      // 1. Save uploaded file
      try (InputStream streamToCopy =
          fileInputStream) { // Use a different variable name for clarity
        Files.copy(streamToCopy, Paths.get(markdownFilePath));
      }
      if (!Files.exists(Paths.get(markdownFilePath))) {
        throw new IOException("File copy failed silently: " + markdownFilePath);
      }

      // 2. Prepare Pandoc command
      processBuilder =
          new ProcessBuilder(
              "pandoc",
              "--verbose",
              "-f",
              "markdown",
              "-t",
              "epub",
              "-s",
              "-i",
              Paths.get(markdownFilePath).toAbsolutePath().toString(),
              "-o",
              Paths.get(epubFilePath).toAbsolutePath().toString());
      pandocCommandString = String.join(" ", processBuilder.command());
      System.out.println("Running Command: " + pandocCommandString);

      // 3. Execute Pandoc
      Process process = processBuilder.start();

      // Capture output streams immediately
      String stdOutput = readStream(process.getInputStream());
      String stdError = readStream(process.getErrorStream());

      // 4. Wait for completion and check exit code
      int exitCode = process.waitFor();
      System.out.println("Pandoc Exit Code: " + exitCode);
      System.out.println("Pandoc Stdout:\n" + stdOutput);
      System.out.println("Pandoc Stderr:\n" + stdError);

      if (exitCode != 0) {
        String errorDetails = "Pandoc failed (Exit Code: " + exitCode + "). Stderr: " + stdError;
        // Return error message for HTMX target
        String errorMessageHtml =
            """
        <p class='error-message'>Conversion Failed: %s</p>
        """
                .formatted(StringEscapeUtils.escapeHtml4(errorDetails));
        return Response.status(Status.INTERNAL_SERVER_ERROR).entity(errorMessageHtml).build();
      }

      // 5. Success: Return OK with HX-Trigger
      String successMessageHtml =
          """
          <p class='success-message'>Conversion successful! Book list updated.</p>
          """;
      ;
      return Response.ok(successMessageHtml) // Return success message
          .header("HX-Trigger", "refreshBooksList") // Tell HTMX to trigger the refresh
          .build();

    } catch (IOException | InterruptedException e) {
      Thread.currentThread().interrupt(); // Re-interrupt if InterruptedException
      String errorDetails = "Command: " + pandocCommandString + " | Exception: " + e.getMessage();
      String errorMessageHtml =
          """
        <p class='error-message'>Server error durring conversion! %s</p>
        """
              .formatted(StringEscapeUtils.escapeHtml4(errorDetails));
      return Response.status(Status.INTERNAL_SERVER_ERROR).entity(errorMessageHtml).build();
    } finally {
      // Clean up the temporary markdown file
      try {
        Files.deleteIfExists(Paths.get(markdownFilePath));
      } catch (IOException e) {
        System.err.println(
            "Warning: Failed to clean up temporary markdown file: "
                + markdownFilePath
                + " | "
                + e.getMessage());
      }
      // Do NOT delete the epub file here, as it's needed for the /books list
    }
  }

  // Helper method to read an InputStream into a String
  private String readStream(InputStream inputStream) throws IOException {
    try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
      return reader.lines().collect(Collectors.joining(System.lineSeparator()));
    }
  }
}

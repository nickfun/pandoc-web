package com.example;

import io.dropwizard.views.View;
import org.glassfish.jersey.media.multipart.FormDataContentDisposition;
import org.glassfish.jersey.media.multipart.FormDataParam;

import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.UUID;

@Path("/")
public class MDToEpubResource {
    
    private final String uploadDirectory;
    
    public MDToEpubResource(String uploadDirectory) {
        this.uploadDirectory = uploadDirectory;
        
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
    
    @POST
    @Path("/convert")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @Produces(MediaType.APPLICATION_OCTET_STREAM)
    public Response convertMarkdownToEpub(
            @FormDataParam("file") InputStream fileInputStream,
            @FormDataParam("file") FormDataContentDisposition fileMetaData) throws Exception {
        
        // Generate unique file names to prevent overwrites
        String uniqueId = UUID.randomUUID().toString();
        String markdownFileName = uniqueId + ".md";
        String epubFileName = uniqueId + "-book.epub";
        
        // Save the uploaded file
        String markdownFilePath = uploadDirectory + File.separator + markdownFileName;
        String epubFilePath = uploadDirectory + File.separator + epubFileName;
        
        try {
            try (fileInputStream) {
                Files.copy(fileInputStream, Paths.get(markdownFilePath));
                Thread.sleep(500); // Add a small delay to ensure the file system syncs
                Runtime.getRuntime().exec("sync").waitFor();
                Thread.sleep(500);
            }


            System.out.println("File saved to: " + markdownFilePath);
            // Assert that the file exists after the copy
            if (!Files.exists(Paths.get(markdownFilePath))) {
                System.out.println("Error: no file at " + markdownFilePath);
                throw new IOException("File was not successfully copied to: " + markdownFilePath);
            } else {
                System.out.println("File exists at: " + markdownFilePath);
            }
            
            // Run pandoc command to convert markdown to epub
            ProcessBuilder processBuilder = new ProcessBuilder("pandoc", 
                "--verbose",
                "-f", "markdown", 
                "-t", "epub", 
                "-s", 
                "-i", Paths.get(markdownFilePath).toAbsolutePath().toString(), 
                "-o", Paths.get(epubFilePath).toAbsolutePath().toString());
            String pandocCommand =  String.join(" ", processBuilder.command());
            System.out.println("Running Command: " + pandocCommand);
            Process process = processBuilder.start();

            // Capture standard output
            BufferedReader stdOutput = new BufferedReader(new InputStreamReader(process.getInputStream()));
            StringBuilder output = new StringBuilder();
            String line;
            while ((line = stdOutput.readLine()) != null) {
                output.append(line).append(System.lineSeparator());
            }

            // Capture error output
            BufferedReader stdError = new BufferedReader(new InputStreamReader(process.getErrorStream()));
            StringBuilder errorOutput = new StringBuilder();
            while ((line = stdError.readLine()) != null) {
                errorOutput.append(line).append(System.lineSeparator());
            }

            int exitCode = process.waitFor();

            if (exitCode != 0) {
                System.out.println("Error: " + errorOutput.toString());
                throw new WebApplicationException(
                    "Failed to convert markdown to epub. Command: " + pandocCommand +
                    "\nStdout: " + output.toString() +
                    "\nError Output: " + errorOutput.toString(), 500
                );
            }

            // Optionally log the standard output for debugging
            System.out.println("Command Output: " + output.toString());
            
            // Prepare file for download
            File epubFile = new File(epubFilePath);
            return Response
                    .ok(epubFile)
                    .header("Content-Disposition", "attachment; filename=\"book.epub\"")
                    .build();
            
        } catch (IOException | InterruptedException e) {
            throw new WebApplicationException("Error converting file: " + e.getMessage(), 500);
        } finally {
            /*           
            // Clean up temporary files - optionally keep for debugging
            try {
                System.out.println("Cleaning up temporary files MD...");
                Files.deleteIfExists(Paths.get(markdownFilePath));
                System.out.println("Cleaning up temporary files EPUB...");
                Files.deleteIfExists(Paths.get(epubFilePath));
                System.out.println("Cleaning up temporary files DONE");
                // We don't delete the EPUB immediately as it's being streamed
                // Files.deleteIfExists(Paths.get(epubFilePath));
            } catch (IOException e) {
                // Log but don't fail the request
                System.err.println("Warning: Failed to clean up temporary files: " + e.getMessage());
            }
            */
        }
    }
}
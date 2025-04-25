# Use an official Maven image to build the project
FROM maven:3.9.9-eclipse-temurin-24 AS build

# Set the working directory inside the container
WORKDIR /app

# Copy the Maven project files
COPY pom.xml .
COPY src ./src

# Build the project using Maven
RUN mvn clean package -DskipTests

# Use a lightweight OpenJDK image to run the application
FROM openjdk:24-jdk-slim

# Set the working directory inside the container
WORKDIR /app

RUN apt-get update && apt-get install -y pandoc && rm -rf /var/lib/apt/lists/*

# Copy the built JAR file from the build stage
COPY --from=build /app/target/md-to-epub.jar /app/md-to-epub.jar
COPY config.yml /app/config.yml

RUN mkdir -p /app/_uploads

# Expose the port your Dropwizard application runs on (default is 8080)
EXPOSE 8080

# Set the command to run the JAR file
CMD ["java", "-jar", "/app/md-to-epub.jar", "server", "config.yml"]
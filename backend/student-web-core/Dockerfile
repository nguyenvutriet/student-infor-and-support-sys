# Use an official Maven image to build the Spring Boot application
FROM maven:3.9.9-eclipse-temurin-21 AS build

# Set the working directory
WORKDIR /app

# Install Tesseract OCR and language data
RUN apt-get update && apt-get install -y --no-install-recommends \
    tesseract-ocr \
    tesseract-ocr-vie \
    tesseract-ocr-eng \
    && rm -rf /var/lib/apt/lists/*

# Configure Tesseract
ENV TESSERACT_CMD=tesseract
ENV TESSDATA_PREFIX=/usr/share/tesseract-ocr/5/tessdata

# Copy the pom.xml and install dependencies
COPY maven-settings.xml /usr/share/maven/conf/settings.xml
COPY pom.xml .
RUN mvn dependency:go-offline

#  Copy the source code and build the application
COPY src ./src
RUN mvn package -DskipTests

# Use an official OpenJDK image to run the Spring Boot application
FROM eclipse-temurin:21-jre

# Set the working directory
WORKDIR /app

# Copy the built JAR file from the build stage
COPY --from=build /app/target/student-web-core-0.0.1-SNAPSHOT.jar .

# Expose the application port
EXPOSE 8080

# Set the entry point to run the Spring Boot application
ENTRYPOINT ["java", "-jar", "student-web-core-0.0.1-SNAPSHOT.jar"]
package com.devai.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Safe file operations for the AI assistant.
 *
 * WHY: Centralize file I/O with consistent error handling and validation.
 * Prevents path traversal and ensures files are within project boundaries.
 */
public class FileUtils {

    /**
     * Read file contents safely.
     *
     * @param filePath Path to file
     * @return File contents
     * @throws IOException if file cannot be read
     */
    public static String readFile(Path filePath) throws IOException {
        if (!Files.exists(filePath)) {
            throw new IOException("File not found: " + filePath);
        }
        if (!Files.isRegularFile(filePath)) {
            throw new IOException("Not a regular file: " + filePath);
        }
        if (!Files.isReadable(filePath)) {
            throw new IOException("File not readable: " + filePath);
        }
        return Files.readString(filePath);
    }

    /**
     * Resolve path relative to project root.
     * Supports both absolute and relative paths.
     *
     * @param pathString Path string
     * @param projectRoot Project root directory
     * @return Resolved absolute path
     */
    public static Path resolvePath(String pathString, Path projectRoot) {
        Path path = Paths.get(pathString);
        if (path.isAbsolute()) {
            return path;
        }
        return projectRoot.resolve(path).normalize();
    }

    /**
     * Find all Java files in a directory recursively.
     *
     * @param directory Starting directory
     * @param maxDepth Maximum depth to search
     * @return List of Java file paths
     */
    public static List<Path> findJavaFiles(Path directory, int maxDepth) {
        List<Path> javaFiles = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(directory, maxDepth)) {
            paths.filter(Files::isRegularFile)
                 .filter(p -> p.toString().endsWith(".java"))
                 .forEach(javaFiles::add);
        } catch (IOException e) {
            // Return partial results if directory walk fails
            System.err.println("Warning: Error walking directory: " + e.getMessage());
        }
        return javaFiles;
    }

    /**
     * Check if path is within project boundaries.
     * Prevents path traversal attacks.
     *
     * @param filePath File to check
     * @param projectRoot Project root
     * @return true if path is safe
     */
    public static boolean isWithinProject(Path filePath, Path projectRoot) {
        Path normalizedFile = filePath.normalize().toAbsolutePath();
        Path normalizedRoot = projectRoot.normalize().toAbsolutePath();
        return normalizedFile.startsWith(normalizedRoot);
    }

    /**
     * Get file extension.
     *
     * @param path File path
     * @return Extension without dot, or empty string
     */
    public static String getExtension(Path path) {
        String fileName = path.getFileName().toString();
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex > 0 && dotIndex < fileName.length() - 1) {
            return fileName.substring(dotIndex + 1);
        }
        return "";
    }

    /**
     * Find project root by looking for common markers.
     * Searches upward from current directory.
     *
     * @param startPath Starting path
     * @return Project root or current directory
     */
    public static Path findProjectRoot(Path startPath) {
        Path current = startPath.toAbsolutePath().normalize();

        while (current != null) {
            // Check for common project markers
            if (Files.exists(current.resolve("pom.xml")) ||
                Files.exists(current.resolve("build.gradle")) ||
                Files.exists(current.resolve(".git"))) {
                return current;
            }
            current = current.getParent();
        }

        // Default to starting path if no markers found
        return startPath;
    }
}

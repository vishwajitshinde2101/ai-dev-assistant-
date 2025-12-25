package com.devai.context;

import com.devai.util.FileUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Resolves file paths within the project.
 *
 * WHY: Users can specify files as:
 * - Relative paths: "src/UserService.java"
 * - Absolute paths: "/Users/me/project/src/UserService.java"
 * - Partial names: "UserService.java"
 *
 * This class normalizes all inputs to absolute paths and validates they exist.
 */
public class FileResolver {

    private final Path projectRoot;

    public FileResolver(Path projectRoot) {
        this.projectRoot = projectRoot;
    }

    /**
     * Resolve user input to an actual file path.
     *
     * @param input User-provided path or filename
     * @return Resolved path
     * @throws IOException if file not found
     */
    public Path resolve(String input) throws IOException {
        // Try as-is first (absolute or relative)
        Path candidate = FileUtils.resolvePath(input, projectRoot);
        if (Files.exists(candidate)) {
            return candidate;
        }

        // Try finding by filename in project
        Path found = findByFilename(input);
        if (found != null) {
            return found;
        }

        throw new IOException("File not found: " + input);
    }

    /**
     * Find file by name, searching the project.
     * Useful when user provides just "UserService.java".
     *
     * @param filename Filename to search for
     * @return Found path or null
     */
    private Path findByFilename(String filename) {
        List<Path> javaFiles = FileUtils.findJavaFiles(projectRoot, 10);

        for (Path file : javaFiles) {
            if (file.getFileName().toString().equals(filename)) {
                return file;
            }
        }

        return null;
    }

    /**
     * Validate path is within project boundaries.
     */
    public void validatePath(Path path) throws IOException {
        if (!FileUtils.isWithinProject(path, projectRoot)) {
            throw new IOException("Path is outside project: " + path);
        }
    }

    public Path getProjectRoot() {
        return projectRoot;
    }
}

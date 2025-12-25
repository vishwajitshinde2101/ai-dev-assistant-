package com.devai.context;

import com.devai.util.FileUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Analyzes Java files to find dependencies.
 *
 * WHY: We can't send the entire repository, but we need related context.
 * This class parses Java imports to find directly related files.
 *
 * STRATEGY:
 * 1. Parse import statements from target file
 * 2. Convert imports to file paths (e.g., com.foo.Bar → src/main/java/com/foo/Bar.java)
 * 3. Check if those files exist in the project
 * 4. Return them as candidates for inclusion
 *
 * LIMITATIONS:
 * - Only finds files in the same project (not external JARs)
 * - Simple pattern matching (no full AST parsing for MVP)
 * - Doesn't follow transitive dependencies deeply (by design - token budget!)
 */
public class DependencyAnalyzer {

    private static final Pattern IMPORT_PATTERN =
        Pattern.compile("^import\\s+(?:static\\s+)?([a-zA-Z0-9_.]+)(?:\\.\\*)?;", Pattern.MULTILINE);

    private final Path projectRoot;

    public DependencyAnalyzer(Path projectRoot) {
        this.projectRoot = projectRoot;
    }

    /**
     * Find Java files that the target file imports.
     *
     * @param targetFile File to analyze
     * @return List of dependency file paths
     */
    public List<Path> findDependencies(Path targetFile) throws IOException {
        String content = FileUtils.readFile(targetFile);
        Set<String> imports = extractImports(content);

        List<Path> dependencies = new ArrayList<>();
        for (String importPath : imports) {
            Path depFile = resolveImportToFile(importPath);
            if (depFile != null && Files.exists(depFile) && !depFile.equals(targetFile)) {
                dependencies.add(depFile);
            }
        }

        return dependencies;
    }

    /**
     * Extract import statements from Java code.
     */
    private Set<String> extractImports(String javaCode) {
        Set<String> imports = new HashSet<>();
        Matcher matcher = IMPORT_PATTERN.matcher(javaCode);

        while (matcher.find()) {
            String importPath = matcher.group(1);

            // Skip standard Java library imports (not in our project)
            if (!importPath.startsWith("java.") &&
                !importPath.startsWith("javax.") &&
                !importPath.startsWith("jakarta.")) {
                imports.add(importPath);
            }
        }

        return imports;
    }

    /**
     * Convert Java import path to file path.
     * E.g., com.devai.util.FileUtils → src/main/java/com/devai/util/FileUtils.java
     */
    private Path resolveImportToFile(String importPath) {
        String relativePath = importPath.replace('.', '/') + ".java";

        // Try common Maven/Gradle source directories
        String[] sourceDirs = {
            "src/main/java/",
            "src/test/java/",
            "src/",
            ""
        };

        for (String sourceDir : sourceDirs) {
            Path candidate = projectRoot.resolve(sourceDir + relativePath);
            if (Files.exists(candidate)) {
                return candidate;
            }
        }

        return null;  // Not found in project
    }

    /**
     * Get package name from Java file.
     */
    public static String extractPackageName(String javaCode) {
        Pattern packagePattern = Pattern.compile("^package\\s+([a-zA-Z0-9_.]+);", Pattern.MULTILINE);
        Matcher matcher = packagePattern.matcher(javaCode);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "";
    }
}

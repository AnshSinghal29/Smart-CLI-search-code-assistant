package com.smartcli;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

/**
 * FileLoader — Reads and validates local source code files.
 *
 * Validates that the file exists, is a recognized source file type,
 * and does not exceed the safe size threshold for LLM context windows.
 */
public class FileLoader {

    /** Maximum file size in bytes (~50 KB). */
    private static final long MAX_FILE_SIZE = 50 * 1024;

    /** Recognized source-code file extensions. */
    private static final Set<String> SUPPORTED_EXTENSIONS = Set.of(
        ".java", ".py", ".js", ".ts", ".jsx", ".tsx",
        ".cpp", ".c", ".h", ".hpp", ".cs",
        ".go", ".rs", ".rb", ".php", ".swift",
        ".kt", ".scala", ".sql", ".sh", ".bat",
        ".html", ".css", ".xml", ".json", ".yaml", ".yml",
        ".md", ".txt"
    );

    /**
     * Loads the contents of a source file from disk.
     *
     * @param filePath the path to the file (relative or absolute)
     * @return the full file content as a String
     * @throws FileLoadException if the file is missing, unreadable, too large,
     *                           or has an unsupported extension
     */
    public static String load(String filePath) throws FileLoadException {
        Path path = Path.of(filePath).toAbsolutePath().normalize();

        // 1. Check existence
        if (!Files.exists(path)) {
            throw new FileLoadException("File not found: " + path);
        }

        // 2. Check it's a regular file (not a directory)
        if (!Files.isRegularFile(path)) {
            throw new FileLoadException("Not a regular file: " + path);
        }

        // 3. Check readability
        if (!Files.isReadable(path)) {
            throw new FileLoadException("File is not readable: " + path);
        }

        // 4. Check file extension
        String fileName = path.getFileName().toString();
        String extension = getExtension(fileName);
        if (!SUPPORTED_EXTENSIONS.contains(extension.toLowerCase())) {
            throw new FileLoadException(
                "Unsupported file type: '" + extension + "'. " +
                "Supported: " + SUPPORTED_EXTENSIONS
            );
        }

        // 5. Check file size
        try {
            long size = Files.size(path);
            if (size > MAX_FILE_SIZE) {
                throw new FileLoadException(String.format(
                    "File too large: %.1f KB (max %.0f KB). " +
                    "Consider splitting the file or trimming unused code.",
                    size / 1024.0, MAX_FILE_SIZE / 1024.0
                ));
            }
        } catch (java.io.IOException e) {
            throw new FileLoadException("Could not determine file size: " + e.getMessage());
        }

        // 6. Read and return file content
        try {
            return Files.readString(path);
        } catch (java.io.IOException e) {
            throw new FileLoadException("Error reading file: " + e.getMessage());
        }
    }

    /**
     * Extracts the file extension (e.g., ".java") from a filename.
     */
    private static String getExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0) {
            return "";
        }
        return fileName.substring(dotIndex);
    }

    // ── Custom Exception ───────────────────────────────────────────────

    /**
     * Exception thrown when a file cannot be loaded or validated.
     */
    public static class FileLoadException extends Exception {
        public FileLoadException(String message) {
            super(message);
        }
    }
}

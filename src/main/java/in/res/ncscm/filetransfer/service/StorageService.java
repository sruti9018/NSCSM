package in.res.ncscm.filetransfer.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Central access point for the local file storage used by file transfers.
 * Keeping the upload directory in one place ensures uploads, downloads and
 * expiry cleanup always operate on the same location.
 */
@Service
public class StorageService {

    public static final String DEFAULT_UPLOAD_DIR = "C:/uploads/";

    private final Path uploadDirectory;

    public StorageService(@Value("${filetransfer.storage.upload-dir:C:/uploads/}") String uploadDir) {
        this.uploadDirectory = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public Path getUploadDirectory() {
        return uploadDirectory;
    }

    /**
     * Resolves a stored file name against the upload directory. Only a plain
     * file name is accepted, so callers cannot escape the storage directory
     * with path traversal sequences.
     */
    public Path resolveStoredFile(String storedName) {
        if (storedName == null || storedName.trim().isEmpty()) {
            throw new IllegalArgumentException("Stored file name is empty");
        }

        Path fileName = Paths.get(storedName.trim()).getFileName();
        if (fileName == null || fileName.toString().isEmpty()) {
            throw new IllegalArgumentException("Invalid stored file name: " + storedName);
        }

        Path resolved = uploadDirectory.resolve(fileName).normalize();
        if (!resolved.startsWith(uploadDirectory)) {
            throw new IllegalArgumentException("Stored file resolves outside the upload directory: " + storedName);
        }
        return resolved;
    }

    /**
     * Deletes a stored file if it exists.
     *
     * @return {@code true} when a file was actually deleted, {@code false}
     *         when the file was already absent.
     */
    public boolean deleteStoredFile(String storedName) throws IOException {
        return Files.deleteIfExists(resolveStoredFile(storedName));
    }
}

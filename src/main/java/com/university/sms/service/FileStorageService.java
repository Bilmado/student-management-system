package com.university.sms.service;

import com.university.sms.config.AppProperties;
import com.university.sms.exception.BadRequestException;
import com.university.sms.exception.ResourceNotFoundException;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

/** Saves uploaded files on disk under app.upload-dir with a random name. */
@Service
public class FileStorageService {

    static final Set<String> ALLOWED = Set.of("pdf", "doc", "docx", "txt", "zip", "png", "jpg", "jpeg", "ppt",
            "pptx", "xls", "xlsx", "java", "py", "md");

    private final Path root;

    public FileStorageService(AppProperties props) {
        this.root = Paths.get(props.getUploadDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create upload folder " + root, e);
        }
    }

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BadRequestException("Please choose a non-empty file to upload");
        String original = StringUtils.cleanPath(file.getOriginalFilename() == null ? "file" : file.getOriginalFilename());
        String ext = StringUtils.getFilenameExtension(original);
        if (ext == null || !ALLOWED.contains(ext.toLowerCase())) {
            throw new BadRequestException("File type not allowed. Allowed: " + String.join(", ", ALLOWED.stream().sorted().toList()));
        }
        String stored = UUID.randomUUID() + "." + ext.toLowerCase();
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, root.resolve(stored), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save file", e);
        }
        return stored;
    }

    public Resource load(String storedName) {
        try {
            Path p = root.resolve(storedName).normalize();
            if (!p.startsWith(root) || !Files.exists(p)) throw new ResourceNotFoundException("File not found");
            return new UrlResource(p.toUri());
        } catch (MalformedURLException e) {
            throw new ResourceNotFoundException("File not found");
        }
    }

    public void delete(String storedName) {
        try {
            Path p = root.resolve(storedName).normalize();
            if (p.startsWith(root)) Files.deleteIfExists(p);
        } catch (IOException ignored) {
            // a missing file is not a problem when deleting
        }
    }
}

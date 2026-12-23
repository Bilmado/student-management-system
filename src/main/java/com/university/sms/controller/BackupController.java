package com.university.sms.controller;

import com.university.sms.dto.BackupInfo;
import com.university.sms.dto.MessageResponse;
import com.university.sms.service.BackupService;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/admin/backups")
@PreAuthorize("hasRole('ADMIN')")
public class BackupController {

    private final BackupService backupService;

    public BackupController(BackupService backupService) {
        this.backupService = backupService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BackupInfo create() {
        return backupService.createBackup();
    }

    @GetMapping
    public List<BackupInfo> list() {
        return backupService.list();
    }

    @GetMapping("/{name}")
    public ResponseEntity<Resource> download(@PathVariable String name) {
        return ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(name).build().toString())
                .body(backupService.download(name));
    }

    @DeleteMapping("/{name}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String name) {
        backupService.delete(name);
    }

    /** Replaces ALL current data with the backup's data. */
    @PostMapping("/{name}/restore")
    public MessageResponse restore(@PathVariable String name) {
        backupService.restore(name);
        return new MessageResponse("Database restored from " + name + ". Log in again if your account changed.");
    }

    @PostMapping(value = "/restore-upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BackupInfo restoreUpload(@RequestParam("file") MultipartFile file) {
        return backupService.restoreFromUpload(file);
    }
}

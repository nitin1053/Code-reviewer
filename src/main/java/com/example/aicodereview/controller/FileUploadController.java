package com.example.aicodereview.controller;


import com.example.aicodereview.domain.FileMeta;
import com.example.aicodereview.repository.FileMetaRepository;
import com.example.aicodereview.service.FileStorageService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/files")
public class FileUploadController {
    private static final Logger logger = LoggerFactory.getLogger(FileUploadController.class);

    private final FileStorageService storage;
    private final FileMetaRepository repo;

    public FileUploadController(FileStorageService storage,FileMetaRepository repo){
        this.storage=storage;
        this.repo=repo;
    }


    @PostMapping("/upload")
    public ResponseEntity<FileMeta> uploadFile(@RequestParam("file") MultipartFile file,
                                               @RequestParam(value = "uploadedBy", required = false) String uploadedBy) {
        if (file == null || file.isEmpty()) {
            logger.warn("Upload attempt with empty file from={}", uploadedBy);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File must not be empty");
        }

        try {
            FileMeta meta = storage.store(file, uploadedBy == null ? "anonymous" : uploadedBy);
            logger.info("Stored file id={} originalName={} by={}", meta.getId(), meta.getOriginalFilename(), meta.getUploadedBy());
            return ResponseEntity.ok(meta);
        } catch (ResponseStatusException rse) {
            // rethrow so it can be handled by framework / global handler
            throw rse;
        } catch (Exception e) {
            logger.error("Failed to store file: {}", e.getMessage(), e);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store file");
        }
    }


    @GetMapping
    public List<FileMeta> listFiles(){
        logger.info("Listing all files (count may be large)");
        return repo.findAll();
    }
}

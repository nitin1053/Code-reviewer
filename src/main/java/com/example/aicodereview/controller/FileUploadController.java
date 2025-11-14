package com.example.aicodereview.controller;


import com.example.aicodereview.domain.FileMeta;
import com.example.aicodereview.repository.FileMetaRepository;
import com.example.aicodereview.service.FileStorageService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/files")
public class FileUploadController {
    private final FileStorageService storage;
    private final FileMetaRepository repo;

    public FileUploadController(FileStorageService storage,FileMetaRepository repo){
        this.storage=storage;
        this.repo=repo;
    }


    @PostMapping("/upload")
    public ResponseEntity<FileMeta> uploadFile(@RequestParam("file") MultipartFile file,
                                               @RequestParam(value = "uploadedBy", required = false) String uploadedBy) {
        try {
            FileMeta meta = storage.store(file, uploadedBy == null ? "anonymous" : uploadedBy);
            return ResponseEntity.ok(meta);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(null);
        }
    }


    @GetMapping
    public List<FileMeta> listFiles(){
        return repo.findAll();
    }
}

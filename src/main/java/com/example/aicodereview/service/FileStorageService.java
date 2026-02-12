package com.example.aicodereview.service;


import com.example.aicodereview.domain.FileMeta;
import com.example.aicodereview.repository.FileMetaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.UUID;

@Service
public class FileStorageService {
    private static final Logger logger = LoggerFactory.getLogger(FileStorageService.class);

    private final Path storageLocation;
    private final FileMetaRepository repo;


    public FileStorageService(@Value("${app.storage.location}")String  storageLocation,FileMetaRepository repo){
        this.storageLocation= Paths.get(storageLocation).toAbsolutePath().normalize();
        this.repo=repo;
        try{
            Files.createDirectories(this.storageLocation);
            logger.info("Using storage location={}", this.storageLocation);
        }catch (IOException e){
            logger.error("Could not create upload folder {}: {}", this.storageLocation, e.getMessage(), e);
            throw new RuntimeException("Could not create upload folder: " + this.storageLocation, e);
        }
    }

    public FileMeta store(MultipartFile file,String uploadedBy) throws Exception{
        String original=Paths.get(file.getOriginalFilename()).getFileName().toString();
        String storedFilename= UUID.randomUUID().toString() + "-"+original;
        Path target =this.storageLocation.resolve(storedFilename);

        logger.debug("Writing uploaded file to {} (size={})", target, file.getSize());

        Files.copy(file.getInputStream(),target, StandardCopyOption.REPLACE_EXISTING);

        FileMeta meta=FileMeta.builder()
                .originalFilename(original)
                .storedFilename(storedFilename)
                .contentType(file.getContentType())
                .size(file.getSize())
                .storagePath(target.toString())
                .uploadedBy(uploadedBy)
                .uploadedAt(Instant.now())
                .build();

        logger.info("Persisting metadata for file storedFilename={}", storedFilename);
        return repo.save(meta);
    }

    public Path loadPath(String storedFilename){
        return storageLocation.resolve(storedFilename).normalize();
    }


}

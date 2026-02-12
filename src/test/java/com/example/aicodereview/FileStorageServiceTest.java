package com.example.aicodereview;

import com.example.aicodereview.domain.FileMeta;
import com.example.aicodereview.repository.FileMetaRepository;
import com.example.aicodereview.service.FileStorageService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class FileStorageServiceTest {

    @Test
    public void store_savesFileAndMetadata() throws Exception {
        Path tempDir = Files.createTempDirectory("filestorage-test");
        try {
            FileMetaRepository repo = mock(FileMetaRepository.class);
            when(repo.save(any(FileMeta.class))).thenAnswer(i -> i.getArgument(0));

            FileStorageService svc = new FileStorageService(tempDir.toString(), repo);

            byte[] content = "hello world".getBytes();
            MockMultipartFile multipart = new MockMultipartFile("file", "hello.txt", "text/plain", content);

            FileMeta meta = svc.store(multipart, "tester");

            assertNotNull(meta);
            assertEquals("hello.txt", meta.getOriginalFilename());
            assertEquals("tester", meta.getUploadedBy());
            assertTrue(Files.exists(Path.of(meta.getStoragePath())));

            // verify repo.save called
            verify(repo, times(1)).save(any(FileMeta.class));

        } finally {
            try { Files.walk(tempDir).map(Path::toFile).forEach(f -> f.delete()); } catch (IOException ignored) {}
        }
    }
}


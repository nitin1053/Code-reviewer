package com.example.aicodereview.repository;

import com.example.aicodereview.domain.FileMeta;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FileMetaRepository  extends JpaRepository<FileMeta,Long> {
}

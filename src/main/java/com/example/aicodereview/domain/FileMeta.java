package com.example.aicodereview.domain;


import jakarta.persistence.*;
import lombok.*;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Entity
@Table(name = "fle_meta")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileMeta {


    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private long id;

    private String originalFilename;

    private String storedFilename;

    private String contentType;

    private Long size;


    private String storagePath;

    private String uploadedBy;
    private Instant uploadedAt;



}

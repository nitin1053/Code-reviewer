package com.example.aicodereview.domain;


import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Entity
@Table(name = "file_meta")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileMeta {


    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private long id;

    @NotBlank
    private String originalFilename;

    @NotBlank
    private String storedFilename;

    private String contentType;

    @NotNull
    private Long size;


    private String storagePath;

    private String uploadedBy;
    private Instant uploadedAt;


}

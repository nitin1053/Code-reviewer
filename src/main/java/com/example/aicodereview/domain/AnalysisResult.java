package com.example.aicodereview.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "file_analysis")
public class AnalysisResult {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long fileMetaId;
    private String analysisJson; // store raw JSON or text
    private Instant createdAt = Instant.now();
    // getters/setters...
}

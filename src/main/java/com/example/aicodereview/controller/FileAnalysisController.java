package com.example.aicodereview.controller;

import com.example.aicodereview.service.GroqAnalysisService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/analysis")
public class FileAnalysisController {

    private final GroqAnalysisService analysisService;

    public FileAnalysisController(GroqAnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @PostMapping("/file/{fileId}")
    public ResponseEntity<?> analyzeFile(@PathVariable("fileId") Long fileId) {
        try {
            String result = analysisService.analyzeFile(fileId);
            // Return raw model output for now (we don't attempt to parse/merge JSON across chunks yet)
            return ResponseEntity.ok(Map.of("fileId", fileId, "analysis", result));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }
}

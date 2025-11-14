package com.example.aicodereview.service;

import com.example.aicodereview.domain.FileMeta;
import com.example.aicodereview.repository.FileMetaRepository;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

@Service
public class GroqAnalysisService {

    private final FileMetaRepository fileMetaRepository;
    private final GroqClientService groqClientService;

    public GroqAnalysisService(FileMetaRepository fileMetaRepository, GroqClientService groqClientService) {
        this.fileMetaRepository = fileMetaRepository;
        this.groqClientService = groqClientService;
    }

    /**
     * Analyze the stored file (by FileMeta id) and return Groq output.
     */
    public String analyzeFile(Long fileMetaId) throws IOException {
        FileMeta meta = fileMetaRepository.findById(fileMetaId)
                .orElseThrow(() -> new IllegalArgumentException("FileMeta not found: " + fileMetaId));

        Path p = Path.of(meta.getStoragePath());
        if (!Files.exists(p)) throw new IllegalStateException("Stored file not found: " + p);

        // If it's a zip or binary, you might want to unzip / parse — for now we'll try to read as text.
        String text = Files.readString(p);

        // Build system prompt + user message. We instruct the model to return JSON for structured parsing.
        String system = "You are an expert senior software engineer and code reviewer. " +
                "Given code contents, provide: 1) a short summary, 2) a list of issues (type: bug/perf/security/style), " +
                "3) suggestions with example fixes or code snippets where possible, and 4) a severity (LOW/MEDIUM/HIGH) for each suggestion. " +
                "Output the result as JSON with keys: summary, issues (array). " +
                "Each issue should have: title, description, severity, file (if known), lineHint (if known), suggestion. " +
                "Keep responses concise and JSON-parseable.";

        // If file is very large, chunk by lines and send first chunk. (A simple approach.)
        int maxLinesPerChunk = 4000; // tune this (lines, not tokens)
        List<String> chunks = chunkTextByLines(text, maxLinesPerChunk);

        StringBuilder finalResult = new StringBuilder();
        for (int i = 0; i < chunks.size(); i++) {
            String chunk = chunks.get(i);
            String userMessage = "Analyze the following code (chunk " + (i+1) + "/" + chunks.size() + "):\n\n" + chunk;

            // Build messages list compatible with Groq/OpenAI
            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(Map.of("role", "system", "content", system));
            messages.add(Map.of("role", "user", "content", userMessage));

            // ask Groq; allow a bit more tokens if needed
            String modelOutput = groqClientService.chatCompletion(system, messages, 1500, 0.0);

            finalResult.append(modelOutput).append("\n\n--- chunk-end ---\n\n");
            // For now we append chunk outputs — later we can merge and parse as structured JSON combining issues.
        }

        return finalResult.toString();
    }

    private List<String> chunkTextByLines(String text, int maxLinesPerChunk) {
        String[] lines = text.split("\\R");
        List<String> chunks = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        int count = 0;
        for (String line : lines) {
            cur.append(line).append("\n");
            count++;
            if (count >= maxLinesPerChunk) {
                chunks.add(cur.toString());
                cur = new StringBuilder();
                count = 0;
            }
        }
        if (cur.length() > 0) chunks.add(cur.toString());
        return chunks;
    }
}

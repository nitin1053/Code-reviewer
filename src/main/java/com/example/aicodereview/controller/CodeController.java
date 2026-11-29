package com.example.aicodereview.controller;

import com.example.aicodereview.domain.ReviewRequest;
import com.example.aicodereview.domain.ReviewResponse;
import com.example.aicodereview.service.GroqReviewService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/code")
public class CodeController {
    private final GroqReviewService reviewService;

    public CodeController(GroqReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping("/review")
    public ReviewResponse review(@Valid @RequestBody ReviewRequest request) {
        return reviewService.review(request);
    }
}

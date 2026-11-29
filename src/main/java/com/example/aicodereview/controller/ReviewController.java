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
@RequestMapping("/api/reviews")
public class ReviewController {
    private final GroqReviewService reviewService;

    public ReviewController(GroqReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping
    public ReviewResponse review(@Valid @RequestBody ReviewRequest request) {
        return reviewService.review(request);
    }
}

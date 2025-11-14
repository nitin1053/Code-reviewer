//package com.example.aicodereview.controller;
//
//import com.example.aicodereview.service.GroqAiService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.web.bind.annotation.*;
//
//@RestController
//@RequestMapping("/api/code")
//public class CodeController {
//
//    @Autowired
//    private GroqAiService groqAiService;
//
//    @PostMapping("/review")
//    public String reviewCode(@RequestBody String code) {
//        return groqAiService.analyzeCode(code);
//    }
//}

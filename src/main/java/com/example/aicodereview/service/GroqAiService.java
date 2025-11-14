//package com.example.aicodereview.service;
//
//import org.springframework.ai.chat.model.ChatModel;
//import org.springframework.stereotype.Service;
//import org.springframework.beans.factory.annotation.Autowired;
//
//@Service
//public class GroqAiService {
//
//    @Autowired
//    private ChatModel chatModel;
//
//    public String analyzeCode(String codeSnippet) {
//        String prompt = """
//                You are an AI Code Reviewer.
//                Analyze the following code for:
//                - Accessibility issues
//                - Performance problems
//                - SEO issues (if applicable)
//                - Security vulnerabilities
//                - Maintainability
//                - Redundant code
//                - Improvements
//
//                Code:
//                """ + codeSnippet;
//
//        // NEW: ChatModel supports simple string call (Spring AI 1.x)
//        return chatModel.call(prompt);
//    }
//}

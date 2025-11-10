package com.example.jiraapi.controller;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.example.jiraapi.service.JiraService;

@RestController
@RequestMapping("/api/jira")
@RequiredArgsConstructor
public class JiraController {

	@Autowired
    private JiraService jiraService;

    @PostMapping("/attach")
    public ResponseEntity<String> attachFilesToIssue(
            @RequestParam String issueKey,
            @RequestParam("files") MultipartFile[] files) {
        String result = jiraService.attachFiles(issueKey, files);
        return ResponseEntity.ok(result);
    }
    
    @PostMapping("/attachByName")
    public ResponseEntity<String> attachFilesByName(@RequestParam("files") MultipartFile[] files) {
        String result = jiraService.attachFilesBasedOnName(files);
        return ResponseEntity.ok(result);
    }
    
    @PostMapping("/attachBase64")
    public ResponseEntity<String> attachFilesFromBase64(@RequestBody FileUploadRequest request) {
        String result = jiraService.attachFilesFromBase64(request);
        return ResponseEntity.ok(result);
    }


}

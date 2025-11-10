package com.example.jiraapi.service;

import lombok.RequiredArgsConstructor;
import org.apache.hc.client5.http.classic.methods.HttpPost;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
//import org.apache.hc.client5.http.classic.methods.CloseableHttpResponse;
//import org.apache.hc.client5.http.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.entity.mime.MultipartEntityBuilder;
import org.apache.hc.core5.http.io.entity.EntityUtils;
//import org.apache.hc.core5.http.io.entity.HttpEntity;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.HttpHeaders;
import org.apache.hc.core5.http.ParseException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.jiraapi.dto.FileUploadRequest;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class JiraService {

    @Value("${jira.url}")
    private String jiraUrl;

    @Value("${jira.username}")
    private String jiraUsername;

    @Value("${jira.api.token}")
    private String jiraToken;
    
    private static final Pattern ISSUE_KEY_PATTERN = Pattern.compile("([A-Z]+-\\d+)");

    public String attachFilesBasedOnName(MultipartFile[] files) {
        Map<String, List<MultipartFile>> issueFileMap = new HashMap<>();

        // 1️⃣ Group files by JIRA issue key from filename
        for (MultipartFile file : files) {
            Matcher matcher = ISSUE_KEY_PATTERN.matcher(file.getOriginalFilename());
            if (matcher.find()) {
                String issueKey = matcher.group(1);
                issueFileMap.computeIfAbsent(issueKey, k -> new ArrayList<>()).add(file);
            }
        }

        if (issueFileMap.isEmpty()) {
            return "No valid JIRA issue keys found in file names!";
        }

        // 2️⃣ Upload files for each issue
        StringBuilder result = new StringBuilder();
        issueFileMap.forEach((issueKey, fileList) -> {
            try {
                String response = uploadToJira(issueKey, fileList);
                result.append("Uploaded to ").append(issueKey).append(":\n").append(response).append("\n\n");
            } catch (Exception e) {
                result.append("Failed for ").append(issueKey).append(": ").append(e.getMessage()).append("\n");
            }
        });

        return result.toString();
    }
    
    private String uploadToJira(String issueKey, List<MultipartFile> files) throws IOException, ParseException {
        String uploadUrl = jiraUrl + "/rest/api/3/issue/" + issueKey + "/attachments";
        String auth = jiraUsername + ":" + jiraToken;
        String encoding = Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));

        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            HttpPost uploadRequest = new HttpPost(uploadUrl);
            uploadRequest.setHeader(HttpHeaders.AUTHORIZATION, "Basic " + encoding);
            uploadRequest.setHeader("X-Atlassian-Token", "no-check");

            MultipartEntityBuilder builder = MultipartEntityBuilder.create();

            for (MultipartFile multipartFile : files) {
                File file = convertToFile(multipartFile);
                builder.addBinaryBody("file", file, ContentType.DEFAULT_BINARY, file.getName());
            }

            HttpEntity multipart = builder.build();
            uploadRequest.setEntity(multipart);

            try (CloseableHttpResponse response = httpClient.execute(uploadRequest)) {
                return "Code: " + response.getCode() + ", Response: " + EntityUtils.toString(response.getEntity());
            }
        }
    }

    public String attachFiles(String issueKey, MultipartFile[] files) {
        String uploadUrl = jiraUrl + "/rest/api/3/issue/" + issueKey + "/attachments";
        String auth = jiraUsername + ":" + jiraToken;
        String encoding = Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));

        try (org.apache.hc.client5.http.impl.classic.CloseableHttpClient httpClient = HttpClients.createDefault()) {
            HttpPost uploadRequest = new HttpPost(uploadUrl);
            uploadRequest.setHeader(HttpHeaders.AUTHORIZATION, "Basic " + encoding);
            uploadRequest.setHeader("X-Atlassian-Token", "no-check");

            MultipartEntityBuilder builder = MultipartEntityBuilder.create();

            for (MultipartFile multipartFile : files) {
                File file = convertToFile(multipartFile);
                builder.addBinaryBody("file", file, ContentType.DEFAULT_BINARY, file.getName());
            }

            org.apache.hc.core5.http.HttpEntity multipart = builder.build();
            uploadRequest.setEntity(multipart);

            try (org.apache.hc.client5.http.impl.classic.CloseableHttpResponse response = httpClient.execute(uploadRequest)) {
                String responseString = EntityUtils.toString(response.getEntity());
                return "Response Code: " + response.getCode() + "\nResponse: " + responseString;
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to attach files: " + e.getMessage(), e);
        }
    }

    private File convertToFile(MultipartFile multipartFile) throws IOException {
        File convFile = File.createTempFile("upload-", "-" + multipartFile.getOriginalFilename());
        try (FileOutputStream fos = new FileOutputStream(convFile)) {
            fos.write(multipartFile.getBytes());
        }
        return convFile;
    }
    
    public String attachFilesFromBase64(FileUploadRequest request) {
        StringBuilder result = new StringBuilder();
        for (FileUploadRequest.FileItem fileItem : request.getFiles()) {
            try {
                byte[] decodedBytes = Base64.getDecoder().decode(fileItem.getFileContent());
                File tempFile = File.createTempFile("upload-", "-" + fileItem.getFileName());
                Files.write(tempFile.toPath(), decodedBytes);
                String response = uploadToJira(fileItem.getIssueKey(), List.of(tempFile));
                result.append("Uploaded to ").append(fileItem.getIssueKey()).append(": ").append(response).append("\n");
            } catch (Exception e) {
                result.append("Failed for ").append(fileItem.getIssueKey()).append(": ").append(e.getMessage()).append("\n");
            }
        }
        return result.toString();
    }

}

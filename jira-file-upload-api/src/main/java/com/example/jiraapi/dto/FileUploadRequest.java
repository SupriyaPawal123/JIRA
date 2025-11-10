package com.example.jiraapi.dto;

import lombok.Data;
import java.util.List;

@Data
public class FileUploadRequest {
    private List<FileItem> files;

    @Data
    public static class FileItem {
        private String issueKey;
        private String fileName;
        private String fileContent; // base64 content
		public String getIssueKey() {
			return issueKey;
		}
		public void setIssueKey(String issueKey) {
			this.issueKey = issueKey;
		}
		public String getFileName() {
			return fileName;
		}
		public void setFileName(String fileName) {
			this.fileName = fileName;
		}
		public String getFileContent() {
			return fileContent;
		}
		public void setFileContent(String fileContent) {
			this.fileContent = fileContent;
		}
		@Override
		public String toString() {
			return "FileItem [issueKey=" + issueKey + ", fileName=" + fileName + ", fileContent=" + fileContent + "]";
		}
        
        
    }
}

package org.jeecg.ai.drama.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 文件访问控制器 — 让上传的分镜图片可以通过 URL 访问
 */
@RestController
public class FileAccessController {

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    @GetMapping("/api/files/{dramaId}/{filename}")
    public ResponseEntity<Resource> getFile(@PathVariable String dramaId, @PathVariable String filename) {
        try {
            Path filePath = Paths.get(uploadDir, dramaId, filename).normalize();
            FileSystemResource resource = new FileSystemResource(filePath.toFile());

            if (!resource.exists()) {
                return ResponseEntity.notFound().build();
            }

            String contentType = "image/jpeg";
            if (filename.toLowerCase().endsWith(".png")) contentType = "image/png";
            else if (filename.toLowerCase().endsWith(".gif")) contentType = "image/gif";
            else if (filename.toLowerCase().endsWith(".webp")) contentType = "image/webp";

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .body(resource);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
}

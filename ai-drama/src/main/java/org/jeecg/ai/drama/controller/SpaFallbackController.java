package org.jeecg.ai.drama.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileUrlResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.io.File;

/**
 * SPA 路由回退 - 将非 API 请求转发到 index.html
 */
@RestController
public class SpaFallbackController {

    /** 前端静态文件目录（默认与 jar 同级的目录） */
    @Value("${app.static-dir:}")
    private String staticDir;

    @GetMapping("/**")
    public ResponseEntity<Resource> fallback(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (path.startsWith("/api/") || path.startsWith("/h2-console")) {
            return ResponseEntity.notFound().build();
        }

        // 确定前端文件根目录
        String baseDir = staticDir;
        if (baseDir.isEmpty()) {
            // 默认：先从当前目录找，再从上一级找
            String userDir = System.getProperty("user.dir");
            File dir = new File(userDir);
            if (new File(dir, "index.html").exists()) {
                baseDir = dir.getAbsolutePath();
            } else {
                baseDir = dir.getParentFile() != null ? dir.getParentFile().getAbsolutePath() : dir.getAbsolutePath();
            }
        }

        // 尝试请求的具体文件
        if (!path.equals("/") && !path.isEmpty()) {
            File staticFile = new File(baseDir, path);
            if (staticFile.exists() && !staticFile.isDirectory()) {
                try {
                    Resource resource = new FileUrlResource(staticFile.getAbsolutePath());
                    return ResponseEntity.ok()
                            .contentType(MediaType.parseMediaType(getContentType(path)))
                            .body(resource);
                } catch (Exception ignored) {}
            }
        }

        // 所有非 API 路由返回 index.html（SPA 支持）
        File indexFile = new File(baseDir, "index.html");
        if (indexFile.exists()) {
            try {
                Resource resource = new FileUrlResource(indexFile.getAbsolutePath());
                return ResponseEntity.ok()
                        .contentType(MediaType.TEXT_HTML)
                        .body(resource);
            } catch (Exception ignored) {}
        }

        return ResponseEntity.notFound().build();
    }

    private String getContentType(String path) {
        if (path.endsWith(".html")) return "text/html;charset=UTF-8";
        if (path.endsWith(".css")) return "text/css;charset=UTF-8";
        if (path.endsWith(".js")) return "application/javascript;charset=UTF-8";
        if (path.endsWith(".png")) return "image/png";
        if (path.endsWith(".jpg") || path.endsWith(".jpeg")) return "image/jpeg";
        if (path.endsWith(".svg")) return "image/svg+xml";
        if (path.endsWith(".ico")) return "image/x-icon";
        if (path.endsWith(".json")) return "application/json";
        return "text/plain;charset=UTF-8";
    }
}

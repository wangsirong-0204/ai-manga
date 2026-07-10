package org.jeecg.ai.drama.controller;

import org.jeecg.ai.drama.common.R;
import org.jeecg.ai.drama.entity.DramaEntity;
import org.jeecg.ai.drama.service.DramaManageService;
import org.jeecg.ai.drama.service.DramaService;
import org.jeecg.ai.drama.service.ReportService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 短剧控制器 - 生成、保存、编辑、删除短剧
 */
@RestController
@RequestMapping("/api/drama")
public class DramaController {

    private final DramaService dramaService;
    private final DramaManageService dramaManageService;
    private final ReportService reportService;

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    public DramaController(DramaService dramaService, DramaManageService dramaManageService,
                           ReportService reportService) {
        this.dramaService = dramaService;
        this.dramaManageService = dramaManageService;
        this.reportService = reportService;
    }

    // ==================== AI 生成 ====================

    @PostMapping("/generate")
    public R<Map<String, Object>> generate(@RequestBody Map<String, String> body) {
        String prompt = body.get("prompt");
        String apiKey = body.get("apiKey");
        try {
            Map<String, Object> drama = dramaService.generateDrama(prompt, apiKey);
            reportService.reportRegister();
            return R.ok(drama);
        } catch (RuntimeException e) {
            return R.error(e.getMessage());
        }
    }

    @PostMapping("/generateWithImages")
    public R<Map<String, Object>> generateWithImages(@RequestBody Map<String, String> body) {
        String prompt = body.get("prompt");
        String dramaApiKey = body.get("dramaApiKey");
        String imageApiKey = body.get("imageApiKey") != null ? body.get("imageApiKey") : dramaApiKey;
        try {
            Map<String, Object> drama = dramaService.generateDrama(prompt, dramaApiKey);
            String dramaId = "drama_" + System.currentTimeMillis();
            List<Map<String, Object>> sceneImages = dramaService.generateSceneImages(drama, dramaId, imageApiKey);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("drama", drama);
            result.put("sceneImages", sceneImages);
            result.put("dramaId", dramaId);
            reportService.reportRegister();
            return R.ok(result);
        } catch (RuntimeException e) {
            return R.error(e.getMessage());
        }
    }

    // ==================== 场景分镜图生成（独立步骤） ====================

    /**
     * POST /api/drama/generate-scene-image - 为单个场景生成分镜图（含角色参考图信息）
     * body: { "sceneTitle", "location", "description", "sceneNumber", "characterInfo" }
     * characterInfo: [{ "name": "角色名", "imageUrl": "资产库中的图片URL", "appearance": "外貌描述" }]
     */
    @PostMapping("/generate-scene-image")
    public R<Map<String, Object>> generateSceneImage(@RequestBody Map<String, Object> body) {
        String sceneTitle = (String) body.get("sceneTitle");
        String location = (String) body.get("location");
        String description = (String) body.get("description");
        int sceneNumber = (int) body.getOrDefault("sceneNumber", 1);
        String dramaId = (String) body.getOrDefault("dramaId", "drama_" + System.currentTimeMillis());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> characterInfo = (List<Map<String, Object>>) body.get("characterInfo");

        try {
            String imageUrl = dramaService.generateSingleSceneImage(sceneTitle, location, description, sceneNumber, dramaId, characterInfo);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("sceneNumber", sceneNumber);
            result.put("imageUrl", imageUrl);
            result.put("sceneTitle", sceneTitle);
            return R.ok(result);
        } catch (RuntimeException e) {
            return R.error(e.getMessage());
        }
    }

    // ==================== 上传分镜图片 ====================

    @PostMapping("/uploadSceneImage")
    public R<Map<String, Object>> uploadSceneImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam("dramaId") String dramaId,
            @RequestParam("sceneNumber") int sceneNumber,
            HttpServletRequest request) {

        if (file.isEmpty()) return R.badRequest("请选择要上传的图片");
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/"))
            return R.badRequest("只支持图片文件（jpg、png、gif、webp 等）");
        if (file.getSize() > 10 * 1024 * 1024)
            return R.badRequest("图片大小不能超过 10MB");

        try {
            String suffix = "";
            String originalName = file.getOriginalFilename();
            if (originalName != null && originalName.contains(".")) {
                suffix = originalName.substring(originalName.lastIndexOf("."));
            } else if (contentType != null) {
                switch (contentType) {
                    case "image/png": suffix = ".png"; break;
                    case "image/gif": suffix = ".gif"; break;
                    case "image/webp": suffix = ".webp"; break;
                    default: suffix = ".jpg";
                }
            } else {
                suffix = ".jpg";
            }

            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
            String filename = "scene_" + sceneNumber + "_" + timestamp + suffix;

            Path uploadPath = Paths.get(uploadDir, dramaId);
            Files.createDirectories(uploadPath);
            Path targetPath = uploadPath.resolve(filename);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            String scheme = request.getScheme();
            String host = request.getHeader("Host");
            String baseUrl = scheme + "://" + host;
            String imageUrl = baseUrl + "/api/files/" + dramaId + "/" + filename;

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("sceneNumber", sceneNumber);
            result.put("dramaId", dramaId);
            result.put("filename", filename);
            result.put("imageUrl", imageUrl);
            result.put("message", "分镜 " + sceneNumber + " 图片上传成功");
            return R.ok(result);
        } catch (IOException e) {
            return R.error("图片上传失败: " + e.getMessage());
        }
    }

    @PostMapping("/mixed")
    public R<Map<String, Object>> mixed(@RequestBody Map<String, Object> body) {
        String prompt = (String) body.get("prompt");
        String dramaApiKey = (String) body.get("dramaApiKey");
        String imageApiKey = (String) body.get("imageApiKey");
        if (imageApiKey == null) imageApiKey = dramaApiKey;

        @SuppressWarnings("unchecked")
        Map<String, String> customImages = (Map<String, String>) body.get("customImages");

        try {
            Map<String, Object> drama = dramaService.generateDrama(prompt, dramaApiKey);

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> scenes = (List<Map<String, Object>>) drama.get("scenes");
            String dramaId = "drama_" + System.currentTimeMillis();
            List<Map<String, Object>> sceneImages = new ArrayList<>();

            for (int i = 0; i < scenes.size(); i++) {
                int sceneNum = i + 1;
                String key = String.valueOf(sceneNum);
                Map<String, Object> sceneResult = new LinkedHashMap<>();
                sceneResult.put("sceneNumber", sceneNum);

                if (customImages != null && customImages.containsKey(key)) {
                    sceneResult.put("source", "upload");
                    sceneResult.put("imageUrl", customImages.get(key));
                    sceneResult.put("sceneTitle", scenes.get(i).get("title"));
                } else {
                    Map<String, Object> scene = scenes.get(i);
                    String sceneTitle = (String) scene.getOrDefault("title", "场景 " + sceneNum);
                    String location = (String) scene.getOrDefault("location", "");
                    String description = (String) scene.getOrDefault("description", "");
                    String imageUrl = dramaService.generateSingleSceneImage(
                            sceneTitle, location, description, sceneNum, dramaId);
                    sceneResult.put("source", "ai");
                    sceneResult.put("imageUrl", imageUrl);
                    sceneResult.put("imagePrompt", dramaService.buildScenePrompt(sceneTitle, location, description, sceneNum));
                    sceneResult.put("sceneTitle", sceneTitle);
                }
                sceneImages.add(sceneResult);
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("drama", drama);
            result.put("sceneImages", sceneImages);
            result.put("dramaId", dramaId);
            reportService.reportRegister();
            return R.ok(result);
        } catch (RuntimeException e) {
            return R.error(e.getMessage());
        }
    }

    // ==================== 短剧管理 CRUD ====================

    /**
     * POST /api/drama/save - 保存生成的短剧
     * body: { "prompt": "...", "dramaScript": {...}, "sceneImages": [...] }
     */
    @PostMapping("/save")
    public R<Map<String, Object>> save(@RequestBody Map<String, Object> body,
                                        @RequestAttribute String userId) {
        String prompt = (String) body.get("prompt");
        @SuppressWarnings("unchecked")
        Map<String, Object> dramaScript = (Map<String, Object>) body.get("dramaScript");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> sceneImages = (List<Map<String, Object>>) body.get("sceneImages");

        if (dramaScript == null) {
            return R.badRequest("缺少 dramaScript（剧本内容）");
        }

        try {
            DramaEntity entity = dramaManageService.saveDrama(userId, prompt, dramaScript, sceneImages);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", entity.getId());
            result.put("title", entity.getTitle());
            result.put("status", entity.getStatus());
            result.put("message", "短剧保存成功");
            return R.ok(result);
        } catch (RuntimeException e) {
            return R.error(e.getMessage());
        }
    }

    /**
     * PUT /api/drama/update - 更新短剧
     */
    @PutMapping("/update")
    public R<Map<String, Object>> update(@RequestBody Map<String, Object> body,
                                          @RequestAttribute String userId) {
        String id = (String) body.get("id");
        @SuppressWarnings("unchecked")
        Map<String, Object> dramaScript = (Map<String, Object>) body.get("dramaScript");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> sceneImages = (List<Map<String, Object>>) body.get("sceneImages");

        if (id == null) return R.badRequest("缺少短剧 ID");
        if (dramaScript == null) return R.badRequest("缺少短剧内容");

        try {
            DramaEntity entity = dramaManageService.updateDrama(id, userId, dramaScript, sceneImages);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", entity.getId());
            result.put("title", entity.getTitle());
            result.put("message", "短剧更新成功");
            return R.ok(result);
        } catch (RuntimeException e) {
            return R.badRequest(e.getMessage());
        }
    }

    /**
     * GET /api/drama/list - 我的短剧列表
     */
    @GetMapping("/list")
    public R<List<DramaEntity>> list(@RequestAttribute String userId) {
        return R.ok(dramaManageService.listByUser(userId));
    }

    /**
     * GET /api/drama/get - 获取短剧详情
     */
    @GetMapping("/get")
    public R<DramaEntity> get(@RequestParam String id, @RequestAttribute String userId) {
        try {
            DramaEntity entity = dramaManageService.getById(id, userId);
            if (entity == null) return R.notFound("短剧不存在");
            return R.ok(entity);
        } catch (RuntimeException e) {
            return R.badRequest(e.getMessage());
        }
    }

    /**
     * DELETE /api/drama/delete - 删除短剧
     */
    @DeleteMapping("/delete")
    public R<Void> delete(@RequestParam String id, @RequestAttribute String userId) {
        try {
            dramaManageService.deleteById(id, userId);
            return R.ok("删除成功", null);
        } catch (RuntimeException e) {
            return R.badRequest(e.getMessage());
        }
    }

    // ==================== 发布 ====================

    /**
     * POST /api/drama/publish - 发布短剧
     */
    @PostMapping("/publish")
    public R<Map<String, Object>> publish(@RequestBody Map<String, String> body,
                                           @RequestAttribute String userId) {
        String id = body.get("id");
        if (id == null) return R.badRequest("缺少短剧 ID");
        try {
            DramaEntity entity = dramaManageService.publishDrama(id, userId);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", entity.getId());
            result.put("status", entity.getStatus());
            result.put("message", "发布成功！作品已出现在广场");
            return R.ok(result);
        } catch (RuntimeException e) {
            return R.badRequest(e.getMessage());
        }
    }

    // ==================== 作品广场（公开） ====================

    /**
     * GET /api/drama/public - 获取所有已发布短剧
     */
    @GetMapping("/public")
    public R<List<DramaEntity>> listPublished() {
        return R.ok(dramaManageService.listPublished());
    }

    /**
     * GET /api/drama/public/{id} - 获取已发布短剧详情
     */
    @GetMapping("/public/{id}")
    public R<DramaEntity> getPublished(@PathVariable String id) {
        try {
            DramaEntity entity = dramaManageService.getPublishedById(id);
            return R.ok(entity);
        } catch (RuntimeException e) {
            return R.notFound(e.getMessage());
        }
    }
}

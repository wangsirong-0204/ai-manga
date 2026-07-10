package org.jeecg.ai.drama.controller;

import org.jeecg.ai.drama.common.R;
import org.jeecg.ai.drama.entity.AssetEntity;
import org.jeecg.ai.drama.service.AssetService;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 资产库控制器 — 角色肖像的管理与生成
 */
@RestController
@RequestMapping("/api/asset")
public class AssetController {

    private final AssetService assetService;

    public AssetController(AssetService assetService) {
        this.assetService = assetService;
    }

    /**
     * GET /api/asset/list - 获取我的资产列表
     */
    @GetMapping("/list")
    public R<List<AssetEntity>> list(@RequestAttribute String userId) {
        return R.ok(assetService.listByUser(userId));
    }

    /**
     * POST /api/asset/save - 保存已有图片到资产库
     * body: { name, imageUrl, prompt?, source?, dramaId?, dramaTitle? }
     */
    @PostMapping("/save")
    public R<Map<String, Object>> save(@RequestBody Map<String, Object> body,
                                        @RequestAttribute String userId) {
        String name = (String) body.get("name");
        String imageUrl = (String) body.get("imageUrl");
        if (name == null || imageUrl == null) {
            return R.badRequest("缺少角色名或图片URL");
        }
        String prompt = (String) body.get("prompt");
        String source = (String) body.get("source");
        String dramaId = (String) body.get("dramaId");
        String dramaTitle = (String) body.get("dramaTitle");

        AssetEntity entity = assetService.save(userId, name, imageUrl, prompt, source, dramaId, dramaTitle);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", entity.getId());
        result.put("name", entity.getName());
        result.put("imageUrl", entity.getImageUrl());
        result.put("message", "保存成功");
        return R.ok(result);
    }

    /**
     * POST /api/asset/generate-portrait - AI生成角色肖像
     * body: { characterName, contextPrompt?, dramaId?, dramaTitle? }
     */
    @PostMapping("/generate-portrait")
    public R<Map<String, Object>> generatePortrait(@RequestBody Map<String, Object> body,
                                                    @RequestAttribute String userId) {
        String characterName = (String) body.get("characterName");
        if (characterName == null || characterName.trim().isEmpty()) {
            return R.badRequest("角色名不能为空");
        }
        String contextPrompt = (String) body.get("contextPrompt");
        String dramaId = (String) body.get("dramaId");
        String dramaTitle = (String) body.get("dramaTitle");

        try {
            AssetEntity entity = assetService.generateCharacterPortrait(
                    userId, characterName, contextPrompt, dramaId, dramaTitle);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", entity.getId());
            result.put("name", entity.getName());
            result.put("imageUrl", entity.getImageUrl());
            result.put("prompt", entity.getPrompt());
            result.put("message", "角色肖像生成成功");
            return R.ok(result);
        } catch (RuntimeException e) {
            return R.error(e.getMessage());
        }
    }

    /**
     * DELETE /api/asset/delete - 删除资产
     */
    @DeleteMapping("/delete")
    public R<Void> delete(@RequestParam String id, @RequestAttribute String userId) {
        try {
            assetService.deleteById(id, userId);
            return R.ok("删除成功", null);
        } catch (RuntimeException e) {
            return R.badRequest(e.getMessage());
        }
    }
}

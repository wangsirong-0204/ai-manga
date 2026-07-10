package org.jeecg.ai.drama.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.ai.drama.entity.AssetEntity;
import org.jeecg.ai.drama.mapper.AssetMapper;
import org.jeecg.ai.drama.service.AssetService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AssetServiceImpl extends ServiceImpl<AssetMapper, AssetEntity> implements AssetService {

    /** 角色肖像生成（pollinations.ai，竖版） */
    private static String generatePortraitUrl(String characterName, String contextPrompt) {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("Character portrait of ").append(characterName).append(". ");
            if (contextPrompt != null && !contextPrompt.isEmpty()) {
                sb.append(contextPrompt).append(". ");
            }
            sb.append("Anime style, close-up portrait, detailed face, expressive eyes, vibrant colors, high quality, 9:16 vertical");
            String encoded = URLEncoder.encode(sb.toString(), "UTF-8");
            long seed = Math.abs((characterName + "_" + System.currentTimeMillis()).hashCode()) % 100000;
            return "https://image.pollinations.ai/prompt/" + encoded + "?width=768&height=1024&seed=" + seed;
        } catch (Exception e) {
            throw new RuntimeException("角色肖像生成失败: " + e.getMessage());
        }
    }

    @Override
    public List<AssetEntity> listByUser(String userId) {
        return list(new QueryWrapper<AssetEntity>()
                .eq("user_id", userId)
                .orderByDesc("created_at"));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssetEntity save(String userId, String name, String imageUrl, String prompt, String source, String dramaId, String dramaTitle) {
        AssetEntity entity = new AssetEntity();
        entity.setUserId(userId);
        entity.setName(name);
        entity.setImageUrl(imageUrl);
        entity.setPrompt(prompt);
        entity.setSource(source != null ? source : "save");
        entity.setDramaId(dramaId);
        entity.setDramaTitle(dramaTitle);
        entity.setCreatedAt(LocalDateTime.now());
        save(entity);
        return entity;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(String id, String userId) {
        AssetEntity entity = getById(id);
        if (entity == null) {
            throw new RuntimeException("资产不存在");
        }
        if (!entity.getUserId().equals(userId)) {
            throw new RuntimeException("无权删除该资产");
        }
        removeById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssetEntity generateCharacterPortrait(String userId, String characterName, String contextPrompt, String dramaId, String dramaTitle) {
        if (characterName == null || characterName.trim().isEmpty()) {
            throw new RuntimeException("角色名不能为空");
        }
        String imageUrl = generatePortraitUrl(characterName.trim(), contextPrompt);
        return save(userId, characterName.trim(), imageUrl, contextPrompt, "ai", dramaId, dramaTitle);
    }
}

package org.jeecg.ai.drama.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jeecg.ai.drama.entity.DramaEntity;
import org.jeecg.ai.drama.mapper.DramaMapper;
import org.jeecg.ai.drama.service.DramaManageService;
import org.jeecg.ai.drama.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class DramaManageServiceImpl extends ServiceImpl<DramaMapper, DramaEntity> implements DramaManageService {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final UserService userService;

    public DramaManageServiceImpl(UserService userService) {
        this.userService = userService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DramaEntity saveDrama(String userId, String prompt, Map<String, Object> dramaScript,
                                  List<Map<String, Object>> sceneImages) {
        DramaEntity entity = new DramaEntity();
        entity.setUserId(userId);
        entity.setTitle((String) dramaScript.getOrDefault("title", "未命名短剧"));
        entity.setMeta((String) dramaScript.getOrDefault("meta", ""));
        entity.setPrompt(prompt);
        entity.setScriptContent(toJson(dramaScript));
        entity.setScenesJson(toJson(dramaScript.get("scenes")));
        entity.setSceneImagesJson(toJson(sceneImages));
        entity.setStatus("draft");
        entity.setCreatedAt(LocalDateTime.now());
        save(entity);

        // 同步到用户表
        userService.addDramaId(userId, entity.getId());

        return entity;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DramaEntity updateDrama(String id, String userId, Map<String, Object> dramaScript,
                                    List<Map<String, Object>> sceneImages) {
        DramaEntity entity = getById(id, userId);
        if (entity == null) {
            throw new RuntimeException("短剧不存在");
        }
        if (!entity.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作该短剧");
        }

        entity.setTitle((String) dramaScript.getOrDefault("title", entity.getTitle()));
        entity.setMeta((String) dramaScript.getOrDefault("meta", entity.getMeta()));
        entity.setScriptContent(toJson(dramaScript));
        entity.setScenesJson(toJson(dramaScript.get("scenes")));
        entity.setSceneImagesJson(toJson(sceneImages));
        entity.setUpdatedAt(LocalDateTime.now());
        updateById(entity);
        return entity;
    }

    @Override
    public List<DramaEntity> listByUser(String userId) {
        return list(new QueryWrapper<DramaEntity>()
                .eq("user_id", userId)
                .orderByDesc("created_at"));
    }

    @Override
    public DramaEntity getById(String id, String userId) {
        DramaEntity entity = getById(id);
        if (entity == null) return null;
        if (!entity.getUserId().equals(userId)) {
            throw new RuntimeException("无权访问该短剧");
        }
        return entity;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(String id, String userId) {
        DramaEntity entity = getById(id);
        if (entity == null) {
            throw new RuntimeException("短剧不存在");
        }
        if (!entity.getUserId().equals(userId)) {
            throw new RuntimeException("无权删除该短剧");
        }
        removeById(id);

        // 同步从用户表移除
        userService.removeDramaId(userId, id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DramaEntity publishDrama(String id, String userId) {
        DramaEntity entity = getById(id);
        if (entity == null) {
            throw new RuntimeException("短剧不存在");
        }
        if (!entity.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作该短剧");
        }
        entity.setStatus("published");
        entity.setUpdatedAt(LocalDateTime.now());
        updateById(entity);
        return entity;
    }

    @Override
    public List<DramaEntity> listPublished() {
        List<DramaEntity> list = list(new QueryWrapper<DramaEntity>()
                .eq("status", "published")
                .orderByDesc("created_at"));
        // 填充作者昵称
        for (DramaEntity d : list) {
            try {
                org.jeecg.ai.drama.entity.UserEntity u = userService.getById(d.getUserId());
                if (u != null) d.setNickname(u.getNickname());
            } catch (Exception ignored) {}
        }
        return list;
    }

    @Override
    public DramaEntity getPublishedById(String id) {
        DramaEntity entity = getById(id);
        if (entity == null) {
            throw new RuntimeException("短剧不存在");
        }
        if (!"published".equals(entity.getStatus())) {
            throw new RuntimeException("短剧不存在");
        }
        // 填充作者昵称
        try {
            org.jeecg.ai.drama.entity.UserEntity u = userService.getById(entity.getUserId());
            if (u != null) entity.setNickname(u.getNickname());
        } catch (Exception ignored) {}
        return entity;
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("JSON 序列化失败", e);
        }
    }
}

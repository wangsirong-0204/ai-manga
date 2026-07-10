package org.jeecg.ai.drama.service;

import org.jeecg.ai.drama.entity.DramaEntity;

import java.util.List;
import java.util.Map;

public interface DramaManageService {

    /** 保存短剧作品 */
    DramaEntity saveDrama(String userId, String prompt, Map<String, Object> dramaScript,
                          List<Map<String, Object>> sceneImages);

    /** 更新短剧（保存编辑） */
    DramaEntity updateDrama(String id, String userId, Map<String, Object> dramaScript,
                            List<Map<String, Object>> sceneImages);

    /** 获取用户的短剧列表 */
    List<DramaEntity> listByUser(String userId);

    /** 获取单部短剧详情 */
    DramaEntity getById(String id, String userId);

    /** 删除短剧 */
    void deleteById(String id, String userId);

    /** 发布短剧（draft -> published） */
    DramaEntity publishDrama(String id, String userId);

    /** 获取所有已发布短剧（作品广场） */
    List<DramaEntity> listPublished();

    /** 获取已发布短剧详情（公开访问） */
    DramaEntity getPublishedById(String id);
}

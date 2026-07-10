package org.jeecg.ai.drama.service;

import org.jeecg.ai.drama.entity.AssetEntity;

import java.util.List;

public interface AssetService {

    /** 获取用户资产列表 */
    List<AssetEntity> listByUser(String userId);

    /** 保存资产 */
    AssetEntity save(String userId, String name, String imageUrl, String prompt, String source, String dramaId, String dramaTitle);

    /** 删除资产（所有权校验） */
    void deleteById(String id, String userId);

    /** AI生成角色肖像并保存 */
    AssetEntity generateCharacterPortrait(String userId, String characterName, String contextPrompt, String dramaId, String dramaTitle);
}

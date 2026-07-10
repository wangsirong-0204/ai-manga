package org.jeecg.ai.drama.service;

import java.util.List;
import java.util.Map;

public interface DramaService {

    /** 调用 DeepSeek 生成短剧剧本 */
    Map<String, Object> generateDrama(String prompt, String apiKey);

    /**
     * 根据剧本生成所有场景的分镜图片
     * @param drama 剧本对象（含 scenes 数组）
     * @param dramaId 剧本ID（用来关联图片）
     * @param apiKey 绘图 API Key
     * @return 每个场景生成的图片 URL 列表
     */
    List<Map<String, Object>> generateSceneImages(Map<String, Object> drama, String dramaId, String apiKey);

    /** 为单个场景生成分镜图片（含角色参考信息） */
    String generateSingleSceneImage(String sceneTitle, String location, String description,
                                    int sceneNumber, String dramaId, List<Map<String, Object>> characterInfo);

    /** 为单个场景生成分镜图片（无角色参考） */
    String generateSingleSceneImage(String sceneTitle, String location, String description,
                                    int sceneNumber, String dramaId);

    /** 构建单个场景的绘图 prompt */
    String buildScenePrompt(String sceneTitle, String location, String description, int sceneNumber);

    /** 构建单个场景的绘图 prompt（带角色信息） */
    String buildScenePrompt(String sceneTitle, String location, String description, int sceneNumber, List<Map<String, Object>> characters);

    /**
     * 根据剧本生成所有场景的分镜图片（带角色信息）
     */
    List<Map<String, Object>> generateSceneImages(Map<String, Object> drama, String dramaId, String apiKey, List<Map<String, Object>> characters);
}

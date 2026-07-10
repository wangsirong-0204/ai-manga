package org.jeecg.ai.drama.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jeecg.ai.drama.service.DramaService;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class DramaServiceImpl implements DramaService {

    private static final String DEEPSEEK_API = "https://api.deepseek.com/v1/chat/completions";
    private static final String SYSTEM_PROMPT = "你是一位专业的短剧编剧。根据用户提供的创意主题，创作一部完整的短剧，严格按照以下 JSON 格式输出，不要包含任何其他内容：\n\n{\n  \"title\": \"短剧标题\",\n  \"meta\": \"风格标签 · 类型 · X 幕 | 约 X 分钟\",\n  \"characters\": [\n    {\n      \"name\": \"角色名\",\n      \"gender\": \"男/女\",\n      \"age\": \"年龄段\",\n      \"appearance\": \"详细的外貌描述：发型、脸型、服饰风格、身高体型、气质等，用于 AI 生成角色肖像\",\n      \"personality\": \"性格特点\"\n    }\n  ],\n  \"scenes\": [\n    {\n      \"number\": 1,\n      \"title\": \"场景标题\",\n      \"location\": \"地点\",\n      \"description\": \"场景描述文字（包含场景发生的环境、时间、氛围等细节）\",\n      \"shots\": [\n        { \"actor\": \"角色名\", \"emotion\": \"（情绪/动作）\", \"dialogue\": \"对白内容\" },\n        { \"actor\": \"旁白\", \"emotion\": \"\", \"dialogue\": \"旁白叙述\" }\n      ]\n    }\n  ]\n}\n\n要求：\n1. scenes 数组包含 4-8 幕，剧情要有起承转合\n2. 每幕的 shots 包含 3-8 条对白/动作\n3. 对白要生动自然，有情绪标注\n4. 剧情要有冲突和高潮\n5. 整体风格轻松有趣，适合短视频平台\n6. 标题要吸睛，meta 的格式如 \"古风 · 喜剧 · 5 幕 | 约 8 分钟\"\n7. characters 数组必须包含至少 2 个角色，appearance 字段要详细描写角色的外貌特征，包括发型、服饰、体型、气质等，用于 AI 绘图参考\n8. 每个角色的 appearance 字段要写 20-50 字，描述要具体可绘画\n9. 返回纯 JSON，不要 markdown 代码块标记，不要任何额外文字";

    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    public DramaServiceImpl() {
        ObjectMapper mapper = new ObjectMapper();
        // 放宽 JSON 解析：允许单引号、允许尾随逗号、不报错未知属性
        mapper.configure(com.fasterxml.jackson.core.JsonParser.Feature.ALLOW_SINGLE_QUOTES, true);
        mapper.configure(com.fasterxml.jackson.core.JsonParser.Feature.ALLOW_UNQUOTED_FIELD_NAMES, false);
        mapper.configure(com.fasterxml.jackson.core.JsonParser.Feature.ALLOW_COMMENTS, true);
        mapper.configure(com.fasterxml.jackson.core.JsonParser.Feature.ALLOW_YAML_COMMENTS, true);
        this.objectMapper = mapper;
        this.restTemplate = new RestTemplate();
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public Map<String, Object> generateDrama(String prompt, String apiKey) {
        if (prompt == null || prompt.trim().isEmpty()) {
            throw new RuntimeException("缺少 prompt");
        }
        String key = apiKey != null && !apiKey.trim().isEmpty() ? apiKey : System.getenv("DEEPSEEK_API_KEY");
        if (key == null || key.trim().isEmpty()) {
            throw new RuntimeException("未配置 DeepSeek API Key");
        }

        try {
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", "deepseek-chat");
            requestBody.put("temperature", 0.85);
            requestBody.put("max_tokens", 4096);

            Map<String, String> systemMsg = new HashMap<>();
            systemMsg.put("role", "system");
            systemMsg.put("content", SYSTEM_PROMPT);

            Map<String, String> userMsg = new HashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", prompt);

            requestBody.put("messages", new Map[]{systemMsg, userMsg});

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(key);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    DEEPSEEK_API, HttpMethod.POST, entity, String.class);

            if (!response.getStatusCode().is2xxSuccessful()) {
                throw new RuntimeException("DeepSeek API 错误: " + response.getBody());
            }

            Map<String, Object> data = objectMapper.readValue(response.getBody(),
                    new TypeReference<Map<String, Object>>() {});
            List<Map<String, Object>> choices = (List<Map<String, Object>>) data.get("choices");
            if (choices == null || choices.isEmpty()) {
                throw new RuntimeException("DeepSeek 返回为空");
            }

            Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
            String content = (String) message.get("content");
            if (content == null || content.trim().isEmpty()) {
                throw new RuntimeException("DeepSeek 返回内容为空");
            }

            content = content.trim();
            // 去掉 markdown 代码块标记
            if (content.startsWith("```")) {
                content = content.replaceAll("```(?:json)?\\s*([\\s\\S]*?)```", "$1").trim();
            }

            // 提取第一个 { 到最后一个 } 之间的内容（去除前后的非 JSON 文本）
            int jsonStart = content.indexOf("{");
            int jsonEnd = content.lastIndexOf("}");
            if (jsonStart >= 0 && jsonEnd > jsonStart) {
                content = content.substring(jsonStart, jsonEnd + 1);
            }

            // 修复常见 LLM JSON 错误：
            // 1. 去掉尾随逗号（如 "value",} 或 "value",]）
            content = content.replaceAll(",\\s*([}\\]])", "$1");
            // 2. 将对象/数组条目间的 ; 替换为 ,
            //   只替换成对引号外部的分号（简化：先去掉字符串内的分号保护，然后全局替换所有不在引号内的分号）
            //   更简单做法：暴力修复 key-value 分隔的 ;
            content = content.replaceAll(";\\s*\"", ",\"");
            // 3. 处理可能出现的 ; 在 } 前面
            content = content.replaceAll(";\\s*}", "}");
            content = content.replaceAll(";\\s*]", "]");

            return objectMapper.readValue(content, Map.class);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("剧本生成失败: " + e.getMessage());
        }
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public List<Map<String, Object>> generateSceneImages(Map<String, Object> drama, String dramaId, String apiKey) {
        return generateSceneImages(drama, dramaId, apiKey, null);
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public List<Map<String, Object>> generateSceneImages(Map<String, Object> drama, String dramaId, String apiKey, List<Map<String, Object>> characters) {
        String key = apiKey != null && !apiKey.trim().isEmpty() ? apiKey : System.getenv("IMAGE_API_KEY");
        if (key == null || key.trim().isEmpty()) {
            throw new RuntimeException("未配置绘图 API Key");
        }

        List<Map<String, Object>> scenes = extractScenes(drama);
        List<Map<String, Object>> results = new ArrayList<>();

        for (int i = 0; i < scenes.size(); i++) {
            Map<String, Object> scene = scenes.get(i);
            String sceneTitle = (String) scene.getOrDefault("title", "场景 " + (i + 1));
            String location = (String) scene.getOrDefault("location", "");
            String description = (String) scene.getOrDefault("description", "");

            String prompt = buildScenePrompt(sceneTitle, location, description, i + 1, characters);
            String imageUrl = callImageApi(prompt, dramaId + "_scene_" + (i + 1));

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("sceneNumber", i + 1);
            result.put("sceneTitle", sceneTitle);
            result.put("imagePrompt", prompt);
            result.put("source", "ai");
            result.put("imageUrl", imageUrl);
            results.add(result);
        }

        return results;
    }

    @Override
    public String generateSingleSceneImage(String sceneTitle, String location, String description,
                                            int sceneNumber, String dramaId) {
        return generateSingleSceneImage(sceneTitle, location, description, sceneNumber, dramaId, null);
    }

    @Override
    public String generateSingleSceneImage(String sceneTitle, String location, String description,
                                            int sceneNumber, String dramaId, List<Map<String, Object>> characterInfo) {
        String prompt = buildScenePrompt(sceneTitle, location, description, sceneNumber, characterInfo);
        return callImageApi(prompt, dramaId + "_scene_" + sceneNumber);
    }

    @Override
    public String buildScenePrompt(String sceneTitle, String location, String description, int sceneNumber) {
        return buildScenePrompt(sceneTitle, location, description, sceneNumber, null);
    }

    @Override
    public String buildScenePrompt(String sceneTitle, String location, String description, int sceneNumber, List<Map<String, Object>> characters) {
        StringBuilder sb = new StringBuilder();
        sb.append("Short drama storyboard, scene ").append(sceneNumber).append(": ");
        if (sceneTitle != null && !sceneTitle.isEmpty()) {
            sb.append(sceneTitle).append(". ");
        }
        if (location != null && !location.isEmpty()) {
            sb.append("Location: ").append(location).append(". ");
        }
        if (description != null && !description.isEmpty()) {
            sb.append(description).append(". ");
        }
        // 加入角色外貌描述，让生成的图片中角色形象一致
        if (characters != null && !characters.isEmpty()) {
            sb.append("Characters: ");
            for (int i = 0; i < characters.size(); i++) {
                Map<String, Object> ch = characters.get(i);
                String name = (String) ch.getOrDefault("name", "");
                String appearance = (String) ch.getOrDefault("appearance", "");
                if (appearance == null || appearance.isEmpty()) {
                    appearance = (String) ch.getOrDefault("contextPrompt", "");
                }
                if (!name.isEmpty() && !appearance.isEmpty()) {
                    if (i > 0) sb.append("; ");
                    sb.append(name).append(": ").append(appearance);
                }
            }
            sb.append(". ");
        }
        sb.append("Anime style, vibrant colors, cinematic lighting, high quality, 16:9 vertical, storyboard composition. Character design reference provided above.");
        return sb.toString();
    }

    /** 提取 scenes 列表 */
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> extractScenes(Map<String, Object> drama) {
        Object scenesObj = drama.get("scenes");
        if (scenesObj instanceof List) {
            return (List<Map<String, Object>>) scenesObj;
        }
        throw new RuntimeException("剧本中未找到 scenes 数组");
    }

    /**
     * 调用第三方绘图 API（默认用 DeepSeek 的绘图能力兜底，未来可换 Midjourney / Stable Diffusion）
     *
     * 当前策略：先用 DeepSeek 的 chat 接口生成图片描述（已由 buildImagePrompt 完成），
     * 后续对接真实绘图 API（如 pollinations.ai 免费接口做演示）。
     */
    private String callImageApi(String prompt, String imageId) {
        try {
            String encoded = java.net.URLEncoder.encode(prompt, "UTF-8");
            String url = "https://image.pollinations.ai/prompt/" + encoded
                    + "?width=1024&height=576&seed=" + Math.abs(imageId.hashCode()) % 100000;
            return url;
        } catch (Exception e) {
            throw new RuntimeException("图片生成失败: " + e.getMessage());
        }
    }
}

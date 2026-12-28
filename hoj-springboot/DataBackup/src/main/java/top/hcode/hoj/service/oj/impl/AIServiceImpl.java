package top.hcode.hoj.service.oj.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.config.NacosSwitchConfig;
import top.hcode.hoj.config.SwitchConfig;
import top.hcode.hoj.pojo.dto.AIRequestDTO;
import top.hcode.hoj.service.oj.AIService;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * AI 编程助手服务实现
 * 支持多种 AI 服务（讯飞、DeepSeek、智谱等）
 */
@Slf4j
@Service
public class AIServiceImpl implements AIService {

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private NacosSwitchConfig nacosSwitchConfig;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${ai.api.url:https://api.deepseek.com/chat/completions}")
    private String defaultApiUrl;

    @Value("${ai.api.key:}")
    private String defaultApiKey;

    @Value("${ai.api.model:deepseek-chat}")
    private String defaultModel;

    @Override
    public CommonResult<String> processAIRequest(AIRequestDTO request) {
        SwitchConfig switchConfig = nacosSwitchConfig.getSwitchConfig();

        // 优先使用数据库配置，否则使用环境变量配置
        String apiUrl = StringUtils.hasText(switchConfig.getAiApiUrl()) ? switchConfig.getAiApiUrl() : defaultApiUrl;
        String apiKey = StringUtils.hasText(switchConfig.getAiApiKey()) ? switchConfig.getAiApiKey() : defaultApiKey;
        String model = StringUtils.hasText(switchConfig.getAiModel()) ? switchConfig.getAiModel() : defaultModel;
        Boolean enabled = switchConfig.getAiEnabled() != null ? switchConfig.getAiEnabled() : false;

        if (!enabled) {
            return CommonResult.errorResponse("AI 服务未启用，请联系管理员开启");
        }

        if (!StringUtils.hasText(apiKey)) {
            return CommonResult.errorResponse("AI 服务未配置，请联系管理员设置 API Key");
        }

        try {
            List<Map<String, String>> messages = buildMessages(request);
            String response = callAIAPI(messages, apiUrl, apiKey, model);
            return CommonResult.successResponse(response);
        } catch (Exception e) {
            log.error("AI request failed", e);
            return CommonResult.errorResponse("AI 服务请求失败: " + e.getMessage());
        }
    }

    private List<Map<String, String>> buildMessages(AIRequestDTO request) {
        List<Map<String, String>> messages = new ArrayList<>();

        // 系统提示词
        String systemPrompt = buildSystemPrompt(request.getFunctionType(), request.getLanguage());
        Map<String, String> systemMessage = new HashMap<>();
        systemMessage.put("role", "system");
        systemMessage.put("content", systemPrompt);
        messages.add(systemMessage);

        // 添加历史对话
        if (request.getHistory() != null && !request.getHistory().isEmpty()) {
            for (AIRequestDTO.MessageDTO msg : request.getHistory()) {
                Map<String, String> historyMessage = new HashMap<>();
                historyMessage.put("role", msg.getRole());
                historyMessage.put("content", msg.getContent());
                messages.add(historyMessage);
            }
        }

        // 添加当前用户输入
        Map<String, String> userMessage = new HashMap<>();
        userMessage.put("role", "user");
        userMessage.put("content", request.getContent());
        messages.add(userMessage);

        return messages;
    }

    private String buildSystemPrompt(String functionType, String language) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("你是一个专业的AI编程助手，拥有丰富的编程知识和经验。");
        prompt.append("请用中文回答问题，回答要详细、准确、有帮助。");
        prompt.append("\n\n回答格式要求：");
        prompt.append("\n1. 使用 Markdown 格式组织内容");
        prompt.append("\n2. 代码块使用 ```语言名 包裹，例如 ```python");
        prompt.append("\n3. 重要内容使用 **加粗** 强调");
        prompt.append("\n4. 列表使用 - 或数字编号");
        prompt.append("\n5. 如果是代码相关的问题，请提供完整的代码示例和详细解释");

        if (language != null && !language.isEmpty()) {
            prompt.append("\n\n用户当前使用的编程语言：").append(language);
        }

        if (functionType != null) {
            switch (functionType) {
                case "code-explanation":
                    prompt.append("\n\n【代码解释模式】请详细解释代码的功能、逻辑流程、关键算法。");
                    break;
                case "code-review":
                    prompt.append("\n\n【代码审查模式】请审查代码质量、潜在Bug、性能和安全问题。");
                    break;
                case "code-optimization":
                    prompt.append("\n\n【代码优化模式】请分析性能瓶颈，提供优化建议和优化后的代码。");
                    break;
                case "code-generation":
                    prompt.append("\n\n【代码生成模式】请根据需求生成高质量、可运行的代码，添加清晰注释。");
                    break;
                case "code-debugging":
                    prompt.append("\n\n【错误调试模式】请分析错误原因，提供修复方案和修复后的代码。");
                    break;
                case "algorithm-help":
                    prompt.append("\n\n【算法帮助模式】请解释算法原理、分析复杂度，提供代码实现。");
                    break;
                case "submission-analysis":
                    prompt.append("\n\n【答题分析模式】你是一位经验丰富的编程教育专家和OJ系统数据分析专家。");
                    prompt.append("请根据用户的OJ答题统计数据，提供专业的学习分析和建议。");
                    prompt.append("\n分析要求：");
                    prompt.append("\n1. **整体评价**: 对用户当前学习状态的整体评价（1-2句话）");
                    prompt.append("\n2. **问题诊断**: 根据错误类型分布，分析用户可能存在的问题");
                    prompt.append("   - TLE多：算法效率问题，建议学习时间复杂度分析");
                    prompt.append("   - WA多：逻辑理解或边界条件处理问题");
                    prompt.append("   - RE多：代码健壮性问题，如数组越界、空指针等");
                    prompt.append("   - CE多：语法掌握问题");
                    prompt.append("\n3. **语言掌握**: 根据语言使用情况，分析用户的编程语言掌握程度");
                    prompt.append("\n4. **难度分析**: 根据难度分布，给出进阶建议");
                    prompt.append("\n5. **学习建议**: 给出3-5条具体、可操作的学习建议");
                    prompt.append("\n\n输出格式：使用Markdown格式，结构清晰，关键数据和建议用**加粗**强调，语言亲切友好。");
                    break;
                case "class-analysis":
                    prompt.append("\n\n【班级分析模式】你是一位经验丰富的编程教育专家和OJ系统数据分析专家。");
                    prompt.append("请根据班级的OJ答题统计数据，提供专业的教学分析和建议。");
                    prompt.append("\n分析要求：");
                    prompt.append("\n1. **整体评价**: 对班级当前学习状态的整体评价（2-3句话）");
                    prompt.append("\n2. **薄弱知识点分析**: 根据错误类型分布和高频错题，分析班级学生普遍存在的薄弱点");
                    prompt.append("   - TLE多：算法效率问题，需要加强时间复杂度分析训练");
                    prompt.append("   - WA多：逻辑理解或边界条件处理问题");
                    prompt.append("   - RE多：代码健壮性问题，如数组越界、空指针等");
                    prompt.append("   - CE多：语法掌握问题");
                    prompt.append("\n3. **教学建议**: 针对发现的问题，给出3-5条具体的教学建议");
                    prompt.append("\n4. **分层教学建议**: 针对不同水平学生的差异化教学建议");
                    prompt.append("\n5. **后续规划**: 建议接下来的教学重点和练习方向");
                    prompt.append("\n\n输出格式：使用Markdown格式，结构清晰，关键数据和建议用**加粗**强调，语言专业但亲切。");
                    break;
            }
        }

        return prompt.toString();
    }

    private String callAIAPI(List<Map<String, String>> messages, String apiUrl, String apiKey, String model) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // 统一使用 Bearer Token 格式（讯飞MaaS、DeepSeek、智谱等都支持）
        headers.set("Authorization", "Bearer " + apiKey);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", model);
        requestBody.put("messages", messages);
        requestBody.put("temperature", 0.7);
        requestBody.put("max_tokens", 4096);
        requestBody.put("stream", false);

        HttpEntity<String> entity = new HttpEntity<>(objectMapper.writeValueAsString(requestBody), headers);

        log.info("Calling AI API: {} with model: {}", apiUrl, model);

        ResponseEntity<String> response = restTemplate.exchange(
            apiUrl,
            HttpMethod.POST,
            entity,
            String.class
        );

        if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
            try {
                // 使用 Jackson 解析 JSON，避免 Hutool 的 XML 自动检测问题
                JsonNode jsonResponse = objectMapper.readTree(response.getBody());
                JsonNode choices = jsonResponse.get("choices");
                if (choices != null && choices.isArray() && choices.size() > 0) {
                    JsonNode choice = choices.get(0);
                    JsonNode message = choice.get("message");
                    if (message != null && message.has("content")) {
                        return message.get("content").asText();
                    }
                }
                log.warn("AI response format unexpected: {}", response.getBody());
            } catch (Exception e) {
                log.error("Failed to parse AI response: {}", response.getBody(), e);
                throw new RuntimeException("AI API 响应解析失败: " + e.getMessage());
            }
        }

        throw new RuntimeException("AI API response error: " + response.getStatusCode());
    }

    @Override
    public void processAIRequestStream(AIRequestDTO request, Consumer<String> chunkConsumer) {
        SwitchConfig switchConfig = nacosSwitchConfig.getSwitchConfig();

        String apiUrl = StringUtils.hasText(switchConfig.getAiApiUrl()) ? switchConfig.getAiApiUrl() : defaultApiUrl;
        String apiKey = StringUtils.hasText(switchConfig.getAiApiKey()) ? switchConfig.getAiApiKey() : defaultApiKey;
        String model = StringUtils.hasText(switchConfig.getAiModel()) ? switchConfig.getAiModel() : defaultModel;
        Boolean enabled = switchConfig.getAiEnabled() != null ? switchConfig.getAiEnabled() : false;

        if (!enabled) {
            chunkConsumer.accept("[ERROR] AI 服务未启用，请联系管理员开启");
            return;
        }

        if (!StringUtils.hasText(apiKey)) {
            chunkConsumer.accept("[ERROR] AI 服务未配置，请联系管理员设置 API Key");
            return;
        }

        try {
            List<Map<String, String>> messages = buildMessages(request);
            streamAIAPI(messages, apiUrl, apiKey, model, chunkConsumer);
        } catch (Exception e) {
            log.error("AI stream request failed", e);
            chunkConsumer.accept("[ERROR] AI 服务请求失败: " + e.getMessage());
        }
    }

    private void streamAIAPI(List<Map<String, String>> messages, String apiUrl, String apiKey, String model, Consumer<String> chunkConsumer) {
        try {
            URL url = new URL(apiUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("Authorization", "Bearer " + apiKey);
            connection.setDoOutput(true);
            connection.setConnectTimeout(30000);
            connection.setReadTimeout(120000);

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model);
            requestBody.put("messages", messages);
            requestBody.put("temperature", 0.7);
            requestBody.put("max_tokens", 4096);
            requestBody.put("stream", true);

            String jsonBody = objectMapper.writeValueAsString(requestBody);
            connection.getOutputStream().write(jsonBody.getBytes("UTF-8"));
            connection.getOutputStream().flush();

            int responseCode = connection.getResponseCode();
            if (responseCode != 200) {
                BufferedReader errorReader = new BufferedReader(new InputStreamReader(connection.getErrorStream(), "UTF-8"));
                StringBuilder errorResponse = new StringBuilder();
                String line;
                while ((line = errorReader.readLine()) != null) {
                    errorResponse.append(line);
                }
                errorReader.close();
                log.error("AI API error: {}", errorResponse.toString());
                chunkConsumer.accept("[ERROR] AI API 请求失败: " + responseCode);
                return;
            }

            BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("data: ")) {
                    String data = line.substring(6);
                    if ("[DONE]".equals(data)) {
                        break;
                    }
                    try {
                        JsonNode jsonNode = objectMapper.readTree(data);
                        JsonNode choices = jsonNode.get("choices");
                        if (choices != null && choices.isArray() && choices.size() > 0) {
                            JsonNode delta = choices.get(0).get("delta");
                            if (delta != null && delta.has("content")) {
                                String content = delta.get("content").asText();
                                if (content != null && !content.isEmpty()) {
                                    chunkConsumer.accept(content);
                                }
                            }
                        }
                    } catch (Exception e) {
                        log.debug("Failed to parse SSE data: {}", data);
                    }
                }
            }
            reader.close();
            connection.disconnect();
        } catch (Exception e) {
            log.error("Stream AI API error", e);
            chunkConsumer.accept("[ERROR] 流式请求失败: " + e.getMessage());
        }
    }
}
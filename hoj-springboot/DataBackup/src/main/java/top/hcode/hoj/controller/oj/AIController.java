package top.hcode.hoj.controller.oj;

import org.apache.shiro.authz.annotation.RequiresAuthentication;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.pojo.dto.AIRequestDTO;
import top.hcode.hoj.service.oj.AIService;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * AI 编程助手控制器
 */
@RestController
@RequestMapping("/api")
public class AIController {

    @Autowired
    private AIService aiService;

    private final ExecutorService executorService = Executors.newCachedThreadPool();

    /**
     * AI 编程助手接口（非流式）
     * @param request AI 请求参数
     * @return AI 响应
     */
    @RequiresAuthentication
    @PostMapping("/ai-assistant")
    public CommonResult<String> aiAssistant(@RequestBody AIRequestDTO request) {
        return aiService.processAIRequest(request);
    }

    /**
     * AI 编程助手接口（流式）
     * @param request AI 请求参数
     * @return SSE 流式响应
     */
    @RequiresAuthentication
    @PostMapping(value = "/ai-assistant-stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter aiAssistantStream(@RequestBody AIRequestDTO request) {
        SseEmitter emitter = new SseEmitter(180000L);

        executorService.execute(() -> {
            try {
                aiService.processAIRequestStream(request, chunk -> {
                    try {
                        emitter.send(SseEmitter.event().data(chunk));
                    } catch (IOException e) {
                        emitter.completeWithError(e);
                    }
                });
                emitter.complete();
            } catch (Exception e) {
                try {
                    emitter.send(SseEmitter.event().data("[ERROR] " + e.getMessage()));
                    emitter.complete();
                } catch (IOException ex) {
                    emitter.completeWithError(ex);
                }
            }
        });

        emitter.onTimeout(() -> {
            emitter.complete();
        });

        emitter.onError(e -> {
            emitter.complete();
        });

        return emitter;
    }
}

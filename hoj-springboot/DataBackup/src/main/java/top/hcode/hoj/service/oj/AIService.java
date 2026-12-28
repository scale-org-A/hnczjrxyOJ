package top.hcode.hoj.service.oj;

import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.pojo.dto.AIRequestDTO;

import java.util.function.Consumer;

/**
 * AI 编程助手服务接口
 */
public interface AIService {

    /**
     * 处理 AI 请求
     * @param request AI 请求参数
     * @return AI 响应
     */
    CommonResult<String> processAIRequest(AIRequestDTO request);

    /**
     * 流式处理 AI 请求
     * @param request AI 请求参数
     * @param chunkConsumer 接收每个数据块的消费者
     */
    void processAIRequestStream(AIRequestDTO request, Consumer<String> chunkConsumer);
}

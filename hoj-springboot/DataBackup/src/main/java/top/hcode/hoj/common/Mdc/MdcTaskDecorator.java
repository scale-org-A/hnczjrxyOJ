package top.hcode.hoj.common.Mdc;

import org.slf4j.MDC;
import org.springframework.core.task.TaskDecorator;
import java.util.Map;

/**
 * @Author: Himit_ZH
 * @Date: 2023/5/20 14:30
 * @Description: 用于在线程池中传递MDC上下文的装饰器
 */
public class MdcTaskDecorator implements TaskDecorator {

    @Override
    public Runnable decorate(Runnable runnable) {
        // 捕获当前线程的MDC上下文
        Map<String, String> contextMap = MDC.getCopyOfContextMap();
        
        return () -> {
            // 在子线程中设置MDC上下文
            if (contextMap != null) {
                MDC.setContextMap(contextMap);
            }
            
            try {
                // 执行实际任务
                runnable.run();
            } finally {
                // 清除MDC上下文，避免线程复用导致的上下文污染
                MDC.clear();
            }
        };
    }
}
package top.hcode.hoj.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * @Author: Himit_ZH
 * @Date: 2021/5/24 16:54
 * @Description: 专用于判题的异步线程池
 */
@Configuration
@EnableAsync
public class JudgeAsyncTaskConfig {

    // CPU核心数
    private static final int CPU_CORES = Runtime.getRuntime().availableProcessors();

    @Bean
    public Executor judgeTaskAsyncPool() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        // 核心线程数：CPU核心数 * 2（考虑部分I/O操作）
        executor.setCorePoolSize(CPU_CORES * 2);
        // 最大线程数：CPU核心数 * 4（应对突发高峰）
        executor.setMaxPoolSize(CPU_CORES * 4);
        // 队列容量：根据内存大小调整，避免OOM
        executor.setQueueCapacity(1000);
        // 线程空闲时间：60秒
        executor.setKeepAliveSeconds(60);
        //线程名字前缀
        executor.setThreadNamePrefix("JudgeExecutor-");

        // setRejectedExecutionHandler：当pool已经达到max size的时候，如何处理新任务
        // CallerRunsPolicy：不在新线程中执行任务，而是由调用者所在的线程来执行
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 优雅关闭
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);
        return executor;
    }
}
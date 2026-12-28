package top.hcode.hoj.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import top.hcode.hoj.common.Mdc.MdcTaskDecorator;

import java.lang.reflect.Method;
import java.util.concurrent.*;

/**
 * @Author: Himit_ZH
 * @Date: 2020/11/6 23:36
 * @Description: 通用异步线程池
 */
@Configuration
@Slf4j(topic = "hoj")
public class AsyncTaskConfig implements AsyncConfigurer {
    // 自动计算核心线程数（CPU密集型任务）
    private static final int CPU_CORES = Runtime.getRuntime().availableProcessors();
    // 考虑部分I/O操作
    private static final int CORE_POOL_SIZE = CPU_CORES * 2;

    // 最大线程数（应对突发高峰）
    private static final int MAX_POOL_SIZE = CPU_CORES * 4;

    // 队列容量（根据内存大小调整）
    private static final int QUEUE_CAPACITY = 1000;

    // 线程空闲时间
    private static final int KEEP_ALIVE_SECONDS = 60;

    @Override
    public Executor getAsyncExecutor() {
        ThreadPoolTaskExecutor taskExecutor = new ThreadPoolTaskExecutor();
        // 线程池维护线程的最少数量
        taskExecutor.setCorePoolSize(CORE_POOL_SIZE);
        // 线程池维护线程的最大数量
        taskExecutor.setMaxPoolSize(MAX_POOL_SIZE);
        // 缓存队列
        taskExecutor.setQueueCapacity(QUEUE_CAPACITY);
        //活跃时间
        taskExecutor.setKeepAliveSeconds(KEEP_ALIVE_SECONDS);
        // 对拒绝task的处理策略
        //(1) 默认的ThreadPoolExecutor.AbortPolicy   处理程序遭到拒绝将抛出运行时RejectedExecutionException;
        //(2) ThreadPoolExecutor.CallerRunsPolicy 线程调用运行该任务的 execute 本身。此策略提供简单的反馈控制机制，能够减缓新任务的提交速度
        //(3) ThreadPoolExecutor.DiscardPolicy  不能执行的任务将被删除;
        //(4) ThreadPoolExecutor.DiscardOldestPolicy  如果执行程序尚未关闭，则位于工作队列头部的任务将被删除，然后重试执行程序（如果再次失败，则重复此过程）
        taskExecutor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 线程名前缀,方便排查问题
        taskExecutor.setThreadNamePrefix("CommonThread-");
        // 注意一定要初始化
        taskExecutor.initialize();

        return taskExecutor;

    }

    /**
     * 线程池监控
     * @param executor
     */
    private void registerThreadPoolMonitor(ThreadPoolExecutor executor) {
        // 定时记录线程池状态
        ScheduledExecutorService monitorExecutor = Executors.newSingleThreadScheduledExecutor();
        monitorExecutor.scheduleAtFixedRate(() -> {
            log.info("ThreadPool Monitor: Active={}, PoolSize={}, QueueSize={}, Completed={}",
                    executor.getActiveCount(),
                    executor.getPoolSize(),
                    executor.getQueue().size(),
                    executor.getCompletedTaskCount());

            // 告警阈值：当队列大小超过80%时发出警告
            if (executor.getQueue().size() > QUEUE_CAPACITY * 0.8) {
                log.warn("ThreadPool queue is approaching capacity: {} / {}",
                        executor.getQueue().size(), QUEUE_CAPACITY);
                // 可以添加短信/邮件告警
            }
        }, 1, 1, TimeUnit.MINUTES);
    }

    /**
     *  异步任务中异常处理
     * @return
     */
    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return new AsyncUncaughtExceptionHandler() {

            @Override
            public void handleUncaughtException(Throwable arg0, Method arg1, Object... arg2) {
                log.error("==========================" + arg0.getMessage() + "=======================", arg0);
                log.error("exception method:" + arg1.getName());
            }
        };
    }
}
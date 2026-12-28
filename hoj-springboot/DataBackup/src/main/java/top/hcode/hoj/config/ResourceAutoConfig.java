package top.hcode.hoj.config;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;
import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;

/**
 * 服务器资源自动检测与动态配置
 * 根据服务器实际资源自动调整连接池大小等参数
 *
 * @Author HOJ Team
 * @Date 2024
 */
@Configuration
@ConfigurationProperties(prefix = "hoj.resource")
@Data
@Slf4j(topic = "hoj")
public class ResourceAutoConfig {

    // 服务器类型枚举
    public enum ServerType {
        MICRO(2048, 1),      // 2GB 及以下
        SMALL(4096, 2),      // 4GB
        MEDIUM(8192, 4),     // 8GB
        LARGE(16384, 8),     // 16GB
        XLARGE(Integer.MAX_VALUE, 16); // 16GB+

        private final int maxMemoryMB;
        private final int defaultCpuCores;

        ServerType(int maxMemoryMB, int defaultCpuCores) {
            this.maxMemoryMB = maxMemoryMB;
            this.defaultCpuCores = defaultCpuCores;
        }
    }

    // 是否启用自动检测（默认启用）
    @Value("${hoj.resource.auto-detect:true}")
    private boolean autoDetect;

    // 手动指定的服务器类型（可选，优先级高于自动检测）
    @Value("${hoj.resource.server-type:}")
    private String manualServerType;

    // 检测到的服务器类型
    private ServerType detectedServerType;

    // 系统总内存（MB）
    private long totalMemoryMB;

    // CPU 核心数
    private int cpuCores;

    // 动态计算的数据库连接池配置
    private int dbInitialSize;
    private int dbMinIdle;
    private int dbMaxActive;

    // 动态计算的 Redis 连接池配置
    private int redisMinIdle;
    private int redisMaxIdle;
    private int redisMaxActive;

    // 动态计算的判题并发配置
    private int maxJudgeTaskNum;
    private int maxRemoteJudgeTaskNum;

    // 动态计算的线程池配置
    private int asyncThreadCoreSize;
    private int asyncThreadMaxSize;
    private int asyncThreadQueueCapacity;

    @PostConstruct
    public void init() {
        if (autoDetect) {
            detectServerResources();
            calculateDynamicConfig();
            logConfig();
        } else {
            log.info("[ResourceAutoConfig] 自动检测已禁用，使用默认配置");
        }
    }

    /**
     * 检测服务器资源
     */
    private void detectServerResources() {
        // 获取 JVM 可用内存（近似系统内存）
        long jvmMaxMemory = Runtime.getRuntime().maxMemory();
        totalMemoryMB = jvmMaxMemory / (1024 * 1024);

        // 尝试获取更准确的系统内存
        try {
            OperatingSystemMXBean osBean = ManagementFactory.getOperatingSystemMXBean();
            if (osBean instanceof com.sun.management.OperatingSystemMXBean) {
                com.sun.management.OperatingSystemMXBean sunOsBean =
                    (com.sun.management.OperatingSystemMXBean) osBean;
                long totalPhysicalMemory = sunOsBean.getTotalPhysicalMemorySize();
                totalMemoryMB = totalPhysicalMemory / (1024 * 1024);
            }
        } catch (Exception e) {
            log.warn("[ResourceAutoConfig] 无法获取物理内存，使用 JVM 最大内存估算: {}MB", totalMemoryMB);
        }

        // 获取 CPU 核心数
        cpuCores = Runtime.getRuntime().availableProcessors();

        // 确定服务器类型
        if (manualServerType != null && !manualServerType.isEmpty()) {
            try {
                detectedServerType = ServerType.valueOf(manualServerType.toUpperCase());
                log.info("[ResourceAutoConfig] 使用手动指定的服务器类型: {}", detectedServerType);
            } catch (IllegalArgumentException e) {
                log.warn("[ResourceAutoConfig] 无效的手动服务器类型: {}, 使用自动检测", manualServerType);
                detectedServerType = detectServerType(totalMemoryMB);
            }
        } else {
            detectedServerType = detectServerType(totalMemoryMB);
        }

        log.info("[ResourceAutoConfig] 检测到服务器资源: {}核CPU, {}MB内存, 类型: {}",
            cpuCores, totalMemoryMB, detectedServerType);
    }

    /**
     * 根据内存大小确定服务器类型
     */
    private ServerType detectServerType(long memoryMB) {
        if (memoryMB <= ServerType.MICRO.maxMemoryMB) {
            return ServerType.MICRO;
        } else if (memoryMB <= ServerType.SMALL.maxMemoryMB) {
            return ServerType.SMALL;
        } else if (memoryMB <= ServerType.MEDIUM.maxMemoryMB) {
            return ServerType.MEDIUM;
        } else if (memoryMB <= ServerType.LARGE.maxMemoryMB) {
            return ServerType.LARGE;
        } else {
            return ServerType.XLARGE;
        }
    }

    /**
     * 根据服务器类型计算动态配置
     */
    private void calculateDynamicConfig() {
        switch (detectedServerType) {
            case MICRO:
                // 2GB 及以下：极限优化
                dbInitialSize = 1;
                dbMinIdle = 1;
                dbMaxActive = 10;
                redisMinIdle = 1;
                redisMaxIdle = 5;
                redisMaxActive = 10;
                maxJudgeTaskNum = 1;
                maxRemoteJudgeTaskNum = 1;
                asyncThreadCoreSize = 1;
                asyncThreadMaxSize = 2;
                asyncThreadQueueCapacity = 50;
                break;

            case SMALL:
                // 4GB：小型服务器
                dbInitialSize = 2;
                dbMinIdle = 2;
                dbMaxActive = 20;
                redisMinIdle = 2;
                redisMaxIdle = 10;
                redisMaxActive = 20;
                maxJudgeTaskNum = 2;
                maxRemoteJudgeTaskNum = 2;
                asyncThreadCoreSize = 2;
                asyncThreadMaxSize = 4;
                asyncThreadQueueCapacity = 100;
                break;

            case MEDIUM:
                // 8GB：中型服务器
                dbInitialSize = 5;
                dbMinIdle = 5;
                dbMaxActive = 50;
                redisMinIdle = 5;
                redisMaxIdle = 20;
                redisMaxActive = 50;
                maxJudgeTaskNum = 4;
                maxRemoteJudgeTaskNum = 4;
                asyncThreadCoreSize = 4;
                asyncThreadMaxSize = 8;
                asyncThreadQueueCapacity = 200;
                break;

            case LARGE:
                // 16GB：大型服务器
                dbInitialSize = 10;
                dbMinIdle = 10;
                dbMaxActive = 100;
                redisMinIdle = 10;
                redisMaxIdle = 50;
                redisMaxActive = 100;
                maxJudgeTaskNum = 8;
                maxRemoteJudgeTaskNum = 8;
                asyncThreadCoreSize = 8;
                asyncThreadMaxSize = 16;
                asyncThreadQueueCapacity = 500;
                break;

            case XLARGE:
                // 16GB+：超大型服务器，根据 CPU 核心数动态计算
                dbInitialSize = 20;
                dbMinIdle = 20;
                dbMaxActive = 200;
                redisMinIdle = 20;
                redisMaxIdle = 100;
                redisMaxActive = 200;
                maxJudgeTaskNum = cpuCores * 2;
                maxRemoteJudgeTaskNum = cpuCores * 2;
                asyncThreadCoreSize = cpuCores;
                asyncThreadMaxSize = cpuCores * 2;
                asyncThreadQueueCapacity = 1000;
                break;

            default:
                // 默认使用小型服务器配置
                calculateDefaultConfig();
                break;
        }
    }

    /**
     * 默认配置（小型服务器）
     */
    private void calculateDefaultConfig() {
        dbInitialSize = 2;
        dbMinIdle = 2;
        dbMaxActive = 20;
        redisMinIdle = 2;
        redisMaxIdle = 10;
        redisMaxActive = 20;
        maxJudgeTaskNum = 2;
        maxRemoteJudgeTaskNum = 2;
        asyncThreadCoreSize = 2;
        asyncThreadMaxSize = 4;
        asyncThreadQueueCapacity = 100;
    }

    /**
     * 输出配置日志
     */
    private void logConfig() {
        log.info("[ResourceAutoConfig] ===== 动态配置结果 =====");
        log.info("[ResourceAutoConfig] 数据库连接池: initial={}, minIdle={}, maxActive={}",
            dbInitialSize, dbMinIdle, dbMaxActive);
        log.info("[ResourceAutoConfig] Redis连接池: minIdle={}, maxIdle={}, maxActive={}",
            redisMinIdle, redisMaxIdle, redisMaxActive);
        log.info("[ResourceAutoConfig] 判题并发: maxTask={}, maxRemoteTask={}",
            maxJudgeTaskNum, maxRemoteJudgeTaskNum);
        log.info("[ResourceAutoConfig] 异步线程池: core={}, max={}, queue={}",
            asyncThreadCoreSize, asyncThreadMaxSize, asyncThreadQueueCapacity);
        log.info("[ResourceAutoConfig] ==========================");
    }

    /**
     * 获取推荐的 JVM 堆内存大小（MB）
     */
    public int getRecommendedHeapMemoryMB() {
        // 根据服务器类型返回推荐的堆内存大小
        switch (detectedServerType) {
            case MICRO:
                return 256;
            case SMALL:
                return 384;
            case MEDIUM:
                return 768;
            case LARGE:
                return 1536;
            case XLARGE:
                return 2048;
            default:
                return 384;
        }
    }

    /**
     * 获取推荐的元空间大小（MB）
     */
    public int getRecommendedMetaspaceMB() {
        switch (detectedServerType) {
            case MICRO:
                return 32;
            case SMALL:
                return 64;
            case MEDIUM:
                return 128;
            case LARGE:
                return 256;
            case XLARGE:
                return 512;
            default:
                return 64;
        }
    }

    /**
     * 获取服务器资源摘要（用于健康检查接口）
     */
    public String getResourceSummary() {
        return String.format("Server: %d cores, %d MB memory, Type: %s | " +
            "DB Pool: %d/%d/%d | Redis Pool: %d/%d/%d | Judge: %d/%d",
            cpuCores, totalMemoryMB, detectedServerType,
            dbInitialSize, dbMinIdle, dbMaxActive,
            redisMinIdle, redisMaxIdle, redisMaxActive,
            maxJudgeTaskNum, maxRemoteJudgeTaskNum);
    }
}
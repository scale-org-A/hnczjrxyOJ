package top.hcode.hoj.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisPassword;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.jedis.JedisConnectionFactory;
import org.springframework.util.StringUtils;
import redis.clients.jedis.JedisPoolConfig;

import java.util.Optional;

/**
 * @Author: Himit_ZH
 * @Date: 2021/5/21 15:53
 * @Description: Redis 连接池配置，支持动态资源检测
 */
@Configuration
@Slf4j(topic = "hoj")
class RedisAutoConfig {

    @Value("${spring.redis.jedis.pool.max-active:200}")
    private Integer maxActive;
    @Value("${spring.redis.jedis.pool.max-idle:50}")
    private Integer maxIdle;
    @Value("${spring.redis.jedis.pool.max-wait:-1}")
    private Long maxWait;
    @Value("${spring.redis.jedis.pool.min-idle:10}")
    private Integer minIdle;

    @Value("${redis-host:49.233.191.26}")
    private String redisHost;
    @Value("${redis-port:6379}")
    private Integer redisPort;
    @Value("${redis-password:}")
    private String redisPassword;

    @Autowired
    private JedisPoolConfigure jedisPoolConfigure;

    @Autowired(required = false)
    private ResourceAutoConfig resourceAutoConfig;


    @Bean
    public RedisConnectionFactory redisConnectionFactory(JedisPoolConfig jedisPool,
                                                         RedisStandaloneConfiguration jedisConfig) {
        JedisConnectionFactory connectionFactory = new JedisConnectionFactory(jedisConfig);
        connectionFactory.setPoolConfig(jedisPool);
        return connectionFactory;
    }

    @Bean
    public JedisPoolConfig jedisPool() {
        // 使用动态检测的连接池配置（如果启用）
        int effectiveMinIdle = minIdle;
        int effectiveMaxIdle = maxIdle;
        int effectiveMaxActive = maxActive;

        if (resourceAutoConfig != null && resourceAutoConfig.isAutoDetect()) {
            effectiveMinIdle = resourceAutoConfig.getRedisMinIdle();
            effectiveMaxIdle = resourceAutoConfig.getRedisMaxIdle();
            effectiveMaxActive = resourceAutoConfig.getRedisMaxActive();
            log.info("[Redis] [Dynamic Pool] 使用动态检测的连接池配置: minIdle={}, maxIdle={}, maxActive={}",
                effectiveMinIdle, effectiveMaxIdle, effectiveMaxActive);
        }

        JedisPoolConfig jedisPoolConfig = new JedisPoolConfig();
        jedisPoolConfig.setMaxIdle(effectiveMaxIdle);
        jedisPoolConfig.setMaxWaitMillis(maxWait);
        jedisPoolConfig.setMaxTotal(effectiveMaxActive);
        jedisPoolConfig.setMinIdle(effectiveMinIdle);
        return jedisPoolConfig;
    }

    @Bean
    @RefreshScope
    public RedisStandaloneConfiguration jedisConfig() {
        log.info("[Redis] Host: {}, Port: {}", redisHost, redisPort);
        RedisStandaloneConfiguration config = new RedisStandaloneConfiguration();
        config.setHostName(Optional.ofNullable(jedisPoolConfigure.getHost()).orElseGet(() -> redisHost));
        config.setPort(Optional.ofNullable(jedisPoolConfigure.getPort()).orElseGet(() -> redisPort));
        String password = Optional.ofNullable(jedisPoolConfigure.getPassword())
                .filter(StringUtils::hasText)
                .orElse(redisPassword);
        if (StringUtils.hasText(password)) {
            config.setPassword(RedisPassword.of(password));
        }
        return config;
    }

}

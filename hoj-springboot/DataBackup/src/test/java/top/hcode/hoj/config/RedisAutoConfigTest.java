package top.hcode.hoj.config;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RedisAutoConfigTest {

    @Test
    void jedisConfigShouldPreferDynamicPasswordWhenPresent() {
        RedisAutoConfig redisAutoConfig = new RedisAutoConfig();
        JedisPoolConfigure jedisPoolConfigure = new JedisPoolConfigure();
        jedisPoolConfigure.setHost("redis.internal");
        jedisPoolConfigure.setPort(6380);
        jedisPoolConfigure.setPassword("dynamic-secret");

        ReflectionTestUtils.setField(redisAutoConfig, "redisHost", "127.0.0.1");
        ReflectionTestUtils.setField(redisAutoConfig, "redisPort", 6379);
        ReflectionTestUtils.setField(redisAutoConfig, "redisPassword", "fallback-secret");
        ReflectionTestUtils.setField(redisAutoConfig, "jedisPoolConfigure", jedisPoolConfigure);

        RedisStandaloneConfiguration redisConfig = redisAutoConfig.jedisConfig();

        assertEquals("redis.internal", redisConfig.getHostName());
        assertEquals(6380, redisConfig.getPort());
        assertTrue(redisConfig.getPassword().isPresent());
        assertArrayEquals("dynamic-secret".toCharArray(), redisConfig.getPassword().get());
    }

    @Test
    void jedisConfigShouldFallbackToLocalPasswordWhenDynamicPasswordMissing() {
        RedisAutoConfig redisAutoConfig = new RedisAutoConfig();
        JedisPoolConfigure jedisPoolConfigure = new JedisPoolConfigure();

        ReflectionTestUtils.setField(redisAutoConfig, "redisHost", "127.0.0.1");
        ReflectionTestUtils.setField(redisAutoConfig, "redisPort", 6379);
        ReflectionTestUtils.setField(redisAutoConfig, "redisPassword", "fallback-secret");
        ReflectionTestUtils.setField(redisAutoConfig, "jedisPoolConfigure", jedisPoolConfigure);

        RedisStandaloneConfiguration redisConfig = redisAutoConfig.jedisConfig();

        assertEquals("127.0.0.1", redisConfig.getHostName());
        assertEquals(6379, redisConfig.getPort());
        assertTrue(redisConfig.getPassword().isPresent());
        assertArrayEquals("fallback-secret".toCharArray(), redisConfig.getPassword().get());
    }
}

package top.hcode.hoj.config;

import org.apache.shiro.mgt.DefaultSessionStorageEvaluator;
import org.apache.shiro.mgt.DefaultSubjectDAO;
import org.apache.shiro.mgt.SecurityManager;
import org.apache.shiro.spring.security.interceptor.AuthorizationAttributeSourceAdvisor;
import org.apache.shiro.spring.web.ShiroFilterFactoryBean;
import org.apache.shiro.spring.web.config.DefaultShiroFilterChainDefinition;
import org.apache.shiro.spring.web.config.ShiroFilterChainDefinition;
import org.apache.shiro.web.mgt.DefaultWebSecurityManager;
import org.springframework.aop.framework.autoproxy.DefaultAdvisorAutoProxyCreator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import top.hcode.hoj.shiro.AccountRealm;
import top.hcode.hoj.shiro.JwtFilter;
import top.hcode.hoj.shiro.ShiroCacheManager;
import top.hcode.hoj.shiro.ShiroConstant;
import top.hcode.hoj.utils.RedisUtils;

import javax.servlet.Filter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Shiro安全配置类
 */
@Configuration
public class ShiroConfig {

    @Autowired
    private JwtFilter jwtFilter;  // JWT认证过滤器

    @Autowired
    private RedisUtils redisUtils; // Redis工具类

    @Value("${hoj.jwt.expire:7200000}")
    private long expire; // JWT过期时间（默认2小时）

    /**
     * 配置安全管理器
     * @param accountRealm 自定义的Realm实现
     * @return 安全管理器实例
     */
    @Bean
    public DefaultWebSecurityManager securityManager(AccountRealm accountRealm) {
        DefaultWebSecurityManager securityManager = new DefaultWebSecurityManager(accountRealm);

        // 配置Shiro缓存管理器（使用Redis）
        ShiroCacheManager shiroCacheManager = new ShiroCacheManager();
        shiroCacheManager.setCacheLive(expire); // 设置缓存存活时间
        shiroCacheManager.setCacheKeyPrefix(ShiroConstant.SHIRO_AUTHORIZATION_CACHE); // 缓存键前缀
        shiroCacheManager.setRedisUtils(redisUtils); // 注入Redis工具
        securityManager.setCacheManager(shiroCacheManager);

        // 关闭Shiro自带的session管理
        DefaultSubjectDAO subjectDAO = new DefaultSubjectDAO();
        DefaultSessionStorageEvaluator sessionStorageEvaluator = new DefaultSessionStorageEvaluator();
        sessionStorageEvaluator.setSessionStorageEnabled(false); // 禁用session存储
        subjectDAO.setSessionStorageEvaluator(sessionStorageEvaluator);
        securityManager.setSubjectDAO(subjectDAO);

        return securityManager;
    }

    /**
     * 配置过滤链定义
     * @return 过滤链定义实例
     */
    @Bean
    public ShiroFilterChainDefinition shiroFilterChainDefinition() {
        DefaultShiroFilterChainDefinition chainDefinition = new DefaultShiroFilterChainDefinition();
        // 所有请求都通过jwt过滤器
        chainDefinition.addPathDefinitions(new LinkedHashMap<String, String>() {{
            put("/**", "jwt"); // JWT过滤器处理所有请求
        }});
        return chainDefinition;
    }

    /**
     * 配置Shiro过滤器工厂
     * @param securityManager 安全管理器
     * @param shiroFilterChainDefinition 过滤链定义
     * @return Shiro过滤器工厂实例
     */
    @Bean("shiroFilterFactoryBean")
    public ShiroFilterFactoryBean shiroFilterFactoryBean(SecurityManager securityManager,
                                                         ShiroFilterChainDefinition shiroFilterChainDefinition) {
        ShiroFilterFactoryBean shiroFilter = new ShiroFilterFactoryBean();
        shiroFilter.setSecurityManager(securityManager);

        // 注册自定义过滤器
        Map<String, Filter> filters = new HashMap<>();
        filters.put("jwt", jwtFilter); // 添加JWT过滤器
        shiroFilter.setFilters(filters);

        // 设置过滤链映射
        shiroFilter.setFilterChainDefinitionMap(
            shiroFilterChainDefinition.getFilterChainMap());

        return shiroFilter;
    }

    // 以下配置支持Shiro注解
    @Bean
    public AuthorizationAttributeSourceAdvisor authorizationAttributeSourceAdvisor(SecurityManager securityManager) {
        AuthorizationAttributeSourceAdvisor advisor = new AuthorizationAttributeSourceAdvisor();
        advisor.setSecurityManager(securityManager);
        return advisor;
    }

    @Bean
    public static DefaultAdvisorAutoProxyCreator getDefaultAdvisorAutoProxyCreator() {
        DefaultAdvisorAutoProxyCreator creator = new DefaultAdvisorAutoProxyCreator();
        creator.setProxyTargetClass(true); // 强制使用CGLIB代理
        return creator;
    }
}

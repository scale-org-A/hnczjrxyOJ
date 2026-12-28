package top.hcode.hoj.schedule;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import top.hcode.hoj.utils.RedisUtils;

import java.util.Set;

@Slf4j
@Component
public class AnalysisCacheRefreshTask {

    @Autowired
    private RedisUtils redisUtils;

    private static final String TRACKED_GROUPS_KEY = "class-analysis:tracked-groups";

    // 每30分钟刷新一次被访问过的班级分析缓存
    @Scheduled(fixedRate = 1800000)
    public void refreshAnalysisCache() {
        try {
            Set<Object> groupIds = redisUtils.sGet(TRACKED_GROUPS_KEY);
            if (groupIds == null || groupIds.isEmpty()) {
                return;
            }

            for (Object gidObj : groupIds) {
                String gid = gidObj.toString();
                String statsKey = "class-analysis:" + gid;
                String timeKey = "class-analysis:time:" + gid;

                // 只刷新即将过期的缓存（剩余时间小于5分钟）
                Long ttl = redisUtils.getExpire(statsKey);
                if (ttl != null && ttl > 0 && ttl < 300) {
                    log.info("预刷新班级 {} 的分析缓存", gid);
                    redisUtils.del(statsKey, "class-analysis:ai:" + gid, timeKey);
                }
            }
        } catch (Exception e) {
            log.error("刷新分析缓存失败: {}", e.getMessage());
        }
    }
}

package top.hcode.hoj.manager.oj;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.apache.shiro.subject.Subject;
import org.apache.shiro.util.ThreadContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;
import top.hcode.hoj.config.NacosSwitchConfig;
import top.hcode.hoj.config.SwitchConfig;
import top.hcode.hoj.config.WebConfig;
import top.hcode.hoj.dao.judge.JudgeEntityService;
import top.hcode.hoj.pojo.entity.judge.Judge;
import top.hcode.hoj.pojo.vo.SubmissionStatisticsVO;
import top.hcode.hoj.utils.Constants;
import top.hcode.hoj.utils.RedisUtils;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HomeManagerTest {

    @Mock
    private JudgeEntityService judgeEntityService;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    @Mock
    private NacosSwitchConfig nacosSwitchConfig;

    private HomeManager homeManager;

    @BeforeEach
    void setUp() {
        homeManager = new HomeManager();
        RedisUtils redisUtils = new RedisUtils();
        redisUtils.setRedisTemplate(redisTemplate);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        ReflectionTestUtils.setField(homeManager, "judgeEntityService", judgeEntityService);
        ReflectionTestUtils.setField(homeManager, "redisUtils", redisUtils);
        ReflectionTestUtils.setField(homeManager, "nacosSwitchConfig", nacosSwitchConfig);
    }

    @AfterEach
    void tearDown() {
        ThreadContext.unbindSubject();
    }

    @Test
    void getLastWeekSubmissionStatisticsShouldFallbackToDatabaseWhenCacheReadFails() {
        bindSubject(false);
        when(valueOperations.get("home_submission_statistics"))
                .thenThrow(new RuntimeException("NOAUTH Authentication required."));
        when(judgeEntityService.list(any(QueryWrapper.class))).thenReturn(buildTodayJudges());

        SubmissionStatisticsVO result = homeManager.getLastWeekSubmissionStatistics(false);

        assertNotNull(result);
        assertEquals(Long.valueOf(1L), result.getAcCountList().get(6));
        assertEquals(Long.valueOf(2L), result.getTotalCountList().get(6));
        verify(judgeEntityService).list(any(QueryWrapper.class));
        verify(valueOperations).set(eq("home_submission_statistics"), any(SubmissionStatisticsVO.class), eq(1800L), eq(TimeUnit.SECONDS));
    }

    @Test
    void getLastWeekSubmissionStatisticsShouldStillReturnDatabaseResultWhenCacheWriteFails() {
        bindSubject(false);
        when(valueOperations.get("home_submission_statistics")).thenReturn(null);
        when(judgeEntityService.list(any(QueryWrapper.class))).thenReturn(buildTodayJudges());
        doThrow(new RuntimeException("Redis write failed"))
                .when(valueOperations)
                .set(eq("home_submission_statistics"), any(SubmissionStatisticsVO.class), eq(1800L), eq(TimeUnit.SECONDS));

        SubmissionStatisticsVO result = homeManager.getLastWeekSubmissionStatistics(false);

        assertNotNull(result);
        assertEquals(Long.valueOf(1L), result.getAcCountList().get(6));
        assertEquals(Long.valueOf(2L), result.getTotalCountList().get(6));
        verify(judgeEntityService).list(any(QueryWrapper.class));
        verify(valueOperations).set(eq("home_submission_statistics"), any(SubmissionStatisticsVO.class), eq(1800L), eq(TimeUnit.SECONDS));
    }

    @Test
    void getWebConfigShouldHandleNullOptionalFields() {
        WebConfig webConfig = new WebConfig();
        webConfig.setBaseUrl("http://49.233.191.26");
        webConfig.setName("河南财政金融学院OJ系统");
        webConfig.setShortName("河南财政金融学院OJ系统");
        webConfig.setDescription("河南财政金融学院OJ系统");
        webConfig.setEmailUsername(null);
        webConfig.setRecordName(null);
        webConfig.setRecordUrl(null);
        webConfig.setProjectName("河南财政金融学院OJ系统");
        webConfig.setProjectUrl("https://www.hafu.edu.cn");

        SwitchConfig switchConfig = new SwitchConfig();
        when(nacosSwitchConfig.getWebConfig()).thenReturn(webConfig);
        when(nacosSwitchConfig.getSwitchConfig()).thenReturn(switchConfig);

        Map<Object, Object> result = assertDoesNotThrow(() -> homeManager.getWebConfig());

        assertEquals("", result.get("email"));
        assertEquals("", result.get("recordName"));
        assertEquals("", result.get("recordUrl"));
    }

    private void bindSubject(boolean isRoot) {
        Subject subject = mock(Subject.class);
        when(subject.hasRole("root")).thenReturn(isRoot);
        ThreadContext.bind(subject);
    }

    private List<Judge> buildTodayJudges() {
        Date now = new Date();
        return Arrays.asList(
                new Judge()
                        .setStatus(Constants.Judge.STATUS_ACCEPTED.getStatus())
                        .setGmtCreate(now),
                new Judge()
                        .setStatus(Constants.Judge.STATUS_WRONG_ANSWER.getStatus())
                        .setGmtCreate(now));
    }
}

package top.hcode.hoj.service.oj.impl;

import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.shiro.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.dao.judge.JudgeEntityService;
import top.hcode.hoj.dao.problem.ProblemEntityService;
import top.hcode.hoj.dao.user.UserAcproblemEntityService;
import top.hcode.hoj.dao.user.UserInfoEntityService;
import top.hcode.hoj.pojo.dto.AIRequestDTO;
import top.hcode.hoj.pojo.dto.UserSubmissionAnalysisDTO;
import top.hcode.hoj.pojo.entity.judge.Judge;
import top.hcode.hoj.pojo.entity.problem.Problem;
import top.hcode.hoj.pojo.entity.user.UserAcproblem;
import top.hcode.hoj.pojo.entity.user.UserInfo;
import top.hcode.hoj.pojo.vo.UserSubmissionAnalysisVO;
import top.hcode.hoj.service.oj.AIService;
import top.hcode.hoj.service.oj.UserAnalysisService;
import top.hcode.hoj.shiro.AccountProfile;
import top.hcode.hoj.utils.Constants;
import top.hcode.hoj.utils.ShiroUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 用户答题分析服务实现
 */
@Slf4j
@Service
public class UserAnalysisServiceImpl implements UserAnalysisService {

    @Autowired
    private JudgeEntityService judgeEntityService;

    @Autowired
    private UserAcproblemEntityService userAcproblemEntityService;

    @Autowired
    private ProblemEntityService problemEntityService;

    @Autowired
    private UserInfoEntityService userInfoEntityService;

    @Autowired
    private AIService aiService;

    @Override
    public CommonResult<UserSubmissionAnalysisVO> getUserSubmissionAnalysis() {
        UserSubmissionAnalysisVO result = new UserSubmissionAnalysisVO();

        // 检查用户是否登录
        if (!SecurityUtils.getSubject().isAuthenticated()) {
            result.setIsLoggedIn(false);
            return CommonResult.successResponse(result);
        }

        result.setIsLoggedIn(true);

        // 获取当前用户信息
        AccountProfile profile = ShiroUtils.getProfile();
        String uid = profile.getUid();
        String username = profile.getUsername();

        // 收集统计数据
        UserSubmissionAnalysisDTO statistics = collectStatistics(uid, username);
        result.setStatistics(statistics);

        // 生成AI分析
        String aiAnalysis = generateAIAnalysis(statistics);
        result.setAiAnalysis(aiAnalysis);
        result.setAnalysisTime(System.currentTimeMillis());

        return CommonResult.successResponse(result);
    }

    private UserSubmissionAnalysisDTO collectStatistics(String uid, String username) {
        UserSubmissionAnalysisDTO dto = new UserSubmissionAnalysisDTO();
        dto.setUid(uid);
        dto.setUsername(username);

        log.info("开始收集用户 {} (uid={}) 的答题统计数据", username, uid);

        // 1. 获取用户所有提交记录（包括比赛和训练）
        QueryWrapper<Judge> judgeQueryWrapper = new QueryWrapper<>();
        judgeQueryWrapper.eq("uid", uid);
        List<Judge> allSubmissions = judgeEntityService.list(judgeQueryWrapper);

        log.info("用户 {} 查询到 {} 条提交记录", username, allSubmissions.size());

        // 2. 计算总提交数和AC数
        int totalSubmissions = allSubmissions.size();
        long acCount = allSubmissions.stream()
                .filter(j -> j.getStatus() != null && j.getStatus().equals(Constants.Judge.STATUS_ACCEPTED.getStatus()))
                .count();

        dto.setTotalSubmissions(totalSubmissions);
        dto.setAcSubmissions((int) acCount);
        dto.setAcRate(totalSubmissions > 0 ? (double) acCount / totalSubmissions * 100 : 0);

        // 3. 状态分布
        Map<String, Integer> statusDistribution = new HashMap<>();
        Map<Integer, String> statusNames = new HashMap<>();
        statusNames.put(Constants.Judge.STATUS_ACCEPTED.getStatus(), "AC");
        statusNames.put(Constants.Judge.STATUS_WRONG_ANSWER.getStatus(), "WA");
        statusNames.put(Constants.Judge.STATUS_TIME_LIMIT_EXCEEDED.getStatus(), "TLE");
        statusNames.put(Constants.Judge.STATUS_MEMORY_LIMIT_EXCEEDED.getStatus(), "MLE");
        statusNames.put(Constants.Judge.STATUS_RUNTIME_ERROR.getStatus(), "RE");
        statusNames.put(Constants.Judge.STATUS_COMPILE_ERROR.getStatus(), "CE");
        statusNames.put(Constants.Judge.STATUS_PARTIAL_ACCEPTED.getStatus(), "PA");

        for (Judge judge : allSubmissions) {
            if (judge.getStatus() != null) {
                String statusName = statusNames.getOrDefault(judge.getStatus(), "Other");
                statusDistribution.merge(statusName, 1, Integer::sum);
            }
        }
        dto.setStatusDistribution(statusDistribution);

        // 4. 语言分布
        Map<String, Integer> languageDistribution = allSubmissions.stream()
                .filter(j -> j.getLanguage() != null)
                .collect(Collectors.groupingBy(
                        Judge::getLanguage,
                        Collectors.collectingAndThen(Collectors.counting(), Long::intValue)
                ));
        dto.setLanguageDistribution(languageDistribution);

        // 5. 已解决题目
        QueryWrapper<UserAcproblem> acQueryWrapper = new QueryWrapper<>();
        acQueryWrapper.eq("uid", uid);
        List<UserAcproblem> acProblems = userAcproblemEntityService.list(acQueryWrapper);
        dto.setSolvedCount(acProblems.size());

        // 6. 难度分布
        Map<Integer, Integer> difficultyDistribution = new HashMap<>();
        Set<Long> solvedPids = acProblems.stream()
                .map(UserAcproblem::getPid)
                .collect(Collectors.toSet());

        if (!solvedPids.isEmpty()) {
            QueryWrapper<Problem> problemQueryWrapper = new QueryWrapper<>();
            problemQueryWrapper.in("id", solvedPids);
            problemQueryWrapper.select("id", "difficulty");
            List<Problem> problems = problemEntityService.list(problemQueryWrapper);

            for (Problem problem : problems) {
                if (problem.getDifficulty() != null) {
                    difficultyDistribution.merge(problem.getDifficulty(), 1, Integer::sum);
                }
            }
        }
        dto.setDifficultyDistribution(difficultyDistribution);

        // 7. 最近7天提交趋势
        List<UserSubmissionAnalysisDTO.DailySubmissionVO> recentSubmissions = new ArrayList<>();
        Date now = new Date();
        for (int i = 6; i >= 0; i--) {
            Date dayStart = DateUtil.beginOfDay(DateUtil.offsetDay(now, -i));
            Date dayEnd = DateUtil.endOfDay(DateUtil.offsetDay(now, -i));

            final Date start = dayStart;
            final Date end = dayEnd;

            List<Judge> daySubmissions = allSubmissions.stream()
                    .filter(j -> j.getSubmitTime() != null
                            && !j.getSubmitTime().before(start)
                            && !j.getSubmitTime().after(end))
                    .collect(Collectors.toList());

            UserSubmissionAnalysisDTO.DailySubmissionVO dailyVO = new UserSubmissionAnalysisDTO.DailySubmissionVO();
            dailyVO.setDate(DateUtil.format(dayStart, "MM-dd"));
            dailyVO.setTotal(daySubmissions.size());
            dailyVO.setAc((int) daySubmissions.stream()
                    .filter(j -> j.getStatus() != null && j.getStatus().equals(Constants.Judge.STATUS_ACCEPTED.getStatus()))
                    .count());
            recentSubmissions.add(dailyVO);
        }
        dto.setRecentSubmissions(recentSubmissions);

        // 8. 获取最近错题（最近30天内，尝试过但未AC的题目）
        List<UserSubmissionAnalysisDTO.WrongProblemVO> recentWrongProblems = new ArrayList<>();
        Date thirtyDaysAgo = DateUtil.offsetDay(now, -30);

        // 获取最近30天的错误提交
        List<Judge> recentWrongSubmissions = allSubmissions.stream()
                .filter(j -> j.getStatus() != null
                        && !j.getStatus().equals(Constants.Judge.STATUS_ACCEPTED.getStatus())
                        && j.getSubmitTime() != null
                        && !j.getSubmitTime().before(thirtyDaysAgo))
                .collect(Collectors.toList());

        // 按题目分组统计错误次数
        Map<Long, List<Judge>> wrongByProblem = recentWrongSubmissions.stream()
                .filter(j -> j.getPid() != null)
                .collect(Collectors.groupingBy(Judge::getPid));

        // 获取已解决的题目ID
        Set<Long> solvedPidSet = new HashSet<>(solvedPids);

        // 统计尝试但未AC的题目
        int attemptedButNotSolved = 0;

        for (Map.Entry<Long, List<Judge>> entry : wrongByProblem.entrySet()) {
            Long pid = entry.getKey();
            List<Judge> wrongs = entry.getValue();

            // 如果这个题目已经AC了，跳过
            if (solvedPidSet.contains(pid)) {
                continue;
            }

            attemptedButNotSolved++;

            // 获取最后一次错误类型
            Judge lastWrong = wrongs.stream()
                    .max(Comparator.comparing(Judge::getSubmitTime))
                    .orElse(null);

            if (lastWrong != null) {
                UserSubmissionAnalysisDTO.WrongProblemVO wrongVO = new UserSubmissionAnalysisDTO.WrongProblemVO();
                wrongVO.setPid(pid);
                wrongVO.setDisplayId(lastWrong.getDisplayPid());
                wrongVO.setWrongCount(wrongs.size());
                wrongVO.setLastErrorType(statusNames.getOrDefault(lastWrong.getStatus(), "Other"));

                // 获取题目信息
                Problem problem = problemEntityService.getById(pid);
                if (problem != null) {
                    wrongVO.setTitle(problem.getTitle());
                    wrongVO.setDifficulty(problem.getDifficulty());
                }

                recentWrongProblems.add(wrongVO);
            }
        }

        // 按错误次数排序，取前10个
        recentWrongProblems.sort((a, b) -> b.getWrongCount() - a.getWrongCount());
        if (recentWrongProblems.size() > 10) {
            recentWrongProblems = recentWrongProblems.subList(0, 10);
        }

        dto.setRecentWrongProblems(recentWrongProblems);
        dto.setAttemptedButNotSolved(attemptedButNotSolved);

        return dto;
    }

    private String generateAIAnalysis(UserSubmissionAnalysisDTO statistics) {
        // 如果没有提交记录，返回空
        if (statistics.getTotalSubmissions() == null || statistics.getTotalSubmissions() == 0) {
            return null;
        }

        // 构建AI提示词
        String prompt = buildAnalysisPrompt(statistics);

        // 调用AI服务
        try {
            AIRequestDTO request = new AIRequestDTO();
            request.setFunctionType("submission-analysis");
            request.setContent(prompt);

            CommonResult<String> result = aiService.processAIRequest(request);
            return result.getData();
        } catch (Exception e) {
            log.error("AI分析生成失败", e);
            return generateFallbackAnalysis(statistics);
        }
    }

    private String buildAnalysisPrompt(UserSubmissionAnalysisDTO dto) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("请根据以下用户的OJ答题数据，提供一份详细的学习分析报告。\n\n");

        prompt.append("## 用户答题数据统计\n\n");
        prompt.append("- 用户名: ").append(dto.getUsername() != null ? dto.getUsername() : "用户").append("\n");
        prompt.append("- 总提交数: ").append(dto.getTotalSubmissions()).append("\n");
        prompt.append("- AC提交数: ").append(dto.getAcSubmissions()).append("\n");
        prompt.append(String.format("- AC率: %.2f%%\n", dto.getAcRate()));
        prompt.append("- 已解决题目数: ").append(dto.getSolvedCount()).append("\n\n");

        prompt.append("### 错误类型分布\n");
        if (dto.getStatusDistribution() != null && !dto.getStatusDistribution().isEmpty()) {
            dto.getStatusDistribution().forEach((status, count) -> {
                prompt.append("- ").append(status).append(": ").append(count).append("次\n");
            });
        }
        prompt.append("\n");

        prompt.append("### 编程语言使用情况\n");
        if (dto.getLanguageDistribution() != null && !dto.getLanguageDistribution().isEmpty()) {
            dto.getLanguageDistribution().forEach((lang, count) -> {
                prompt.append("- ").append(lang).append(": ").append(count).append("次\n");
            });
        }
        prompt.append("\n");

        prompt.append("### 题目难度分布(已解决)\n");
        if (dto.getDifficultyDistribution() != null && !dto.getDifficultyDistribution().isEmpty()) {
            Map<Integer, String> difficultyNames = new HashMap<>();
            difficultyNames.put(0, "简单");
            difficultyNames.put(1, "中等");
            difficultyNames.put(2, "困难");
            dto.getDifficultyDistribution().forEach((diff, count) -> {
                String name = difficultyNames.getOrDefault(diff, "难度" + diff);
                prompt.append("- ").append(name).append(": ").append(count).append("题\n");
            });
        }
        prompt.append("\n");

        prompt.append("### 最近7天提交趋势\n");
        if (dto.getRecentSubmissions() != null) {
            for (UserSubmissionAnalysisDTO.DailySubmissionVO day : dto.getRecentSubmissions()) {
                prompt.append("- ").append(day.getDate())
                        .append(": 提交").append(day.getTotal()).append("次, AC").append(day.getAc()).append("次\n");
            }
        }
        prompt.append("\n");

        // 添加错题分析
        if (dto.getRecentWrongProblems() != null && !dto.getRecentWrongProblems().isEmpty()) {
            prompt.append("### 最近错题分析（最近30天）\n");
            prompt.append("- 尝试但未AC的题目数: ").append(dto.getAttemptedButNotSolved()).append("题\n\n");

            Map<Integer, String> difficultyNames = new HashMap<>();
            difficultyNames.put(0, "简单");
            difficultyNames.put(1, "中等");
            difficultyNames.put(2, "困难");

            prompt.append("#### 错题详情（按错误次数排序）\n");
            for (UserSubmissionAnalysisDTO.WrongProblemVO wrong : dto.getRecentWrongProblems()) {
                String diffName = difficultyNames.getOrDefault(wrong.getDifficulty(), "未知");
                prompt.append("- **").append(wrong.getDisplayId() != null ? wrong.getDisplayId() : wrong.getPid())
                        .append("** (").append(wrong.getTitle() != null ? wrong.getTitle() : "未知题目").append(")\n");
                prompt.append("  - 难度: ").append(diffName).append("\n");
                prompt.append("  - 错误次数: ").append(wrong.getWrongCount()).append("次\n");
                prompt.append("  - 最近错误类型: ").append(wrong.getLastErrorType()).append("\n");
            }
            prompt.append("\n");
        }

        prompt.append("## 分析要求\n\n");
        prompt.append("请从以下几个方面进行分析：\n");
        prompt.append("1. **整体评价**: 对用户当前学习状态的整体评价（1-2句话）\n");
        prompt.append("2. **错误类型分析**: 根据错误类型分布，分析用户可能存在的问题\n");
        prompt.append("   - TLE多: 可能是算法效率问题，建议学习时间复杂度分析\n");
        prompt.append("   - WA多: 可能是逻辑理解或边界条件处理问题\n");
        prompt.append("   - RE多: 可能是代码健壮性问题，如数组越界、空指针等\n");
        prompt.append("   - CE多: 可能是语法掌握问题\n");
        prompt.append("3. **错题诊断**: 根据错题列表，分析用户在哪些类型的题目上遇到困难\n");
        prompt.append("4. **语言掌握**: 根据语言使用情况，分析用户的编程语言掌握程度\n");
        prompt.append("5. **难度分析**: 根据难度分布，给出进阶建议\n");
        prompt.append("6. **学习建议**: 给出3-5条具体、可操作的学习建议\n\n");
        prompt.append("请用中文回答，格式清晰，内容详实，语气亲切友好。");

        return prompt.toString();
    }

    private String generateFallbackAnalysis(UserSubmissionAnalysisDTO statistics) {
        // 当AI服务不可用时，生成基础分析
        StringBuilder analysis = new StringBuilder();
        analysis.append("### 基础数据分析\n\n");
        analysis.append(String.format("您的AC率为 **%.2f%%**，", statistics.getAcRate()));

        if (statistics.getAcRate() < 30) {
            analysis.append("建议多练习基础题目，注重理解题意和调试技巧。\n");
        } else if (statistics.getAcRate() < 60) {
            analysis.append("继续努力！可以尝试挑战一些中等难度的题目。\n");
        } else {
            analysis.append("表现不错！可以尝试挑战更难的题目来提升自己。\n");
        }

        return analysis.toString();
    }
}

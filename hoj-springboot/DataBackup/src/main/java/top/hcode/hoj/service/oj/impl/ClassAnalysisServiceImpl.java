package top.hcode.hoj.service.oj.impl;

import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.shiro.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.dao.group.GroupEntityService;
import top.hcode.hoj.dao.group.GroupMemberEntityService;
import top.hcode.hoj.dao.judge.JudgeEntityService;
import top.hcode.hoj.dao.problem.ProblemEntityService;
import top.hcode.hoj.dao.problem.ProblemTagEntityService;
import top.hcode.hoj.dao.user.UserAcproblemEntityService;
import top.hcode.hoj.dao.user.UserInfoEntityService;
import top.hcode.hoj.pojo.dto.AIRequestDTO;
import top.hcode.hoj.pojo.dto.ClassAnalysisDTO;
import top.hcode.hoj.pojo.entity.group.Group;
import top.hcode.hoj.pojo.entity.group.GroupMember;
import top.hcode.hoj.pojo.entity.judge.Judge;
import top.hcode.hoj.pojo.entity.problem.Problem;
import top.hcode.hoj.pojo.entity.problem.ProblemTag;
import top.hcode.hoj.pojo.entity.user.UserAcproblem;
import top.hcode.hoj.pojo.entity.user.UserInfo;
import top.hcode.hoj.pojo.vo.ClassAnalysisVO;
import top.hcode.hoj.service.oj.AIService;
import top.hcode.hoj.service.oj.ClassAnalysisService;
import top.hcode.hoj.shiro.AccountProfile;
import top.hcode.hoj.utils.Constants;
import top.hcode.hoj.utils.RedisUtils;
import top.hcode.hoj.utils.ShiroUtils;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * 班级答题分析服务实现
 */
@Slf4j
@Service
public class ClassAnalysisServiceImpl implements ClassAnalysisService {

    @Autowired
    private GroupEntityService groupEntityService;

    @Autowired
    private GroupMemberEntityService groupMemberEntityService;

    @Autowired
    private JudgeEntityService judgeEntityService;

    @Autowired
    private UserAcproblemEntityService userAcproblemEntityService;

    @Autowired
    private ProblemEntityService problemEntityService;

    @Autowired
    private ProblemTagEntityService problemTagEntityService;

    @Autowired
    private UserInfoEntityService userInfoEntityService;

    @Autowired
    private AIService aiService;

    @Autowired
    private RedisUtils redisUtils;

    private static final ObjectMapper objectMapper = new ObjectMapper();

    private static final String CACHE_KEY_PREFIX = "class-analysis:";
    private static final String TRACKED_GROUPS_KEY = "class-analysis:tracked-groups";
    private static final long STATS_CACHE_SECONDS = 1800; // 统计数据缓存30分钟
    private static final long AI_CACHE_SECONDS = 3600;    // AI分析缓存1小时

    // 管理员角色：4=管理员，5=超级管理员/创建者
    private static final Integer AUTH_ADMIN = 4;
    private static final Integer AUTH_OWNER = 5;

    @Override
    public CommonResult<ClassAnalysisVO> getManagedGroups() {
        ClassAnalysisVO vo = new ClassAnalysisVO();

        if (!SecurityUtils.getSubject().isAuthenticated()) {
            vo.setHasPermission(false);
            vo.setMessage("请先登录");
            return CommonResult.successResponse(vo);
        }

        AccountProfile profile = ShiroUtils.getProfile();
        String uid = profile.getUid();

        // 查询用户管理的班级
        QueryWrapper<GroupMember> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("uid", uid)
                .in("auth", Arrays.asList(AUTH_ADMIN, AUTH_OWNER));
        List<GroupMember> managedGroups = groupMemberEntityService.list(queryWrapper);

        if (managedGroups.isEmpty()) {
            vo.setHasPermission(false);
            vo.setMessage("您不是任何班级的管理员");
            return CommonResult.successResponse(vo);
        }

        vo.setHasPermission(true);
        List<ClassAnalysisVO.GroupInfo> groupInfos = new ArrayList<>();

        for (GroupMember gm : managedGroups) {
            ClassAnalysisVO.GroupInfo info = new ClassAnalysisVO.GroupInfo();
            info.setId(gm.getGid());

            // 获取班级名称
            Group group = groupEntityService.getById(gm.getGid());
            if (group != null) {
                info.setName(group.getName());
            }

            // 获取班级成员数
            QueryWrapper<GroupMember> memberQuery = new QueryWrapper<>();
            memberQuery.eq("gid", gm.getGid())
                    .in("auth", Arrays.asList(3, 4, 5)); // 正式成员
            int memberCount = groupMemberEntityService.count(memberQuery);

            info.setMemberCount(memberCount);
            groupInfos.add(info);
        }

        vo.setGroups(groupInfos);
        return CommonResult.successResponse(vo);
    }

    @Override
    public CommonResult<ClassAnalysisVO> getClassAnalysis(Long gid) {
        ClassAnalysisVO vo = new ClassAnalysisVO();

        if (!SecurityUtils.getSubject().isAuthenticated()) {
            vo.setHasPermission(false);
            vo.setMessage("请先登录");
            return CommonResult.successResponse(vo);
        }

        AccountProfile profile = ShiroUtils.getProfile();
        String uid = profile.getUid();

        // 验证权限
        if (!checkPermission(uid, gid)) {
            vo.setHasPermission(false);
            vo.setMessage("您没有权限查看该班级的分析");
            return CommonResult.successResponse(vo);
        }

        vo.setHasPermission(true);
        vo.setCurrentGid(gid);

        // 尝试从缓存读取
        String statsKey = CACHE_KEY_PREFIX + gid;
        String aiKey = CACHE_KEY_PREFIX + "ai:" + gid;

        try {
            Object cachedStats = redisUtils.get(statsKey);
            if (cachedStats != null) {
                ClassAnalysisDTO stats;
                if (cachedStats instanceof ClassAnalysisDTO) {
                    stats = (ClassAnalysisDTO) cachedStats;
                } else {
                    stats = objectMapper.readValue(
                            objectMapper.writeValueAsString(cachedStats), ClassAnalysisDTO.class);
                }
                vo.setStatistics(stats);

                // 尝试读取AI分析缓存
                Object cachedAi = redisUtils.get(aiKey);
                if (cachedAi != null) {
                    vo.setAiAnalysis(cachedAi.toString());
                } else {
                    // AI缓存过期，先返回备用分析，不阻塞等待AI API
                    vo.setAiAnalysis(generateDetailedFallbackAnalysis(stats));
                    // 异步更新AI缓存
                    asyncUpdateAiCache(gid, stats);
                }

                // 从缓存元数据获取分析时间
                Object cachedTime = redisUtils.get(CACHE_KEY_PREFIX + "time:" + gid);
                vo.setAnalysisTime(cachedTime != null ? Long.parseLong(cachedTime.toString()) : System.currentTimeMillis());

                return CommonResult.successResponse(vo);
            }
        } catch (Exception e) {
            log.warn("读取缓存失败，将重新计算: {}", e.getMessage());
        }

        // 缓存未命中，计算数据
        ClassAnalysisDTO statistics = collectClassStatistics(gid);
        vo.setStatistics(statistics);

        // 先返回备用分析，AI异步生成
        vo.setAiAnalysis(generateDetailedFallbackAnalysis(statistics));
        vo.setAnalysisTime(System.currentTimeMillis());

        // 写入缓存
        try {
            redisUtils.set(statsKey, statistics, STATS_CACHE_SECONDS);
            redisUtils.set(CACHE_KEY_PREFIX + "time:" + gid, vo.getAnalysisTime(), STATS_CACHE_SECONDS);
            // 记录被访问的groupId，供定时刷新任务使用（避免KEYS扫描）
            redisUtils.sSet(TRACKED_GROUPS_KEY, gid.toString());
        } catch (Exception e) {
            log.warn("写入缓存失败: {}", e.getMessage());
        }

        // 异步生成AI分析
        asyncUpdateAiCache(gid, statistics);

        return CommonResult.successResponse(vo);
    }

    @Override
    public CommonResult<ClassAnalysisVO> refreshClassAnalysis(Long gid) {
        // 清除缓存
        String statsKey = CACHE_KEY_PREFIX + gid;
        String aiKey = CACHE_KEY_PREFIX + "ai:" + gid;
        String timeKey = CACHE_KEY_PREFIX + "time:" + gid;
        redisUtils.del(statsKey, aiKey, timeKey);

        // 重新计算
        return getClassAnalysis(gid);
    }

    private boolean checkPermission(String uid, Long gid) {
        QueryWrapper<GroupMember> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("uid", uid)
                .eq("gid", gid)
                .in("auth", Arrays.asList(AUTH_ADMIN, AUTH_OWNER));
        return groupMemberEntityService.count(queryWrapper) > 0;
    }

    private ClassAnalysisDTO collectClassStatistics(Long gid) {
        ClassAnalysisDTO dto = new ClassAnalysisDTO();
        dto.setGid(gid);

        log.info("开始收集团队 {} 的答题统计数据", gid);

        // 1. 获取团队所有正式成员
        QueryWrapper<GroupMember> memberQuery = new QueryWrapper<>();
        memberQuery.eq("gid", gid)
                .in("auth", Arrays.asList(3, 4, 5)); // 正式成员
        List<GroupMember> members = groupMemberEntityService.list(memberQuery);

        List<String> memberUids = members.stream()
                .map(GroupMember::getUid)
                .collect(Collectors.toList());

        dto.setMemberCount(memberUids.size());
        log.info("团队 {} 共有 {} 名成员, uid列表: {}", gid, memberUids.size(), memberUids);

        if (memberUids.isEmpty()) {
            log.warn("团队 {} 没有成员，返回空数据", gid);
            return dto;
        }

        // 2. 获取所有成员的提交记录
        QueryWrapper<Judge> judgeQuery = new QueryWrapper<>();
        judgeQuery.in("uid", memberUids);
        List<Judge> allSubmissions = judgeEntityService.list(judgeQuery);

        log.info("团队 {} 共有 {} 条提交记录", gid, allSubmissions.size());

        if (allSubmissions.isEmpty()) {
            log.warn("团队 {} 没有提交记录", gid);
            return dto;
        }

        // 3. 计算整体统计
        int totalSubmissions = allSubmissions.size();
        long acCount = allSubmissions.stream()
                .filter(j -> j.getStatus() != null && j.getStatus().equals(Constants.Judge.STATUS_ACCEPTED.getStatus()))
                .count();

        dto.setTotalSubmissions(totalSubmissions);
        dto.setAcSubmissions((int) acCount);
        dto.setAcRate(totalSubmissions > 0 ? (double) acCount / totalSubmissions * 100 : 0);

        // 4. 统计已解决题目（去重）
        QueryWrapper<UserAcproblem> acQuery = new QueryWrapper<>();
        acQuery.in("uid", memberUids);
        List<UserAcproblem> allAcProblems = userAcproblemEntityService.list(acQuery);

        Set<Long> solvedPids = allAcProblems.stream()
                .map(UserAcproblem::getPid)
                .collect(Collectors.toSet());
        dto.setTotalSolvedProblems(solvedPids.size());

        // 5. 错误类型分布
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
        log.info("团队 {} 错误类型分布: {}", gid, statusDistribution);

        // 6. 语言分布
        Map<String, Integer> languageDistribution = allSubmissions.stream()
                .filter(j -> j.getLanguage() != null)
                .collect(Collectors.groupingBy(
                        Judge::getLanguage,
                        Collectors.collectingAndThen(Collectors.counting(), Long::intValue)
                ));
        dto.setLanguageDistribution(languageDistribution);
        log.info("团队 {} 语言分布: {}", gid, languageDistribution);

        // 7. 难度分布
        Map<Integer, Integer> difficultyDistribution = new HashMap<>();
        if (!solvedPids.isEmpty()) {
            QueryWrapper<Problem> problemQuery = new QueryWrapper<>();
            problemQuery.in("id", solvedPids);
            problemQuery.select("id", "difficulty");
            List<Problem> problems = problemEntityService.list(problemQuery);

            for (Problem problem : problems) {
                if (problem.getDifficulty() != null) {
                    difficultyDistribution.merge(problem.getDifficulty(), 1, Integer::sum);
                }
            }
        }
        dto.setDifficultyDistribution(difficultyDistribution);

        // 8. 最近7天提交趋势
        List<ClassAnalysisDTO.DailySubmissionVO> recentSubmissions = new ArrayList<>();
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

            ClassAnalysisDTO.DailySubmissionVO dailyVO = new ClassAnalysisDTO.DailySubmissionVO();
            dailyVO.setDate(DateUtil.format(dayStart, "MM-dd"));
            dailyVO.setTotal(daySubmissions.size());
            dailyVO.setAc((int) daySubmissions.stream()
                    .filter(j -> j.getStatus() != null && j.getStatus().equals(Constants.Judge.STATUS_ACCEPTED.getStatus()))
                    .count());
            recentSubmissions.add(dailyVO);
        }
        dto.setRecentSubmissions(recentSubmissions);
        log.info("团队 {} 最近7天提交趋势: {}", gid, recentSubmissions);

        // 9. 学生个人统计
        List<ClassAnalysisDTO.StudentStatVO> studentStats = new ArrayList<>();

        // 获取学生真实姓名
        QueryWrapper<UserInfo> userInfoQuery = new QueryWrapper<>();
        userInfoQuery.in("uuid", memberUids);
        List<UserInfo> userInfos = userInfoEntityService.list(userInfoQuery);
        Map<String, String> uidToRealname = userInfos.stream()
                .collect(Collectors.toMap(UserInfo::getUuid, u -> u.getRealname() != null ? u.getRealname() : "", (a, b) -> a));

        // 按学生分组统计
        Map<String, List<Judge>> submissionsByStudent = allSubmissions.stream()
                .collect(Collectors.groupingBy(Judge::getUid));

        Map<String, Set<Long>> solvedByStudent = allAcProblems.stream()
                .collect(Collectors.groupingBy(
                        UserAcproblem::getUid,
                        Collectors.mapping(UserAcproblem::getPid, Collectors.toSet())
                ));

        for (String memberUid : memberUids) {
            ClassAnalysisDTO.StudentStatVO studentVO = new ClassAnalysisDTO.StudentStatVO();
            studentVO.setUid(memberUid);

            List<Judge> studentSubmissions = submissionsByStudent.getOrDefault(memberUid, new ArrayList<>());
            int studentTotal = studentSubmissions.size();
            int studentAc = (int) studentSubmissions.stream()
                    .filter(j -> j.getStatus() != null && j.getStatus().equals(Constants.Judge.STATUS_ACCEPTED.getStatus()))
                    .count();

            studentVO.setTotalSubmissions(studentTotal);
            studentVO.setAcSubmissions(studentAc);
            studentVO.setAcRate(studentTotal > 0 ? (double) studentAc / studentTotal * 100 : 0);
            studentVO.setSolvedCount(solvedByStudent.getOrDefault(memberUid, Collections.emptySet()).size());

            // 获取用户名和真实姓名
            if (!studentSubmissions.isEmpty()) {
                studentVO.setUsername(studentSubmissions.get(0).getUsername());
            }
            studentVO.setRealname(uidToRealname.getOrDefault(memberUid, ""));

            studentStats.add(studentVO);
        }

        // 按解决题目数排序
        studentStats.sort((a, b) -> b.getSolvedCount() - a.getSolvedCount());
        dto.setStudentStats(studentStats);

        // 批量查询所有相关题目，避免N+1查询
        Set<Long> allPids = allSubmissions.stream()
                .map(Judge::getPid)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, Problem> problemMap = new HashMap<>();
        if (!allPids.isEmpty()) {
            problemEntityService.listByIds(allPids).forEach(p -> problemMap.put(p.getId(), p));
        }

        // 10. 高频错题分析
        List<ClassAnalysisDTO.WrongProblemVO> frequentWrongProblems = analyzeWrongProblems(allSubmissions, solvedPids, statusNames, problemMap);
        dto.setFrequentWrongProblems(frequentWrongProblems);

        // 11. 知识点薄弱分析
        List<ClassAnalysisDTO.TagStatVO> weakTags = analyzeWeakTags(allSubmissions, solvedPids);
        dto.setWeakTags(weakTags);

        // 12. 难题排行
        List<ClassAnalysisDTO.HardProblemVO> hardProblems = analyzeHardProblems(allSubmissions, memberUids, problemMap);
        dto.setHardProblems(hardProblems);

        return dto;
    }

    private List<ClassAnalysisDTO.WrongProblemVO> analyzeWrongProblems(List<Judge> allSubmissions, Set<Long> solvedPids, Map<Integer, String> statusNames, Map<Long, Problem> problemMap) {
        // 筛选错误提交
        List<Judge> wrongSubmissions = allSubmissions.stream()
                .filter(j -> j.getStatus() != null
                        && !j.getStatus().equals(Constants.Judge.STATUS_ACCEPTED.getStatus()))
                .collect(Collectors.toList());

        // 按题目分组
        Map<Long, List<Judge>> wrongByProblem = wrongSubmissions.stream()
                .filter(j -> j.getPid() != null)
                .collect(Collectors.groupingBy(Judge::getPid));

        List<ClassAnalysisDTO.WrongProblemVO> result = new ArrayList<>();

        for (Map.Entry<Long, List<Judge>> entry : wrongByProblem.entrySet()) {
            Long pid = entry.getKey();
            List<Judge> wrongs = entry.getValue();

            ClassAnalysisDTO.WrongProblemVO vo = new ClassAnalysisDTO.WrongProblemVO();
            vo.setPid(pid);
            vo.setWrongCount(wrongs.size());

            // 统计错误学生数
            Set<String> wrongStudents = wrongs.stream()
                    .map(Judge::getUid)
                    .collect(Collectors.toSet());
            vo.setStudentCount(wrongStudents.size());

            // 找出主要错误类型
            Map<String, Long> errorTypeCount = wrongs.stream()
                    .collect(Collectors.groupingBy(
                            j -> statusNames.getOrDefault(j.getStatus(), "Other"),
                            Collectors.counting()
                    ));
            vo.setMainErrorType(errorTypeCount.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse("Unknown"));

            // 从批量查询的map中获取题目信息
            Problem problem = problemMap.get(pid);
            if (problem != null) {
                vo.setDisplayId(problem.getProblemId());
                vo.setTitle(problem.getTitle());
                vo.setDifficulty(problem.getDifficulty());
            }

            result.add(vo);
        }

        // 按错误学生数排序，取前10
        result.sort((a, b) -> b.getStudentCount() - a.getStudentCount());
        return result.stream().limit(10).collect(Collectors.toList());
    }

    private List<ClassAnalysisDTO.TagStatVO> analyzeWeakTags(List<Judge> allSubmissions, Set<Long> solvedPids) {
        // 收集所有出现过的pid
        Set<Long> allPids = allSubmissions.stream()
                .map(Judge::getPid)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        // 批量查询所有题目标签
        Map<Long, Set<String>> problemTags = new HashMap<>();
        if (!allPids.isEmpty()) {
            QueryWrapper<ProblemTag> tagQuery = new QueryWrapper<>();
            tagQuery.in("pid", allPids);
            List<ProblemTag> problemTagsList = problemTagEntityService.list(tagQuery);
            for (ProblemTag pt : problemTagsList) {
                problemTags.computeIfAbsent(pt.getPid(), k -> new HashSet<>())
                        .add(pt.getTid() != null ? pt.getTid().toString() : "Unknown");
            }
        }

        // 统计每个标签的尝试次数和AC次数
        Map<String, Integer> tagAttempts = new HashMap<>();
        Map<String, Integer> tagAcCount = new HashMap<>();

        for (Judge judge : allSubmissions) {
            Long pid = judge.getPid();
            if (pid == null) continue;

            Set<String> tags = problemTags.getOrDefault(pid, Collections.emptySet());
            for (String tag : tags) {
                tagAttempts.merge(tag, 1, Integer::sum);
                if (judge.getStatus() != null && judge.getStatus().equals(Constants.Judge.STATUS_ACCEPTED.getStatus())) {
                    tagAcCount.merge(tag, 1, Integer::sum);
                }
            }
        }

        // 构建结果
        List<ClassAnalysisDTO.TagStatVO> result = new ArrayList<>();
        for (String tag : tagAttempts.keySet()) {
            ClassAnalysisDTO.TagStatVO vo = new ClassAnalysisDTO.TagStatVO();
            vo.setTagName(tag);
            vo.setTotalAttempts(tagAttempts.get(tag));
            vo.setAcCount(tagAcCount.getOrDefault(tag, 0));
            vo.setAcRate(tagAttempts.get(tag) > 0
                    ? (double) tagAcCount.getOrDefault(tag, 0) / tagAttempts.get(tag) * 100
                    : 0);

            result.add(vo);
        }

        // 按AC率升序排序，找出薄弱知识点
        result.sort(Comparator.comparingDouble(ClassAnalysisDTO.TagStatVO::getAcRate));
        return result.stream().limit(10).collect(Collectors.toList());
    }

    private List<ClassAnalysisDTO.HardProblemVO> analyzeHardProblems(List<Judge> allSubmissions, List<String> memberUids, Map<Long, Problem> problemMap) {
        // 按题目分组
        Map<Long, List<Judge>> byProblem = allSubmissions.stream()
                .filter(j -> j.getPid() != null)
                .collect(Collectors.groupingBy(Judge::getPid));

        List<ClassAnalysisDTO.HardProblemVO> result = new ArrayList<>();

        for (Map.Entry<Long, List<Judge>> entry : byProblem.entrySet()) {
            Long pid = entry.getKey();
            List<Judge> submissions = entry.getValue();

            // 统计尝试人数和AC人数
            Set<String> attemptStudents = submissions.stream()
                    .map(Judge::getUid)
                    .collect(Collectors.toSet());

            Set<String> acStudents = submissions.stream()
                    .filter(j -> j.getStatus() != null && j.getStatus().equals(Constants.Judge.STATUS_ACCEPTED.getStatus()))
                    .map(Judge::getUid)
                    .collect(Collectors.toSet());

            ClassAnalysisDTO.HardProblemVO vo = new ClassAnalysisDTO.HardProblemVO();
            vo.setPid(pid);
            vo.setAttemptCount(attemptStudents.size());
            vo.setAcCount(acStudents.size());
            vo.setAcRate(attemptStudents.size() > 0
                    ? (double) acStudents.size() / attemptStudents.size() * 100
                    : 0);

            // 从批量查询的map中获取题目信息
            Problem problem = problemMap.get(pid);
            if (problem != null) {
                vo.setDisplayId(problem.getProblemId());
                vo.setTitle(problem.getTitle());
                vo.setDifficulty(problem.getDifficulty());
            }

            // 只保留有足够尝试人数的题目（至少3人尝试）
            if (attemptStudents.size() >= 3) {
                result.add(vo);
            }
        }

        // 按AC率升序排序，找出最难的题目
        result.sort(Comparator.comparingDouble(ClassAnalysisDTO.HardProblemVO::getAcRate));
        return result.stream().limit(10).collect(Collectors.toList());
    }

    /**
     * 异步更新AI分析缓存，不阻塞请求响应
     */
    private void asyncUpdateAiCache(Long gid, ClassAnalysisDTO stats) {
        CompletableFuture.runAsync(() -> {
            try {
                String aiAnalysis = generateAIAnalysis(stats);
                String aiKey = CACHE_KEY_PREFIX + "ai:" + gid;
                redisUtils.set(aiKey, aiAnalysis, AI_CACHE_SECONDS);
                log.info("异步更新团队 {} 的AI分析缓存完成", gid);
            } catch (Exception e) {
                log.warn("异步更新AI缓存失败: {}", e.getMessage());
            }
        });
    }

    private String generateAIAnalysis(ClassAnalysisDTO statistics) {
        if (statistics.getTotalSubmissions() == null || statistics.getTotalSubmissions() == 0) {
            return "团队暂无提交记录，请鼓励成员积极参与编程练习。";
        }

        // 先生成基础分析报告（作为备用）
        String fallbackAnalysis = generateDetailedFallbackAnalysis(statistics);

        try {
            AIRequestDTO request = new AIRequestDTO();
            request.setFunctionType("class-analysis");
            request.setContent(buildAnalysisPrompt(statistics));

            CommonResult<String> result = aiService.processAIRequest(request);
            if (result != null && result.getData() != null && !result.getData().isEmpty()) {
                return result.getData();
            }
            // AI服务返回空数据，使用备用分析
            return fallbackAnalysis;
        } catch (Exception e) {
            log.error("AI分析生成失败，使用备用分析: {}", e.getMessage());
            return fallbackAnalysis;
        }
    }

    private String buildAnalysisPrompt(ClassAnalysisDTO dto) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("请根据以下班级OJ答题数据，提供一份详细的教学分析报告。\n\n");

        prompt.append("## 班级整体数据\n\n");
        prompt.append("- 班级人数: ").append(dto.getMemberCount()).append("人\n");
        prompt.append("- 总提交数: ").append(dto.getTotalSubmissions()).append("\n");
        prompt.append("- AC提交数: ").append(dto.getAcSubmissions()).append("\n");
        prompt.append(String.format("- 整体AC率: %.2f%%\n", dto.getAcRate()));
        prompt.append("- 已解决题目数: ").append(dto.getTotalSolvedProblems()).append("\n\n");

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

        prompt.append("### 已解决题目难度分布\n");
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

        // 高频错题
        if (dto.getFrequentWrongProblems() != null && !dto.getFrequentWrongProblems().isEmpty()) {
            prompt.append("### 高频错题（多人做错的题目）\n");
            Map<Integer, String> difficultyNames = new HashMap<>();
            difficultyNames.put(0, "简单");
            difficultyNames.put(1, "中等");
            difficultyNames.put(2, "困难");

            for (ClassAnalysisDTO.WrongProblemVO wrong : dto.getFrequentWrongProblems()) {
                String diffName = difficultyNames.getOrDefault(wrong.getDifficulty(), "未知");
                prompt.append("- **").append(wrong.getDisplayId() != null ? wrong.getDisplayId() : wrong.getPid())
                        .append("** (").append(wrong.getTitle() != null ? wrong.getTitle() : "未知题目").append(")\n");
                prompt.append("  - 难度: ").append(diffName).append("\n");
                prompt.append("  - 错误学生数: ").append(wrong.getStudentCount()).append("人\n");
                prompt.append("  - 主要错误类型: ").append(wrong.getMainErrorType()).append("\n");
            }
            prompt.append("\n");
        }

        // 难题排行
        if (dto.getHardProblems() != null && !dto.getHardProblems().isEmpty()) {
            prompt.append("### 难题排行（AC率最低的题目）\n");
            Map<Integer, String> difficultyNames = new HashMap<>();
            difficultyNames.put(0, "简单");
            difficultyNames.put(1, "中等");
            difficultyNames.put(2, "困难");

            for (ClassAnalysisDTO.HardProblemVO hard : dto.getHardProblems()) {
                String diffName = difficultyNames.getOrDefault(hard.getDifficulty(), "未知");
                prompt.append("- **").append(hard.getDisplayId() != null ? hard.getDisplayId() : hard.getPid())
                        .append("** (").append(hard.getTitle() != null ? hard.getTitle() : "未知题目").append(")\n");
                prompt.append("  - 难度: ").append(diffName).append("\n");
                prompt.append("  - 尝试人数: ").append(hard.getAttemptCount()).append("人\n");
                prompt.append("  - AC人数: ").append(hard.getAcCount()).append("人\n");
                prompt.append(String.format("  - AC率: %.1f%%\n", hard.getAcRate()));
            }
            prompt.append("\n");
        }

        // 学生表现概览
        if (dto.getStudentStats() != null && !dto.getStudentStats().isEmpty()) {
            prompt.append("### 学生表现概览\n");

            // 统计分布
            int activeCount = 0; // 活跃学生（有提交）
            int zeroSubmission = 0; // 零提交
            int highPerformers = 0; // 高表现（AC率>60%且解决>5题）

            for (ClassAnalysisDTO.StudentStatVO student : dto.getStudentStats()) {
                if (student.getTotalSubmissions() > 0) {
                    activeCount++;
                    if (student.getAcRate() > 60 && student.getSolvedCount() > 5) {
                        highPerformers++;
                    }
                } else {
                    zeroSubmission++;
                }
            }

            prompt.append("- 活跃学生数: ").append(activeCount).append("人\n");
            prompt.append("- 零提交学生数: ").append(zeroSubmission).append("人\n");
            prompt.append("- 高表现学生数: ").append(highPerformers).append("人\n\n");
        }

        prompt.append("## 分析要求\n\n");
        prompt.append("作为编程教育专家，请从以下几个方面进行分析：\n\n");
        prompt.append("1. **整体评价**: 对班级当前学习状态的整体评价（2-3句话）\n\n");
        prompt.append("2. **薄弱知识点分析**: 根据错误类型分布和高频错题，分析班级学生普遍存在的薄弱点\n");
        prompt.append("   - TLE多：算法效率问题，需要加强时间复杂度分析训练\n");
        prompt.append("   - WA多：逻辑理解或边界条件处理问题\n");
        prompt.append("   - RE多：代码健壮性问题，如数组越界、空指针等\n");
        prompt.append("   - CE多：语法掌握问题\n\n");
        prompt.append("3. **教学建议**: 针对发现的问题，给出3-5条具体的教学建议\n");
        prompt.append("   - 可以建议讲解特定知识点\n");
        prompt.append("   - 可以建议布置特定难度的练习题\n");
        prompt.append("   - 可以建议开展专题训练\n\n");
        prompt.append("4. **分层教学建议**: 针对不同水平学生的差异化教学建议\n\n");
        prompt.append("5. **后续规划**: 建议接下来的教学重点和练习方向\n\n");
        prompt.append("请用中文回答，格式清晰，内容详实，语气专业但亲切。");

        return prompt.toString();
    }

    private String generateDetailedFallbackAnalysis(ClassAnalysisDTO statistics) {
        StringBuilder analysis = new StringBuilder();

        analysis.append("## 整体评价\n\n");
        analysis.append(String.format("团队整体AC率为 **%.2f%%**，", statistics.getAcRate()));

        if (statistics.getAcRate() < 30) {
            analysis.append("整体表现较弱，建议加强基础知识讲解，注重理解题意和调试技巧的训练。\n");
        } else if (statistics.getAcRate() < 60) {
            analysis.append("整体表现中等，可以尝试增加中等难度题目的练习，同时关注错误类型分布找出薄弱点。\n");
        } else {
            analysis.append("表现不错！可以尝试挑战更难的题目来进一步提升算法能力。\n");
        }
        analysis.append("\n");

        // 错误类型分析
        analysis.append("## 薄弱知识点分析\n\n");
        if (statistics.getStatusDistribution() != null && !statistics.getStatusDistribution().isEmpty()) {
            analysis.append("根据错误类型分布分析：\n\n");

            int waCount = statistics.getStatusDistribution().getOrDefault("WA", 0);
            int tleCount = statistics.getStatusDistribution().getOrDefault("TLE", 0);
            int reCount = statistics.getStatusDistribution().getOrDefault("RE", 0);
            int ceCount = statistics.getStatusDistribution().getOrDefault("CE", 0);
            int mleCount = statistics.getStatusDistribution().getOrDefault("MLE", 0);

            if (tleCount > 0) {
                analysis.append("- **TLE（时间超限）**: ").append(tleCount).append("次 - 算法效率问题，建议加强时间复杂度分析训练，学习常见优化技巧\n");
            }
            if (waCount > 0) {
                analysis.append("- **WA（答案错误）**: ").append(waCount).append("次 - 逻辑理解或边界条件处理问题，建议仔细分析题意，注意特殊情况\n");
            }
            if (reCount > 0) {
                analysis.append("- **RE（运行错误）**: ").append(reCount).append("次 - 代码健壮性问题，如数组越界、空指针等，建议加强防御性编程训练\n");
            }
            if (ceCount > 0) {
                analysis.append("- **CE（编译错误）**: ").append(ceCount).append("次 - 语法掌握问题，建议巩固编程语言基础\n");
            }
            if (mleCount > 0) {
                analysis.append("- **MLE（内存超限）**: ").append(mleCount).append("次 - 内存使用问题，建议学习空间复杂度分析\n");
            }
        }
        analysis.append("\n");

        // 高频错题分析
        if (statistics.getFrequentWrongProblems() != null && !statistics.getFrequentWrongProblems().isEmpty()) {
            analysis.append("### 高频错题分析\n\n");
            analysis.append("以下题目多人做错，建议重点讲解：\n\n");

            Map<Integer, String> difficultyNames = new HashMap<>();
            difficultyNames.put(0, "简单");
            difficultyNames.put(1, "中等");
            difficultyNames.put(2, "困难");

            int count = 0;
            for (ClassAnalysisDTO.WrongProblemVO wrong : statistics.getFrequentWrongProblems()) {
                if (count++ >= 5) break; // 最多显示5个
                String diffName = difficultyNames.getOrDefault(wrong.getDifficulty(), "未知");
                analysis.append("- **").append(wrong.getDisplayId() != null ? wrong.getDisplayId() : wrong.getPid())
                        .append("** (").append(wrong.getTitle() != null ? wrong.getTitle() : "未知题目").append(")\n");
                analysis.append("  - 难度: ").append(diffName).append("，错误人数: ").append(wrong.getStudentCount()).append("人\n");
                analysis.append("  - 主要错误: ").append(wrong.getMainErrorType()).append("\n");
            }
            analysis.append("\n");
        }

        // 难题排行
        if (statistics.getHardProblems() != null && !statistics.getHardProblems().isEmpty()) {
            analysis.append("### 难题排行\n\n");
            analysis.append("以下题目AC率较低，可能需要额外讲解或降低难度：\n\n");

            Map<Integer, String> difficultyNames = new HashMap<>();
            difficultyNames.put(0, "简单");
            difficultyNames.put(1, "中等");
            difficultyNames.put(2, "困难");

            int count = 0;
            for (ClassAnalysisDTO.HardProblemVO hard : statistics.getHardProblems()) {
                if (count++ >= 5) break;
                String diffName = difficultyNames.getOrDefault(hard.getDifficulty(), "未知");
                analysis.append("- **").append(hard.getDisplayId() != null ? hard.getDisplayId() : hard.getPid())
                        .append("** (").append(hard.getTitle() != null ? hard.getTitle() : "未知题目").append(")\n");
                analysis.append("  - 难度: ").append(diffName)
                        .append("，尝试").append(hard.getAttemptCount()).append("人，AC").append(hard.getAcCount()).append("人\n");
            }
            analysis.append("\n");
        }

        // 教学建议
        analysis.append("## 教学建议\n\n");

        if (statistics.getAcRate() < 30) {
            analysis.append("1. **夯实基础**: 从简单题目入手，确保每位成员都能独立完成基础题目\n");
            analysis.append("2. **代码规范**: 强调代码规范和调试技巧，减少低级错误\n");
            analysis.append("3. **专题训练**: 针对高频错题开展专题讲解和练习\n");
        } else if (statistics.getAcRate() < 60) {
            analysis.append("1. **针对性讲解**: 根据高频错题和错误类型分布，针对性讲解薄弱知识点\n");
            analysis.append("2. **分层练习**: 为不同水平的成员布置不同难度的题目\n");
            analysis.append("3. **代码审查**: 组织代码审查活动，学习优秀代码思路\n");
        } else {
            analysis.append("1. **挑战难题**: 鼓励尝试更高难度的题目，提升算法能力\n");
            analysis.append("2. **知识拓展**: 学习高级数据结构和算法，如动态规划、图论等\n");
            analysis.append("3. **竞赛训练**: 组织模拟竞赛，提升实战能力\n");
        }

        // 语言使用建议
        if (statistics.getLanguageDistribution() != null && !statistics.getLanguageDistribution().isEmpty()) {
            analysis.append("4. **语言掌握**: ");
            int langCount = statistics.getLanguageDistribution().size();
            if (langCount == 1) {
                String mainLang = statistics.getLanguageDistribution().keySet().iterator().next();
                analysis.append("主要使用").append(mainLang).append("，建议尝试其他语言拓宽视野\n");
            } else {
                analysis.append("使用了").append(langCount).append("种编程语言，语言掌握较为全面\n");
            }
        }
        analysis.append("\n");

        // 分层教学建议
        if (statistics.getStudentStats() != null && !statistics.getStudentStats().isEmpty()) {
            analysis.append("## 分层教学建议\n\n");

            int activeCount = 0;
            int zeroSubmission = 0;
            int highPerformers = 0;
            int needHelp = 0;

            for (ClassAnalysisDTO.StudentStatVO student : statistics.getStudentStats()) {
                if (student.getTotalSubmissions() > 0) {
                    activeCount++;
                    if (student.getAcRate() > 60 && student.getSolvedCount() > 5) {
                        highPerformers++;
                    } else if (student.getAcRate() < 30) {
                        needHelp++;
                    }
                } else {
                    zeroSubmission++;
                }
            }

            analysis.append("- **活跃成员**: ").append(activeCount).append("人，需要持续关注和激励\n");
            if (highPerformers > 0) {
                analysis.append("- **高表现成员**: ").append(highPerformers).append("人，可以安排更难题目或辅助他人\n");
            }
            if (needHelp > 0) {
                analysis.append("- **需要帮助的成员**: ").append(needHelp).append("人，建议一对一辅导或结对编程\n");
            }
            if (zeroSubmission > 0) {
                analysis.append("- **零提交成员**: ").append(zeroSubmission).append("人，需要了解原因并鼓励参与\n");
            }
            analysis.append("\n");
        }

        analysis.append("## 后续规划\n\n");
        analysis.append("1. 定期分析答题数据，跟踪学习进度\n");
        analysis.append("2. 根据高频错题调整教学重点\n");
        analysis.append("3. 组织专题训练和模拟竞赛\n");
        analysis.append("4. 建立学习小组，促进成员间交流\n");

        return analysis.toString();
    }
}

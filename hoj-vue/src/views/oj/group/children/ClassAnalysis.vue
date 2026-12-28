<template>
  <div class="class-analysis-container">
    <!-- 无权限提示 -->
    <el-card v-if="!hasPermission" class="no-permission-card">
      <div class="no-permission-content">
        <i class="el-icon-warning-outline"></i>
        <p>{{ message || '您没有权限查看团队分析' }}</p>
        <el-button type="primary" @click="goToGroupList">查看团队列表</el-button>
      </div>
    </el-card>

    <!-- 有权限时显示分析内容 -->
    <div v-else class="analysis-content">
      <!-- 团队选择 -->
      <el-card class="group-select-card">
        <div class="group-select-header">
          <span class="title">团队答题分析</span>
          <el-select
            v-model="selectedGroupId"
            placeholder="选择团队"
            @change="onGroupChange"
            style="width: 200px;"
          >
            <el-option
              v-for="group in groups"
              :key="group.id"
              :label="group.name || `团队 ${group.id}`"
              :value="group.id"
            >
              <span>{{ group.name || `团队 ${group.id}` }}</span>
              <span style="float: right; color: #8492a6; font-size: 12px;">
                {{ group.memberCount }}人
              </span>
            </el-option>
          </el-select>
        </div>
      </el-card>

      <!-- 加载状态 -->
      <div v-if="loading" class="loading-container">
        <el-spinner></el-spinner>
        <p>{{ refreshing ? '正在重新分析...' : '正在分析团队数据...' }}</p>
      </div>

      <!-- 统计数据展示 -->
      <div v-else-if="statistics" class="statistics-container">
        <!-- 整体统计概览 -->
        <el-card class="overview-card">
          <div slot="header">
            <span>整体概览</span>
          </div>
          <el-row :gutter="20">
            <el-col :xs="12" :sm="6" :md="4">
              <div class="stat-item">
                <div class="stat-value">{{ statistics.memberCount || 0 }}</div>
                <div class="stat-label">团队人数</div>
              </div>
            </el-col>
            <el-col :xs="12" :sm="6" :md="4">
              <div class="stat-item">
                <div class="stat-value">{{ statistics.totalSubmissions || 0 }}</div>
                <div class="stat-label">总提交数</div>
              </div>
            </el-col>
            <el-col :xs="12" :sm="6" :md="4">
              <div class="stat-item">
                <div class="stat-value success">{{ statistics.acSubmissions || 0 }}</div>
                <div class="stat-label">AC提交</div>
              </div>
            </el-col>
            <el-col :xs="12" :sm="6" :md="4">
              <div class="stat-item">
                <div class="stat-value primary">{{ formatRate(statistics.acRate) }}</div>
                <div class="stat-label">整体AC率</div>
              </div>
            </el-col>
            <el-col :xs="12" :sm="6" :md="4">
              <div class="stat-item">
                <div class="stat-value warning">{{ statistics.totalSolvedProblems || 0 }}</div>
                <div class="stat-label">已解决题目</div>
              </div>
            </el-col>
          </el-row>
        </el-card>

        <!-- 错误类型分布 -->
        <el-card class="distribution-card">
          <div slot="header">
            <span>错误类型分布</span>
          </div>
          <div class="chart-container" ref="statusChart"></div>
        </el-card>

        <!-- 语言使用分布 -->
        <el-card class="distribution-card">
          <div slot="header">
            <span>编程语言使用分布</span>
          </div>
          <div class="chart-container" ref="languageChart"></div>
        </el-card>

        <!-- 已解决题目难度分布 -->
        <el-card class="distribution-card">
          <div slot="header">
            <span>已解决题目难度分布</span>
          </div>
          <div class="chart-container" ref="difficultyChart"></div>
        </el-card>

        <!-- 最近7天提交趋势 -->
        <el-card class="trend-card">
          <div slot="header">
            <span>最近7天提交趋势</span>
          </div>
          <div class="chart-container trend-chart" ref="trendChart"></div>
        </el-card>

        <!-- 学生排行 -->
        <el-card class="student-rank-card">
          <div slot="header">
            <span>学生答题排行</span>
            <el-input
              v-model="searchStudent"
              placeholder="搜索学生"
              style="width: 200px; float: right;"
              size="small"
              clearable
            >
              <i slot="prefix" class="el-input__icon el-icon-search"></i>
            </el-input>
          </div>
          <vxe-table
            :data="filteredStudentStats"
            align="center"
            highlight-hover-row
            max-height="400"
            auto-resize
          >
            <vxe-table-column type="seq" title="排名" width="60"></vxe-table-column>
            <vxe-table-column field="username" title="用户名" min-width="120">
              <template v-slot="{ row }">
                <a @click="goToUserHome(row)" style="color: #409EFF;">
                  {{ row.username }}
                </a>
              </template>
            </vxe-table-column>
            <vxe-table-column field="realname" title="姓名" min-width="100"></vxe-table-column>
            <vxe-table-column field="solvedCount" title="解决题目" min-width="80">
              <template v-slot="{ row }">
                <span class="solved-count">{{ row.solvedCount }}</span>
              </template>
            </vxe-table-column>
            <vxe-table-column field="totalSubmissions" title="总提交" min-width="80"></vxe-table-column>
            <vxe-table-column field="acSubmissions" title="AC提交" min-width="80">
              <template v-slot="{ row }">
                <span class="ac-count">{{ row.acSubmissions }}</span>
              </template>
            </vxe-table-column>
            <vxe-table-column field="acRate" title="AC率" min-width="80">
              <template v-slot="{ row }">
                <el-tag :type="getAcRateType(row.acRate)" size="small">
                  {{ formatRate(row.acRate) }}
                </el-tag>
              </template>
            </vxe-table-column>
          </vxe-table>
        </el-card>

        <!-- 高频错题 -->
        <el-card class="wrong-problems-card">
          <div slot="header">
            <span>高频错题（多人做错的题目）</span>
          </div>
          <vxe-table
            v-if="statistics.frequentWrongProblems && statistics.frequentWrongProblems.length > 0"
            :data="statistics.frequentWrongProblems"
            align="center"
            highlight-hover-row
            max-height="300"
            auto-resize
          >
            <vxe-table-column field="displayId" title="题目ID" min-width="100">
              <template v-slot="{ row }">
                <a @click="goToProblem(row)" style="color: #409EFF;">
                  {{ row.displayId || row.pid }}
                </a>
              </template>
            </vxe-table-column>
            <vxe-table-column field="title" title="题目名称" min-width="200" show-overflow></vxe-table-column>
            <vxe-table-column field="difficulty" title="难度" min-width="80">
              <template v-slot="{ row }">
                <el-tag :type="getDifficultyType(row.difficulty)" size="small">
                  {{ getDifficultyName(row.difficulty) }}
                </el-tag>
              </template>
            </vxe-table-column>
            <vxe-table-column field="studentCount" title="错误学生数" min-width="100">
              <template v-slot="{ row }">
                <span class="error-count">{{ row.studentCount }}人</span>
              </template>
            </vxe-table-column>
            <vxe-table-column field="mainErrorType" title="主要错误" min-width="80">
              <template v-slot="{ row }">
                <el-tag type="danger" size="small">{{ row.mainErrorType }}</el-tag>
              </template>
            </vxe-table-column>
          </vxe-table>
          <div v-else class="empty-data">
            <p>暂无高频错题数据</p>
          </div>
        </el-card>

        <!-- 难题排行 -->
        <el-card class="hard-problems-card">
          <div slot="header">
            <span>难题排行（AC率最低的题目）</span>
          </div>
          <vxe-table
            v-if="statistics.hardProblems && statistics.hardProblems.length > 0"
            :data="statistics.hardProblems"
            align="center"
            highlight-hover-row
            max-height="300"
            auto-resize
          >
            <vxe-table-column field="displayId" title="题目ID" min-width="100">
              <template v-slot="{ row }">
                <a @click="goToProblem(row)" style="color: #409EFF;">
                  {{ row.displayId || row.pid }}
                </a>
              </template>
            </vxe-table-column>
            <vxe-table-column field="title" title="题目名称" min-width="200" show-overflow></vxe-table-column>
            <vxe-table-column field="difficulty" title="难度" min-width="80">
              <template v-slot="{ row }">
                <el-tag :type="getDifficultyType(row.difficulty)" size="small">
                  {{ getDifficultyName(row.difficulty) }}
                </el-tag>
              </template>
            </vxe-table-column>
            <vxe-table-column field="attemptCount" title="尝试人数" min-width="80"></vxe-table-column>
            <vxe-table-column field="acCount" title="AC人数" min-width="80"></vxe-table-column>
            <vxe-table-column field="acRate" title="AC率" min-width="80">
              <template v-slot="{ row }">
                <el-tag :type="getAcRateType(row.acRate)" size="small">
                  {{ formatRate(row.acRate) }}
                </el-tag>
              </template>
            </vxe-table-column>
          </vxe-table>
          <div v-else class="empty-data">
            <p>暂无难题排行数据</p>
          </div>
        </el-card>

        <!-- AI分析报告 -->
        <el-card class="ai-analysis-card">
          <div slot="header">
            <span>AI教学分析报告</span>
            <span v-if="analysisTime" class="cache-time">数据更新于 {{ formatAnalysisTime(analysisTime) }}</span>
            <el-button
              type="primary"
              size="small"
              icon="el-icon-refresh"
              @click="refreshAnalysis"
              :loading="refreshing"
              style="float: right;"
            >
              重新分析
            </el-button>
          </div>
          <div v-if="aiAnalysis" class="ai-analysis-content">
            <Markdown :content="aiAnalysis"></Markdown>
          </div>
          <div v-else class="empty-data">
            <p>正在生成AI分析报告...</p>
          </div>
        </el-card>
      </div>
    </div>
  </div>
</template>

<script>
import api from '@/common/api';
import Markdown from '@/components/oj/common/Markdown';

export default {
  name: 'ClassAnalysis',
  components: {
    Markdown,
  },
  data() {
    return {
      hasPermission: false,
      message: '',
      groups: [],
      selectedGroupId: null,
      loading: false,
      refreshing: false,
      statistics: null,
      aiAnalysis: '',
      analysisTime: null,
      searchStudent: '',
    };
  },
  computed: {
    filteredStudentStats() {
      if (!this.statistics || !this.statistics.studentStats) return [];
      if (!this.searchStudent) return this.statistics.studentStats;
      const keyword = this.searchStudent.toLowerCase();
      return this.statistics.studentStats.filter(s =>
        (s.username && s.username.toLowerCase().includes(keyword)) ||
        (s.realname && s.realname.toLowerCase().includes(keyword))
      );
    },
  },
  mounted() {
    this.init();
  },
  methods: {
    init() {
      this.loading = true;
      api.getManagedGroups().then(res => {
        const data = res.data.data;
        this.hasPermission = data.hasPermission;
        this.message = data.message || '';
        this.groups = data.groups || [];

        if (this.hasPermission && this.groups.length > 0) {
          // 检查URL参数中是否有指定团队
          const gid = this.$route.query.gid;
          if (gid) {
            this.selectedGroupId = parseInt(gid);
          } else {
            this.selectedGroupId = this.groups[0].id;
          }
          this.loadAnalysis();
        } else {
          this.loading = false;
        }
      }).catch((err) => {
        console.error('getManagedGroups error:', err);
        this.loading = false;
        this.hasPermission = false;
        this.message = '获取团队列表失败';
      });
    },
    onGroupChange() {
      // 更新URL参数
      this.$router.push({
        path: this.$route.path,
        query: { gid: this.selectedGroupId }
      });
      this.loadAnalysis();
    },
    loadAnalysis() {
      this.loading = true;
      api.getClassAnalysis(this.selectedGroupId).then(res => {
        const data = res.data.data;
        this.hasPermission = data.hasPermission;
        this.statistics = data.statistics;
        this.aiAnalysis = data.aiAnalysis || '';
        this.analysisTime = data.analysisTime || null;
        // 如果AI分析是备用分析（不含Markdown格式），后台正在异步生成真正的AI分析
        // 5秒后再请求一次以获取真正的AI分析
        if (this.aiAnalysis && !this.aiAnalysis.includes('**') && !this.aiAnalysis.includes('###')) {
          this.pollAiAnalysis();
        }
      }).catch((err) => {
        console.error('getClassAnalysis error:', err);
        this.$message.error('获取分析数据失败');
      }).finally(() => {
        this.loading = false;
        // 渲染图表必须在 loading=false 之后，确保 DOM 已更新
        this.$nextTick(() => {
          this.renderCharts();
        });
      });
    },
    pollAiAnalysis() {
      // 轮询获取AI分析，最多尝试3次
      let attempts = 0;
      const maxAttempts = 3;
      const poll = () => {
        if (attempts >= maxAttempts) return;
        attempts++;
        setTimeout(() => {
          api.getClassAnalysis(this.selectedGroupId).then(res => {
            const ai = res.data.data.aiAnalysis || '';
            if (ai && (ai.includes('**') || ai.includes('###') || ai.length > this.aiAnalysis.length + 50)) {
              this.aiAnalysis = ai;
              this.analysisTime = res.data.data.analysisTime || null;
            } else if (attempts < maxAttempts) {
              poll();
            }
          }).catch(() => {});
        }, 5000);
      };
      poll();
    },
    refreshAnalysis() {
      this.refreshing = true;
      this.loading = true;
      api.refreshClassAnalysis(this.selectedGroupId).then(res => {
        const data = res.data.data;
        this.statistics = data.statistics;
        this.aiAnalysis = data.aiAnalysis || '';
        this.analysisTime = data.analysisTime || null;
        this.$message.success('分析数据已刷新');
        this.$nextTick(() => {
          this.renderCharts();
        });
      }).catch(() => {
        this.$message.error('重新分析失败');
      }).finally(() => {
        this.refreshing = false;
        this.loading = false;
      });
    },
    renderCharts() {
      if (!this.statistics) return;

      // 错误类型分布饼图
      if (this.statistics.statusDistribution && Object.keys(this.statistics.statusDistribution).length > 0 && this.$refs.statusChart) {
        this.renderPieChart(this.$refs.statusChart, this.statistics.statusDistribution);
      } else if (this.$refs.statusChart) {
        this.$refs.statusChart.innerHTML = '<p class="empty-data">暂无错误类型数据</p>';
      }

      // 语言分布饼图
      if (this.statistics.languageDistribution && Object.keys(this.statistics.languageDistribution).length > 0 && this.$refs.languageChart) {
        this.renderPieChart(this.$refs.languageChart, this.statistics.languageDistribution);
      } else if (this.$refs.languageChart) {
        this.$refs.languageChart.innerHTML = '<p class="empty-data">暂无语言使用数据</p>';
      }

      // 难度分布
      if (this.statistics.difficultyDistribution && Object.keys(this.statistics.difficultyDistribution).length > 0 && this.$refs.difficultyChart) {
        const difficultyNames = {0: '简单', 1: '中等', 2: '困难'};
        const namedDistribution = {};
        Object.entries(this.statistics.difficultyDistribution).forEach(([key, value]) => {
          namedDistribution[difficultyNames[key] || '难度' + key] = value;
        });
        this.renderPieChart(this.$refs.difficultyChart, namedDistribution);
      } else if (this.$refs.difficultyChart) {
        this.$refs.difficultyChart.innerHTML = '<p class="empty-data">暂无难度分布数据</p>';
      }

      // 提交趋势折线图
      if (this.statistics.recentSubmissions && this.$refs.trendChart) {
        this.renderTrendChart(this.$refs.trendChart, this.statistics.recentSubmissions);
      }
    },
    renderPieChart(container, data) {
      // 简单的饼图渲染（使用CSS实现）
      const total = Object.values(data).reduce((a, b) => a + b, 0);
      let html = '<div class="pie-chart-wrapper">';
      html += '<div class="pie-stats">';

      Object.entries(data).forEach(([key, value]) => {
        const percent = total > 0 ? (value / total * 100).toFixed(1) : 0;
        html += `
          <div class="pie-stat-item">
            <span class="pie-label">${key}</span>
            <span class="pie-value">${value}</span>
            <span class="pie-percent">${percent}%</span>
          </div>
        `;
      });

      html += '</div></div>';
      container.innerHTML = html;
    },
    renderTrendChart(container, data) {
      if (!data || data.length === 0) {
        container.innerHTML = '<p class="empty-data">暂无提交趋势数据</p>';
        return;
      }

      const maxValue = Math.max(...data.map(d => d.total || 0));
      let html = '<div class="trend-chart-wrapper">';

      data.forEach(item => {
        const totalHeight = maxValue > 0 ? (item.total / maxValue * 100) : 0;
        const acHeight = item.total > 0 ? (item.ac / item.total * 100) : 0;

        html += `
          <div class="trend-bar">
            <div class="trend-bar-inner" style="height: ${totalHeight}%;">
              <div class="trend-bar-ac" style="height: ${acHeight}%;"></div>
            </div>
            <div class="trend-label">${item.date}</div>
            <div class="trend-value">${item.total}</div>
          </div>
        `;
      });

      html += '</div>';
      container.innerHTML = html;
    },
    formatRate(rate) {
      if (!rate) return '0%';
      return rate.toFixed(1) + '%';
    },
    formatAnalysisTime(time) {
      if (!time) return '';
      const date = new Date(time);
      const now = new Date();
      const diffMs = now - date;
      const diffMin = Math.floor(diffMs / 60000);
      if (diffMin < 1) return '刚刚';
      if (diffMin < 60) return diffMin + '分钟前';
      const diffHour = Math.floor(diffMin / 60);
      if (diffHour < 24) return diffHour + '小时前';
      return date.toLocaleDateString() + ' ' + date.toLocaleTimeString().slice(0, 5);
    },
    getAcRateType(rate) {
      if (!rate) return 'info';
      if (rate >= 60) return 'success';
      if (rate >= 40) return 'warning';
      return 'danger';
    },
    getDifficultyType(difficulty) {
      switch (difficulty) {
        case 0: return 'success';
        case 1: return 'warning';
        case 2: return 'danger';
        default: return 'info';
      }
    },
    getDifficultyName(difficulty) {
      switch (difficulty) {
        case 0: return '简单';
        case 1: return '中等';
        case 2: return '困难';
        default: return '未知';
      }
    },
    goToUserHome(row) {
      this.$router.push({
        path: '/user-home',
        query: { uid: row.uid, username: row.username }
      });
    },
    goToProblem(row) {
      this.$router.push({
        path: `/problem/${row.displayId || row.pid}`
      });
    },
    goToGroupList() {
      this.$router.push('/group');
    },
  },
  watch: {
    $route(newVal) {
      if (newVal.query.gid && newVal.query.gid !== this.selectedGroupId) {
        this.selectedGroupId = parseInt(newVal.query.gid);
        this.loadAnalysis();
      }
    },
  },
};
</script>

<style scoped>
.class-analysis-container {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
}

.no-permission-card {
  text-align: center;
  padding: 40px;
}

.no-permission-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 20px;
}

.no-permission-content i {
  font-size: 48px;
  color: #E6A23C;
}

.no-permission-content p {
  font-size: 16px;
  color: #606266;
}

.group-select-card {
  margin-bottom: 20px;
}

.group-select-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.group-select-header .title {
  font-size: 18px;
  font-weight: 600;
}

.loading-container {
  text-align: center;
  padding: 40px;
}

.overview-card {
  margin-bottom: 20px;
}

.stat-item {
  text-align: center;
  padding: 15px;
}

.stat-value {
  font-size: 28px;
  font-weight: 600;
  color: #303133;
}

.stat-value.success {
  color: #67C23A;
}

.stat-value.primary {
  color: #409EFF;
}

.stat-value.warning {
  color: #E6A23C;
}

.stat-label {
  font-size: 14px;
  color: #909399;
  margin-top: 5px;
}

.distribution-card,
.trend-card,
.student-rank-card,
.wrong-problems-card,
.hard-problems-card,
.ai-analysis-card {
  margin-bottom: 20px;
}

.cache-time {
  font-size: 12px;
  color: #909399;
  margin-left: 12px;
}

.chart-container {
  min-height: 200px;
  padding: 20px;
}

.trend-chart {
  min-height: 250px;
}

.solved-count {
  color: #67C23A;
  font-weight: 600;
}

.ac-count {
  color: #409EFF;
  font-weight: 600;
}

.error-count {
  color: #F56C6C;
  font-weight: 600;
}

.empty-data {
  text-align: center;
  padding: 30px;
  color: #909399;
}

.ai-analysis-content {
  padding: 20px;
  line-height: 1.8;
}

.ai-analysis-content h2 {
  font-size: 18px;
  color: #303133;
  margin-bottom: 15px;
  border-bottom: 1px solid #EBEEF5;
  padding-bottom: 10px;
}

.ai-analysis-content h3 {
  font-size: 16px;
  color: #303133;
  margin: 15px 0 10px;
}

.ai-analysis-content ul,
.ai-analysis-content ol {
  padding-left: 20px;
}

.ai-analysis-content li {
  margin-bottom: 8px;
}

.ai-analysis-content strong {
  color: #409EFF;
}

@media screen and (max-width: 768px) {
  .class-analysis-container {
    padding: 10px;
  }

  .group-select-header {
    flex-direction: column;
    gap: 10px;
  }

  .stat-item {
    padding: 10px;
  }

  .stat-value {
    font-size: 20px;
  }

  .trend-bar {
    width: 40px;
  }

  .trend-bar-inner {
    width: 30px;
  }
}
</style>

<style>
/* 图表样式 - 不使用 scoped，因为 innerHTML 写入的元素不受 scoped 限制 */
.pie-chart-wrapper {
  display: flex;
  justify-content: center;
}

.pie-stats {
  display: flex;
  flex-wrap: wrap;
  gap: 15px;
  justify-content: center;
}

.pie-stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 10px 20px;
  background: #f5f7fa;
  border-radius: 8px;
  min-width: 100px;
}

.pie-label {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.pie-value {
  font-size: 18px;
  color: #409EFF;
}

.pie-percent {
  font-size: 12px;
  color: #909399;
}

.trend-chart-wrapper {
  display: flex;
  justify-content: space-around;
  align-items: flex-end;
  height: 200px;
  padding: 20px 10px;
}

.trend-bar {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 60px;
}

.trend-bar-inner {
  width: 40px;
  background: #E6A23C;
  border-radius: 4px 4px 0 0;
  position: relative;
  min-height: 10px;
}

.trend-bar-ac {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  background: #67C23A;
  border-radius: 0 0 4px 4px;
}

.trend-label {
  font-size: 12px;
  color: #909399;
  margin-top: 5px;
}

.trend-value {
  font-size: 12px;
  color: #606266;
  margin-top: 2px;
}

@media screen and (max-width: 768px) {
  .trend-bar {
    width: 40px;
  }

  .trend-bar-inner {
    width: 30px;
  }
}
</style>
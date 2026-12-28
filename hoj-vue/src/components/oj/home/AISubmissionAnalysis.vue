<template>
  <el-card class="ai-analysis-card">
    <div slot="header" class="card-header">
      <span class="panel-title home-title">
        <i class="el-icon-data-analysis"></i> AI 答题分析
      </span>
      <el-button
        type="primary"
        size="small"
        icon="el-icon-refresh"
        :loading="loading"
        @click="fetchAnalysis"
      >刷新分析</el-button>
    </div>

    <!-- 未登录提示 -->
    <div v-if="!isLoggedIn" class="not-logged-in">
      <el-empty description="登录后查看您的答题分析">
        <el-button type="primary" @click="handleLogin">立即登录</el-button>
      </el-empty>
    </div>

    <!-- 分析内容 -->
    <div v-else class="analysis-content" v-loading="loading">
      <!-- 统计卡片 -->
      <el-row :gutter="15" class="stats-row">
        <el-col :xs="12" :sm="6">
          <div class="stat-card">
            <div class="stat-value">{{ statistics.totalSubmissions || 0 }}</div>
            <div class="stat-label">总提交</div>
          </div>
        </el-col>
        <el-col :xs="12" :sm="6">
          <div class="stat-card ac">
            <div class="stat-value">{{ statistics.acSubmissions || 0 }}</div>
            <div class="stat-label">AC数</div>
          </div>
        </el-col>
        <el-col :xs="12" :sm="6">
          <div class="stat-card">
            <div class="stat-value">{{ formatAcRate(statistics.acRate) }}</div>
            <div class="stat-label">AC率</div>
          </div>
        </el-col>
        <el-col :xs="12" :sm="6">
          <div class="stat-card solved">
            <div class="stat-value">{{ statistics.solvedCount || 0 }}</div>
            <div class="stat-label">已解决</div>
          </div>
        </el-col>
      </el-row>

      <!-- AI分析结果 -->
      <div class="ai-result" v-if="aiAnalysis">
        <div class="result-header">
          <i class="el-icon-cpu"></i>
          <span>AI 学习建议</span>
        </div>
        <div class="result-content" v-html="renderMarkdown(aiAnalysis)"></div>
      </div>

      <!-- 无数据提示 -->
      <el-empty v-if="!loading && !aiAnalysis && isLoggedIn" description="暂无提交记录，快去刷题吧！" />
    </div>
  </el-card>
</template>

<script>
import api from '@/common/api';
import { mapGetters } from 'vuex';
import myMessage from '@/common/message';

export default {
  name: 'AISubmissionAnalysis',
  data() {
    return {
      loading: false,
      statistics: {},
      aiAnalysis: ''
    };
  },
  computed: {
    ...mapGetters(['isAuthenticated']),
    isLoggedIn() {
      return this.isAuthenticated;
    }
  },
  watch: {
    isAuthenticated(newVal) {
      if (newVal) {
        this.fetchAnalysis();
      }
    }
  },
  mounted() {
    if (this.isAuthenticated) {
      this.fetchAnalysis();
    }
  },
  methods: {
    async fetchAnalysis() {
      if (!this.isAuthenticated) return;

      this.loading = true;
      try {
        const res = await api.getUserSubmissionAnalysis();
        if (res.data && res.data.data) {
          this.statistics = res.data.data.statistics || {};
          this.aiAnalysis = res.data.data.aiAnalysis || '';
        }
      } catch (err) {
        myMessage.error('获取分析数据失败');
      } finally {
        this.loading = false;
      }
    },
    handleLogin() {
      this.$store.dispatch('changeModalStatus', { visible: true });
    },
    formatAcRate(rate) {
      if (!rate) return '0%';
      return rate.toFixed(1) + '%';
    },
    renderMarkdown(content) {
      if (!content) return '';
      let html = content;

      // 代码块
      html = html.replace(/```(\w*)\n([\s\S]*?)```/g, '<pre class="code-block"><code>$2</code></pre>');
      // 行内代码
      html = html.replace(/`([^`]+)`/g, '<code class="inline-code">$1</code>');
      // 标题
      html = html.replace(/^### (.+)$/gm, '<h5>$1</h5>');
      html = html.replace(/^## (.+)$/gm, '<h4>$1</h4>');
      html = html.replace(/^# (.+)$/gm, '<h3>$1</h3>');
      // 粗体
      html = html.replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>');
      // 列表
      html = html.replace(/^- (.+)$/gm, '<li>$1</li>');
      // 换行
      html = html.replace(/\n/g, '<br>');

      return html;
    }
  }
};
</script>

<style scoped>
.ai-analysis-card {
  margin-top: 16px;
  border: none;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.08);
  border-radius: 8px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.home-title {
  font-size: 18px;
  font-weight: 500;
}

.home-title i {
  margin-right: 8px;
  color: #409eff;
}

.stats-row {
  margin-bottom: 16px;
}

.stat-card {
  background: linear-gradient(135deg, #f5f7fa 0%, #e4e7ed 100%);
  border-radius: 8px;
  padding: 12px;
  text-align: center;
  transition: transform 0.2s ease;
}

.stat-card:hover {
  transform: translateY(-2px);
}

.stat-card.ac {
  background: linear-gradient(135deg, #f0f9eb 0%, #e1f3d8 100%);
}

.stat-card.solved {
  background: linear-gradient(135deg, #fdf6ec 0%, #faecd8 100%);
}

.stat-value {
  font-size: 22px;
  font-weight: 600;
  color: #303133;
}

.stat-card.ac .stat-value {
  color: #67c23a;
}

.stat-label {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}

.ai-result {
  background: linear-gradient(135deg, #fafafa 0%, #f5f7fa 100%);
  border: none;
  border-radius: 8px;
  padding: 14px;
}

.result-header {
  font-size: 15px;
  font-weight: 500;
  color: #409eff;
  margin-bottom: 10px;
  display: flex;
  align-items: center;
}

.result-header i {
  margin-right: 8px;
}

.result-content {
  font-size: 14px;
  line-height: 1.7;
  color: #606266;
}

.result-content >>> h3,
.result-content >>> h4,
.result-content >>> h5 {
  margin: 12px 0 8px;
  color: #303133;
}

.result-content >>> strong {
  color: #409eff;
}

.result-content >>> .code-block {
  background: #1e1e1e;
  color: #d4d4d4;
  padding: 10px;
  border-radius: 4px;
  font-family: Consolas, Monaco, monospace;
  font-size: 13px;
  overflow-x: auto;
  margin: 8px 0;
}

.result-content >>> .inline-code {
  background: #f5f7fa;
  padding: 2px 6px;
  border-radius: 3px;
  font-family: Consolas, Monaco, monospace;
  color: #e6a23c;
}

.not-logged-in {
  padding: 30px 0;
}
</style>

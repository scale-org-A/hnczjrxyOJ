<template>
  <div>
    <el-card>
      <div slot="header">
        <el-row :gutter="20" type="flex" align="middle">
          <el-col :span="12">
            <span class="panel-title">
              <i class="el-icon-cpu"></i> AI 编程助手
            </span>
          </el-col>
          <el-col :span="12" style="text-align: right;">
            <el-select v-model="selectedFunction" size="small" placeholder="选择功能模式" clearable style="width: 140px;">
              <el-option v-for="func in functions" :key="func.value" :label="func.label" :value="func.value">
                <i :class="func.icon" style="margin-right: 8px;"></i>{{ func.label }}
              </el-option>
            </el-select>
            <el-button-group style="margin-left: 10px;">
              <el-button size="small" icon="el-icon-delete" @click="clearHistory" title="清空对话">清空</el-button>
              <el-button size="small" icon="el-icon-plus" @click="startNewChat" title="新建对话">新对话</el-button>
            </el-button-group>
          </el-col>
        </el-row>
      </div>

      <el-row :gutter="20">
        <!-- 聊天区域 -->
        <el-col :xs="24" :md="16">
          <div class="chat-section">
            <div class="section-label">
              <i class="el-icon-chat-dot-round"></i> 对话区域
            </div>
            <div class="chat-container" ref="chatContainer">
              <!-- 空状态 -->
              <el-empty v-if="chatHistory.length === 0" description="开始与 AI 对话吧" :image-size="80">
                <template #description>
                  <p>选择功能模式，输入你的问题</p>
                  <p style="color: #909399; font-size: 13px;">支持代码解释、调试、优化、算法帮助等</p>
                </template>
              </el-empty>

              <!-- 消息列表 -->
              <div v-for="(msg, index) in chatHistory" :key="index" class="message-item" :class="msg.role">
                <div class="message-avatar">
                  <i :class="msg.role === 'user' ? 'el-icon-user-solid' : 'el-icon-cpu'"></i>
                </div>
                <div class="message-body">
                  <div class="message-header">
                    <span class="message-role">{{ msg.role === 'user' ? '我' : 'AI 助手' }}</span>
                    <span class="message-time">{{ msg.time }}</span>
                  </div>
                  <div class="message-content" v-if="msg.loading">
                    <i class="el-icon-loading"></i> AI 正在思考...
                  </div>
                  <div class="message-content" v-else v-html="renderMarkdown(msg.content)"></div>
                  <div v-if="msg.role === 'assistant' && !msg.loading" class="message-actions">
                    <el-button type="text" size="mini" icon="el-icon-document-copy" @click="copyMessage(msg.content)">复制</el-button>
                    <el-button type="text" size="mini" icon="el-icon-refresh" @click="regenerate(index)">重新生成</el-button>
                  </div>
                </div>
              </div>
            </div>

            <!-- 输入区域 -->
            <div class="input-section">
              <el-input
                type="textarea"
                :rows="4"
                v-model="userInput"
                placeholder="输入你的问题或粘贴代码... (Ctrl+Enter 发送)"
                @keyup.ctrl.enter.native="sendMessage"
                :disabled="isLoading"
              ></el-input>
              <div class="input-footer">
                <span class="input-tip">
                  <i class="el-icon-info"></i>
                  {{ selectedFunction ? '当前模式: ' + currentFunctionLabel : '选择功能模式可获得更精准的回答' }}
                </span>
                <el-button
                  type="primary"
                  size="small"
                  icon="el-icon-s-promotion"
                  :loading="isLoading"
                  :disabled="!userInput.trim()"
                  @click="sendMessage"
                >{{ isLoading ? '发送中' : '发送' }}</el-button>
              </div>
            </div>
          </div>
        </el-col>

        <!-- 快捷功能区 -->
        <el-col :xs="24" :md="8">
          <div class="func-section">
            <div class="section-label">
              <i class="el-icon-menu"></i> 快捷功能
            </div>
            <div class="func-grid">
              <div
                v-for="func in functions"
                :key="func.value"
                class="func-card"
                :class="{ active: selectedFunction === func.value }"
                @click="selectedFunction = func.value"
              >
                <i :class="func.icon"></i>
                <span>{{ func.label }}</span>
              </div>
            </div>
          </div>

          <div class="example-section">
            <div class="section-label">
              <i class="el-icon-question"></i> 试试这些问题
            </div>
            <div class="example-list">
              <div class="example-item" @click="tryExample('解释一下快速排序算法的原理和时间复杂度')">
                <i class="el-icon-reading"></i>
                <span>解释快速排序算法</span>
              </div>
              <div class="example-item" @click="tryExample('用 Python 实现二叉树的层序遍历')">
                <i class="el-icon-edit"></i>
                <span>实现二叉树层序遍历</span>
              </div>
              <div class="example-item" @click="tryExample('这段代码有什么问题？如何优化？\nfor i in range(n):\n    for j in range(n):\n        print(i, j)')">
                <i class="el-icon-warning"></i>
                <span>分析代码问题</span>
              </div>
              <div class="example-item" @click="tryExample('什么是动态规划？请举例说明')">
                <i class="el-icon-data-analysis"></i>
                <span>解释动态规划</span>
              </div>
            </div>
          </div>

          <div class="tips-section">
            <div class="section-label">
              <i class="el-icon-info"></i> 使用提示
            </div>
            <div class="tips-content">
              <p>• 选择功能模式可获得更专业的回答</p>
              <p>• 粘贴代码时说明编程语言</p>
              <p>• 复杂问题可分步骤提问</p>
              <p>• 支持多轮对话，AI 会记住上下文</p>
            </div>
          </div>
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script>
import api from '@/common/api';
import myMessage from '@/common/message';

export default {
  name: 'AIAssistant',
  data() {
    return {
      selectedFunction: null,
      userInput: '',
      chatHistory: [],
      isLoading: false,
      functions: [
        { value: 'code-explanation', label: '代码解释', icon: 'el-icon-reading' },
        { value: 'code-review', label: '代码审查', icon: 'el-icon-view' },
        { value: 'code-optimization', label: '代码优化', icon: 'el-icon-magic-stick' },
        { value: 'code-generation', label: '代码生成', icon: 'el-icon-edit' },
        { value: 'code-debugging', label: '错误调试', icon: 'el-icon-warning-outline' },
        { value: 'algorithm-help', label: '算法帮助', icon: 'el-icon-data-analysis' }
      ]
    };
  },
  computed: {
    currentFunctionLabel() {
      const func = this.functions.find(f => f.value === this.selectedFunction);
      return func ? func.label : '';
    }
  },
  methods: {
    tryExample(text) {
      this.userInput = text;
    },
    startNewChat() {
      this.chatHistory = [];
      this.userInput = '';
      myMessage.success('已开始新对话');
    },
    async sendMessage() {
      if (!this.userInput.trim() || this.isLoading) return;

      const content = this.userInput.trim();
      this.userInput = '';

      this.chatHistory.push({
        role: 'user',
        content: content,
        time: this.getTime()
      });

      this.chatHistory.push({
        role: 'assistant',
        content: '',
        loading: true,
        time: this.getTime()
      });

      this.isLoading = true;
      this.scrollToBottom();

      try {
        const history = this.chatHistory.slice(0, -1).map(msg => ({
          role: msg.role,
          content: msg.content
        }));

        const lastMsg = this.chatHistory[this.chatHistory.length - 1];
        lastMsg.loading = false;

        // 使用流式 API
        api.aiAssistantStream({
          functionType: this.selectedFunction,
          content: content,
          language: '',
          history: history.slice(-10)
        },
        (chunk) => {
          // 接收到数据块
          if (chunk.startsWith('[ERROR]')) {
            lastMsg.content = chunk.substring(7);
          } else {
            lastMsg.content += chunk;
          }
          this.scrollToBottom();
        },
        () => {
          // 完成
          this.isLoading = false;
          this.scrollToBottom();
        },
        (err) => {
          // 错误
          lastMsg.content = err?.message || '请求失败，请稍后重试。';
          lastMsg.loading = false;
          this.isLoading = false;
          myMessage.error('AI 请求失败: ' + (err?.message || '未知错误'));
        }
        );

      } catch (err) {
        const lastMsg = this.chatHistory[this.chatHistory.length - 1];
        lastMsg.content = err?.data?.msg || '请求失败，请稍后重试。';
        lastMsg.loading = false;
        myMessage.error('AI 请求失败');
        this.isLoading = false;
        this.scrollToBottom();
      }
    },
    async regenerate(index) {
      if (index < 1 || this.isLoading) return;
      const userMsg = this.chatHistory[index - 1];
      if (userMsg.role !== 'user') return;

      this.chatHistory.splice(index, 1);
      this.chatHistory.push({
        role: 'assistant',
        content: '',
        loading: true,
        time: this.getTime()
      });

      this.isLoading = true;

      try {
        const history = this.chatHistory.slice(0, -1).map(msg => ({
          role: msg.role,
          content: msg.content
        }));

        const lastMsg = this.chatHistory[this.chatHistory.length - 1];
        lastMsg.loading = false;

        api.aiAssistantStream({
          functionType: this.selectedFunction,
          content: userMsg.content,
          language: '',
          history: history.slice(-10)
        },
        (chunk) => {
          if (chunk.startsWith('[ERROR]')) {
            lastMsg.content = chunk.substring(7);
          } else {
            lastMsg.content += chunk;
          }
          this.scrollToBottom();
        },
        () => {
          this.isLoading = false;
          this.scrollToBottom();
        },
        (err) => {
          lastMsg.content = err?.message || '请求失败，请稍后重试。';
          lastMsg.loading = false;
          this.isLoading = false;
          myMessage.error('AI 请求失败: ' + (err?.message || '未知错误'));
        }
        );

      } catch (err) {
        const lastMsg = this.chatHistory[this.chatHistory.length - 1];
        lastMsg.content = err?.data?.msg || '请求失败，请稍后重试。';
        lastMsg.loading = false;
        this.isLoading = false;
      }
    },
    copyMessage(content) {
      navigator.clipboard.writeText(content).then(() => {
        myMessage.success('已复制到剪贴板');
      });
    },
    clearHistory() {
      this.$confirm('确定要清空当前对话吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        this.chatHistory = [];
      }).catch(() => {});
    },
    renderMarkdown(content) {
      if (!content) return '';
      let html = content;

      // 先处理代码块（避免被其他规则干扰）
      html = html.replace(/```(\w*)\n([\s\S]*?)```/g, '<pre class="code-block"><code>$2</code></pre>');

      // 处理行内代码
      html = html.replace(/`([^`]+)`/g, '<code class="inline-code">$1</code>');

      // 处理标题（需要在换行处理之前）
      html = html.replace(/^#### (.+)$/gm, '<h5>$1</h5>');
      html = html.replace(/^### (.+)$/gm, '<h4>$1</h4>');
      html = html.replace(/^## (.+)$/gm, '<h3>$1</h3>');
      html = html.replace(/^# (.+)$/gm, '<h2>$1</h2>');

      // 处理粗体和斜体
      html = html.replace(/\*\*\*(.+?)\*\*\*/g, '<strong><em>$1</em></strong>');
      html = html.replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>');
      html = html.replace(/\*(.+?)\*/g, '<em>$1</em>');

      // 处理列表（无序和有序）
      html = html.replace(/^\s*[-*]\s+(.+)$/gm, '<li>$1</li>');
      html = html.replace(/^\s*(\d+)\.\s+(.+)$/gm, '<li>$2</li>');

      // 将连续的 li 标签包裹在 ul/ol 中
      html = html.replace(/(<li>[\s\S]*?<\/li>)/g, '<ul>$1</ul>');
      html = html.replace(/<\/ul>\s*<ul>/g, '');

      // 处理段落（双换行）
      html = html.replace(/\n\n/g, '</p><p>');

      // 处理单换行
      html = html.replace(/\n/g, '<br>');

      // 清理多余的空标签
      html = html.replace(/<p><\/p>/g, '');
      html = html.replace(/<p><br>/g, '<p>');
      html = html.replace(/<br><\/p>/g, '</p>');

      return html;
    },
    getTime() {
      const now = new Date();
      return now.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' });
    },
    scrollToBottom() {
      this.$nextTick(() => {
        const container = this.$refs.chatContainer;
        if (container) container.scrollTop = container.scrollHeight;
      });
    }
  }
};
</script>

<style scoped>
.panel-title {
  font-size: 18px;
  font-weight: 500;
}

.panel-title i {
  margin-right: 8px;
  color: #409eff;
}

.section-label {
  font-weight: 500;
  margin-bottom: 12px;
  color: #303133;
}

.section-label i {
  margin-right: 6px;
  color: #409eff;
}

/* 聊天区域 */
.chat-section {
  margin-bottom: 15px;
}

.chat-container {
  min-height: 400px;
  max-height: 500px;
  overflow-y: auto;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  padding: 15px;
  background: #fafafa;
  margin-bottom: 15px;
}

.chat-container::-webkit-scrollbar {
  width: 6px;
}

.chat-container::-webkit-scrollbar-thumb {
  background: #dcdfe6;
  border-radius: 3px;
}

/* 消息样式 */
.message-item {
  display: flex;
  margin-bottom: 20px;
}

.message-item.user {
  flex-direction: row-reverse;
}

.message-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  color: #fff;
  font-size: 16px;
}

.message-item.user .message-avatar {
  background: #67c23a;
}

.message-item.assistant .message-avatar {
  background: #409eff;
}

.message-body {
  margin: 0 12px;
  max-width: 80%;
}

.message-header {
  display: flex;
  align-items: center;
  margin-bottom: 6px;
}

.message-role {
  font-size: 13px;
  font-weight: 500;
  color: #303133;
  margin-right: 10px;
}

.message-time {
  font-size: 12px;
  color: #909399;
}

.message-content {
  background: #fff;
  padding: 12px 16px;
  border-radius: 8px;
  border: 1px solid #ebeef5;
  font-size: 14px;
  line-height: 1.6;
  color: #303133;
}

.message-item.user .message-content {
  background: #409eff;
  color: #fff;
  border: none;
}

.message-actions {
  margin-top: 8px;
}

.message-actions .el-button {
  padding: 2px 8px;
  color: #909399;
}

.message-actions .el-button:hover {
  color: #409eff;
}

/* 代码块样式 */
.message-content >>> .code-block {
  background: #1e1e1e;
  color: #d4d4d4;
  padding: 12px;
  border-radius: 4px;
  font-family: Consolas, Monaco, monospace;
  font-size: 13px;
  overflow-x: auto;
  margin: 8px 0;
}

.message-content >>> .inline-code {
  background: #f5f7fa;
  padding: 2px 6px;
  border-radius: 3px;
  font-family: Consolas, Monaco, monospace;
  font-size: 13px;
  color: #e6a23c;
}

.message-item.user >>> .inline-code {
  background: rgba(255,255,255,0.2);
  color: #fff;
}

.message-content >>> h3, .message-content >>> h4 {
  margin: 10px 0 6px;
  color: #303133;
}

.message-item.user >>> h3, .message-item.user >>> h4 {
  color: #fff;
}

/* 输入区域 */
.input-section {
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  overflow: hidden;
}

.input-section >>> .el-textarea__inner {
  border: none;
  border-radius: 0;
}

.input-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 15px;
  background: #fafafa;
  border-top: 1px solid #ebeef5;
}

.input-tip {
  font-size: 13px;
  color: #909399;
}

.input-tip i {
  margin-right: 4px;
}

/* 快捷功能区 */
.func-section, .example-section, .tips-section {
  margin-bottom: 20px;
}

.func-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
}

.func-card {
  padding: 15px 12px;
  background: #fafafa;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  cursor: pointer;
  text-align: center;
  transition: all 0.2s;
}

.func-card:hover {
  background: #ecf5ff;
  border-color: #409eff;
}

.func-card.active {
  background: #409eff;
  border-color: #409eff;
  color: #fff;
}

.func-card i {
  font-size: 20px;
  margin-bottom: 6px;
  display: block;
}

.func-card span {
  font-size: 13px;
}

/* 示例列表 */
.example-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.example-item {
  padding: 12px;
  background: #fafafa;
  border-radius: 4px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 10px;
  transition: all 0.2s;
  font-size: 13px;
  color: #606266;
}

.example-item:hover {
  background: #ecf5ff;
  color: #409eff;
}

.example-item i {
  color: #409eff;
}

/* 提示区 */
.tips-content {
  background: #fdf6ec;
  padding: 12px 15px;
  border-radius: 4px;
  font-size: 13px;
  color: #e6a23c;
  line-height: 1.8;
}

.tips-content p {
  margin: 0;
}

/* 响应式 */
@media (max-width: 768px) {
  .func-grid {
    grid-template-columns: repeat(3, 1fr);
  }

  .message-body {
    max-width: 90%;
  }
}
</style>

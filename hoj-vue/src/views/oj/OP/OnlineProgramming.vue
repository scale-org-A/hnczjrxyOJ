<template>
  <div>
    <el-card>
      <div slot="header">
        <el-row :gutter="20" type="flex" align="middle">
          <el-col :span="12">
            <span class="panel-title">
              <i class="el-icon-edit-outline"></i> 在线编程
            </span>
          </el-col>
          <el-col :span="12" style="text-align: right;">
            <el-select v-model="language" size="small" @change="onChangeLang" style="width: 120px;">
              <el-option v-for="lang in languages" :key="lang" :label="lang" :value="lang"></el-option>
            </el-select>
            <el-button-group style="margin-left: 10px;">
              <el-button size="small" icon="el-icon-refresh" @click="onResetToTemplate" title="重置代码"></el-button>
              <el-button size="small" :icon="theme === 'solarized' ? 'el-icon-sunny' : 'el-icon-moon'" @click="toggleTheme" title="切换主题"></el-button>
            </el-button-group>
          </el-col>
        </el-row>
      </div>

      <el-row :gutter="20">
        <!-- 代码编辑区 -->
        <el-col :xs="24" :md="14">
          <div class="editor-section">
            <div class="section-label">代码编辑器</div>
            <div class="editor-wrapper">
              <CodeMirror
                :value.sync="code"
                :languages="languages"
                :language.sync="language"
                :theme.sync="theme"
                :height="400"
                :fontSize.sync="fontSize"
                :tabSize.sync="tabSize"
                @resetCode="onResetToTemplate"
                @changeTheme="onChangeTheme"
                @changeLang="onChangeLang"
              />
            </div>
            <div class="code-info">
              <span><i class="el-icon-document"></i> {{ codeLines }} 行</span>
              <span><i class="el-icon-document-copy"></i> {{ codeChars }} 字符</span>
            </div>
          </div>
        </el-col>

        <!-- 输入输出区 -->
        <el-col :xs="24" :md="10">
          <!-- 输入区 -->
          <div class="io-section">
            <div class="section-label">
              <i class="el-icon-upload2"></i> 输入数据
              <el-button size="mini" icon="el-icon-delete" @click="userInput = ''" style="float: right;">清空</el-button>
            </div>
            <el-input
              type="textarea"
              :rows="5"
              placeholder="请输入测试用例数据..."
              v-model="userInput"
            ></el-input>
          </div>

          <!-- 输出区 -->
          <div class="io-section">
            <div class="section-label">
              <i class="el-icon-download"></i> 执行结果
              <el-button v-if="executeResult" size="mini" icon="el-icon-document-copy" @click="copyOutput" style="float: right;">复制</el-button>
            </div>
            <div class="output-area">
              <!-- 执行中 -->
              <div v-if="executing" class="executing-state">
                <i class="el-icon-loading"></i> 正在执行代码...
              </div>
              <!-- 执行结果 -->
              <div v-else-if="executeResult">
                <div :class="['status-bar', statusClass]">
                  <i :class="statusIcon"></i>
                  <span>{{ statusText }}</span>
                  <span class="status-detail">耗时: {{ executeResult.time || 0 }}ms | 内存: {{ executeResult.memory || 0 }}KB</span>
                </div>
                <div v-if="executeResult.output" class="output-box">
                  <div class="output-label">程序输出</div>
                  <pre class="output-data">{{ executeResult.output }}</pre>
                </div>
                <div v-if="executeResult.error" class="error-box">
                  <div class="error-label">错误信息</div>
                  <pre class="error-data">{{ executeResult.error }}</pre>
                </div>
              </div>
              <!-- 空状态 -->
              <el-empty v-else description="运行代码后，结果将显示在这里" :image-size="60"></el-empty>
            </div>
          </div>

          <!-- 操作按钮 -->
          <div class="action-buttons">
            <el-button
              type="primary"
              icon="el-icon-caret-right"
              :loading="executing"
              @click="executeCode"
              :disabled="!code.trim()"
            >{{ executing ? '执行中...' : '运行代码' }}</el-button>
            <el-button icon="el-icon-refresh" @click="resetCode">重置</el-button>
          </div>
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script>
import { mapGetters } from 'vuex';
import storage from '@/common/storage';
import api from '@/common/api';
import myMessage from '@/common/message';
import CodeMirror from '@/components/oj/common/CodeMirror.vue';

const JUDGE_STATUS = {
  PENDING: 5,
  JUDGING: 7,
  AC: 0,
  PE: -3,
  WA: -1,
  TLE: 1,
  MLE: 2,
  OLE: -10,
  RE: 3,
  CE: -2,
  SE: 4,
};

export default {
  name: 'OnlineProgramming',
  components: { CodeMirror },
  data() {
    return {
      code: '',
      language: 'C++',
      languages: ['C', 'C++', 'Java', 'Python3', 'JavaScript Node'],
      theme: 'solarized',
      fontSize: '14px',
      tabSize: 4,
      userInput: '',
      executing: false,
      executeResult: null,
      languageTemplates: {
        'C': `#include <stdio.h>

int main() {
    int n;
    scanf("%d", &n);
    printf("输入的数字是: %d\\n", n);
    return 0;
}`,
        'C++': `#include <iostream>
using namespace std;

int main() {
    int n;
    cin >> n;
    cout << "输入的数字是: " << n << endl;
    return 0;
}`,
        'Java': `import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        System.out.println("输入的数字是: " + n);
    }
}`,
        'Python3': `def main():
    n = int(input())
    print(f"输入的数字是: {n}")

if __name__ == "__main__":
    main()`,
        'JavaScript Node': `const readline = require('readline');
const rl = readline.createInterface({
    input: process.stdin,
    output: process.stdout
});

rl.on('line', (line) => {
    const n = parseInt(line);
    console.log(\`输入的数字是: \${n}\`);
    rl.close();
});`
      }
    };
  },
  computed: {
    ...mapGetters(['isAuthenticated']),
    codeLines() {
      return this.code ? this.code.split('\n').length : 0;
    },
    codeChars() {
      return this.code ? this.code.length : 0;
    },
    statusText() {
      if (!this.executeResult) return '';
      const status = this.executeResult.status;
      const statusMap = {
        [JUDGE_STATUS.AC]: '答案正确',
        [JUDGE_STATUS.CE]: '编译错误',
        [JUDGE_STATUS.WA]: '答案错误',
        [JUDGE_STATUS.TLE]: '时间超限',
        [JUDGE_STATUS.MLE]: '内存超限',
        [JUDGE_STATUS.RE]: '运行错误',
        [JUDGE_STATUS.SE]: '系统错误',
      };
      return statusMap[status] || `状态 ${status}`;
    },
    statusClass() {
      if (!this.executeResult) return '';
      const status = this.executeResult.status;
      if (status === JUDGE_STATUS.AC) return 'status-success';
      if ([JUDGE_STATUS.CE, JUDGE_STATUS.RE, JUDGE_STATUS.SE].includes(status)) return 'status-error';
      return 'status-warning';
    },
    statusIcon() {
      if (!this.executeResult) return 'el-icon-question';
      const status = this.executeResult.status;
      if (status === JUDGE_STATUS.AC) return 'el-icon-success';
      if ([JUDGE_STATUS.CE, JUDGE_STATUS.RE, JUDGE_STATUS.SE].includes(status)) return 'el-icon-error';
      return 'el-icon-warning';
    }
  },
  methods: {
    initCode() {
      this.code = this.languageTemplates[this.language] || this.languageTemplates['C++'];
    },
    toggleTheme() {
      this.theme = this.theme === 'solarized' ? 'material' : 'solarized';
      storage.set('online_theme', this.theme);
    },
    resetCode() {
      this.initCode();
      this.userInput = '';
      this.executeResult = null;
    },
    async executeCode() {
      if (!this.code.trim()) {
        myMessage.error('代码不能为空');
        return;
      }
      if (!this.isAuthenticated) {
        myMessage.warning('请先登录');
        return;
      }

      this.executing = true;
      this.executeResult = null;

      try {
        const executeData = {
          code: this.code,
          language: this.language,
          userInput: this.userInput,
          timeLimit: 2000,
          memoryLimit: 512
        };

        const submitRes = await api.OnlinePrograming(executeData);
        const executeKey = submitRes.data.data;

        if (!executeKey) {
          myMessage.error('提交执行请求失败');
          return;
        }

        const maxAttempts = 60;
        let attempts = 0;

        while (attempts < maxAttempts) {
          await new Promise(resolve => setTimeout(resolve, 1000));
          attempts++;

          const resultRes = await api.getOnlineExecuteResult(executeKey);
          const result = resultRes.data.data;

          if (result && result.status !== JUDGE_STATUS.PENDING && result.status !== JUDGE_STATUS.JUDGING) {
            this.executeResult = result;
            if (result.status === JUDGE_STATUS.AC) {
              myMessage.success('执行成功');
            } else {
              myMessage.warning(this.statusText);
            }
            return;
          }
        }

        myMessage.warning('执行超时，请稍后重试');
      } catch (error) {
        const errorMsg = error?.data?.msg || error?.message || '服务器错误';
        myMessage.error('执行失败: ' + errorMsg);
      } finally {
        this.executing = false;
      }
    },
    onResetToTemplate() {
      this.$confirm('确定要重置为初始代码吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        this.initCode();
      });
    },
    onChangeLang(newLang) {
      this.language = newLang;
      storage.set('online_language', newLang);
      this.code = this.languageTemplates[newLang] || this.languageTemplates['C++'];
    },
    onChangeTheme(newTheme) {
      this.theme = newTheme;
      storage.set('online_theme', newTheme);
    },
    copyOutput() {
      if (this.executeResult?.output) {
        navigator.clipboard.writeText(this.executeResult.output);
        this.$message.success('已复制到剪贴板');
      }
    }
  },
  created() {
    const savedLang = storage.get('online_language');
    const savedTheme = storage.get('online_theme');
    if (savedLang) this.language = savedLang;
    if (savedTheme) this.theme = savedTheme;
    this.initCode();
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
  margin-bottom: 10px;
  color: #303133;
}

.section-label i {
  margin-right: 5px;
  color: #409eff;
}

.editor-section {
  margin-bottom: 15px;
}

.editor-wrapper {
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  overflow: hidden;
}

.code-info {
  margin-top: 10px;
  color: #909399;
  font-size: 13px;
}

.code-info span {
  margin-right: 15px;
}

.code-info i {
  margin-right: 5px;
}

.io-section {
  margin-bottom: 15px;
}

.output-area {
  min-height: 150px;
  max-height: 250px;
  overflow-y: auto;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  padding: 10px;
  background: #fafafa;
}

.executing-state {
  text-align: center;
  padding: 30px;
  color: #409eff;
}

.status-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px;
  border-radius: 4px;
  margin-bottom: 10px;
}

.status-success {
  background: #f0f9eb;
  color: #67c23a;
}

.status-warning {
  background: #fdf6ec;
  color: #e6a23c;
}

.status-error {
  background: #fef0f0;
  color: #f56c6c;
}

.status-detail {
  margin-left: auto;
  font-size: 12px;
}

.output-box, .error-box {
  margin-top: 10px;
}

.output-label, .error-label {
  font-size: 12px;
  color: #909399;
  margin-bottom: 5px;
}

.error-label {
  color: #f56c6c;
}

.output-data, .error-data {
  background: white;
  padding: 10px;
  border-radius: 4px;
  font-family: Consolas, Monaco, monospace;
  font-size: 13px;
  white-space: pre-wrap;
  word-break: break-all;
  margin: 0;
}

.error-data {
  color: #f56c6c;
}

.action-buttons {
  text-align: center;
  margin-top: 15px;
}

.action-buttons .el-button {
  margin: 0 5px;
}
</style>

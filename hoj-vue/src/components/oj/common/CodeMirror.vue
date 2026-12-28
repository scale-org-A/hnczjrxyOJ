<template>
  <div style="margin: 0px 0px 15px 0px;font-size: 14px;position: relative">
    <el-row
      class="header"
      id="js-right-header"
    >
      <el-col
        :xs="24"
        :sm="16"
        :md="16"
        :lg="16"
      >
        <div class="select-row">
          <span>{{ $t('m.Lang') }}:</span>
          <span>
            <el-select
              :value="this.language"
              @change="onLangChange"
              class="left-adjust"
              size="small"
            >
              <el-option
                v-for="item in languages"
                :key="item"
                :value="item"
              >{{ item }}
              </el-option>
            </el-select>
          </span>
          <span>
            <el-tooltip
              :content="$t('m.Reset_Code')"
              placement="top"
            >
              <el-button
                icon="el-icon-refresh"
                @click="onResetClick"
                size="small"
              ></el-button>
            </el-tooltip>
          </span>
          <span v-if="isAuthenticated && !submitDisabled">
            <el-tooltip
              :content="$t('m.Get_Recently_Passed_Code')"
              placement="top"
            >
              <el-button
                icon="el-icon-download"
                size="small"
                @click="getUserLastAccepetedCode"
              >
              </el-button>
            </el-tooltip>
          </span>
        </div>
      </el-col>
      <el-col
        :xs="24"
        :sm="8"
        :md="8"
        :lg="8"
      >
        <div class="select-row fl-right">
          <span>
            <el-tooltip
              :content="$t('m.Upload_file')"
              placement="bottom"
            >
              <el-button
                icon="el-icon-upload"
                @click="onUploadFile"
                size="small"
              ></el-button>
            </el-tooltip>
          </span>
          <span>
            <input
              type="file"
              id="file-uploader"
              style="display: none"
              @change="onUploadFileDone"
            />
          </span>
          <span>
            <el-tooltip
              :content="$t('m.Code_Editor_Setting')"
              placement="top"
            >
              <el-popover
                placement="bottom"
                width="300"
                trigger="click"
              >
                <el-button
                  slot="reference"
                  icon="el-icon-s-tools"
                  size="small"
                >
                </el-button>
                <div class="setting-title">{{ $t('m.Setting') }}</div>
                <div class="setting-item">
                  <span class="setting-item-name">
                    <i class="fa fa-tachometer"></i>
                    {{ $t('m.Theme') }}
                  </span>
                  <el-select
                    :value="this.theme"
                    @change="onThemeChange"
                    class="setting-item-value"
                    size="small"
                  >
                    <el-option
                      v-for="item in themes"
                      :key="item.label"
                      :label="$t('m.' + item.label)"
                      :value="item.value"
                    >{{ $t('m.' + item.label) }}
                    </el-option>
                  </el-select>
                </div>
                <div class="setting-item">
                  <span class="setting-item-name">
                    <i class="fa fa-font"></i>
                    {{ $t('m.FontSize') }}
                  </span>
                  <el-select
                    :value="fontSize"
                    @change="onFontSizeChange"
                    class="setting-item-value"
                    size="small"
                  >
                    <el-option
                      v-for="item in fontSizes"
                      :key="item"
                      :label="item"
                      :value="item"
                    >{{ item }}
                    </el-option>
                  </el-select>
                </div>
                <div class="setting-item">
                  <span class="setting-item-name">
                    <svg
                      focusable="false"
                      viewBox="0 0 1024 1024"
                      fill="currentColor"
                      width="1.2em"
                      height="1.2em"
                      style="vertical-align: text-bottom;"
                      aria-hidden="true"
                    >
                      <g transform="translate(101.57 355.48)">
                        <rect
                          width="812.53"
                          height="152.35"
                          x="0"
                          y="0"
                          rx="50.78"
                        ></rect>
                        <rect
                          width="812.53"
                          height="50.78"
                          x="0"
                          y="253.92"
                          rx="25.39"
                        ></rect>
                        <rect
                          width="50.78"
                          height="203.13"
                          x="0"
                          y="177.74"
                          rx="25.39"
                        ></rect>
                        <rect
                          width="50.78"
                          height="203.13"
                          x="761.75"
                          y="177.74"
                          rx="25.39"
                        ></rect>
                      </g>
                    </svg> {{ $t('m.TabSize') }}
                  </span>
                  <el-select
                    :value="tabSize"
                    @change="onTabSizeChange"
                    class="setting-item-value"
                    size="small"
                  >
                    <el-option
                      :label="$t('m.Two_Spaces') "
                      :value="2"
                    >
                      {{ $t('m.Two_Spaces') }}
                    </el-option>
                    <el-option
                      :label="$t('m.Four_Spaces') "
                      :value="4"
                    >
                      {{ $t('m.Four_Spaces') }}
                    </el-option>
                    <el-option
                      :label="$t('m.Eight_Spaces') "
                      :value="8"
                    >
                      {{ $t('m.Eight_Spaces') }}
                    </el-option>
                  </el-select>
                </div>
              </el-popover>
            </el-tooltip>
          </span>
          <template v-if="supportFocusMode">
            <span
              v-if="!openFocusMode"
              class="hidden-sm-and-down"
            >
              <el-tooltip
                :content="$t('m.Enter_Focus_Mode')"
                placement="bottom"
              >
                <el-button
                  icon="el-icon-full-screen"
                  @click="switchFocusMode(true)"
                  size="small"
                ></el-button>
              </el-tooltip>
            </span>
            <span
              v-else
              class="hidden-sm-and-down"
            >
              <el-tooltip
                :content="$t('m.Exit_Focus_Mode')"
                placement="bottom"
              >
                <el-button
                  @click="switchFocusMode(false)"
                  size="small"
                >
                  <svg
                    focusable="false"
                    viewBox="0 0 1024 1024"
                    fill="currentColor"
                    width="0.95em"
                    height="0.95em"
                    aria-hidden="true"
                  >
                    <path d="M463.04 863.32h-88.51V641.14H152.35v-88.87H463.4l-.36 311.05zM863.32 463.4H552.27l.31-311.05h88.56v222.18h222.18v88.87z">
                    </path>
                  </svg>
                </el-button>
              </el-tooltip>
            </span>
          </template>
        </div>
      </el-col>
    </el-row>
    <div :style="'line-height: 1.5;font-size:'+fontSize">
      <codemirror
        class="js-right"
        :value="value"
        :options="options"
        @change="onEditorCodeChange"
        ref="myEditor"
      >
      </codemirror>
    </div>
    <el-drawer
      :visible.sync="openTestCaseDrawer"
      class="test-drawer"
      :modal="false"
      size="280px"
      :with-header="false"
      @close="closeDrawer"
      direction="btt"
    >
      <div class="test-panel">
        <div class="test-panel-header">
          <span class="test-panel-title">在线测试</span>
          <el-button type="text" size="small" @click="closeDrawer">
            <i class="el-icon-close"></i>
          </el-button>
        </div>
        <div class="test-panel-body">
          <div class="test-input-section">
            <div class="section-label">
              <span>测试输入</span>
              <div class="sample-tags">
                <el-tag
                  v-for="(example, index) of problemTestCase"
                  :key="index"
                  size="mini"
                  :effect="example.active?'dark':'plain'"
                  type="info"
                  @click="addTestCaseToTestJudge(example.input, example.output, index)"
                >用例{{ index+1 }}</el-tag>
              </div>
            </div>
            <el-input
              type="textarea"
              :rows="4"
              resize="none"
              v-model="userInput"
              placeholder="输入测试数据..."
            />
          </div>
          <div class="test-run-btn">
            <el-button
              type="primary"
              size="small"
              @click="submitTestJudge"
              :loading="testJudgeLoding"
            >
              <i class="el-icon-video-play" v-if="!testJudgeLoding"></i>
              运行测试
            </el-button>
          </div>
          <div class="test-result-section" v-if="testJudgeRes.status != -10">
            <div class="section-label">运行结果</div>
            <div class="result-status" :class="'status-' + (testJudgeRes.status == 0 ? 'ac' : 'other')">
              <template v-if="testJudgeRes.status == 0">
                <i class="el-icon-success"></i> 通过
              </template>
              <template v-else-if="testJudgeRes.status == -2">
                <i class="el-icon-warning"></i> 编译错误
              </template>
              <template v-else>
                <i class="el-icon-error"></i> {{ testJudgeRes.status | judgeStatus }}
              </template>
            </div>
            <div class="result-info" v-if="testJudgeRes.status != -2">
              <span><i class="el-icon-time"></i> {{ testJudgeRes.time || '--' }}ms</span>
              <span><i class="el-icon-cpu"></i> {{ testJudgeRes.memory || '--' }}KB</span>
            </div>
            <div class="result-output" v-if="testJudgeRes.userOutput">
              <div class="output-label">输出:</div>
              <pre class="output-text">{{ testJudgeRes.userOutput }}</pre>
            </div>
            <div class="result-error" v-if="testJudgeRes.stderr">
              <pre>{{ testJudgeRes.stderr }}</pre>
            </div>
          </div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>
<script>
import utils from "@/common/utils";
import api from "@/common/api";
import myMessage from "@/common/message";
import { codemirror, CodeMirror } from "vue-codemirror-lite";
import { JUDGE_STATUS, JUDGE_STATUS_RESERVE } from "@/common/constants";

// 风格对应的样式
import "codemirror/theme/monokai.css";
import "codemirror/theme/solarized.css";
import "codemirror/theme/material.css";
import "codemirror/theme/idea.css";
import "codemirror/theme/eclipse.css";
import "codemirror/theme/base16-dark.css";
import "codemirror/theme/cobalt.css";
import "codemirror/theme/dracula.css";

// highlightSelectionMatches
import "codemirror/addon/scroll/annotatescrollbar.js";
import "codemirror/addon/search/matchesonscrollbar.js";
import "codemirror/addon/dialog/dialog.js";
import "codemirror/addon/dialog/dialog.css";
import "codemirror/addon/search/searchcursor.js";
import "codemirror/addon/search/search.js";
import "codemirror/addon/search/match-highlighter.js";

// mode
import "codemirror/mode/clike/clike.js";
import "codemirror/mode/python/python.js";
import "codemirror/mode/pascal/pascal.js"; //pascal
import "codemirror/mode/go/go.js"; //go
import "codemirror/mode/d/d.js"; //d
import "codemirror/mode/haskell/haskell.js"; //haskell
import "codemirror/mode/mllike/mllike.js"; //OCaml
import "codemirror/mode/perl/perl.js"; //perl
import "codemirror/mode/php/php.js"; //php
import "codemirror/mode/ruby/ruby.js"; //ruby
import "codemirror/mode/rust/rust.js"; //rust
import "codemirror/mode/javascript/javascript.js"; //javascript
import "codemirror/mode/fortran/fortran.js"; //fortran

// active-line.js
import "codemirror/addon/selection/active-line.js";

// foldGutter
import "codemirror/addon/fold/foldgutter.css";
import "codemirror/addon/fold/foldgutter.js";

import "codemirror/addon/edit/matchbrackets.js";
import "codemirror/addon/edit/matchtags.js";
import "codemirror/addon/edit/closetag.js";
import "codemirror/addon/edit/closebrackets.js";
import "codemirror/addon/fold/brace-fold.js";
import "codemirror/addon/fold/indent-fold.js";
import "codemirror/addon/hint/show-hint.css";
import "codemirror/addon/hint/show-hint.js";
import "codemirror/addon/hint/anyword-hint.js";
import 'codemirror/addon/hint/javascript-hint'
import "codemirror/addon/selection/mark-selection.js";

export default {
  name: "CodeMirror",
  components: {
    codemirror,
  },
  props: {
    value: {
      type: String,
      default: "",
    },
    languages: {
      type: Array,
      default: () => {
        return ["C", "C++", "Java", "Python3", "Python2"];
      },
    },
    language: {
      type: String,
      default: "C",
    },
    height:{
      type:Number,
      default: 550
    },
    theme: {
      type: String,
      default: "solarized",
    },
    fontSize: {
      type: String,
      default: "14px",
    },
    tabSize: {
      type: Number,
      default: 4,
    },
    openTestCaseDrawer: {
      type: Boolean,
      default: false,
    },
    pid: {
      type: Number,
    },
    type: {
      type: String,
      default: "public",
    },
    problemTestCase: {
      type: Array,
    },
    isAuthenticated: {
      type: Boolean,
      default: false,
    },
    isRemoteJudge: {
      type: Boolean,
      default: false,
    },
    openFocusMode: {
      type: Boolean,
      default: false,
    },
    submitDisabled: {
      type: Boolean,
      default: false,
    },
  },
  data() {
    return {
      options: {
        // codemirror options
        tabSize: this.tabSize,
        mode: "text/x-csrc",
        theme: "solarized",
        // 显示行号
        lineNumbers: true,
        line: true,
        // 代码折叠
        foldGutter: true,
        gutters: ["CodeMirror-linenumbers", "CodeMirror-foldgutter"],
        lineWrapping: true,
        // 选中文本自动高亮，及高亮方式
        styleSelectedText: true,
        showCursorWhenSelecting: true,
        highlightSelectionMatches: { showToken: /\w/, annotateScrollbar: true },
        // extraKeys: { Ctrl: 'autocomplete' }, //自定义快捷键
        matchBrackets: true, //括号匹配
        indentUnit: this.tabSize, //一个块（编辑语言中的含义）应缩进多少个空格
        styleActiveLine: true,
        autoCloseBrackets: true,
        autoCloseTags: true,
        hintOptions: {
          // 当匹配只有一项的时候是否自动补全
          completeSingle: false,
        },
      },
      mode: {
        C: "text/x-csrc",
      },
      themes: [
        { label: "monokai", value: "monokai" },
        { label: "solarized", value: "solarized" },
        { label: "material", value: "material" },
        { label: "idea", value: "idea" },
        { label: "eclipse", value: "eclipse" },
        { label: "base16_dark", value: "base16-dark" },
        { label: "cobalt", value: "cobalt" },
        { label: "dracula", value: "dracula" },
      ],
      fontSizes: ["12px", "14px", "16px", "18px", "20px"],
      testJudgeActiveTab: "input",
      userInput: "",
      expectedOutput: null,
      testJudgeRes: {
        status: -10,
        problemJudgeMode: "default",
      },
      testJudgeKey: null,
      testJudgeLoding: false,
      refreshStatus: null,
      equalsExpectedOuput: null,
    };
  },
  mounted() {
    utils.getLanguages().then((languages) => {
      let mode = {};
      languages.forEach((lang) => {
        mode[lang.name] = lang.contentType;
      });
      this.mode = mode;
      this.editor.setOption("mode", this.mode[this.language]);
    });
    this.editor.setOption("theme", this.theme);
    this.editor.setSize('100%', this.height);
    this.editor.on("inputRead", (instance, changeObj) => {
      if (changeObj.text && changeObj.text.length > 0) {
      let c = changeObj.text[0].charAt(changeObj.text[0].length - 1)
        if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) {
          instance.showHint({ completeSingle:false });
        }
      }
      // if (/\w|\./g.test(changeObj.text) && changeObj.origin !== "complete") {
      //   instance.showHint({
      //     hint: CodeMirror.hint.anyword,
      //     completeSingle: false,
      //     range: 1000, // 附近多少行代码匹配
      //   });
      // }
    });
    this.$nextTick(() => {
      this.editor.refresh();
    })
  },
  methods: {
    onEditorCodeChange(newCode) {
      this.$emit("update:value", newCode);
    },
    onLangChange(newVal) {
      this.editor.setOption("mode", this.mode[newVal]);
      this.$emit("changeLang", newVal);
    },
    onThemeChange(newTheme) {
      this.editor.setOption("theme", newTheme);
      this.$emit("changeTheme", newTheme);
    },
    onFontSizeChange(fontSize) {
      this.fontSize = fontSize;
      this.$nextTick(() => {
        this.editor.refresh();
      })
      this.$emit("update:fontSize", fontSize);
    },
    onTabSizeChange(tabSize) {
      this.tabSize = tabSize;
      this.$emit("update:tabSize", tabSize);
      this.editor.setOption("tabSize", tabSize);
      this.editor.setOption("indentUnit", tabSize);
    },
    onResetClick() {
      this.$emit("resetCode");
    },
    onUploadFile() {
      document.getElementById("file-uploader").click();
    },
    onUploadFileDone() {
      let f = document.getElementById("file-uploader").files[0];
      let fileReader = new window.FileReader();
      let self = this;
      fileReader.onload = function (e) {
        var text = e.target.result;
        self.editor.setValue(text);
        document.getElementById("file-uploader").value = "";
      };
      fileReader.readAsText(f, "UTF-8");
    },
    addTestCaseToTestJudge(input, output, index) {
      this.userInput = input;
      this.expectedOutput = output;
      this.problemTestCase[index]["active"] = true;
    },
    getResultStausType(problemJudgeMode, status) {
      if (problemJudgeMode == "spj" && (status == 0 || status == -1)) {
        return "success";
      }
      return this.status.type;
    },
    getResultStatusName(problemJudgeMode, status, hasExpectedOutput) {
      if (problemJudgeMode == "spj" && (status == 0 || status == -1)) {
        return "Success";
      }
      if (status == 0 && !hasExpectedOutput) {
        return "Success";
      }
      return this.status.statusName;
    },

    submitTestJudge() {
      if (!this.isAuthenticated) {
        myMessage.warning(this.$i18n.t("m.Please_login_first"));
        this.$store.dispatch("changeModalStatus", { visible: true });
        return;
      }

      if (this.value.trim() === "") {
        myMessage.error(this.$i18n.t("m.Code_can_not_be_empty"));
        return;
      }

      if (this.value.length > 65535) {
        myMessage.error(this.$i18n.t("m.Code_Length_can_not_exceed_65535"));
        return;
      }
      let data = {
        pid: this.pid,
        language: this.language,
        code: this.value,
        type: this.type,
        userInput: this.userInput,
        expectedOutput: this.expectedOutput,
        mode: this.mode[this.language],
        isRemoteJudge: this.isRemoteJudge,
      };
      api.submitTestJudge(data).then(
        (res) => {
          this.testJudgeKey = res.data.data;
          this.testJudgeActiveTab = "result";
          this.testJudgeLoding = true;
          this.checkTestJudgeStatus();
        },
        (err) => {
          this.testJudgeActiveTab = "input";
        }
      );
    },
    checkTestJudgeStatus() {
      // 使用setTimeout避免一些问题
      if (this.refreshStatus) {
        // 如果之前的提交状态检查还没有停止,则停止,否则将会失去timeout的引用造成无限请求
        clearTimeout(this.refreshStatus);
      }
      const checkStatus = () => {
        api.getTestJudgeResult(this.testJudgeKey).then(
          (res) => {
            let resData = res.data.data;
            if (resData.status != JUDGE_STATUS_RESERVE["Pending"]) {
              // status不为pending
              this.testJudgeRes = resData;
              this.equalsExpectedOuput = null;
              if (resData.status == JUDGE_STATUS_RESERVE["ac"]) {
                let size = this.problemTestCase.length;
                for (let i = 0; i < size; i++) {
                  let example = this.problemTestCase[i];
                  if (
                    example.input == this.testJudgeRes.userInput &&
                    example.output == this.testJudgeRes.expectedOutput
                  ) {
                    this.equalsExpectedOuput = i + 1;
                  }
                }
              }
              this.testJudgeLoding = false;
              clearTimeout(this.refreshStatus);
            } else {
              this.refreshStatus = setTimeout(checkStatus, 1000);
            }
          },
          (res) => {
            this.testJudgeLoding = false;
            clearTimeout(this.refreshStatus);
          }
        );
      };
      // 设置每1秒检查一下该题的提交结果
      this.refreshStatus = setTimeout(checkStatus, 1000);
    },
    closeDrawer() {
      this.$emit("update:openTestCaseDrawer", false);
    },
    getUserLastAccepetedCode() {
      this.$emit("getUserLastAccepetedCode");
    },
    switchFocusMode(isOpen) {
      this.$emit("switchFocusMode", isOpen);
    },
  },
  computed: {
    editor() {
      // get current editor object
      return this.$refs.myEditor.editor;
    },
    currentLanguage() {
      return this.language;
    },
    status() {
      return {
        type: JUDGE_STATUS[this.testJudgeRes.status].type,
        statusName: JUDGE_STATUS[this.testJudgeRes.status].name,
        color: JUDGE_STATUS[this.testJudgeRes.status].rgb,
      };
    },
    supportFocusMode() {
      return utils.supportFocusMode(this.$route.name);
    },
  },
  watch: {
    height(newVal){
      this.editor.setSize('100%', newVal);
      this.$nextTick(() => {
        this.editor.refresh();
      })
    },
    theme(newVal, oldVal) {
      this.editor.setOption("theme", newVal);
    },
    userInput(newVal, oldVal) {
      this.expectedOutput = null;
      for (let example of this.problemTestCase) {
        if (example.input == newVal) {
          example["active"] = true;
          this.expectedOutput = example.output;
        } else {
          example["active"] = false;
        }
      }
    },
  },
  beforeDestroy() {
    // 防止切换组件后仍然不断请求
    clearInterval(this.refreshStatus);
  },
};
</script>

<style scoped>
.header {
  margin-bottom: 10px;
  margin-right: 5px;
  margin-left: 5px;
}
.header .left-adjust {
  width: 170px;
  margin-left: 5px;
}
.setting-title {
  border-bottom: 1px solid #f3f3f6;
  color: #000;
  font-weight: 700;
  padding: 10px 0;
}
.setting-item {
  display: flex;
  padding: 15px 0 0;
}
.setting-item-name {
  flex: 2;
  color: #333;
  font-weight: 700;
  font-size: 13px;
  margin-top: 7px;
}
.setting-item-value {
  width: 140px;
  margin-left: 15px;
  flex: 5;
}

.select-row {
  margin-top: 4px;
}
/deep/.el-drawer__body {
  border: 1px solid rgb(240, 240, 240);
}
.tj-btn {
  font-size: 13px;
  font-weight: 600;
  border: 1px solid #32ca99;
}
.tj-btn:hover {
  background-color: #d5f1eb;
}

/* 测试面板样式 */
.test-drawer {
  position: absolute;
}
.test-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #fff;
}
.test-panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 12px;
  border-bottom: 1px solid #ebeef5;
  background: #f5f7fa;
}
.test-panel-title {
  font-weight: 600;
  font-size: 14px;
  color: #303133;
}
.test-panel-body {
  flex: 1;
  padding: 12px;
  overflow-y: auto;
}
.section-label {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  font-size: 13px;
  color: #606266;
  font-weight: 500;
}
.sample-tags {
  display: flex;
  gap: 5px;
}
.sample-tags .el-tag {
  cursor: pointer;
}
.test-input-section {
  margin-bottom: 12px;
}
.test-run-btn {
  text-align: center;
  margin: 15px 0;
}
.test-run-btn .el-button {
  width: 100%;
}

/* 结果区域 */
.test-result-section {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed #ebeef5;
}
.result-status {
  text-align: center;
  padding: 8px;
  border-radius: 4px;
  margin-bottom: 10px;
  font-weight: 600;
}
.result-status.status-ac {
  background: #f0f9eb;
  color: #67c23a;
}
.result-status.status-other {
  background: #fef0f0;
  color: #f56c6c;
}
.result-info {
  display: flex;
  justify-content: center;
  gap: 20px;
  font-size: 12px;
  color: #909399;
  margin-bottom: 10px;
}
.result-info i {
  margin-right: 4px;
}
.result-output {
  margin-top: 10px;
}
.result-output .output-label {
  font-size: 12px;
  color: #909399;
  margin-bottom: 4px;
}
.result-output .output-text {
  background: #f5f7fa;
  padding: 8px;
  border-radius: 4px;
  font-size: 12px;
  max-height: 100px;
  overflow: auto;
  white-space: pre-wrap;
  word-break: break-all;
  margin: 0;
}
.result-error {
  margin-top: 10px;
}
.result-error pre {
  background: #fef0f0;
  padding: 8px;
  border-radius: 4px;
  font-size: 12px;
  color: #f56c6c;
  max-height: 80px;
  overflow: auto;
  margin: 0;
  white-space: pre-wrap;
}

/deep/.el-textarea__inner {
  font-family: Consolas, Monaco, 'Courier New', monospace;
  font-size: 13px;
}
/deep/.el-textarea__inner[readonly] {
  background-color: #f7f8f9 !important;
}

.color-gray {
  color: #999;
}
.mr-5 {
  margin-right: 5px;
}
@media screen and (max-width: 768px) {
  .select-row span {
    margin-right: 2px;
  }
}
@media screen and (min-width: 768px) {
  .select-row span {
    margin-right: 3px;
  }
  .fl-right {
    float: right;
  }
}
.status-title {
  font-size: 15px;
  font-weight: 700;
}
</style>

<style>
@media screen and (max-width: 992px) {
  .CodeMirror{
    height: 550px;
  }
}
.cm-s-monokai .cm-matchhighlight {
  background-color: rgba(73, 72, 62, 0.99);
}
.cm-s-solarized .cm-matchhighlight {
  background-color: #d7d4f0;
}
.cm-s-material .cm-matchhighlight {
  background-color: rgba(128, 203, 196, 0.2);
}
</style>

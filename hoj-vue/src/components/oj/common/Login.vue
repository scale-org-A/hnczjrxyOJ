<template>
  <!-- 登录表单界面，包含账号密码输入框、滑块验证、注册/忘记密码链接 -->
  <div>
    <el-form
      :model="formLogin"
      :rules="rules"
      ref="formLogin"
      label-width="100px"
    >
      <!-- 账号输入项 -->
      <el-form-item prop="number">
        <el-input
          v-model="formLogin.number"
          prefix-icon="el-icon-user-solid"
          :placeholder="$t('m.Login_Number')"
          width="100%"
          @keyup.enter.native="enterHandleLogin"
        ></el-input>
      </el-form-item>
      <!-- 密码输入项 -->
      <el-form-item prop="password">
        <el-input
          v-model="formLogin.password"
          prefix-icon="el-icon-lock"
          :placeholder="$t('m.Login_Password')"
          type="password"
          @keyup.enter.native="enterHandleLogin"
        ></el-input>
      </el-form-item>
    </el-form>
    <!-- 表单底部操作区域 -->
    <div class="footer">
      <!-- 登录按钮（无验证时） -->
      <el-button
        type="primary"
        v-if="!needVerify"
        @click="handleLogin"
        :loading="btnLoginLoading"
        >{{ $t('m.Login_Btn') }}</el-button
      >
      <!-- 带滑块验证的登录按钮（需要验证时） -->
      <el-popover
        placement="bottom"
        width="350"
        v-model="loginSlideBlockVisible"
        trigger="click"
        v-else
      >
        <el-button type="primary" :loading="btnLoginLoading" slot="reference">{{
          $t('m.Login_Btn')
        }}</el-button>
        <!-- 滑块验证组件 -->
        <slide-verify
          :l="42"
          :r="10"
          :w="325"
          :h="100"
          :accuracy="3"
          :imgs="imgs"
          @success="handleLogin"
          :slider-text="$t('m.Slide_Verify')"
          ref="slideBlock"
          v-if="!verify.loginSuccess"
        >
        </slide-verify>
        <!-- 验证成功提示 -->
        <el-alert
          :title="$t('m.Slide_Verify_Success')"
          type="success"
          :description="verify.loginMsg"
          v-show="verify.loginSuccess"
          :center="true"
          :closable="false"
          show-icon
        >
        </el-alert>
      </el-popover>
      <!-- 注册链接 -->
      <el-link
        v-if="websiteConfig.register"
        type="primary"
        @click="switchMode('Register')"
        >{{ $t('m.Login_No_Account') }}</el-link
      >
      <!-- 忘记密码链接 -->
      <el-link
        type="primary"
        @click="showForgetPasswordTip"  style="float: right"
      >{{ $t('m.Login_Forget_Password') }}</el-link
      >
      <!-- 微信登录按钮 -->
      <el-button
        v-if="websiteConfig.wechatEnabled"
        type="success"
        class="wechat-login-btn"
        @click="handleWechatLogin"
      >
        <i class="el-icon-chat-dot-round"></i>
        {{ $t('m.Login_Wechat_Btn') }}
      </el-button>
    </div>
  </div>
</template>
<script>
import { mapGetters, mapActions } from 'vuex';
import api from '@/common/api';
import mMessage from '@/common/message';

export default {
  data() {
    return {
      // 登录按钮加载状态
      btnLoginLoading: false,
      // 验证状态信息
      verify: {
        loginSuccess: false, // 是否验证成功
        loginMsg: '', // 验证成功提示信息
      },
      // 是否需要滑块验证
      needVerify: false,
      // 登录表单数据模型
      formLogin: {
        number: '',
        password: '',
      },
      // 滑块验证图片列表
      imgs: [
        "https://picsum.photos/325/100?random=1",
        "https://picsum.photos/325/100?random=2",
        "https://picsum.photos/325/100?random=3",
        "https://picsum.photos/325/100?random=4",
        "https://picsum.photos/325/100?random=5",
        "https://picsum.photos/325/100?random=6",
        "https://picsum.photos/325/100?random=7",
        "https://picsum.photos/325/100?random=8",
        "https://picsum.photos/325/100?random=9",
        "https://picsum.photos/325/100?random=10"
      ],
      // 滑块弹窗可见状态
      loginSlideBlockVisible: false,
      // 表单验证规则
      rules: {
        number: [
          {
            required: true,
            message: this.$i18n.t('m.Number_Check_Required'),
            trigger: 'blur',
          },
          {
            max: 20,
            message: this.$i18n.t('m.Number_Check_Max'),
            trigger: 'blur',
          },
        ],
        password: [
          {
            required: true,
            message: this.$i18n.t('m.Password_Check_Required'),
            trigger: 'blur',
          },
          {
            min: 6,
            max: 20,
            message: this.$i18n.t('m.Password_Check_Between'),
            trigger: 'blur',
          },
        ],
      },
    };
  },
  methods: {
    // 将vuex actions映射为组件方法
    ...mapActions(['changeModalStatus']),

    handleWechatLogin() {
      let redirect = this.$route.path || '/home';
      this.changeModalStatus({ visible: false });
      window.location.href = '/api/oauth/wechat/login?redirect=' + encodeURIComponent(redirect);
    },


        showForgetPasswordTip() {
      // 缓存复用翻译结果
      const title = this.$i18n.t('m.Password_Reset_Title') || 'Password Reset';
      const confirmText = this.$i18n.t('m.Confirm') || 'Confirm';

      // 提取弹窗配置常量
      const alertOptions = {
        confirmButtonText: confirmText,
        dangerouslyUseHTMLString: true // 必须使用时需添加安全注释：此处需要 HTML 格式化密码提示，参数为硬编码静态字符串可确保安全
      };

      // 添加翻译键缺失保护
      const message = this.$i18n.t('m.Forget_Password_Tip', {
        email: 'dandan421@qq.com',
        password: 'Abc#@123'
      });

      this.$alert(message, title, alertOptions);
    },


    /**
     * 切换登录界面模式（登录/注册/重置密码）
     * @param {string} mode - 目标模式类型
     */
    switchMode(mode) {
      this.changeModalStatus({
        mode,
        visible: true,
      });
    },

    /**
     * 回车键事件处理函数
     * 处理登录表单回车提交行为，根据验证状态决定是否显示滑块验证
     */
    enterHandleLogin() {
      if (this.needVerify) {
        this.visible.loginSlideBlock = true;
      } else {
        this.handleLogin();
      }
    },

    /**
     * 登录处理核心方法
     * @param {number} [times] - 滑块验证耗时（毫秒）
     */
    handleLogin(times) {
      // 处理滑块验证成功状态
      if (this.needVerify) {
        this.verify.loginSuccess = true;
        let time = (times / 1000).toFixed(1);
        this.verify.loginMsg = 'Total time ' + time + 's';
        setTimeout(() => {
          this.loginSlideBlockVisible = false;
          this.verify.loginSuccess = false;
        }, 1000);
      }

      // 表单验证逻辑
      this.$refs['formLogin'].validate((valid) => {
        if (valid) {
          this.btnLoginLoading = true;
          let formData = Object.assign({}, this.formLogin);
          // 调用登录API
          api.login(formData).then(
            (res) => {
              if (res.data.isCompleteInfo) {
                this.$alert(this.$t('m.Complete_Info_Alert'), {
                  confirmButtonText: this.$t('m.Go_To_Complete'),
                  showCancelButton: true,
                  cancelButtonText: this.$t('m.Later'),
                  dangerouslyUseHTMLString: true,
                  callback: (action) => {
                    // 根据用户点击的按钮执行不同操作
                    if (action === 'confirm') {
                      // 确认按钮：跳转到用户信息设置页面
                      this.$router.push('/settings');
                      // 取消按钮：关闭当前模态框
                      this.changeModalStatus({ visible: false });
                    }
                  }
                });
              }
              this.btnLoginLoading = false;
              this.changeModalStatus({ visible: false });
              const jwt = res.headers['authorization'];
              // 更新用户token和用户信息
              this.$store.commit('changeUserToken', jwt);
              this.$store.dispatch('setUserInfo', res.data.data);
              this.$store.dispatch('incrLoginFailNum', true);
              mMessage.success(this.$i18n.t('m.Welcome_Back'));
            },
            (_) => {
              // 登录失败处理
              this.$store.dispatch('incrLoginFailNum', false);
              this.btnLoginLoading = false;
            }
          );
        }
      });
    },
  },
  computed: {
    // 将vuex getters映射为计算属性
    ...mapGetters(['modalStatus', 'loginFailNum','websiteConfig']),

    /**
     * 模态框可见状态计算属性
     * 实现双向绑定的可见状态控制
     */
    visible: {
      get() {
        return this.modalStatus.visible;
      },
      set(value) {
        this.changeModalStatus({ visible: value });
      },
    },
  },
  watch: {
    /**
     * 登录失败次数监视器
     * 当失败次数达到5次时启用滑块验证
     * @param {number} newVal - 新的失败次数
     * @param {number} oldVal - 旧的失败次数
     */
    loginFailNum(newVal, oldVal) {
      if (newVal >= 5) {
        this.needVerify = true;
      } else {
        this.needVerify = false;
      }
    },
  },
};
</script>
<style scoped>
.footer {
  overflow: auto;
  margin-top: 20px;
  margin-bottom: -15px;
  text-align: left;
}
/deep/.el-button {
  margin: 0 0 15px 0;
  width: 100%;
}

/deep/ .el-form-item__content {
  margin-left: 0px !important;
}
.wechat-login-btn {
  width: 100%;
  margin-top: 10px;
}
</style>

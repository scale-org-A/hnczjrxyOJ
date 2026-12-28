<template>
  <div class="wechat-callback-page">
    <el-card class="wechat-card" shadow="always">
      <div slot="header" class="wechat-title">
        {{ $t('m.Wechat_Login_Callback_Title') }}
      </div>

      <div v-if="loading" class="wechat-loading">
        <i class="el-icon-loading"></i>
        <span>{{ $t('m.Wechat_Login_Processing') }}</span>
      </div>

      <div v-else-if="needBind">
        <p class="wechat-tip">{{ $t('m.Wechat_Login_Bind_Tip') }}</p>
        <el-form ref="bindForm" :model="bindForm" :rules="rules">
          <el-form-item prop="number">
            <el-input
              v-model="bindForm.number"
              prefix-icon="el-icon-user-solid"
              :placeholder="$t('m.Login_Number')"
            ></el-input>
          </el-form-item>
          <el-form-item prop="password">
            <el-input
              v-model="bindForm.password"
              prefix-icon="el-icon-lock"
              :placeholder="$t('m.Login_Password')"
              type="password"
              @keyup.enter.native="handleBind"
            ></el-input>
          </el-form-item>
          <el-button type="primary" :loading="bindLoading" @click="handleBind">
            {{ $t('m.Wechat_Login_Bind_Btn') }}
          </el-button>
        </el-form>
      </div>

      <div v-else class="wechat-success">
        {{ $t('m.Wechat_Login_Success_Redirect') }}
      </div>
    </el-card>
  </div>
</template>

<script>
import api from '@/common/api';
import mMessage from '@/common/message';

export default {
  data() {
    return {
      loading: true,
      bindLoading: false,
      needBind: false,
      ticket: '',
      redirect: '/home',
      bindForm: {
        number: '',
        password: '',
      },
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
  created() {
    this.ticket = this.$route.query.ticket || '';
    this.redirect = this.normalizeRedirect(this.$route.query.redirect);
    if (!this.ticket) {
      mMessage.error(this.$t('m.Wechat_Login_Ticket_Missing'));
      this.loading = false;
      return;
    }
    this.finalizeWechatLogin();
  },
  methods: {
    normalizeRedirect(path) {
      if (typeof path === 'string' && path.startsWith('/')) {
        return path;
      }
      return '/home';
    },
    finalizeWechatLogin() {
      this.loading = true;
      api.getWechatOauthFinalize(this.ticket).then(
        (res) => {
          const data = (res.data && res.data.data) || {};
          this.redirect = this.normalizeRedirect(data.redirect || this.redirect);
          if (data.status === 'BOUND' && data.userInfo) {
            this.completeLogin(data.userInfo, res.headers['authorization']);
            return;
          }
          if (data.status === 'NEED_BIND') {
            this.needBind = true;
            this.loading = false;
            return;
          }
          this.loading = false;
        },
        () => {
          this.loading = false;
        }
      );
    },
    handleBind() {
      this.$refs.bindForm.validate((valid) => {
        if (!valid) {
          return;
        }
        this.bindLoading = true;
        api
          .bindWechatAccount({
            ticket: this.ticket,
            number: this.bindForm.number,
            password: this.bindForm.password,
          })
          .then(
            (res) => {
              const data = (res.data && res.data.data) || {};
              this.redirect = this.normalizeRedirect(data.redirect || this.redirect);
              this.completeLogin(data.userInfo, res.headers['authorization']);
            },
            () => {
              this.bindLoading = false;
            }
          );
      });
    },
    completeLogin(userInfo, token) {
      if (!token || !userInfo) {
        mMessage.error(this.$t('m.Wechat_Login_Token_Missing'));
        this.loading = false;
        this.bindLoading = false;
        return;
      }
      this.$store.commit('changeUserToken', token);
      this.$store.dispatch('setUserInfo', userInfo);
      this.$store.dispatch('incrLoginFailNum', true);
      this.needBind = false;
      this.loading = false;
      this.bindLoading = false;
      mMessage.success(this.$i18n.t('m.Welcome_Back'));
      this.$router.replace(this.redirect || '/home');
    },
  },
};
</script>

<style scoped>
.wechat-callback-page {
  min-height: calc(100vh - 64px);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  background: #f5f7fa;
}

.wechat-card {
  width: 100%;
  max-width: 460px;
}

.wechat-title {
  font-size: 18px;
  font-weight: 600;
}

.wechat-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #606266;
}

.wechat-tip {
  margin-top: 0;
  margin-bottom: 14px;
  color: #606266;
}

.wechat-success {
  text-align: center;
  color: #67c23a;
  font-weight: 600;
}
</style>

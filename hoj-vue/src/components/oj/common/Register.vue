<template>
  <div>
    <el-form
      :model="registerForm"
      :rules="rules"
      ref="registerForm"
    >

      <!-- 学号/工号输入 -->
      <el-form-item prop="number">
        <el-input
            v-model="registerForm.number"
            prefix-icon="el-icon-user-solid"
            :placeholder="$t('m.Register_number')"
            @keyup.enter.native="handleRegister"
            width="100%"
        ></el-input>
      </el-form-item>

      <!-- 用户名输入 -->
      <el-form-item prop="username">
        <el-input
            v-model="registerForm.username"
            prefix-icon="el-icon-user"
            :placeholder="$t('m.Register_Username')"
            @keyup.enter.native="handleRegister"
            width="100%"
        ></el-input>
      </el-form-item>

      <!-- 真实姓名输入 -->
      <el-form-item prop="realname">
        <el-input
          v-model="registerForm.realname"
          prefix-icon="el-icon-user-solid"
          :placeholder="$t('m.Register_Realname')"
          @keyup.enter.native="handleRegister"
          width="100%"
        ></el-input>
      </el-form-item>

      <!-- 密码输入 -->
      <el-form-item prop="password">
        <el-input
          v-model="registerForm.password"
          prefix-icon="el-icon-lock"
          :placeholder="$t('m.Register_Password')"
          @keyup.enter.native="handleRegister"
          type="password"
        ></el-input>
      </el-form-item>

      <!-- 二次密码输入 -->
      <el-form-item prop="passwordAgain">
        <el-input
          v-model="registerForm.passwordAgain"
          prefix-icon="el-icon-lock"
          :placeholder="$t('m.Register_Password_Again')"
          @keyup.enter.native="handleRegister"
          type="password"
        ></el-input>
      </el-form-item>

    </el-form>
    <div class="footer">
      <el-button
        type="primary"
        @click="handleRegister()"
        :loading="btnRegisterLoading"
      >
        {{ $t("m.Register_Btn") }}
      </el-button>
      <el-link
        type="primary"
        @click="switchMode('Login')"
        >{{ $t("m.Register_Already_Registed") }}</el-link
      >
    </div>
  </div>
</template>
<script>
import { mapGetters, mapActions } from "vuex";
import api from "@/common/api";
import mMessage from "@/common/message";
export default {
  data() {
    // 移除冗余的CheckNicknameNotExist、CheckEmailNotExist等未使用的验证函数
    const CheckUsernameNotExist = (rule, value, callback) => {
      api.checkUsernameOrEmail(value, undefined).then(
        (res) => {
          if (res.data.data.username === true) {
            callback(new Error(this.$i18n.t("m.The_username_already_exists")));
          } else {
            callback();
          }
        },
        (_) => callback()
      );
    };

    const CheckPassword = (rule, value, callback) => {
      if (this.registerForm.password !== "") {
        this.$refs.registerForm.validateField("passwordAgain");
      }
      callback();
    };

    const CheckAgainPassword = (rule, value, callback) => {
      if (value !== this.registerForm.password) {
        callback(new Error(this.$i18n.t("m.Password_does_not_match")));
      }
      callback();
    };

    return {
      btnRegisterLoading: false,
      btnEmailLoading: false,
      countdownNum: null,
      registerForm: {
        number: "", // 学号/工号
        username: "", // 用户名
        realname: "", // 真实姓名
        password: "",
        passwordAgain: ""
      },
      sendEmailError: false,
      rules: {
        number: [
          { required: true, message: this.$t('m.Number_Check_Required'), trigger: 'blur' },
          { max: 20, message: this.$t('m.Number_Check_Max'), trigger: 'blur' },
          { pattern: /^\d+$/, message: this.$t('m.Number_Check_Number') }
        ],
        username: [
          { required: true, message: this.$t('m.Register_Username_Check_Required'), trigger: 'blur' },
          {
            pattern: /^[一-龥]{2,4}$/,
            message: this.$t('m.Username_Check_Chinese')
          },
          { validator: CheckUsernameNotExist, trigger: ['blur', 'change'] }
        ],
        realname: [
          { required: true, message: this.$t('m.Register_RealName_Check_Required'), trigger: 'blur' },
          {
            pattern: /^[一-龥]{2,4}$/,
            message: this.$t('m.Realname_Check_Format')
          }
        ],
        password: [
          { required: true, message: this.$t('m.Password_Check_Required'), trigger: 'blur' },
          { min: 6, max: 20, message: this.$t('m.Password_Check_Between'), trigger: 'blur' },
          {
            pattern: /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)[\s\S]+$/,
            message: this.$t('m.Password_Check_Complexity')
          },
          { validator: CheckPassword, trigger: 'blur' }
        ],
        passwordAgain: [
          { required: true, message: this.$t('m.Password_Again_Check_Required'), trigger: 'blur' },
          { validator: CheckAgainPassword, trigger: ['blur', 'change'] }
        ]
      },
    };
  },
  methods: {
    ...mapActions([
      "changeModalStatus",
      "startTimeOut",
      "changeRegisterTimeOut",
    ]),
    switchMode(mode) {
      this.changeModalStatus({
        mode,
        visible: true,
      });
    },
    countDown() {
      let i = this.time;
      if (i == 0) {
        this.btnEmailLoading = false;
        return;
      }
      this.countdownNum = i;
      setTimeout(() => {
        this.countDown();
      }, 1000);
    },
    sendRegisterEmail() {
      var emailReg =
        /^(([^<>()\[\]\\.,;:\s@"]+(\.[^<>()\[\]\\.,;:\s@"]+)*)|(".+"))@((\[[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}])|(([a-zA-Z\-0-9]+\.)+[a-zA-Z]{2,}))$/;
      if (!emailReg.test(this.registerForm.email)) {
        mMessage.error(this.$i18n.t("m.Email_Check_Format"));
        return;
      }
      this.btnEmailLoading = true;
      this.countdownNum = "Waiting...";
      if (this.registerForm.email) {
        mMessage.info(this.$i18n.t("m.The_system_is_processing"));
        api.getRegisterEmail(this.registerForm.email).then(
          (res) => {
            if (res.data.msg != null) {
              mMessage.message(
                "success",
                this.$i18n.t("m.Register_Send_Email_Msg"),
                5000
              );
              this.$notify.success({
                title: this.$i18n.t("m.Success"),
                message: this.$i18n.t("m.Register_Send_Email_Msg"),
                duration: 5000,
                offset: 50,
              });
              this.countDown();
              this.startTimeOut({ name: "registerTimeOut" });
            }
          },
          (res) => {
            this.btnEmailLoading = false;
            this.countdownNum = null;
          }
        );
      }
    },
    handleRegister() {
      this.$refs["registerForm"].validate((valid) => {
        if (valid) {
          // 移除 element-ui的验证
          // let formData = {
          //   nickName: this.registerForm.nickName, // 昵称
          //   username: this.registerForm.username, // 真实姓名
          //   number: this.registerForm.number, // 学号
          //   password: this.registerForm.password, // 密码
          // };
          // this.btnRegisterLoading = true;
          
          const _this = this;
          let formData = Object.assign({}, this.registerForm);
          delete formData["passwordAgain"];
          // this.btnRegisterLoading = true;
          api.register(formData).then(

            (res) => {
              // 仅保留element-ui 的 提示框
              this.$alert(this.$t('m.Register_Wait_Review'), {
                showClose: false,
                closeOnClickModal: true,
                closeOnPressEscape: true,
                confirmButtonText: this.$t('m.Close'),
                dangerouslyUseHTMLString: true,
                callback: () => {
                  // 注释掉跳转登录的代码
                  this.changeModalStatus({visible: false});      
                  // this.switchMode("Login");
                  this.btnRegisterLoading = false;
                }
            });
              // 5秒后自动关闭
              setTimeout(() => {
                this.changeModalStatus({ visible: false });
              }, 5000);
              this.btnRegisterLoading = false;
            },
            (res) => {
              // this.registerForm.code = "";
              this.btnRegisterLoading = false;
            }
          );
        }
      });
    },
  },
  computed: {
    ...mapGetters(["registerTimeOut", "modalStatus"]),
    time: {
      get() {
        return this.registerTimeOut;
      },
      set(value) {
        this.changeRegisterTimeOut({ time: value });
      },
    },
  },
  created() {
    if (this.time != 60 && this.time != 0) {
      this.btnEmailLoading = true;
      this.countDown();
    }
  },
};
</script>
<style scoped>
.footer {
  overflow: auto;
  margin-top: 20px;
  margin-bottom: -15px;
  text-align: center;
}
/deep/ .el-input-group__append {
  color: #fff;
  background: #25bb9b;
}
/deep/.footer .el-button--primary {
  margin: 0 0 15px 0;
  width: 100%;
}

/deep/ .el-form-item__content {
  margin-left: 0px !important;
}
</style>


import Vue from 'vue'
import VueRouter from 'vue-router'
import { sync } from 'vuex-router-sync'
import adminRoutes from '@/router/adminRoutes'
import ojRoutes from '@/router/ojRoutes'
import mMessage from '@/common/message'
import store from '@/store'
import storage from '@/common/storage'
import NProgress from 'nprogress' // nprogress插件
import 'nprogress/nprogress.css' // nprogress样式
import i18n from '@/i18n'

// 配置NProgress进度条选项  —— 动画效果
NProgress.configure({ ease: 'ease', speed: 1000,showSpinner: false })

Vue.use(VueRouter)

//获取原型对象上的push函数
const originalPush = VueRouter.prototype.push
//修改原型对象中的push方法
VueRouter.prototype.push = function push(location) {
   return originalPush.call(this, location).catch(err => err)
}

let routes = new Set([...ojRoutes, ...adminRoutes]);
const router = new VueRouter({
  mode: 'history',
  base: process.env.BASE_URL,
  routes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) {
      return savedPosition
    } else {
      return { x: 0, y: 0 }
    }
  },
})


// 路由判断登录 根据路由配置文件的参数(全局身份验证token)
router.beforeEach((to, from, next) => {
  NProgress.start()
  const isAdminPath = to.path.split('/')[1] === 'admin'
  const redirectToLogin = (adminOnly = false) => {
    if (isAdminPath || adminOnly) {
      mMessage.error(i18n.t('m.Please_login_first_by_admin_account'))
      return next({ path: '/admin/login' })
    }
    store.commit('changeModalStatus',{mode: 'Login', visible: true})
    mMessage.error(i18n.t('m.Please_login_first'))
    return next({ path: '/home' })
  }

  if (to.matched.some(record => record.meta.requireAuth)) { // 判断该路由是否需要登录权限
    const token = storage.getToken()
    const isSuperAdmin = store.getters.isSuperAdmin
    const isAdmin = store.getters.isAdminRole

    if (!token) {
      store.commit("clearUserInfoAndToken");
      return redirectToLogin()
    }

    if (to.matched.some(record => record.meta.requireSuperAdmin) && !isSuperAdmin) {
      store.commit("clearUserInfoAndToken");
      return redirectToLogin(true)
    }

    if (to.matched.some(record => record.meta.requireAdmin) && !isAdmin) {
      store.commit("clearUserInfoAndToken");
      return redirectToLogin(isAdminPath)
    }

    return next()
  }

  if (to.meta.access) { // 单级路由有access控制
    const webConfig = store.getters.websiteConfig;
    switch(to.meta.access){
      case 'discussion':
        if(!webConfig.openPublicDiscussion){
          mMessage.error(i18n.t('m.No_Access_There_is_no_open_discussion_area_on_the_website'))
          return next({ path: '/home' })
        }
        break;
      case 'groupDiscussion':
        if(!webConfig.openGroupDiscussion){
          mMessage.error(i18n.t('m.No_Access_There_is_no_open_group_discussion_area_on_the_website'))
          return next({ path: '/home' })
        }
        break;
      case 'contestComment':
        if(!webConfig.openContestComment){
          mMessage.error(i18n.t('m.No_Access_There_is_no_open_contest_comment_area_on_the_website'))
          return next({ path: '/home' })
        }
        break;
    }
  }

  return next()
})

router.afterEach((to, from, next) => {
  NProgress.done()
})

sync(store, router)

export default router

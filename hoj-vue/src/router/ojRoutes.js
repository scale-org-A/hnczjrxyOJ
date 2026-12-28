import Home from '@/views/oj/Home.vue'
import SetNewPassword from "@/views/oj/user/SetNewPassword.vue"
import UserHome from "@/views/oj/user/UserHome.vue"
import Setting from "@/views/oj/user/Setting.vue"
import ProblemLIst from "@/views/oj/problem/ProblemList.vue"
import Logout from "@/views/oj/user/Logout.vue"
import SubmissionList from "@/views/oj/status/SubmissionList.vue"
import SubmissionDetails from "@/views/oj/status/SubmissionDetails.vue"
import ContestList from "@/views/oj/contest/ContestList.vue"
import Problem from "@/views/oj/problem/Problem.vue"
import ACMRank from "@/views/oj/rank/ACMRank.vue"
import OIRank from "@/views/oj/rank/OIRank.vue"
import ContestDetails from "@/views/oj/contest/ContestDetails.vue"
import ACMScoreBoard from "@/views/oj/contest/outside/ACMScoreBoard.vue"
import OIScoreBoard from "@/views/oj/contest/outside/OIScoreBoard.vue"
import ContestProblemList from "@/views/oj/contest/children/ContestProblemList.vue"
import ContestRank from "@/views/oj/contest/children/ContestRank.vue"
import ACMInfoAdmin from "@/views/oj/contest/children/ACMInfoAdmin.vue"
import Announcements from "@/components/oj/common/Announcements.vue"
import ContestComment from "@/views/oj/contest/children/ContestComment.vue"
import ContestPrint from "@/views/oj/contest/children/ContestPrint.vue"
import ContestAdminPrint from "@/views/oj/contest/children/ContestAdminPrint.vue"
import ScrollBoard from "@/views/oj/contest/children/ScrollBoard.vue"
import ContestRejudgeAdmin from "@/views/oj/contest/children/ContestRejudgeAdmin.vue"
import DiscussionList from "@/views/oj/discussion/discussionList.vue"
import Discussion from "@/views/oj/discussion/discussion.vue"
import Introduction from "@/views/oj/about/Introduction.vue"
import Developer from "@/views/oj/about/Developer.vue"
import Message from "@/views/oj/message/message.vue"
import UserMsg from "@/views/oj/message/UserMsg.vue"
import SysMsg from "@/views/oj/message/SysMsg.vue"
import TrainingList from "@/views/oj/training/TrainingList.vue"
import TrainingDetails from "@/views/oj/training/TrainingDetails.vue"
import TrainingProblemList from "@/views/oj/training/TrainingProblemList.vue"
import TrainingRank from "@/views/oj/training/TrainingRank.vue"
import GroupList from '@/views/oj/group/GroupList.vue'
import GroupDetails from '@/views/oj/group/GroupDetails.vue'
import GroupAnnouncementList from '@/views/oj/group/children/GroupAnnouncementList.vue'
import GroupProblemList from '@/views/oj/group/children/GroupProblemList.vue'
import GroupTrainingList from '@/views/oj/group/children/GroupTrainingList.vue'
import GroupContestList from '@/views/oj/group/children/GroupContestList.vue'
import GroupDiscussionList from '@/views/oj/group/children/GroupDiscussionList.vue'
import GroupMemberList from '@/views/oj/group/children/GroupMemberList.vue'
import GroupSetting from '@/views/oj/group/children/GroupSetting.vue'
import GroupRank from '@/views/oj/group/children/GroupRank.vue'
import ClassAnalysis from '@/views/oj/group/children/ClassAnalysis.vue'
import WechatCallback from '@/views/oj/oauth/WechatCallback.vue'
import NotFound from "@/views/404.vue"
// todo
import AIAssistant from '@/views/oj/AI/AIAssistant.vue'; // 假设 AI 助手页面组件路径
import OnlineProgramming from '@/views/oj/OP/OnlineProgramming.vue'; // 假设在线编程页面组件路径

/**
 * HafuOnlineJudge 路由配置文件
 * 包含所有页面路由定义，按功能模块划分：
 * - 首页/基础页面
 * - 题目系统
 * - 比赛系统
 * - 用户系统
 * - 讨论系统
 * - 群组系统
 * - AI助手
 * - 在线编程
 * - 消息系统
 * - 竞赛排行榜
 * - 404错误页
 */


/**
 * 基础路由配置
 * 包含首页重定向和基础页面路由
 */
const ojRoutes = [
  {
    path: '/',
    redirect: '/home'
  },
  {
    path: '/home',
    name: 'Home',
    component: Home,
    meta: { title: 'HafuOnlineJudgeHome' }
  },

  /**
   * 题目系统路由
   * 包含题目列表、题目详情（支持训练/比赛/群组上下文）
   */
  {
    path: '/problem',
    name: 'ProblemList',
    component: ProblemLIst,
    meta: { title: 'HafuOnlineJudge-Problem', requireAuth: true }
  },
  {
    path: '/problem/:problemID',
    name: 'ProblemDetails',
    component: Problem,
    meta: { title: 'HafuOnlineJudge-Problem Details', requireAuth: true }
  },

   
  {
    name: 'TrainingFullProblemDetails',
    path: '/training/:trainingID/problem/:problemID/full-screen',
    component: Problem,
    meta: { title: 'Training Problem Details', fullScreenSource: 'training', requireAuth: true }
  },
  {
    name: 'ContestFullProblemDetails',
    path: '/contest/:contestID/problem/:problemID/full-screen',
    component: Problem,
    meta: { title: 'Contest Problem Details', fullScreenSource: 'contest', requireAuth: true }
  },
  {
    name: 'GroupFullProblemDetails',
    path: '/group/:groupID/problem/:problemID/full-screen',
    component: Problem,
    meta: { title: 'Group Problem Details', fullScreenSource: 'group', requireAuth: true }
  },
  {
    name: 'GroupTrainingFullProblemDetails',
    path: '/group/:groupID/training/:trainingID/problem/:problemID/full-screen',
    component: Problem,
    meta: { title: 'Group Training Problem Details', fullScreenSource: 'training', requireAuth: true }
  },
  /**
   *  AI 助手
   *
   */
  {
    path: '/ai-assistant',
    name: 'AIAssistant',
    component: AIAssistant,
    meta: {
      title: 'AI Assistant',
      requireAuth: false, // 临时关闭登录验证，方便查看效果
    }
  },

  /**
   * 在线编程
   */
  {
    path: '/online-programming',
    name: 'OnlineProgramming',
    component: OnlineProgramming,
    meta: {
      title: 'Online Programming',
      requireAuth: false, // 临时关闭登录验证，方便查看效果
    }
  },

  /**
   * 训练系统路由
   * 包含训练列表、训练详情（嵌套题目列表/排名）
   */
  {
    path: '/training',
    name: 'TrainingList',
    component: TrainingList,
    meta: { title: 'HafuOnlineJudge-Training', requireAuth: true }
  },
  {
    name: 'TrainingDetails',
    path: '/training/:trainingID/',
    component:TrainingDetails,
    meta: { title: 'Training Details', requireAuth: true },
    children: [
      {
        name: 'TrainingProblemList',
        path: 'problems',
        component: TrainingProblemList,
        meta: { title: 'Training Problem' }
      },
      {
        name: 'TrainingProblemDetails',
        path: 'problem/:problemID',
        component: Problem,
        meta: { title: 'Training Problem Details' }
      },
      {
        name: 'TrainingRank',
        path: 'rank',
        component: TrainingRank,
        meta: { title: 'Training Rank' }
      }
    ]
  },

  /**
   * 比赛系统路由
   * 包含比赛列表、比赛详情（嵌套题目/排名/公告等功能）
   */
  {
    path: '/contest',
    name: 'ContestList',
    component: ContestList,
    meta: { title: 'HafuOnlineJudge-Contest', requireAuth: true }
  },
  {
    path: '/contest/acm-scoreboard/:contestID',
    name: 'ACMScoreBoard',
    component: ACMScoreBoard,
    meta: { title: 'ACM Contest ScoreBoard', requireAuth: true }
  },
  {
    path: '/contest/oi-scoreboard/:contestID',
    name: 'OIScoreBoard',
    component: OIScoreBoard,
    meta: { title: 'OI Contest ScoreBoard', requireAuth: true }
  },
  {
    name: 'ContestDetails',
    path: '/contest/:contestID/',
    component:ContestDetails,
    meta: { title: 'Contest Details', requireAuth: true },
    children: [
      {
        name: 'ContestSubmissionList',
        path: 'submissions',
        component: SubmissionList,
        meta: { title: 'Contest Submission' }
      },
      {
        name: 'ContestSubmissionDetails',
        path: 'problem/:problemID/submission-detail/:submitID',
        component: SubmissionDetails,
        meta: { title: 'Contest Submission Details' }
      },
      {
        name: 'ContestProblemList',
        path: 'problems',
        component: ContestProblemList,
        meta: { title: 'Contest Problem' }
      },
      {
        name: 'ContestProblemDetails',
        path: 'problem/:problemID/',
        component: Problem,
        meta: { title: 'Contest Problem Details' }
      },
      {
        name: 'ContestAnnouncementList',
        path: 'announcements',
        component: Announcements,
        meta: { title: 'Contest Announcement' }
      },
      {
        name: 'ContestRank',
        path: 'rank',
        component: ContestRank,
        meta: { title: 'Contest Rank' }
      },
      {
        name: 'ContestACInfo',
        path: 'ac-info',
        component: ACMInfoAdmin,
        meta: { title: 'Contest AC Info'}
      },
      {
        name:'ContestRejudgeAdmin',
        path:'rejudge',
        component:ContestRejudgeAdmin,
        meta: { title: 'Contest Rejudge',requireSuperAdmin:true }
      },
      {
        name: 'ContestComment',
        path:'comment',
        component: ContestComment,
        meta: { title: 'Contest Comment', access:'contestComment'}
      },
      {
        name: 'ContestPrint',
        path:'print',
        component: ContestPrint,
        meta: { title: 'Contest Print'}
      },
      {
        name: 'ContestAdminPrint',
        path:'admin-print',
        component: ContestAdminPrint,
        meta: { title: 'Contest Admin Print'}
      },
      {
        name: 'ScrollBoard',
        path:'scroll-board',
        component: ScrollBoard,
        meta: { title: 'Contest Scroll Board'}
      }
    ]
  },
  {
    path: '/status',
    name: 'SubmissionList',
    component: SubmissionList,
    meta: { title: 'HafuOnlineJudge-Status' }
  },
  {
    path: '/submission-detail/:submitID',
    name: 'SubmissionDetails',
    component: SubmissionDetails,
    meta: {title: 'Submission Details' }
  },
  {
    path: '/acm-rank',
    name: 'ACM Rank',
    component: ACMRank,
    meta: { title: 'ACM Rank' }
  },
  {
    path: '/oi-rank',
    name: 'OI Rank',
    component: OIRank,
    meta: { title: 'OI Rank' }
  },
  {
    path: '/reset-password',
    name: 'SetNewPassword',
    component: SetNewPassword,
    meta: { title: 'Reset Password' }
  },

  /**
   * 用户系统路由
   * 包含用户主页、设置、登出、密码重置等功能
   */
  {
    name: 'UserHome',
    path: '/user-home',
    component: UserHome,
    meta: { title: 'User Home' }
  },
  {
    name: 'Setting',
    path: '/setting',
    component: Setting,
    meta: { requireAuth: true, title: 'HafuOnlineJudge-Setting' }
  },
  {
    name: 'Logout',
    path: '/logout',
    component: Logout,
    meta: { requireAuth: true, title: 'Logout' }
  },
  {
    path: '/discussion',
    name: 'AllDiscussion',
    meta: {title: 'Discussion', access:'discussion'},
    component:DiscussionList
  },
  {
    path: '/discussion/:problemID',
    name: 'ProblemDiscussion',
    meta: {title: 'Discussion', access:'discussion'},
    component:DiscussionList
  },
  {
    path: '/discussion-detail/:discussionID',
    name:'DiscussionDetails',
    meta: {title: 'Discussion Details', access:'discussion'},
    component: Discussion
  },
  {
    path: '/group',
    name: 'GroupList',
    component: GroupList,
    meta: {title: 'HafuOnlineJudge-Group'}
  },
  {
    path: '/group/:groupID',
    name: 'GroupDetails',
    component: GroupDetails,
    meta: {title: 'Group Details', requireAuth: true},
    children: [
      {
        path: 'announcement',
        name: 'GroupAnnouncementList',
        component: GroupAnnouncementList,
        meta: { title: 'Group Announcement' },
      },
      {
        path: 'problem',
        name: 'GroupProblemList',
        component: GroupProblemList,
        meta: { title: 'Group Problem' },
      },
      {
        name: 'GroupProblemDetails',
        path: 'problem/:problemID/',
        component: Problem,
        meta: { title: 'Group Problem Details' }
      },
      {
        path: 'training',
        name: 'GroupTrainingList',
        component: GroupTrainingList,
        meta: { title: 'Group Training' }
      },
      {
        name: 'GroupTrainingDetails',
        path: 'training/:trainingID/',
        component:TrainingDetails,
        meta: {title: 'Group Training Details'},
        children: [
          {
            name: 'GroupTrainingProblemList',
            path: 'problems',
            component: TrainingProblemList,
            meta: { title: 'Group Training Problem' }
          },
          {
            name: 'GroupTrainingProblemDetails',
            path: 'problem/:problemID/',
            component: Problem,
            meta: { title: 'Group Training Problem Details' }
          },
          {
            name: 'GroupTrainingRank',
            path: 'rank',
            component: TrainingRank,
            meta: { title: 'Group Training Rank' }
          }
        ]
      },
      {
        path: 'contest',
        name: 'GroupContestList',
        component: GroupContestList,
        meta: { title: 'Group Contest' }
      },
      {
        path: 'status',
        name: 'GroupSubmissionList',
        component: SubmissionList,
        meta: { title: 'Group Status' }
      },
      {
        path: 'submission-detail/:submitID',
        name: 'GroupSubmissionDetails',
        component: SubmissionDetails,
        meta: {title: 'Group Submission Details' }
      },
      {
        path: 'discussion',
        name: 'GroupDiscussionList',
        component: GroupDiscussionList,
        meta: { title: 'Group Discussion', access:'groupDiscussion' }
      },
      {
        path: 'discussion/:problemID',
        name: 'GroupProblemDiscussion',
        meta: {title: 'Group Discussion', access:'groupDiscussion'},
        component:GroupDiscussionList
      },
      {
        path: 'discussion-detail/:discussionID',
        name:'GroupDiscussionDetails',
        meta: {title: 'Group Discussion Details', access:'groupDiscussion'},
        component: Discussion
      },
      {
        path: 'member',
        name: 'GroupMemberList',
        component: GroupMemberList,
        meta: { title: 'Group Member' }
      },
      {
        path: 'setting',
        name: 'GroupSetting',
        component: GroupSetting,
        meta: { title: 'Group Setting' }
      },
      {
        path: 'rank',
        name: 'GroupRank',
        component: GroupRank,
        meta: { title: 'Group Rank' }
      },
      {
        path: 'analysis',
        name: 'ClassAnalysis',
        component: ClassAnalysis,
        meta: { title: 'Class Analysis' }
      },
    ]
  },
  {
    path: '/introduction',
    meta: {title: 'Introduction'},
    component:Introduction,
  },
  {
    path: '/developer',
    meta: {title: 'Developer'},
    component:Developer,
  },
  {
    name:'Message',
    path:'/message/',
    component:Message,
    meta: { requireAuth: true, title: 'Message' },
    children: [
      {
        name: 'DiscussMsg',
        path: 'discuss',
        component: UserMsg,
        meta: { requireAuth: true,title: 'Discuss Message' }
      },
      {
        name: 'ReplyMsg',
        path: 'reply',
        component: UserMsg,
        meta: { requireAuth: true,title: 'Reply Message' }
      },
      {
        name: 'LikeMsg',
        path: 'like',
        component: UserMsg,
        meta: { requireAuth: true,title: 'Like Message' }
      },
      {
        name: 'SysMsg',
        path: 'sys',
        component: SysMsg,
        meta: { requireAuth: true,title: 'System Message' }
      },
      {
        name: 'MineMsg',
        path: 'mine',
        component: SysMsg,
        meta: { requireAuth: true,title: 'Mine Message' }
      },
    ]
  },

   /**
   * 微信OAuth回调路由
   * 处理微信登录回调，展示绑定或自动登录页面
   */
  {
    path: '/oauth/wechat/callback',
    name: 'WechatCallback',
    component: WechatCallback,
    meta: { title: 'WeChat Login' }
  },

   /**
   * 404错误路由
   * 必须放在最后作为兜底路由
   */
  {
    path: '*',
    meta: {title: '404'},
    component:NotFound,
    meta: { title: 'HafuOnlineJudge-404' }
  }
]
export default ojRoutes

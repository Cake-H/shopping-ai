import { defineStore } from 'pinia'

const defaultAdminQa = () => ({ question: '什么商品卖得最好？', result: null })
const defaultUserQa = () => ({ question: '什么商品卖得最好？', result: null })
const defaultText2Sql = () => ({ question: '按品类统计销售额和平均评分', result: null })
const defaultReport = () => ({ report: null, metrics: [] })
const defaultDashboard = () => ({ statCards: [], charts: [], loaded: false })

/** 管理端 / 用户端页面数据缓存（刷新浏览器会清空；切换端时由路由守卫清理） */
export const useWorkspaceCache = defineStore('workspaceCache', {
  state: () => ({
    adminQa: defaultAdminQa(),
    adminReport: defaultReport(),
    adminText2Sql: defaultText2Sql(),
    adminDashboard: defaultDashboard(),
    userQa: defaultUserQa()
  }),
  actions: {
    clearAdmin() {
      this.adminQa = defaultAdminQa()
      this.adminReport = defaultReport()
      this.adminText2Sql = defaultText2Sql()
      this.adminDashboard = defaultDashboard()
    },
    clearUser() {
      this.userQa = defaultUserQa()
    }
  }
})

/** 用户端主界面路径（进入时清空管理端缓存） */
export const USER_MAIN_PATHS = ['/', '/cart', '/orders', '/qa']

export function isUserMainPath(path) {
  return USER_MAIN_PATHS.includes(path)
}

export function isAdminPath(path) {
  return path === '/admin' || path.startsWith('/admin/')
}

import axios from 'axios'
import { Message } from 'element-ui'
import router from '@/router/index'
import storage from '@/utils/storage'

export const SESSION_KEYS = [
  'Token', 'role', 'sessionTable', 'account', 'userId', 'userName', 'crossObj'
]

export function clearSession() {
  SESSION_KEYS.forEach(key => storage.remove(key))
}

let errorMessage = ''
let errorMessageTimer
let redirecting = false

function showError(message) {
  errorMessage = message
  clearTimeout(errorMessageTimer)
  errorMessageTimer = setTimeout(() => {
    Message.closeAll()
    Message.error(errorMessage || '请求失败，请稍后重试')
  }, 50)
}

export function redirectToLogin(message) {
  if (router.currentRoute.path === '/login') {
    clearSession()
    redirecting = false
    return
  }
  if (!redirecting) {
    redirecting = true
    clearSession()
    const redirect = router.currentRoute.fullPath
    router.replace({
      path: '/login',
      query: { redirect: redirect === '/index/' ? undefined : redirect }
    }).catch(() => {}).finally(() => {
      redirecting = false
    })
  }
  if (message) showError(message)
}

export function responseErrorMessage(error) {
  if (error.code === 'ECONNABORTED') return '请求超时，请检查网络后重试'
  if (!error.response) return '无法连接服务器，请确认后端已启动'
  const data = error.response.data || {}
  if (error.response.status === 401 || data.code === 401) return '登录已过期，请重新登录'
  if (error.response.status === 403 || data.code === 403) return '没有权限执行此操作'
  return data.msg || data.message || `请求失败（${error.response.status}）`
}

const http = axios.create({
  timeout: 1000 * 30,
  withCredentials: true,
  baseURL: process.env.VUE_APP_API_BASE || '/postgraduate/',
  headers: { 'Content-Type': 'application/json; charset=utf-8' }
})

http.interceptors.request.use(config => {
  const token = storage.get('Token')
  if (token) config.headers.Token = token
  return config
})

http.interceptors.response.use(response => {
  const result = response.data
  if (result && result.code === 401) {
    const authError = new Error('登录已过期')
    authError.isAxiosError = true
    authError.config = response.config
    redirectToLogin('登录已过期，请重新登录')
    return Promise.reject(authError)
  }
  if (result && result.code !== undefined && result.code !== 0 && !response.config.silentError) {
    showError(result.msg || '操作失败，请稍后重试')
  }
  return response
}, error => {
  const message = responseErrorMessage(error)
  if (error.response && (error.response.status === 401 || (error.response.data && error.response.data.code === 401))) {
    redirectToLogin(message)
  } else {
    showError(message)
  }
  return Promise.reject(error)
})

export default http

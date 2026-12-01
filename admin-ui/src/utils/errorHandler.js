import Vue from 'vue'
import router from '@/router'
import { responseErrorMessage } from '@/utils/http'

export function installErrorHandler() {
  Vue.config.errorHandler = (error, vm, info) => {
    console.error(`[Vue ${info}]`, error)
  }

  window.addEventListener('unhandledrejection', event => {
    const error = event.reason
    if (!error) return
    if (error.config && error.config.silentError) event.preventDefault()
    else if (error.isAxiosError) console.error('[Unhandled request]', responseErrorMessage(error))
    else console.error('[Unhandled promise]', error)
  })

  router.onError(error => {
    console.error('[Router]', error)
    if (router.currentRoute.path !== '/') router.replace('/').catch(() => {})
  })
}

import Vue from 'vue'
import App from './App.vue'
import router from './router'
import store from './store'
//import './plugins/element.js'
import ElementUI from 'element-ui'
import '@/assets/css/element-variables.scss'
import '@/assets/css/style.scss'
import './theme/index.css'
import '@/icons'
import BreadCrumbs from '@/components/common/BreadCrumbs'
// 引入echart
// import echarts from 'echarts'
import * as echarts from 'echarts';

// 引入echart主题
//import  '@/assets/js/echarts-theme-macarons.js'
//import 'echarts/theme/macarons.js'
// ajax
import http from '@/utils/http.js'
// 基础配置
import base from '@/utils/base'
// 工具类
import { isAuth } from '@/utils/utils'
// storage 封装
import storage from "@/utils/storage";
// 上传组件
import FileUpload from "@/components/common/FileUpload";
// 富文本编辑组件
import Editor from "@/components/common/Editor";
// api 接口
import api from '@/utils/api'
// 数据校验工具类
import * as validate from '@/utils/validate.js'
import { installErrorHandler } from '@/utils/errorHandler'
installErrorHandler()
Vue.config.productionTip = false
Vue.prototype.$validate = validate
Vue.prototype.$http = http // ajax请求方法
Vue.prototype.$echarts = echarts
Vue.prototype.$base = base.get()
Vue.prototype.$project = base.getProjectName()
Vue.prototype.$storage = storage
Vue.prototype.$api = api
// 判断权限方法
Vue.prototype.isAuth = isAuth
Vue.use(ElementUI, { size: 'medium', zIndex: 3000 });
Vue.config.productionTip = false
// 组件全局组件
Vue.component('bread-crumbs', BreadCrumbs)
Vue.component('file-upload', FileUpload)
Vue.component('editor', Editor)

new Vue({
  router,
  store,
  render: h => h(App)
}).$mount('#app')

import Vue from 'vue'
import VueRouter from 'vue-router'
import { Message } from 'element-ui'
import Login from '@/views/login'
import beforeLogin from '@/views/beforeLogin'
import Home from '@/views/home'
import Index from '@/views/index'
import NotFound from '@/views/404'
import UpdatePassword from '@/views/update-password'
import pay from '@/views/pay'
import register from '@/views/register'
import center from '@/views/center'
import Welcome from '@/views/welcome'
import forum from '@/views/modules/forum/list'
import category from '@/views/modules/category/list'
import informationcategory from '@/views/modules/informationcategory/list'
import materialcategory from '@/views/modules/materialcategory/list'
import commoditycategory from '@/views/modules/commoditycategory/list'
import experience from '@/views/modules/experience/list'
import publishExperience from '@/views/modules/experience/add-or-update'
import student from '@/views/modules/student/list'
import teacher from '@/views/modules/teacher/list'
import clerk from '@/views/modules/clerk/list'
import information from '@/views/modules/information/list'
import publishInformation from '@/views/modules/information/add-or-update'
import orders from '@/views/modules/orders/list'
import address from '@/views/modules/address/list'
import store from '@/views/modules/store/list'
import soldMaterial from '@/views/modules/material/soldList'
import materialOrder from '@/views/modules/material/material-order'
import material from '@/views/modules/material/list'
import publishMaterial from '@/views/modules/material/add-or-update'
import recommendation from '@/views/modules/recommendation/list'
import commodity from '@/views/modules/commodity/list'
import soldCommodity from '@/views/modules/commodity/soldList'
import commodityOrder from '@/views/modules/commodity/commodity-order'
import publishCommodity from '@/views/modules/commodity/add-or-update'
import config from '@/views/modules/config/list'
import storage from '@/utils/storage'
import { isAuth } from '@/utils/utils'

Vue.use(VueRouter)

const privateRoute = (path, name, component, permission) => ({
  path,
  name,
  component,
  meta: { requiresAuth: true, permission }
})

const routes = [{
  path: '/index',
  name: '首页',
  component: Index,
  meta: { requiresAuth: true },
  children: [
    privateRoute('/', '主页', Home),
    privateRoute('/updatePassword', '修改密码', UpdatePassword),
    privateRoute('/pay', '支付', pay),
    privateRoute('/center', '个人信息', center),
    privateRoute('/forum', '论坛管理', forum, 'forum'),
    privateRoute('/category', '经验贴分类', category, 'category'),
    privateRoute('/informationcategory', '资讯分类', informationcategory, 'informationcategory'),
    privateRoute('/materialcategory', '资料分类', materialcategory, 'materialcategory'),
    privateRoute('/commoditycategory', '商品分类', commoditycategory, 'commoditycategory'),
    privateRoute('/experience', '经验贴', experience, 'experience'),
    privateRoute('/publishExperience', '发布经验贴', publishExperience, 'experience'),
    privateRoute('/student', '考生', student, 'student'),
    privateRoute('/teacher', '教师', teacher, 'teacher'),
    privateRoute('/clerk', '客服管理', clerk, 'clerk'),
    privateRoute('/information', '考研资讯', information, 'information'),
    privateRoute('/publishInformation', '发布资讯', publishInformation, 'information'),
    privateRoute('/orders/:status', '订单管理', orders),
    privateRoute('/store', '我的收藏管理', store, 'store'),
    privateRoute('/material', '资料信息', material, 'material'),
    privateRoute('/sellMaterial', '已卖资料', soldMaterial, 'sellMaterial'),
    privateRoute('/materialOrder', '资料订单', materialOrder, 'materialOrder'),
    privateRoute('/publishMaterial', '发布资料', publishMaterial, 'material'),
    privateRoute('/commodity', '商品信息', commodity, 'commodity'),
    privateRoute('/sellCommodity', '已完成商品信息', soldCommodity, 'sellCommodity'),
    privateRoute('/commodityOrder', '被购商品', commodityOrder, 'commodityOrder'),
    privateRoute('/publishCommodity', '发布商品', publishCommodity, 'commodity'),
    privateRoute('/address', '地址信息', address, 'address'),
    privateRoute('/config', '轮播图管理', config, 'config'),
    privateRoute('/recommendation', '个性化推荐', recommendation, 'recommendation')
  ]
}, {
  path: '/login',
  name: 'login',
  component: Login,
  meta: { title: 'login' }
}, {
  path: '/beforeLogin',
  name: 'beforeLogin',
  component: beforeLogin
}, {
  path: '/register',
  name: 'register',
  component: register,
  meta: { title: 'register' }
}, {
  path: '/',
  name: 'Welcome',
  component: Welcome
}, {
  path: '*',
  component: NotFound
}]

const router = new VueRouter({
  mode: 'history',
  base: process.env.BASE_URL,
  routes
})

export function routePermission(path) {
  const match = path.match(/^\/orders\/([^/]+)/)
  return match ? `orders/${decodeURIComponent(match[1])}` : null
}

router.beforeEach((to, from, next) => {
  if (!to.matched.some(record => record.meta.requiresAuth)) return next()
  const token = storage.get('Token')
  const sessionTable = storage.get('sessionTable')
  if (!token || !sessionTable) {
    return next({ path: '/login', query: { redirect: to.fullPath } })
  }
  const child = to.matched[to.matched.length - 1]
  const permission = child.meta.permission || routePermission(to.path)
  if (permission && !isAuth(permission, '查看')) {
    Message.warning('当前账号没有访问该页面的权限')
    return next(from.matched.length ? from.fullPath : '/index/')
  }
  next()
})

export default router

import http from './http'
import api from './api'

// 获取推荐列表
export const getRecommendations = (limit) => {
  return http.get(`${api.recommendationlist}?limit=${limit}`)
    .then(res => res.data)
}

// 获取带资料详情的推荐列表
export const getMaterialRecommendations = (limit, refresh = false) => {
  return http.get(`${api.recommendationmateriallist}?limit=${limit}&refresh=${refresh}`)
    .then(res => res.data)
}

// 生成推荐
export const generateRecommendations = () => {
  return http.post(api.recommendationgenerate)
    .then(res => res.data)
}

// 记录用户行为
export const recordUserBehavior = (behavior) => {
  return http.post('userBehavior/save', behavior)
    .then(res => res.data)
}

// 提交用户评分
export const submitUserRating = (rating) => {
  return http.post('userRating/save', rating)
    .then(res => res.data)
}

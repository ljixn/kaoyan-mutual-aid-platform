<template>
  <div class="welcome-container">
    <div class="content">
      <h1>欢迎使用考研资源共享平台</h1>
      <p>这是一个为考研学子提供资源共享与交流的平台</p>
      <el-button type="primary" size="large" @click="goToLogin">开始使用</el-button>
    </div>
  </div>
</template>

<script>
export default {
  name: 'Welcome',
  methods: {
    goToLogin() {
      this.$router.push('/login')
    }
  }
}
</script>

<style lang="scss" scoped>
.welcome-container {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background-color: #f5f5f5;
  
  .content {
    text-align: center;
    
    h1 {
      color: #333;
      margin-bottom: 20px;
      font-size: 32px;
    }
    
    p {
      color: #666;
      font-size: 18px;
      margin-bottom: 30px;
    }
  }
}
</style>


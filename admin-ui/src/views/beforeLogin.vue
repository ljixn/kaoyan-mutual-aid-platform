<template>
  <div class="container">
    <div class="message">自动登录已关闭，正在跳转登录页...</div>
  </div>
</template>

<script>
export default {
  mounted() {
    this.$message.warning("自动登录已关闭，请使用账号密码登录")
    this.$router.replace({ path: "/login" })
  }
}
</script>

<style lang="scss" scoped>
.container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
}

.message {
  font-size: 18px;
  color: #666;
}
</style>

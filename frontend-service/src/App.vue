<template>
  <router-view />
</template>

<script setup>
// App.vue 现在只作为路由视图容器
</script>

<style lang="scss">
// 全局样式
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
  background-color: #f7f8fa;
  color: #333;
  line-height: 1.6;
}

#app {
  min-height: 100vh;
}
</style>

<template>
  <div id="app">
    <el-container>
      <el-header>
        <div class="header-content">
          <h1>🤖 UI自动化测试平台</h1>
          <el-menu
            :default-active="$route.path"
            mode="horizontal"
            router
            background-color="#545c64"
            text-color="#fff"
            active-text-color="#ffd04b"
          >
            <el-menu-item index="/testcases">测试用例</el-menu-item>
            <el-menu-item index="/history">执行历史</el-menu-item>
            <el-menu-item index="/settings">设置</el-menu-item>
          </el-menu>
        </div>
      </el-header>

      <el-main>
        <router-view />
      </el-main>
    </el-container>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { useTestStore } from '@/store/test'

const testStore = useTestStore()

onMounted(() => {
  // 检查后端健康状态
  testStore.healthCheck()
})
</script>

<style>
#app {
  min-height: 100vh;
}

.el-header {
  background-color: #545c64;
  color: #fff;
  padding: 0;
}

.header-content {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  height: 100%;
}

.header-content h1 {
  margin: 0 40px 0 20px;
  font-size: 24px;
}

.el-menu {
  border: none;
}

.el-main {
  background-color: #f0f2f5;
  min-height: calc(100vh - 60px);
  padding: 20px;
}
</style>
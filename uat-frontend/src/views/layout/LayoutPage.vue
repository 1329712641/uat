<template>
  <el-container style="min-height:100vh">
    <el-aside width="240px" class="aside">
      <div class="brand">UAT</div>
      <el-menu router class="menu" :default-active="$route.path">
        <el-menu-item index="/">项目看板</el-menu-item>
        <el-menu-item index="/projects">项目管理</el-menu-item>
        <el-menu-item v-if="['SUPER_ADMIN', 'QA_MANAGER'].includes(authStore.role)" index="/global-dashboard">
          管理层看板
        </el-menu-item>
        <el-menu-item v-if="authStore.role === 'SUPER_ADMIN'" index="/admin/users">
          用户管理
        </el-menu-item>
        <el-menu-item
          v-if="['SUPER_ADMIN', 'PROJECT_MANAGER'].includes(authStore.role) && currentProjectId"
          :index="`/projects/${currentProjectId}/jira-config`">
          Jira 配置
        </el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <div />
        <div class="header-right">
          <span>{{ authStore.userInfo?.realName }}</span>
          <el-button text @click="handleLogout">退出</el-button>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useProjectStore } from '@/stores/project'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const projectStore = useProjectStore()

const currentProjectId = computed(() => projectStore.currentProjectId)

watch(
  () => route.params.id,
  (value) => {
    if (value) projectStore.setCurrentProject(value)
  },
  { immediate: true }
)

function handleLogout() {
  authStore.logout()
  router.push('/login')
}
</script>

<style scoped>
.aside {
  background: linear-gradient(180deg, #1f3a2f 0%, #13251d 100%);
  color: #fff;
}
.brand {
  padding: 24px;
  font-size: 28px;
  font-weight: 700;
  letter-spacing: 0.08em;
}
.menu {
  border-right: none;
  --el-menu-bg-color: transparent;
  --el-menu-text-color: rgba(255, 255, 255, 0.72);
  --el-menu-active-color: #fff;
}
.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-bottom: 1px solid #e5e7eb;
  background: rgba(255, 255, 255, 0.92);
}
.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}
.main {
  background: linear-gradient(180deg, #f7f7f3 0%, #efece4 100%);
}
</style>

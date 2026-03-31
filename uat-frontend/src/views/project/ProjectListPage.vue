<template>
  <div>
    <div class="toolbar">
      <h3>项目列表</h3>
      <el-button type="primary" @click="$router.push('/projects/create')">新建项目</el-button>
    </div>
    <el-table :data="projects" border v-loading="loading">
      <el-table-column prop="name" label="项目名称" />
      <el-table-column prop="clientName" label="客户" />
      <el-table-column prop="version" label="版本" />
      <el-table-column prop="status" label="状态" />
      <el-table-column label="操作" width="220">
        <template #default="{ row }">
          <el-button text @click="$router.push(`/projects/${row.id}`)">详情</el-button>
          <el-button text @click="$router.push(`/projects/${row.id}/test-cases`)">用例</el-button>
          <el-button text @click="$router.push(`/projects/${row.id}/issues`)">问题</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { listProjects } from '@/api/project'

const loading = ref(false)
const projects = ref([])

onMounted(async () => {
  loading.value = true
  try {
    const res = await listProjects({ page: 1, size: 100 })
    projects.value = res.data.records
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  margin-bottom: 16px;
}
</style>

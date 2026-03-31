<template>
  <div>
    <div class="toolbar">
      <h3>问题列表</h3>
      <el-button @click="$router.push(`/projects/${projectId}/feedback`)">我的反馈</el-button>
    </div>
    <el-table :data="issues" border v-loading="loading">
      <el-table-column prop="title" label="标题" />
      <el-table-column prop="issueType" label="类型" />
      <el-table-column prop="priority" label="优先级" />
      <el-table-column prop="status" label="状态" />
      <el-table-column prop="assigneeName" label="处理人" />
      <el-table-column label="操作">
        <template #default="{ row }">
          <el-button text @click="$router.push(`/projects/${projectId}/issues/${row.id}`)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { listIssues } from '@/api/issue'

const route = useRoute()
const projectId = route.params.id
const loading = ref(false)
const issues = ref([])

onMounted(async () => {
  loading.value = true
  try {
    const res = await listIssues(projectId, { page: 1, size: 100 })
    issues.value = res.data.records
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

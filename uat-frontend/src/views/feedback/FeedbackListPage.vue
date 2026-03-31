<template>
  <div>
    <div class="toolbar">
      <h3>我的反馈</h3>
      <el-button type="primary" @click="$router.push(`/projects/${projectId}/feedback/submit`)">提交问题</el-button>
    </div>
    <el-table :data="issues" border>
      <el-table-column prop="title" label="标题" />
      <el-table-column prop="priority" label="优先级" />
      <el-table-column prop="status" label="状态" />
      <el-table-column label="操作">
        <template #default="{ row }">
          <el-button text @click="$router.push(`/projects/${projectId}/issues/${row.id}`)">查看</el-button>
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
const issues = ref([])

onMounted(async () => {
  const res = await listIssues(projectId, { mine: true, page: 1, size: 100 })
  issues.value = res.data.records
})
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  margin-bottom: 16px;
}
</style>

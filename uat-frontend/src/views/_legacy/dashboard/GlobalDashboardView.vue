<template>
  <div v-loading="loading">
    <el-row :gutter="16" style="margin-bottom:16px">
      <el-col :span="8"><el-card><div class="metric">{{ stats.totalProjects }}</div><div>项目总数</div></el-card></el-col>
      <el-col :span="8"><el-card><div class="metric">{{ stats.activeProjects }}</div><div>进行中项目</div></el-card></el-col>
      <el-col :span="8"><el-card><div class="metric">{{ stats.projectSummaries.length }}</div><div>看板项目</div></el-card></el-col>
    </el-row>
    <el-card>
      <template #header>跨项目质量概览</template>
      <el-table :data="stats.projectSummaries" border>
        <el-table-column prop="projectName" label="项目" />
        <el-table-column prop="clientName" label="客户" />
        <el-table-column prop="status" label="状态" />
        <el-table-column prop="passRate" label="通过率" />
        <el-table-column prop="totalIssues" label="问题总数" />
        <el-table-column prop="openIssues" label="待处理" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { getGlobalStats } from '@/api/stats'

const loading = ref(false)
const stats = ref({ totalProjects: 0, activeProjects: 0, projectSummaries: [] })

onMounted(async () => {
  loading.value = true
  try {
    const res = await getGlobalStats()
    stats.value = res.data
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.metric {
  font-size: 28px;
  font-weight: 700;
}
</style>

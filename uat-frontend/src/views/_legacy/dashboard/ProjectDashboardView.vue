<template>
  <div v-loading="loading">
    <el-row :gutter="16" style="margin-bottom:16px">
      <el-col :span="6"><el-card><div class="metric">{{ stats.totalCases }}</div><div>测试用例</div></el-card></el-col>
      <el-col :span="6"><el-card><div class="metric">{{ stats.totalExecutions }}</div><div>执行记录</div></el-card></el-col>
      <el-col :span="6"><el-card><div class="metric">{{ stats.passRate.toFixed(1) }}%</div><div>通过率</div></el-card></el-col>
      <el-col :span="6"><el-card><div class="metric">{{ stats.totalIssues }}</div><div>问题总数</div></el-card></el-col>
    </el-row>
    <el-card>
      <template #header>项目统计</template>
      <div ref="chartRef" style="height:320px" />
    </el-card>
  </div>
</template>

<script setup>
import { nextTick, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import { listProjects } from '@/api/project'
import { getProjectStats } from '@/api/stats'
import { useProjectStore } from '@/stores/project'

const projectStore = useProjectStore()
const loading = ref(false)
const chartRef = ref()
const stats = ref({ totalCases: 0, totalExecutions: 0, passRate: 0, totalIssues: 0, statusDistribution: [] })

onMounted(async () => {
  if (!projectStore.currentProjectId) {
    const projectRes = await listProjects({ page: 1, size: 1 })
    const firstProject = projectRes.data.records?.[0]
    if (!firstProject) return
    projectStore.setCurrentProject(firstProject.id)
  }
  loading.value = true
  try {
    const res = await getProjectStats(projectStore.currentProjectId)
    stats.value = res.data
    await nextTick()
    const chart = echarts.init(chartRef.value)
    chart.setOption({
      tooltip: { trigger: 'item' },
      series: [{
        type: 'pie',
        radius: ['42%', '72%'],
        data: stats.value.statusDistribution.map((item) => ({ name: item.name, value: item.count }))
      }]
    })
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.metric {
  font-size: 28px;
  font-weight: 700;
  margin-bottom: 6px;
}
</style>

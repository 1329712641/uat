<template>
  <div>
    <div class="toolbar">
      <h3>测试计划</h3>
      <el-button type="primary" @click="$router.push(`/projects/${projectId}/test-plans/create`)">新建计划</el-button>
    </div>
    <el-row :gutter="16">
      <el-col v-for="plan in plans" :key="plan.id" :span="8" style="margin-bottom:16px">
        <el-card>
          <h4>{{ plan.name }}</h4>
          <p>{{ plan.status }}</p>
          <el-progress :percentage="plan.totalCount ? Math.round((plan.executedCount / plan.totalCount) * 100) : 0" />
          <el-button style="margin-top:12px" @click="$router.push(`/projects/${projectId}/test-plans/${plan.id}/execute`)">
            执行
          </el-button>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { listTestPlans } from '@/api/testplan'

const route = useRoute()
const projectId = route.params.id
const plans = ref([])

onMounted(async () => {
  const res = await listTestPlans(projectId, { page: 1, size: 100 })
  plans.value = res.data.records
})
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  margin-bottom: 16px;
}
</style>

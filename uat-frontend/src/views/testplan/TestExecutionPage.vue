<template>
  <div>
    <el-card style="margin-bottom:16px">
      <h3>{{ plan?.name || '测试执行' }}</h3>
      <el-progress :percentage="progress" />
    </el-card>
    <el-table :data="executions" border v-loading="loading">
      <el-table-column prop="moduleName" label="模块" />
      <el-table-column prop="testCaseTitle" label="标题" />
      <el-table-column prop="priority" label="优先级" />
      <el-table-column label="结果">
        <template #default="{ row }">
          <el-select v-model="row._result" style="width:120px">
            <el-option label="PASS" value="PASS" />
            <el-option label="FAIL" value="FAIL" />
            <el-option label="BLOCKED" value="BLOCKED" />
            <el-option label="SKIP" value="SKIP" />
          </el-select>
        </template>
      </el-table-column>
      <el-table-column label="备注">
        <template #default="{ row }">
          <el-input v-model="row._remark" />
        </template>
      </el-table-column>
      <el-table-column label="操作">
        <template #default="{ row }">
          <el-button type="primary" @click="submit(row)">提交</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { getExecutions, getTestPlan, updateExecution } from '@/api/testplan'

const route = useRoute()
const projectId = route.params.id
const planId = route.params.planId
const loading = ref(false)
const plan = ref(null)
const executions = ref([])

const progress = computed(() => {
  if (!plan.value?.totalCount) return 0
  return Math.round((plan.value.executedCount / plan.value.totalCount) * 100)
})

async function load() {
  loading.value = true
  try {
    const [planRes, execRes] = await Promise.all([
      getTestPlan(projectId, planId),
      getExecutions(projectId, planId)
    ])
    plan.value = planRes.data
    executions.value = execRes.data.map((item) => ({
      ...item,
      _result: item.result === 'PENDING' ? '' : item.result,
      _remark: item.remark || ''
    }))
  } finally {
    loading.value = false
  }
}

async function submit(row) {
  if (!row._result) return
  await updateExecution(projectId, planId, row.id, { result: row._result, remark: row._remark })
  await load()
}

onMounted(load)
</script>

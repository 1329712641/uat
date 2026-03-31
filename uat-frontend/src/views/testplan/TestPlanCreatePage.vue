<template>
  <el-card>
    <template #header>新建测试计划</template>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="计划名" prop="name">
        <el-input v-model="form.name" />
      </el-form-item>
      <el-form-item label="执行人">
        <el-input v-model="form.assigneeId" placeholder="用户ID" />
      </el-form-item>
      <el-form-item label="时间范围">
        <el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD" />
      </el-form-item>
      <el-form-item label="选择用例" prop="testCaseIds">
        <el-table :data="cases" border @selection-change="form.testCaseIds = $event.map(item => item.id)">
          <el-table-column type="selection" width="50" />
          <el-table-column prop="moduleName" label="模块" />
          <el-table-column prop="title" label="标题" />
        </el-table>
      </el-form-item>
      <el-button type="primary" :loading="loading" @click="submit">创建</el-button>
    </el-form>
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { createTestPlan } from '@/api/testplan'
import { listTestCases } from '@/api/testcase'

const route = useRoute()
const router = useRouter()
const projectId = route.params.id
const formRef = ref()
const loading = ref(false)
const range = ref([])
const cases = ref([])
const form = reactive({ name: '', assigneeId: '', startDate: '', endDate: '', testCaseIds: [] })
const rules = {
  name: [{ required: true, message: '请输入计划名' }],
  testCaseIds: [{ type: 'array', min: 1, message: '至少选择一个用例' }]
}

watch(range, (value) => {
  form.startDate = value?.[0] || ''
  form.endDate = value?.[1] || ''
})

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    const res = await createTestPlan(projectId, {
      ...form,
      assigneeId: form.assigneeId ? Number(form.assigneeId) : null
    })
    router.push(`/projects/${projectId}/test-plans/${res.data.id}/execute`)
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  const res = await listTestCases(projectId, { page: 1, size: 500 })
  cases.value = res.data.records
})
</script>

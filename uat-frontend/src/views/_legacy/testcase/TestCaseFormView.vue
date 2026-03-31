<template>
  <el-card style="max-width:860px;margin:0 auto">
    <template #header>{{ isEdit ? '编辑用例' : '创建用例' }}</template>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
      <el-form-item label="模块"><el-input v-model="form.moduleName" /></el-form-item>
      <el-form-item label="标题" prop="title"><el-input v-model="form.title" /></el-form-item>
      <el-form-item label="前置条件"><el-input v-model="form.precondition" type="textarea" :rows="2" /></el-form-item>
      <el-form-item label="步骤" prop="steps"><el-input v-model="form.steps" type="textarea" :rows="5" /></el-form-item>
      <el-form-item label="预期结果" prop="expectedResult"><el-input v-model="form.expectedResult" type="textarea" :rows="4" /></el-form-item>
      <el-form-item label="优先级"><el-input v-model="form.priority" /></el-form-item>
      <el-form-item v-if="isEdit" label="状态"><el-input v-model="form.status" /></el-form-item>
      <el-button type="primary" :loading="loading" @click="submit">保存</el-button>
    </el-form>
  </el-card>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { createTestCase, getTestCase, updateTestCase } from '@/api/testcase'

const route = useRoute()
const router = useRouter()
const projectId = route.params.id
const caseId = route.params.caseId
const isEdit = computed(() => !!caseId)
const loading = ref(false)
const formRef = ref()
const form = reactive({
  moduleName: '', title: '', precondition: '', steps: '', expectedResult: '', priority: 'MEDIUM', status: 'DRAFT'
})
const rules = {
  title: [{ required: true, message: '请输入标题' }],
  steps: [{ required: true, message: '请输入步骤' }],
  expectedResult: [{ required: true, message: '请输入预期结果' }]
}

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    if (isEdit.value) {
      await updateTestCase(projectId, caseId, form)
    } else {
      await createTestCase(projectId, form)
    }
    router.push(`/projects/${projectId}/test-cases`)
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  if (!isEdit.value) return
  const res = await getTestCase(projectId, caseId)
  Object.assign(form, res.data)
})
</script>

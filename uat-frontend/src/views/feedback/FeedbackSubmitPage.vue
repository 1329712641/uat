<template>
  <el-card style="max-width:720px;margin:0 auto">
    <template #header>提交反馈</template>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="标题" prop="title"><el-input v-model="form.title" /></el-form-item>
      <el-form-item label="模块"><el-input v-model="form.moduleName" /></el-form-item>
      <el-form-item label="优先级"><el-input v-model="form.priority" /></el-form-item>
      <el-form-item label="环境"><el-input v-model="form.envInfo" /></el-form-item>
      <el-form-item label="描述"><el-input v-model="form.description" type="textarea" :rows="4" /></el-form-item>
      <el-button type="primary" :loading="loading" @click="submit">提交</el-button>
    </el-form>
  </el-card>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { submitFeedback } from '@/api/issue'

const route = useRoute()
const router = useRouter()
const projectId = route.params.id
const formRef = ref()
const loading = ref(false)
const form = reactive({ title: '', moduleName: '', priority: 'MEDIUM', envInfo: '', description: '' })
const rules = { title: [{ required: true, message: '请输入标题' }] }

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    await submitFeedback(projectId, form)
    router.push(`/projects/${projectId}/feedback`)
  } finally {
    loading.value = false
  }
}
</script>

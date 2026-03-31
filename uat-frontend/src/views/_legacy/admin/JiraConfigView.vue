<template>
  <el-card style="max-width:720px;margin:0 auto">
    <template #header>Jira 配置</template>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="140px">
      <el-form-item label="服务地址" prop="jiraServerUrl"><el-input v-model="form.jiraServerUrl" /></el-form-item>
      <el-form-item label="项目 Key" prop="jiraProjectKey"><el-input v-model="form.jiraProjectKey" /></el-form-item>
      <el-form-item label="用户名" prop="username"><el-input v-model="form.username" /></el-form-item>
      <el-form-item label="API Token" prop="apiToken"><el-input v-model="form.apiToken" type="password" show-password /></el-form-item>
      <el-form-item label="轮询间隔"><el-input-number v-model="form.syncInterval" :min="1" :max="60" /></el-form-item>
      <el-form-item label="启用同步"><el-switch v-model="enabled" @change="handleToggle" /></el-form-item>
      <el-button type="primary" :loading="loading" @click="submit">保存</el-button>
    </el-form>
  </el-card>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { getJiraConfig, saveJiraConfig, toggleJiraSync } from '@/api/jiraConfig'

const route = useRoute()
const projectId = route.params.id
const formRef = ref()
const loading = ref(false)
const form = reactive({ jiraServerUrl: '', jiraProjectKey: '', username: '', apiToken: '', syncInterval: 5, enabled: 1 })
const rules = {
  jiraServerUrl: [{ required: true, message: '请输入地址' }],
  jiraProjectKey: [{ required: true, message: '请输入项目 Key' }],
  username: [{ required: true, message: '请输入用户名' }],
  apiToken: [{ required: true, message: '请输入 Token' }]
}
const enabled = computed({
  get: () => form.enabled === 1,
  set: (value) => { form.enabled = value ? 1 : 0 }
})

async function load() {
  const res = await getJiraConfig(projectId)
  if (res.data) Object.assign(form, res.data)
}

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    await saveJiraConfig(projectId, form)
    await load()
  } finally {
    loading.value = false
  }
}

async function handleToggle(value) {
  await toggleJiraSync(projectId, value)
}

onMounted(load)
</script>

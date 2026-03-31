<template>
  <el-card style="max-width:720px;margin:0 auto">
    <template #header>新建项目</template>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="名称" prop="name"><el-input v-model="form.name" /></el-form-item>
      <el-form-item label="客户"><el-input v-model="form.clientName" /></el-form-item>
      <el-form-item label="版本"><el-input v-model="form.version" /></el-form-item>
      <el-form-item label="时间范围">
        <el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD" />
      </el-form-item>
      <el-form-item label="描述"><el-input v-model="form.description" type="textarea" :rows="4" /></el-form-item>
      <el-button type="primary" :loading="loading" @click="submit">创建</el-button>
    </el-form>
  </el-card>
</template>

<script setup>
import { reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createProject } from '@/api/project'

const router = useRouter()
const formRef = ref()
const loading = ref(false)
const range = ref([])
const form = reactive({ name: '', clientName: '', version: '', description: '', startDate: '', endDate: '' })
const rules = { name: [{ required: true, message: '请输入项目名称' }] }

watch(range, (value) => {
  form.startDate = value?.[0] || ''
  form.endDate = value?.[1] || ''
})

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    await createProject(form)
    ElMessage.success('项目已创建')
    router.push('/projects')
  } finally {
    loading.value = false
  }
}
</script>

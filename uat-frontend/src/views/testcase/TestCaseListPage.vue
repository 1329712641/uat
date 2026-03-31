<template>
  <div>
    <div class="toolbar">
      <h3>测试用例</h3>
      <div style="display:flex;gap:8px">
        <el-button @click="showImport = true">Excel 导入</el-button>
        <el-button type="primary" @click="$router.push(`/projects/${projectId}/test-cases/create`)">新建用例</el-button>
      </div>
    </div>
    <el-table :data="cases" border v-loading="loading">
      <el-table-column prop="moduleName" label="模块" />
      <el-table-column prop="title" label="标题" />
      <el-table-column prop="priority" label="优先级" />
      <el-table-column prop="status" label="状态" />
      <el-table-column label="操作" width="180">
        <template #default="{ row }">
          <el-button text @click="$router.push(`/projects/${projectId}/test-cases/${row.id}/edit`)">编辑</el-button>
          <el-button text @click="prepareCopy(row.id)">复制</el-button>
        </template>
      </el-table-column>
    </el-table>
    <ImportDialog v-model="showImport" @submit="handleImport" />
    <CopyFromProjectDialog v-model="showCopy" @submit="handleCopy" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { copyTestCaseToProject, importTestCases, listTestCases } from '@/api/testcase'
import ImportDialog from './components/ImportDialogPage.vue'
import CopyFromProjectDialog from './components/CopyFromProjectDialog.vue'

const route = useRoute()
const projectId = route.params.id
const loading = ref(false)
const cases = ref([])
const showImport = ref(false)
const showCopy = ref(false)
const currentCaseId = ref(null)

async function load() {
  loading.value = true
  try {
    const res = await listTestCases(projectId, { page: 1, size: 200 })
    cases.value = res.data.records
  } finally {
    loading.value = false
  }
}

function prepareCopy(caseId) {
  currentCaseId.value = caseId
  showCopy.value = true
}

async function handleImport(rows) {
  await importTestCases(projectId, { cases: rows })
  await load()
}

async function handleCopy(targetProjectId) {
  await copyTestCaseToProject(projectId, currentCaseId.value, targetProjectId)
}

onMounted(load)
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  margin-bottom: 16px;
}
</style>

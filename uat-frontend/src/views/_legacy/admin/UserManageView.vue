<template>
  <div>
    <div class="toolbar">
      <h3>用户管理</h3>
      <el-button type="primary" @click="dialogVisible = true">新建用户</el-button>
    </div>
    <el-table :data="users" border v-loading="loading">
      <el-table-column prop="username" label="用户名" />
      <el-table-column prop="realName" label="姓名" />
      <el-table-column prop="systemRole" label="角色" />
      <el-table-column prop="status" label="状态" />
      <el-table-column label="操作">
        <template #default="{ row }">
          <el-button text @click="toggle(row)">{{ row.status === 1 ? '禁用' : '启用' }}</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" title="新建用户">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="用户名" prop="username"><el-input v-model="form.username" /></el-form-item>
        <el-form-item label="姓名" prop="realName"><el-input v-model="form.realName" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item>
        <el-form-item label="密码" prop="password"><el-input v-model="form.password" type="password" show-password /></el-form-item>
        <el-form-item label="角色" prop="systemRole"><el-input v-model="form.systemRole" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { createUser, listUsers, toggleUserStatus } from '@/api/user'

const users = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const formRef = ref()
const form = reactive({ username: '', realName: '', email: '', password: '', systemRole: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名' }],
  realName: [{ required: true, message: '请输入姓名' }],
  password: [{ required: true, message: '请输入密码' }],
  systemRole: [{ required: true, message: '请输入角色' }]
}

async function load() {
  loading.value = true
  try {
    const res = await listUsers({ page: 1, size: 100 })
    users.value = res.data.records
  } finally {
    loading.value = false
  }
}

async function submit() {
  await formRef.value.validate()
  await createUser(form)
  dialogVisible.value = false
  await load()
}

async function toggle(row) {
  await toggleUserStatus(row.id, row.status === 1 ? 0 : 1)
  await load()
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

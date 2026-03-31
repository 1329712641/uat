<template>
  <div>
    <el-card style="margin-bottom:16px">
      <template #header>{{ project?.name || '项目详情' }}</template>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="客户">{{ project?.clientName }}</el-descriptions-item>
        <el-descriptions-item label="版本">{{ project?.version }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ project?.status }}</el-descriptions-item>
        <el-descriptions-item label="时间">{{ project?.startDate }} ~ {{ project?.endDate }}</el-descriptions-item>
        <el-descriptions-item label="描述" :span="2">{{ project?.description }}</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-row :gutter="16">
      <el-col :span="12">
        <el-card>
          <template #header>成员</template>
          <div style="display:flex;gap:8px;margin-bottom:12px">
            <el-input v-model="member.userId" placeholder="用户ID" />
            <el-input v-model="member.projectRole" placeholder="项目角色" />
            <el-button type="primary" @click="handleAddMember">添加</el-button>
          </div>
          <el-table :data="members" border>
            <el-table-column prop="realName" label="姓名" />
            <el-table-column prop="projectRole" label="角色" />
            <el-table-column label="操作" width="100">
              <template #default="{ row }">
                <el-button text @click="handleRemove(row)">移除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header>需求文档</template>
          <div style="display:flex;gap:8px;align-items:center">
            <el-input v-model="version" placeholder="版本号" />
            <input type="file" @change="onFileChange" />
            <el-button type="primary" :disabled="!file" @click="upload">上传</el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { addMember, getProject, listMembers, removeMember } from '@/api/project'
import { uploadRequirementDoc } from '@/api/file'

const route = useRoute()
const projectId = route.params.id
const project = ref(null)
const members = ref([])
const member = reactive({ userId: '', projectRole: '' })
const version = ref('')
const file = ref(null)

async function load() {
  const [projectRes, memberRes] = await Promise.all([getProject(projectId), listMembers(projectId)])
  project.value = projectRes.data
  members.value = memberRes.data
}

async function handleAddMember() {
  if (!member.userId || !member.projectRole) return
  await addMember(projectId, { userId: Number(member.userId), projectRole: member.projectRole })
  member.userId = ''
  member.projectRole = ''
  await load()
}

async function handleRemove(row) {
  await removeMember(projectId, row.userId)
  await load()
}

function onFileChange(event) {
  file.value = event.target.files?.[0] || null
}

async function upload() {
  if (!file.value) return
  const formData = new FormData()
  formData.append('version', version.value)
  formData.append('file', file.value)
  await uploadRequirementDoc(projectId, formData)
  ElMessage.success('上传成功')
  file.value = null
}

onMounted(load)
</script>

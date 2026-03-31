<template>
  <div v-if="issue">
    <el-card style="margin-bottom:16px">
      <template #header>
        <div style="display:flex;justify-content:space-between">
          <strong>{{ issue.title }}</strong>
          <span>{{ issue.status }}</span>
        </div>
      </template>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="类型">{{ issue.issueType }}</el-descriptions-item>
        <el-descriptions-item label="优先级">{{ issue.priority }}</el-descriptions-item>
        <el-descriptions-item label="模块">{{ issue.moduleName }}</el-descriptions-item>
        <el-descriptions-item label="处理人">{{ issue.assigneeName }}</el-descriptions-item>
        <el-descriptions-item label="描述" :span="2">{{ issue.description }}</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card style="margin-bottom:16px">
      <template #header>操作</template>
      <div style="display:flex;flex-wrap:wrap;gap:8px">
        <el-button v-if="role === 'PRODUCT_MANAGER'" type="primary" @click="showReview = true">评审</el-button>
        <el-input v-if="role === 'PRODUCT_MANAGER'" v-model="assigneeId" placeholder="处理人ID" style="width:160px" />
        <el-button v-if="role === 'PRODUCT_MANAGER'" @click="handleAssign">分配</el-button>
        <el-input v-if="role === 'TESTER'" v-model="reproduceSteps" placeholder="复现步骤" style="width:240px" />
        <el-button v-if="role === 'TESTER'" @click="submitReproduce">提交复现</el-button>
        <el-input v-if="role === 'DEVELOPER'" v-model="fixDescription" placeholder="修复说明" style="width:240px" />
        <el-button v-if="role === 'DEVELOPER'" @click="submitFix">提交修复</el-button>
        <el-button v-if="role === 'TESTER'" @click="updateStatus('WAITING_CLIENT_CONFIRM')">验证通过</el-button>
        <el-button v-if="role === 'CLIENT'" @click="updateStatus('CLOSED')">客户确认</el-button>
      </div>
    </el-card>

    <el-row :gutter="16">
      <el-col :span="12">
        <el-card>
          <template #header>状态历史</template>
          <StatusTimeline :history="issue.statusHistory" />
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header>评论</template>
          <div v-for="comment in issue.comments" :key="comment.id" style="margin-bottom:12px">
            <strong>{{ comment.authorName }}</strong>
            <div>{{ comment.content }}</div>
          </div>
          <el-input v-model="newComment" type="textarea" :rows="3" />
          <el-button style="margin-top:8px" type="primary" @click="handleComment">发表评论</el-button>
        </el-card>
      </el-col>
    </el-row>

    <ReviewDialog v-model="showReview" :project-id="projectId" :issue-id="issueId" @reviewed="load" />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { addComment, assignIssue, getIssue, updateIssueStatus } from '@/api/issue'
import ReviewDialog from './components/ReviewDialogPage.vue'
import StatusTimeline from './components/StatusTimelinePage.vue'

const route = useRoute()
const authStore = useAuthStore()
const projectId = route.params.id
const issueId = route.params.issueId
const role = computed(() => authStore.role)
const issue = ref(null)
const showReview = ref(false)
const assigneeId = ref('')
const reproduceSteps = ref('')
const fixDescription = ref('')
const newComment = ref('')

async function load() {
  const res = await getIssue(projectId, issueId)
  issue.value = res.data
}

async function handleAssign() {
  if (!assigneeId.value) return
  await assignIssue(projectId, issueId, { assigneeId: Number(assigneeId.value) })
  await load()
}

async function submitReproduce() {
  await updateStatus('WAITING_ASSIGN', { reproduceSteps: reproduceSteps.value })
}

async function submitFix() {
  await updateStatus('WAITING_VERIFY', { fixDescription: fixDescription.value })
}

async function updateStatus(status, extra = {}) {
  await updateIssueStatus(projectId, issueId, { status, ...extra })
  await load()
}

async function handleComment() {
  if (!newComment.value) return
  await addComment(projectId, issueId, { content: newComment.value })
  newComment.value = ''
  await load()
}

onMounted(load)
</script>

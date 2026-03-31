import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/login', component: () => import('@/views/login/LoginPage.vue'), meta: { public: true } },
  {
    path: '/',
    component: () => import('@/views/layout/LayoutPage.vue'),
    children: [
      { path: '', component: () => import('@/views/dashboard/ProjectDashboardPage.vue') },
      { path: 'projects', component: () => import('@/views/project/ProjectListPage.vue') },
      { path: 'projects/create', component: () => import('@/views/project/ProjectCreatePage.vue') },
      { path: 'projects/:id', component: () => import('@/views/project/ProjectDetailPage.vue') },
      { path: 'projects/:id/test-cases', component: () => import('@/views/testcase/TestCaseListPage.vue') },
      { path: 'projects/:id/test-cases/create', component: () => import('@/views/testcase/TestCaseFormPage.vue') },
      { path: 'projects/:id/test-cases/:caseId/edit', component: () => import('@/views/testcase/TestCaseFormPage.vue') },
      { path: 'projects/:id/test-plans', component: () => import('@/views/testplan/TestPlanListPage.vue') },
      { path: 'projects/:id/test-plans/create', component: () => import('@/views/testplan/TestPlanCreatePage.vue') },
      { path: 'projects/:id/test-plans/:planId/execute', component: () => import('@/views/testplan/TestExecutionPage.vue') },
      { path: 'projects/:id/feedback', component: () => import('@/views/feedback/FeedbackListPage.vue') },
      { path: 'projects/:id/feedback/submit', component: () => import('@/views/feedback/FeedbackSubmitPage.vue') },
      { path: 'projects/:id/issues', component: () => import('@/views/issue/IssueListPage.vue') },
      { path: 'projects/:id/issues/:issueId', component: () => import('@/views/issue/IssueDetailPage.vue') },
      { path: 'projects/:id/jira-config', component: () => import('@/views/admin/JiraConfigPage.vue'), meta: { roles: ['SUPER_ADMIN', 'PROJECT_MANAGER'] } },
      { path: 'admin/users', component: () => import('@/views/admin/UserManagePage.vue'), meta: { roles: ['SUPER_ADMIN'] } },
      { path: 'global-dashboard', component: () => import('@/views/dashboard/GlobalDashboardPage.vue'), meta: { roles: ['SUPER_ADMIN', 'QA_MANAGER'] } }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach(async (to) => {
  const { useAuthStore } = await import('@/stores/auth')
  const authStore = useAuthStore()
  if (!to.meta.public && !authStore.isLoggedIn) {
    return '/login'
  }
  if (to.meta.roles && !to.meta.roles.includes(authStore.role)) {
    return '/'
  }
})

export default router

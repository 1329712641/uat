import request from './request'

export const listTestPlans = (projectId, params) => request.get(`/projects/${projectId}/test-plans`, { params })
export const createTestPlan = (projectId, data) => request.post(`/projects/${projectId}/test-plans`, data)
export const getTestPlan = (projectId, planId) => request.get(`/projects/${projectId}/test-plans/${planId}`)
export const getExecutions = (projectId, planId) => request.get(`/projects/${projectId}/test-plans/${planId}/executions`)
export const updateExecution = (projectId, planId, execId, data) =>
  request.put(`/projects/${projectId}/test-plans/${planId}/executions/${execId}`, data)

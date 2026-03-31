import request from './request'

export const getJiraConfig = (projectId) => request.get(`/projects/${projectId}/jira-config`)
export const saveJiraConfig = (projectId, data) => request.post(`/projects/${projectId}/jira-config`, data)
export const toggleJiraSync = (projectId, enabled) => request.put(`/projects/${projectId}/jira-config/toggle`, null, { params: { enabled } })

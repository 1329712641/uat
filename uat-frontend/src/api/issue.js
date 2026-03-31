import request from './request'

export const submitFeedback = (projectId, data) => request.post(`/projects/${projectId}/issues/feedback`, data)
export const listIssues = (projectId, params) => request.get(`/projects/${projectId}/issues`, { params })
export const getIssue = (projectId, issueId) => request.get(`/projects/${projectId}/issues/${issueId}`)
export const reviewIssue = (projectId, issueId, data) => request.post(`/projects/${projectId}/issues/${issueId}/review`, data)
export const assignIssue = (projectId, issueId, data) => request.post(`/projects/${projectId}/issues/${issueId}/assign`, data)
export const updateIssueStatus = (projectId, issueId, data) => request.put(`/projects/${projectId}/issues/${issueId}/status`, data)
export const addComment = (projectId, issueId, data) => request.post(`/projects/${projectId}/issues/${issueId}/comments`, data)

import request from './request'

export const listTestCases = (projectId, params) => request.get(`/projects/${projectId}/test-cases`, { params })
export const getTestCase = (projectId, caseId) => request.get(`/projects/${projectId}/test-cases/${caseId}`)
export const createTestCase = (projectId, data) => request.post(`/projects/${projectId}/test-cases`, data)
export const updateTestCase = (projectId, caseId, data) => request.put(`/projects/${projectId}/test-cases/${caseId}`, data)
export const importTestCases = (projectId, data) => request.post(`/projects/${projectId}/test-cases/batch-import`, data)
export const copyTestCaseToProject = (projectId, caseId, targetProjectId) =>
  request.post(`/projects/${projectId}/test-cases/${caseId}/copy-to/${targetProjectId}`)
export const getModules = (projectId) => request.get(`/projects/${projectId}/test-cases/modules`)
export const getVersions = (projectId, caseId) => request.get(`/projects/${projectId}/test-cases/${caseId}/versions`)

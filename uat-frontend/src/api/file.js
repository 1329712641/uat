import request from './request'

export const uploadRequirementDoc = (projectId, formData) =>
  request.post(`/projects/${projectId}/files/requirement-docs`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })

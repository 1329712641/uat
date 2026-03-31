import request from './request'

export const createProject = (data) => request.post('/projects', data)
export const listProjects = (params) => request.get('/projects', { params })
export const getProject = (id) => request.get(`/projects/${id}`)
export const updateProjectStatus = (id, status) => request.put(`/projects/${id}/status`, null, { params: { status } })
export const listMembers = (id) => request.get(`/projects/${id}/members`)
export const addMember = (id, data) => request.post(`/projects/${id}/members`, data)
export const removeMember = (id, userId) => request.delete(`/projects/${id}/members/${userId}`)

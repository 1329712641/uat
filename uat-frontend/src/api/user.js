import request from './request'

export const createUser = (data) => request.post('/admin/users', data)
export const listUsers = (params) => request.get('/admin/users', { params })
export const toggleUserStatus = (id, status) => request.put(`/admin/users/${id}/status`, null, { params: { status } })

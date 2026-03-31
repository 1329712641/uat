import request from './request'

export const getProjectStats = (projectId) => request.get(`/stats/projects/${projectId}`)
export const getGlobalStats = () => request.get('/stats/global')

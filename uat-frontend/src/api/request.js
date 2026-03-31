import axios from 'axios'
import { ElMessage } from 'element-plus'

const request = axios.create({
  baseURL: '/api',
  timeout: 20000
})

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body?.code !== 200) {
      ElMessage.error(body?.message || 'Request failed')
      return Promise.reject(new Error(body?.message || 'Request failed'))
    }
    return body
  },
  (error) => {
    ElMessage.error(error.response?.data?.message || error.message || 'Request failed')
    return Promise.reject(error)
  }
)

export default request

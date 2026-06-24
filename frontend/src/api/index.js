import request from './request'

export const authApi = {
  login: (data) => request.post('/auth/login', data),
  register: (data) => request.post('/auth/register', data),
  me: () => request.get('/auth/me'),
  logout: () => request.post('/auth/logout')
}

export const productApi = {
  list: (params) => request.get('/products', { params }),
  categories: () => request.get('/products/categories'),
  detail: (id) => request.get(`/products/${id}`),
  create: (data) => request.post('/products', data),
  update: (id, data) => request.put(`/products/${id}`, data),
  remove: (id) => request.delete(`/products/${id}`),
  uploadCover: (id, file) => {
    const form = new FormData()
    form.append('file', file)
    return request.post(`/products/${id}/cover`, form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }
}

export const orderApi = {
  create: (data) => request.post('/orders', data),
  list: (params) => request.get('/orders', { params }),
  detail: (id) => request.get(`/orders/${id}`),
  ship: (id, data) => request.put(`/orders/${id}/ship`, data)
}

export const analyticsApi = {
  overview: () => request.get('/overview'),
  categoryChart: () => request.get('/charts/category'),
  seasonChart: () => request.get('/charts/season'),
  paymentChart: () => request.get('/charts/payment'),
  genderChart: () => request.get('/charts/gender'),
  report: () => request.get('/report'),
  exportReport: () => request.get('/report/export', { responseType: 'blob' })
}

export const queryApi = {
  ask: (question) => request.post('/query', { question })
}

export const qaApi = {
  chat: (question, consumer = false) => request.post('/local-model/chat', { question, consumer }),
  status: () => request.get('/local-model/status')
}

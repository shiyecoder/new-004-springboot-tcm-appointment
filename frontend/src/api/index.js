import request from './request'

/** 认证 */
export const login = (data) => request.post('/auth/login', data)
export const logout = () => request.post('/auth/logout')
export const getProfile = () => request.get('/auth/profile')
export const updateProfile = (data) => request.put('/auth/profile', data)
export const changePassword = (data) => request.put('/auth/password', data)
export const getMenus = () => request.get('/auth/menus')

/** 项目 */
export const itemList = (params) => request.get('/item/list', { params })
export const itemPage = (params) => request.get('/item/page', { params })
export const itemDetail = (id) => request.get(`/item/${id}`)
export const itemSave = (data) => request.post('/item', data)
export const itemUpdate = (data) => request.put('/item', data)
export const itemStatus = (id, status) => request.put(`/item/${id}/status`, null, { params: { status } })
export const itemRemove = (id) => request.delete(`/item/${id}`)

/** 技师 */
export const therapistAvailable = (itemId) => request.get('/therapist/available', { params: { itemId } })
export const therapistPage = (params) => request.get('/therapist/page', { params })
export const therapistOptions = () => request.get('/therapist/options')
export const therapistSave = (data) => request.post('/therapist', data)
export const therapistUpdate = (data) => request.put('/therapist', data)
export const therapistLeave = (id) => request.put(`/therapist/${id}/leave`)

/** 排班 */
export const scheduleSlots = (therapistId, date) => request.get('/schedule/slots', { params: { therapistId, date } })
export const scheduleWeek = (therapistId, startDate) => request.get('/schedule/week', { params: { therapistId, startDate } })
export const scheduleBatch = (data) => request.post('/schedule/batch', data)
export const scheduleStatus = (id, status) => request.put(`/schedule/${id}/status`, null, { params: { status } })

/** 预约 */
export const appointPage = (params) => request.get('/appointment/page', { params })
export const appointMy = (params) => request.get('/appointment/my', { params })
export const appointCreate = (data) => request.post('/appointment', data)
export const appointCancel = (id, data) => request.put(`/appointment/${id}/cancel`, data || {})
export const appointReschedule = (id, data) => request.put(`/appointment/${id}/reschedule`, data)
export const appointAbsent = (id) => request.put(`/appointment/${id}/absent`)

/** 核销 */
export const checkinPreview = (appointNo) => request.get('/checkin/preview', { params: { appointNo } })
export const checkinDo = (data) => request.post('/checkin', data)

/** 疗程卡 */
export const cardPage = (params) => request.get('/card/page', { params })
export const cardMy = (params) => request.get('/card/my', { params })
export const cardDetail = (id) => request.get(`/card/${id}`)
export const cardRecords = (id) => request.get(`/card/${id}/records`)
export const cardCreate = (data) => request.post('/card', data)
export const cardRefund = (id, data) => request.post(`/card/${id}/refund`, data || {})
export const cardApprove = (id, pass) => request.put(`/card/${id}/approve`, null, { params: { pass } })
export const cardExtend = (id, days) => request.put(`/card/${id}/extend`, null, { params: { days } })

/** 服务记录 */
export const recordPage = (params) => request.get('/record/page', { params })
export const recordMy = () => request.get('/record/my')
export const recordComment = (data) => request.post('/record/comment', data)

/** 统计 */
export const statDashboard = () => request.get('/stat/dashboard')
export const statSummary = () => request.get('/stat/summary')
export const statOccupancy = (therapistId) => request.get('/stat/occupancy', { params: { therapistId } })
export const statItemSales = () => request.get('/stat/item-sales')
export const statExpiring = (days) => request.get('/stat/expiring', { params: { days } })

/** 公告 */
export const noticeList = () => request.get('/notice/list')
export const noticePage = (params) => request.get('/notice/page', { params })
export const noticeSave = (data) => request.post('/notice', data)
export const noticeUpdate = (data) => request.put('/notice', data)
export const noticeStatus = (id, status) => request.put(`/notice/${id}/status`, null, { params: { status } })

/** 系统 */
export const userPage = (params) => request.get('/sys/user/page', { params })
export const userSave = (data) => request.post('/sys/user', data)
export const userUpdate = (data) => request.put('/sys/user', data)
export const userResetPwd = (id, password) => request.put(`/sys/user/${id}/password`, { password })
export const userStatus = (id, status) => request.put(`/sys/user/${id}/status`, null, { params: { status } })
export const roleList = () => request.get('/sys/role/list')
export const roleAll = () => request.get('/sys/role/all')
export const roleSave = (data) => request.post('/sys/role', data)
export const roleAssignMenus = (code, menuIds) => request.put(`/sys/role/${code}/menus`, { menuIds })
export const roleMenus = (code) => request.get(`/sys/role/${code}/menus`)
export const menuList = () => request.get('/sys/menu/list')
export const menuTree = () => request.get('/sys/menu/tree')
export const menuSave = (data) => request.post('/sys/menu', data)
export const menuRemove = (id) => request.delete(`/sys/menu/${id}`)
export const logPage = (params) => request.get('/sys/log/page', { params })

/** 字典 */
export const dict = (type) => request.get(`/dict/${type}`)
export const dictAll = () => request.get('/dict/all')

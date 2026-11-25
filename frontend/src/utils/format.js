/**
 * 全局时间/金额格式化：全系统统一调用，禁止页面各自拼接。
 */

/** 统一时间：兼容 2026-10-31T15:20:00 / 2026-10-31 15:20:00 / 时间戳 */
export function fmtTime(v) {
  if (!v) return '—'
  if (typeof v === 'number') {
    const d = new Date(v)
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
  }
  let s = String(v).replace('T', ' ')
  if (s.includes('.')) s = s.slice(0, s.indexOf('.'))
  if (s.length === 10) s += ' 00:00:00'
  return s
}

/** 只到分钟，列表里更紧凑 */
export function fmtMinute(v) {
  const s = fmtTime(v)
  return s === '—' ? s : s.slice(0, 16)
}

/** 日期：yyyy-MM-dd */
export function fmtDate(v) {
  if (!v) return '—'
  return fmtTime(v).slice(0, 10)
}

/** 时刻 HH:mm */
export function fmtClock(v) {
  if (!v) return '—'
  const s = String(v)
  return s.length >= 5 ? s.slice(0, 5) : s
}

/** 金额：千分位 + 两位小数（后端已按字符串传输） */
export function fmtMoney(v) {
  if (v === null || v === undefined || v === '') return '0.00'
  const n = Number(v)
  if (Number.isNaN(n)) return String(v)
  return n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

/** 相对天数描述，用于卡到期提醒 */
export function expireText(days) {
  if (days === null || days === undefined) return '—'
  const n = Number(days)
  if (n < 0) return `已过期 ${-n} 天`
  if (n === 0) return '今天到期'
  return `${n} 天后到期`
}

export const APPOINT_STATUS = {
  0: { text: '待服务', cls: 'tag-green' },
  1: { text: '已完成', cls: 'tag-blue' },
  2: { text: '已取消', cls: 'tag-gray' },
  3: { text: '已爽约', cls: 'tag-red' }
}

export const CARD_STATUS = {
  1: { text: '有效', cls: 'tag-green' },
  2: { text: '已用完', cls: 'tag-gray' },
  3: { text: '已过期', cls: 'tag-red' },
  4: { text: '已退卡', cls: 'tag-gray' },
  5: { text: '退卡审批中', cls: 'tag-gold' }
}

export const SCHEDULE_STATUS = {
  0: { text: '可约', cls: 'tag-green' },
  1: { text: '已约', cls: 'tag-blue' },
  2: { text: '已锁', cls: 'tag-gold' },
  3: { text: '停用', cls: 'tag-gray' }
}

function pad(n) {
  return String(n).padStart(2, '0')
}

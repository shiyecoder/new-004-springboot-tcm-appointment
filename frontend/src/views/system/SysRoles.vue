<template>
  <div>
    <div class="page-head">
      <div>
        <h2>角色权限</h2>
        <p>四类角色与菜单可见范围；为角色勾选菜单即决定该角色登录后能看到哪些页面</p>
      </div>
    </div>

    <div class="grid g2">
      <div class="card" v-for="r in roles" :key="r.code">
        <div class="card-h">
          <h3>{{ r.name }}</h3>
          <span class="sub">{{ r.code }}</span>
          <span class="tag tag-gold" style="margin-left: auto">{{ r.userCount }} 个账号</span>
        </div>
        <p class="remark">{{ r.remark || '暂无说明' }}</p>
        <div class="perm">
          <span v-for="p in permList(r.permissions)" :key="p" class="tag tag-gray">{{ p }}</span>
        </div>
        <div class="ops">
          <el-button size="small" type="primary" plain @click="openAssign(r)">分配菜单</el-button>
          <el-button size="small" @click="openEdit(r)">编辑角色</el-button>
          <span class="muted" style="margin-left: auto">
            {{ r.code === 'customer' ? '门户端全部页面' : '已授权 ' + (menuCount[r.code] ?? '—') + ' 项菜单' }}
          </span>
        </div>
      </div>
    </div>

    <div class="card mt18">
      <div class="card-h">
        <h3>菜单授权说明</h3>
        <span class="sub">演示环境权限模型</span>
      </div>
      <ul class="tips">
        <li><b>馆长（manager）</b>：全部菜单与全部接口，含用户、角色、菜单、日志等系统管理。</li>
        <li><b>前台（reception）</b>：预约、核销、疗程卡、服务记录与统计，可代客下单但不可改系统配置。</li>
        <li><b>技师（therapist）</b>：仅本人排班、本人预约与本人服务记录，接口层按登录人过滤数据。</li>
        <li><b>顾客（customer）</b>：走门户端自助预约、我的预约、我的疗程卡、服务记录评价。</li>
      </ul>
    </div>

    <el-dialog v-model="assignDialog" title="分配菜单" width="520px">
      <div class="assign-head">
        <span class="tag tag-green">{{ current?.name }}</span>
        <span class="muted">勾选的菜单会在该角色登录后出现在侧边导航</span>
      </div>
      <el-tree ref="treeRef" :data="menus" node-key="id" show-checkbox default-expand-all
               :props="{ label: 'name', children: 'children' }" class="tree" />
      <template #footer>
        <el-button @click="assignDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doAssign">保存授权</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="editDialog" :title="`编辑角色 · ${form.code}`" width="480px">
      <el-form :model="form" label-width="86px">
        <el-form-item label="角色编码">
          <el-input v-model="form.code" disabled />
        </el-form-item>
        <el-form-item label="角色名称" required>
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="权限标识">
          <el-input v-model="form.permissions" placeholder="英文逗号分隔，如 appoint:view,card:view" />
        </el-form-item>
        <el-form-item label="角色说明">
          <el-input v-model="form.remark" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveRole">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { menuTree, roleAssignMenus, roleList, roleMenus, roleSave } from '../../api'

const roles = ref([])
const menus = ref([])
const menuCount = reactive({})
const assignDialog = ref(false)
const editDialog = ref(false)
const saving = ref(false)
const current = ref(null)
const treeRef = ref()
const form = reactive({ id: null, code: '', name: '', permissions: '', remark: '' })

function permList(s) {
  if (!s) return []
  // permissions 在库里是 JSON 数组字符串，先去掉 [ ] " 再按逗号拆
  return String(s).replace(/[[\]"]/g, '').split(',').map((x) => x.trim()).filter(Boolean)
}

async function load() {
  const res = await roleList()
  roles.value = res.data || []
  // 逐个角色取已授权菜单数，页面顶部卡片直接展示
  for (const r of roles.value) {
    try {
      const ids = await roleMenus(r.code)
      menuCount[r.code] = (ids.data || []).length
    } catch (e) {
      menuCount[r.code] = 0
    }
  }
}

async function loadMenus() {
  const res = await menuTree()
  menus.value = res.data || []
}

async function openAssign(r) {
  current.value = r
  if (!menus.value.length) await loadMenus()
  assignDialog.value = true
  // 等 tree 渲染完成再回填勾选状态
  setTimeout(async () => {
    try {
      const res = await roleMenus(r.code)
      treeRef.value?.setCheckedKeys(res.data || [], false)
    } catch (e) {
      treeRef.value?.setCheckedKeys([], false)
    }
  }, 60)
}

async function doAssign() {
  const ids = [...treeRef.value.getCheckedKeys(), ...treeRef.value.getHalfCheckedKeys()]
  saving.value = true
  try {
    await roleAssignMenus(current.value.code, ids)
    menuCount[current.value.code] = ids.length
    ElMessage.success('菜单授权已保存，重新登录或刷新后生效')
    assignDialog.value = false
  } finally {
    saving.value = false
  }
}

function openEdit(r) {
  Object.assign(form, { id: r.id, code: r.code, name: r.name, permissions: r.permissions || '', remark: r.remark || '' })
  editDialog.value = true
}

async function saveRole() {
  if (!form.name) {
    ElMessage.warning('角色名称必填')
    return
  }
  saving.value = true
  try {
    await roleSave({ id: form.id, code: form.code, name: form.name, permissions: form.permissions, remark: form.remark })
    ElMessage.success('已保存')
    editDialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  load()
  loadMenus()
})
</script>

<style scoped>
.remark { font-size: 12.5px; color: var(--ink-2); margin: 0 0 10px; min-height: 34px; line-height: 1.6; }
.perm { display: flex; flex-wrap: wrap; gap: 6px; min-height: 24px; }
.ops { display: flex; align-items: center; gap: 8px; margin-top: 14px; padding-top: 12px; border-top: 1px dashed var(--line); }
.tips { margin: 0; padding-left: 18px; font-size: 13px; color: var(--ink-2); line-height: 2; }
.tips b { color: var(--ink); }
.assign-head { display: flex; align-items: center; gap: 10px; margin-bottom: 12px; }
.tree { max-height: 380px; overflow: auto; border: 1px solid var(--line); border-radius: 8px; padding: 8px; }
</style>

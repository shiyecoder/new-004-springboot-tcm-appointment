<template>
  <div>
    <div class="page-head">
      <div>
        <h2>菜单管理</h2>
        <p>侧边导航的来源：目录不填路由，菜单项填路由；停用后角色登录看不到该项</p>
      </div>
      <div class="right">
        <el-button type="primary" @click="openCreate(0)">+ 新增一级目录</el-button>
      </div>
    </div>

    <div class="table-box">
      <el-table :data="tree" v-loading="loading" row-key="id" default-expand-all
                :tree-props="{ children: 'children' }">
        <el-table-column prop="name" label="菜单名称" min-width="180" />
        <el-table-column label="类型" width="90">
          <template #default="{ row }">
            <span class="tag" :class="row.path ? 'tag-green' : 'tag-gray'">{{ row.path ? '菜单' : '目录' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="path" label="路由地址" min-width="150">
          <template #default="{ row }">{{ row.path || '—' }}</template>
        </el-table-column>
        <el-table-column prop="permission" label="权限标识" min-width="150">
          <template #default="{ row }">{{ row.permission || '—' }}</template>
        </el-table-column>
        <el-table-column prop="icon" label="图标" min-width="100">
          <template #default="{ row }">{{ row.icon || '—' }}</template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="70" align="center" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <span class="tag" :class="row.visible === 1 ? 'tag-green' : 'tag-gray'">
              {{ row.visible === 1 ? '显示' : '隐藏' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190" align="right">
          <template #default="{ row }">
            <el-button v-if="!row.path" link type="primary" @click="openCreate(row.id)">加子项</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑菜单' : '新增菜单'" width="540px">
      <el-form :model="form" label-width="86px">
        <el-form-item label="上级菜单">
          <el-select v-model="form.parentId" style="width: 100%">
            <el-option label="顶级目录" :value="0" />
            <el-option v-for="m in flatMenus" :key="m.id" :label="m.name" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="菜单名称" required>
          <el-input v-model="form.name" placeholder="如：预约管理" />
        </el-form-item>
        <el-form-item label="路由地址">
          <el-input v-model="form.path" placeholder="如 /appointments，目录留空" />
        </el-form-item>
        <el-form-item label="权限标识">
          <el-input v-model="form.permission" placeholder="如 appoint:view" />
        </el-form-item>
        <el-form-item label="图标">
          <el-input v-model="form.icon" placeholder="dashboard / item / calendar …" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" :max="999" />
          <span class="muted" style="margin-left: 8px">数字越小越靠前</span>
        </el-form-item>
        <el-form-item label="是否显示">
          <el-radio-group v-model="form.visible">
            <el-radio :value="1">显示</el-radio>
            <el-radio :value="0">隐藏</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { menuRemove, menuSave, menuTree } from '../../api'

const tree = ref([])
const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)
const form = reactive(emptyForm())

function emptyForm() {
  return { id: null, parentId: 0, name: '', path: '', permission: '', icon: '', sort: 99, visible: 1 }
}

// 只允许挂在目录（无路由）下面，避免三级嵌套
const flatMenus = computed(() => (tree.value || []).filter(m => !m.path))

async function load() {
  loading.value = true
  try {
    const res = await menuTree()
    tree.value = res.data || []
  } finally {
    loading.value = false
  }
}

function openCreate(parentId) {
  Object.assign(form, emptyForm(), { parentId: parentId || 0 })
  dialog.value = true
}

function openEdit(row) {
  Object.assign(form, emptyForm(), { ...row, children: undefined })
  form.parentId = row.parentId || 0
  dialog.value = true
}

async function save() {
  if (!form.name) {
    ElMessage.warning('菜单名称必填')
    return
  }
  saving.value = true
  try {
    await menuSave({ id: form.id, parentId: form.parentId, name: form.name, path: form.path || null, permission: form.permission || null, icon: form.icon || null, sort: form.sort, visible: form.visible })
    ElMessage.success('已保存')
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  if (row.children && row.children.length) {
    ElMessage.warning('请先删除子菜单')
    return
  }
  await ElMessageBox.confirm(`确认删除菜单「${row.name}」？`, '提示', { type: 'warning' })
  await menuRemove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

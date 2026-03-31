<template>
  <el-dialog v-model="visible" title="批量导入">
    <input type="file" accept=".xlsx,.xls" @change="handleFile" />
    <el-table :data="preview" border style="margin-top:16px">
      <el-table-column prop="title" label="标题" />
      <el-table-column prop="moduleName" label="模块" />
      <el-table-column prop="priority" label="优先级" />
    </el-table>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="submit" :disabled="!preview.length">导入</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref } from 'vue'
import * as XLSX from 'xlsx'

const props = defineProps({ modelValue: Boolean })
const emit = defineEmits(['update:modelValue', 'submit'])

const preview = ref([])
const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

function handleFile(event) {
  const file = event.target.files?.[0]
  if (!file) return
  const reader = new FileReader()
  reader.onload = (e) => {
    const workbook = XLSX.read(e.target.result, { type: 'array' })
    preview.value = XLSX.utils.sheet_to_json(workbook.Sheets[workbook.SheetNames[0]])
  }
  reader.readAsArrayBuffer(file)
}

function submit() {
  emit('submit', preview.value)
  visible.value = false
}
</script>

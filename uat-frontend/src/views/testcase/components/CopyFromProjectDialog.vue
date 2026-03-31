<template>
  <el-dialog v-model="visible" title="复制到其他项目">
    <el-input v-model="targetProjectId" placeholder="目标项目ID" />
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="submit">复制</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref } from 'vue'

const props = defineProps({ modelValue: Boolean })
const emit = defineEmits(['update:modelValue', 'submit'])

const targetProjectId = ref('')
const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

function submit() {
  emit('submit', Number(targetProjectId.value))
  visible.value = false
}
</script>

<template>
  <el-dialog v-model="visible" title="评审问题">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="结论" prop="decision">
        <el-select v-model="form.decision" style="width:100%">
          <el-option label="BUG" value="BUG" />
          <el-option label="REQUIREMENT_CHANGE" value="REQUIREMENT_CHANGE" />
          <el-option label="REJECTED" value="REJECTED" />
        </el-select>
      </el-form-item>
      <el-form-item v-if="form.decision === 'REJECTED'" label="驳回原因">
        <el-input v-model="form.rejectReason" />
      </el-form-item>
      <el-form-item v-if="form.decision === 'REQUIREMENT_CHANGE'" label="变更文档">
        <el-input v-model="form.reqChangeDoc" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="loading" @click="submit">提交</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { reviewIssue } from '@/api/issue'

const props = defineProps({ modelValue: Boolean, projectId: [String, Number], issueId: [String, Number] })
const emit = defineEmits(['update:modelValue', 'reviewed'])
const formRef = ref()
const loading = ref(false)
const form = reactive({ decision: '', rejectReason: '', reqChangeDoc: '' })
const rules = { decision: [{ required: true, message: '请选择结论' }] }
const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    await reviewIssue(props.projectId, props.issueId, form)
    emit('reviewed')
    visible.value = false
  } finally {
    loading.value = false
  }
}
</script>

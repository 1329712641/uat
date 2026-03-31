<template>
  <el-timeline>
    <el-timeline-item v-for="(item, index) in history" :key="index" :timestamp="item.createdAt">
      <div>{{ item.fromStatus || 'START' }} -> {{ item.toStatus }}</div>
      <div style="color:#666">{{ item.operatorName }} {{ item.remark || '' }}</div>
    </el-timeline-item>
  </el-timeline>
</template>

<script setup>
defineProps({
  history: { type: Array, default: () => [] }
})
</script>

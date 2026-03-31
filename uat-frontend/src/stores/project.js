import { ref } from 'vue'
import { defineStore } from 'pinia'

export const useProjectStore = defineStore('project', () => {
  const currentProjectId = ref('')

  function setCurrentProject(id) {
    currentProjectId.value = id
  }

  return { currentProjectId, setCurrentProject }
})

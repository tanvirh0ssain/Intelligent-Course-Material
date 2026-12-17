import { defineStore } from 'pinia'

let nextId = 1

export const useToastStore = defineStore('toast', {
  state: () => ({
    items: []
  }),
  actions: {
    push(message, type = 'info') {
      const id = nextId++
      this.items.push({ id, message, type })
      window.setTimeout(() => this.remove(id), 4500)
      return id
    },
    success(message) {
      return this.push(message, 'success')
    },
    error(message) {
      return this.push(message, 'error')
    },
    info(message) {
      return this.push(message, 'info')
    },
    remove(id) {
      this.items = this.items.filter((item) => item.id !== id)
    }
  }
})

import { computed, ref, watch } from 'vue'

// Share page bounds across local lists, including deletion of the final row.
export function useListPage(rows, filters = []) {
  const currentPage = ref(1)
  const pageSize = 10
  const pagedRows = computed(() => rows.value.slice((currentPage.value - 1) * pageSize, currentPage.value * pageSize))
  if (filters.length) watch(filters, () => { currentPage.value = 1 })
  watch(() => rows.value.length, total => {
    currentPage.value = Math.min(currentPage.value, Math.max(1, Math.ceil(total / pageSize)))
  })
  return { currentPage, pagedRows }
}

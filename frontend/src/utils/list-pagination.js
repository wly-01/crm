import {ref,watch,onBeforeUnmount} from 'vue'
export function useListPagination(load,filters=[],keyword){
 const page=ref(1),pageSize=ref(15),total=ref(0)
 let timer
 function reset(){if(page.value!==1)page.value=1;else load()}
 watch(page,()=>load())
 watch(pageSize,reset)
 if(filters.length)watch(filters,reset)
 if(keyword)watch(keyword,()=>{clearTimeout(timer);timer=setTimeout(reset,300)})
 onBeforeUnmount(()=>clearTimeout(timer))
 return {page,pageSize,total}
}

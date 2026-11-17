import {defineStore} from 'pinia'
import {ref} from 'vue'
import request from '@/utils/request'
import {getUser} from '@/utils/auth'
import {hasPermission} from '@/utils/permission'

export const useTodoStore=defineStore('todos',()=>{
 const data=ref(null),loading=ref(false),error=ref('')
 let generation=0
 async function refresh(){if(!hasPermission(getUser(),'todo')){clear();loading.value=false;return}const version=++generation;loading.value=true;try{const result=await request.get('/todos',{silent:true});if(version===generation){data.value=result.data;error.value=''}}catch(e){if(version===generation){data.value=null;error.value=e.message||'待办加载失败'}}finally{if(version===generation)loading.value=false}}
 function clear(){generation++;data.value=null;error.value=''}
 return {data,loading,error,refresh,clear}
})

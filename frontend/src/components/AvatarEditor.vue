<template>
  <div>
    <div class="avatar-editor">
      <el-avatar :size="80" :src="modelValue">头像</el-avatar>
      <div>
        <el-button :disabled="disabled" @click="input.click()">选择照片并裁剪</el-button>
        <p>支持 JPG、PNG、WebP，最大 20MB；保存为 256 × 256 像素。</p>
        <p>预览仅保存在当前表单，点击下方“保存”后生效。</p>
      </div>
      <input ref="input" hidden type="file" accept="image/jpeg,image/png,image/webp" @change="select" />
    </div>
    <el-dialog v-model="visible" title="裁剪头像" width="400px" append-to-body @opened="draw" @closed="reset">
      <canvas ref="canvas" width="320" height="320" class="crop" @pointerdown="start" @pointermove="move" @pointerup="dragging=false" @pointercancel="dragging=false" />
      <p>拖动照片调整位置，滑动缩放。</p>
      <el-slider v-model="zoom" :min="1" :max="4" :step="0.01" @input="draw" />
      <template #footer>
        <el-button @click="visible=false">取消</el-button>
        <el-button type="primary" @click="confirm">使用裁剪结果</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
defineProps({ modelValue: String, disabled: Boolean })
const emit=defineEmits(['update:modelValue'])
const input=ref(), canvas=ref(), visible=ref(false), zoom=ref(1)
let photo=null, offsetX=0, offsetY=0, dragging=false, lastX=0, lastY=0

async function select(event) {
  const file=event.target.files[0]
  event.target.value=''
  if (!file) return
  if (!['image/jpeg','image/png','image/webp'].includes(file.type)) return ElMessage.warning('请选择 JPG、PNG 或 WebP 图片')
  if (file.size>20*1024*1024) return ElMessage.warning('照片不能超过20MB')
  const url=URL.createObjectURL(file)
  const image=new Image()
  try {
    image.src=url
    await image.decode()
    photo=image; zoom.value=1; offsetX=0; offsetY=0
    visible.value=true
    await nextTick()
    draw()
  } catch { ElMessage.error('无法读取这张图片，请更换照片') }
  finally { URL.revokeObjectURL(url) }
}
function draw() {
  if (!photo || !canvas.value) return
  const scale=Math.max(320/photo.width,320/photo.height)*zoom.value
  const width=photo.width*scale, height=photo.height*scale
  offsetX=Math.max(-(width-320)/2,Math.min((width-320)/2,offsetX))
  offsetY=Math.max(-(height-320)/2,Math.min((height-320)/2,offsetY))
  const ctx=canvas.value.getContext('2d')
  ctx.clearRect(0,0,320,320)
  ctx.drawImage(photo,(320-width)/2+offsetX,(320-height)/2+offsetY,width,height)
}
function start(event) {
  dragging=true; lastX=event.clientX; lastY=event.clientY
  canvas.value.setPointerCapture(event.pointerId)
}
function move(event) {
  if (!dragging) return
  const ratio=320/canvas.value.getBoundingClientRect().width
  offsetX+=(event.clientX-lastX)*ratio; offsetY+=(event.clientY-lastY)*ratio
  lastX=event.clientX; lastY=event.clientY
  draw()
}
function confirm() {
  const result=document.createElement('canvas')
  result.width=256; result.height=256
  result.getContext('2d').drawImage(canvas.value,0,0,256,256)
  emit('update:modelValue',result.toDataURL('image/png'))
  visible.value=false
}
function reset() { photo=null; dragging=false }
</script>

<style scoped>
.avatar-editor { display:flex; gap:16px; align-items:center; }
p { font-size:12px; color:#909399; line-height:1.8; }
.crop { display:block; width:320px; max-width:100%; margin:auto; touch-action:none; cursor:move; border-radius:4px; }
</style>

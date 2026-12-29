<template>
  <template v-if="url">
    <button type="button" class="chat-attachment" :aria-label="`放大${label}`" @click="preview?.showModal()">
      <img :src="url" :alt="label" />
    </button>
    <dialog ref="preview" class="chat-attachment-preview" :aria-label="label" @click.self="preview?.close()">
      <img :src="url" :alt="label" />
      <form method="dialog">
        <button type="submit" aria-label="关闭图片预览">
          <svg viewBox="0 0 16 16" aria-hidden="true"><path d="m4 4 8 8m0-8-8 8" /></svg>
        </button>
      </form>
    </dialog>
  </template>
  <span v-else class="chat-attachment-status">{{ failed ? '截图加载失败' : '加载截图…' }}</span>
</template>

<script setup>
import { ref, watch } from 'vue'

const props = defineProps({
  attachment: { type: Object, required: true },
  label: { type: String, required: true },
  load: { type: Function, required: true }
})
const url = ref('')
const failed = ref(false)
const preview = ref(null)

watch(() => props.attachment, async (attachment, _previous, onCleanup) => {
  const request = new AbortController()
  let objectUrl
  url.value = ''
  failed.value = false
  onCleanup(() => {
    request.abort()
    if (objectUrl) URL.revokeObjectURL(objectUrl)
  })
  try {
    const image = attachment.file || await props.load(attachment, request.signal)
    if (request.signal.aborted) return
    objectUrl = URL.createObjectURL(image)
    url.value = objectUrl
  } catch {
    if (!request.signal.aborted) failed.value = true
  }
}, { immediate: true })
</script>

<style scoped>
.chat-attachment {
  display: block;
  max-width: 100%;
  border: 1px solid #dedede;
  border-radius: 8px;
  overflow: hidden;
  padding: 0;
  background: transparent;
  cursor: zoom-in;
}
.chat-attachment img {
  display: block;
  width: auto;
  height: auto;
  max-width: min(240px, 100%);
  max-height: 168px;
  object-fit: contain;
}
.chat-attachment-status {
  padding: 8px 0;
  color: #606060;
  font-size: 13px;
}
.chat-attachment-preview {
  padding: 0;
  border: 0;
  border-radius: 10px;
  overflow: hidden;
  background: #fff;
}
.chat-attachment-preview::backdrop { background: #000b; }
.chat-attachment-preview img {
  display: block;
  max-width: min(92vw, 1440px);
  max-height: 88dvh;
}
.chat-attachment-preview button {
  position: absolute;
  top: 8px;
  right: 8px;
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  padding: 0;
  border-radius: 50%;
  background: #262626c9;
  color: #fff;
}
.chat-attachment-preview button svg { width: 15px; height: 15px; }
</style>

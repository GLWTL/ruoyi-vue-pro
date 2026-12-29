<template>
  <main class="page">
    <section v-if="!accessToken" class="login-card">
      <h1><span class="brand-wordmark">myAgent</span> 智能助手</h1>
      <p>使用本系统账号登录；在公共设备上使用后请务必及时退出登录。</p>
      <label>
        租户名称
        <input v-model.trim="loginForm.tenantName" autocomplete="organization" placeholder="例如：芋道源码" />
      </label>
      <label>
        用户名
        <input v-model.trim="loginForm.username" autocomplete="username" />
      </label>
      <label>
        密码
        <input v-model="loginForm.password" type="password" autocomplete="current-password" />
      </label>

      <p v-if="errorMessage" class="error">{{ errorMessage }}</p>
      <button :disabled="loading" @click="login">
        {{ loading ? '登录中…' : '登录' }}
      </button>
    </section>

    <section
      v-else
      class="chat-card"
      :style="{ '--sidebar-default-width': SIDEBAR_DEFAULT_WIDTH + 'px' }"
      @pointerdown.capture="recordLoginActivity"
      @keydown.capture="recordLoginActivity"
      @keydown.esc="closeConversations(true)"
    >
      <header class="chat-header">
        <div class="chat-brand">
          <button
            ref="conversationsToggle"
            type="button"
            class="sidebar-toggle"
            aria-controls="conversation-sidebar"
            :aria-expanded="conversationsOpen"
            :aria-label="conversationsOpen ? '收起会话列表' : '展开会话列表'"
            @click="conversationsOpen = !conversationsOpen"
          >
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <rect x="3" y="5" width="18" height="14" rx="2" />
              <path d="M9 5v14" />
            </svg>
          </button>
          <h1><span class="brand-wordmark">myAgent</span> 智能助手</h1>
        </div>
      </header>

      <div
        class="chat-layout"
        :class="{ 'sidebar-collapsed': sidebarCollapsed, 'sidebar-resizing': sidebarResizing }"
        :style="{ '--sidebar-width': sidebarWidth === null ? undefined : sidebarWidth + 'px' }"
      >
        <div v-if="conversationsOpen" class="sidebar-backdrop" aria-hidden="true" @click="closeConversations(true)" />
        <div
          v-if="!sidebarCollapsed"
          ref="sidebarHandle"
          class="sidebar-resize-handle"
          role="separator"
          tabindex="0"
          aria-label="会话列表宽度"
          aria-controls="conversation-sidebar"
          aria-orientation="vertical"
          aria-valuemin="0"
          :aria-valuemax="SIDEBAR_MAX_WIDTH"
          :aria-valuenow="Math.round(sidebarWidth ?? SIDEBAR_DEFAULT_WIDTH)"
          :aria-valuetext="sidebarWidth === null ? '默认宽度' : Math.round(sidebarWidth) + ' 像素'"
          title="拖动调整宽度，向左拖到边缘可收起"
          @pointerdown="startSidebarResize"
          @pointermove="moveSidebarResize"
          @pointerup="finishSidebarResize"
          @lostpointercapture="cancelSidebarResize"
          @keydown.left.prevent="resizeSidebarByKey(-24)"
          @keydown.right.prevent="resizeSidebarByKey(24)"
          @keydown.home.prevent="collapseSidebar"
        />
        <aside id="conversation-sidebar" ref="sidebarPanel" class="conversations" :class="{ 'is-open': conversationsOpen }" aria-label="会话列表">
          <button class="new-conversation" :disabled="streaming || managing" @click="createConversation">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 5v14M5 12h14" /></svg>
            新建对话
          </button>
          <div class="conversation-list">
            <div v-for="item in conversations" :key="item.id" class="conversation-row">
              <button
                class="conversation-title"
                :aria-current="item.id === conversationId ? 'true' : undefined"
                :disabled="streaming || managing"
                :title="item.title"
                @click="openConversation(item.id)"
              >{{ item.title }}</button>
              <button
                type="button"
                class="conversation-more"
                :aria-label="`${item.title}的会话操作`"
                :aria-expanded="conversationActionsId === item.id"
                :disabled="streaming || managing"
                @click="conversationActionsId = conversationActionsId === item.id ? null : item.id"
              >
                <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 12h.01M12 12h.01M19 12h.01" /></svg>
              </button>
              <div
                class="conversation-actions"
                :class="{ 'is-open': conversationActionsId === item.id }"
                role="group"
                :aria-label="`${item.title}的会话操作`"
              >
                <button :disabled="streaming || managing" @click="renameConversation(item)">重命名</button>
                <button :disabled="streaming || managing" @click="deleteConversation(item)">删除</button>
              </div>
            </div>
          </div>
          <footer class="chat-account">
            <span class="avatar account-avatar"><SpiderAvatar /></span>
            <span class="current-user-name" :title="currentUser">{{ currentUser }}</span>
            <button class="secondary" :disabled="streaming || managing" @click="logout()">退出登录</button>
          </footer>
        </aside>
        <div class="chat-body">
          <button
            v-if="sidebarCollapsed"
            ref="sidebarRestore"
            type="button"
            class="sidebar-toggle sidebar-restore"
            aria-controls="conversation-sidebar"
            aria-expanded="false"
            aria-label="恢复会话列表"
            title="恢复会话列表"
            @click="restoreSidebar"
          >
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <rect x="3" y="5" width="18" height="14" rx="2" />
              <path d="M9 5v14" />
            </svg>
          </button>
          <div ref="messagesContainer" class="messages">
            <div v-if="!messages.length && !managing" class="empty-chat">
              <h2>
                {{ conversationId ? '开始对话' : '新建或选择一个对话' }}
                <svg v-if="conversationId" class="empty-chat-star" viewBox="0 0 12 12" aria-hidden="true">
                  <path d="M6 0 7.8 4.2 12 6 7.8 7.8 6 12 4.2 7.8 0 6 4.2 4.2Z" />
                </svg>
              </h2>
              <p v-if="conversationId">查订单、核对库存，也能从业务手册里找答案</p>
              <button v-else type="button" class="secondary" @click="createConversation">新建对话</button>
            </div>
            <div v-for="(message, index) in messages" :key="index" :class="['chat-row', message.role]">
              <div :class="['avatar', message.role]" :title="message.role === 'user' ? '我' : 'LangChain'">
                <SpiderAvatar v-if="message.role === 'user'" />
                <svg v-else viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M12 4V2.5M9 2.5h6" />
                  <rect x="4.5" y="6" width="15" height="13" rx="3" />
                  <path d="M8 11h.01M16 11h.01M8.5 15h7M2.5 12h2M19.5 12h2" />
                </svg>
              </div>
              <article :class="['message', message.role]">
                <div v-if="message.attachments?.length" class="message-attachments">
                  <ChatAttachment
                    v-for="(attachment, imageIndex) in message.attachments"
                    :key="attachment.turnId ? `${attachment.turnId}-${attachment.position}` : imageIndex"
                    :attachment="attachment"
                    :label="`订单截图 ${imageIndex + 1}`"
                    :load="loadMessageAttachment"
                  />
                </div>
                <div class="markdown" v-html="renderMarkdown(message.content)" />
              </article>
            </div>
          </div>

          <form class="composer" @submit.prevent="sendMessage">
            <div v-if="screenshots.length" class="composer-screenshots" aria-label="待发送的订单截图">
              <div v-for="(image, index) in screenshots" :key="image.url" class="composer-screenshot">
                <img :src="image.url" :alt="`订单截图 ${index + 1}`" />
                <button type="button" :disabled="streaming || managing" :aria-label="`移除截图 ${index + 1}`"
                        @click="removeScreenshot(index)">
                  <svg viewBox="0 0 16 16" aria-hidden="true"><path d="m4 4 8 8m0-8-8 8" /></svg>
                </button>
              </div>
            </div>
            <div class="composer-input">
              <textarea
                v-model="question"
                rows="1"
                aria-label="输入消息"
                :disabled="streaming || managing || !conversationId"
                placeholder="使用 myAgent 让工作提效..."
                @keydown="handleComposerKeydown"
              />
              <input ref="screenshotInput" type="file" accept="image/png,image/jpeg" multiple hidden
                     @change="addScreenshots" />
              <button type="button" class="composer-upload" title="上传订单截图" aria-label="上传订单截图"
                      :disabled="streaming || managing || !conversationId || screenshots.length >= 2"
                      @click="screenshotInput?.click()">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M12 5v14M5 12h14" />
                </svg>
              </button>
              <button class="send-button" :disabled="streaming || managing || !conversationId || (!question.trim() && !screenshots.length)">
                {{ streaming ? '接收中' : '发送' }}
              </button>
            </div>
            <p v-if="errorMessage" class="error" role="alert">{{ errorMessage }}</p>
          </form>
        </div>
      </div>
    </section>
  </main>
</template>

<script setup>
import { nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { fetchEventSource } from '@microsoft/fetch-event-source'
import MarkdownIt from 'markdown-it'
import ChatAttachment from './ChatAttachment.vue'
import SpiderAvatar from './SpiderAvatar.vue'

const API_PREFIX = '/admin-api'
const CONVERSATIONS_PATH = '/ai/langchain/conversation'
const TOKEN_KEY = 'LANGCHAIN_ACCESS_TOKEN'
const TENANT_KEY = 'LANGCHAIN_TENANT_ID'
const LOGIN_ACTIVITY_KEY = 'LANGCHAIN_LOGIN_ACTIVITY'
const LOGIN_IDLE_LIMIT = 10 * 60 * 1000

const accessToken = ref(localStorage.getItem(TOKEN_KEY) || '')
const tenantId = ref(localStorage.getItem(TENANT_KEY) || '')
const currentUser = ref('')
const loading = ref(false)
const streaming = ref(false)
const errorMessage = ref('')
const question = ref('')
const screenshotInput = ref(null)
const screenshots = ref([])
const messages = ref([])
const conversations = ref([])
const conversationId = ref(null)
const managing = ref(false)
const messagesContainer = ref(null)
const conversationsOpen = ref(false)
const conversationsToggle = ref(null)
const conversationActionsId = ref(null)
const sidebarPanel = ref(null)
const sidebarHandle = ref(null)
const sidebarRestore = ref(null)
const sidebarWidth = ref(null)
const sidebarCollapsed = ref(false)
const sidebarResizing = ref(false)
const SIDEBAR_DEFAULT_WIDTH = 248
const SIDEBAR_MIN_WIDTH = 172
const SIDEBAR_COLLAPSE_WIDTH = 168
const SIDEBAR_MAX_WIDTH = 480
let sidebarResize
let loginIdleTimer
const markdown = new MarkdownIt({
  html: false,
  breaks: true,
  linkify: true,
  typographer: true
})
const loginForm = ref({
  tenantName: '芋道源码',
  username: '',
  password: ''
})

function renderMarkdown(content) {
  return markdown.render(content || '')
}

function scrollMessagesToBottom() {
  nextTick(() => {
    const container = messagesContainer.value
    if (container) container.scrollTop = container.scrollHeight
  })
}

async function requestJson(url, options = {}) {
  const response = await fetch(`${API_PREFIX}${url}`, options)
  const result = await response.json()
  if (!response.ok || result.code !== 0) {
    throw new Error(result.msg || '请求失败')
  }
  return result.data
}

async function login() {
  errorMessage.value = ''
  if (!loginForm.value.tenantName || !loginForm.value.username || !loginForm.value.password) {
    errorMessage.value = '请填写租户名称、用户名和密码'
    return
  }
  loading.value = true
  try {
    const id = await requestJson(`/system/tenant/get-id-by-name?name=${encodeURIComponent(loginForm.value.tenantName)}`)
    const username = loginForm.value.username
    const token = await requestJson('/system/auth/login', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'tenant-id': String(id)
      },
      body: JSON.stringify({
        username,
        password: loginForm.value.password,
        captchaVerification: ''
      })
    })
    accessToken.value = token.accessToken
    tenantId.value = String(id)
    currentUser.value = username
    localStorage.setItem(TOKEN_KEY, accessToken.value)
    localStorage.setItem(TENANT_KEY, tenantId.value)
    localStorage.setItem(LOGIN_ACTIVITY_KEY, String(Date.now()))
    checkLoginIdle()
    void loadCurrentUser()
    await manageConversations(async () => {
      await loadConversations()
      await showConversation(conversations.value[0]?.id)
    })
  } catch (error) {
    errorMessage.value = error.message || '登录失败'
  } finally {
    loading.value = false
  }
}

async function loadCurrentUser() {
  const token = accessToken.value
  const profile = await requestJson('/system/user/profile/get', {
    headers: { Authorization: `Bearer ${token}`, 'tenant-id': tenantId.value }
  }).catch(() => null)
  if (accessToken.value !== token || !profile) return
  currentUser.value = profile.username?.trim() || profile.nickname?.trim() || currentUser.value
}

function conversationRequest(path, method = 'GET', body) {
  const headers = { Authorization: `Bearer ${accessToken.value}`, 'tenant-id': tenantId.value }
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  return requestJson(`${CONVERSATIONS_PATH}${path}`, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body)
  })
}

async function loadMessageAttachment(attachment, signal) {
  const query = new URLSearchParams({ turnId: attachment.turnId, position: attachment.position })
  const response = await fetch(`${API_PREFIX}${CONVERSATIONS_PATH}/attachment?${query}`, {
    headers: { Authorization: `Bearer ${accessToken.value}`, 'tenant-id': tenantId.value },
    signal
  })
  if (!response.ok || !response.headers.get('content-type')?.startsWith('image/')) {
    throw new Error('截图加载失败')
  }
  return response.blob()
}

async function manageConversations(action) {
  if (managing.value || streaming.value) return
  managing.value = true
  errorMessage.value = ''
  try {
    await action()
  } catch (error) {
    errorMessage.value = error.message || '会话操作失败'
  } finally {
    managing.value = false
  }
}

async function loadConversations() {
  conversations.value = await conversationRequest('/list')
}

async function showConversation(id) {
  const history = id ? await conversationRequest(`/messages?id=${encodeURIComponent(id)}`) : []
  conversationId.value = id ?? null
  messages.value = history
  question.value = ''
  clearScreenshots()
  scrollMessagesToBottom()
}

function openConversation(id) {
  if (id === conversationId.value) {
    closeConversations(true)
    return
  }
  return manageConversations(async () => {
    await showConversation(id)
    closeConversations(true)
  })
}

function closeConversations(restoreFocus = false) {
  conversationActionsId.value = null
  if (!conversationsOpen.value) return
  conversationsOpen.value = false
  if (restoreFocus) conversationsToggle.value?.focus()
}

function limitSidebarWidth(width) {
  return Math.min(width, SIDEBAR_MAX_WIDTH, Math.floor(sidebarPanel.value.parentElement.clientWidth * .45))
}

function startSidebarResize(event) {
  if (event.button !== 0 || sidebarResize) return
  const handle = event.currentTarget
  handle.focus()
  handle.setPointerCapture(event.pointerId)
  sidebarResize = {
    pointerId: event.pointerId,
    startX: event.clientX,
    startWidth: sidebarPanel.value.getBoundingClientRect().width,
    previousWidth: sidebarWidth.value
  }
  sidebarResizing.value = true
}

function moveSidebarResize(event) {
  if (sidebarResize?.pointerId !== event.pointerId) return
  const width = limitSidebarWidth(sidebarResize.startWidth + event.clientX - sidebarResize.startX)
  if (width <= SIDEBAR_COLLAPSE_WIDTH) {
    sidebarResize = null
    sidebarResizing.value = false
    collapseSidebar()
    return
  }
  sidebarWidth.value = width
}

function finishSidebarResize(event) {
  if (sidebarResize?.pointerId !== event.pointerId) return
  const { previousWidth, startX } = sidebarResize
  moveSidebarResize(event)
  if (!sidebarResize) return
  sidebarResize = null
  sidebarResizing.value = false
  if (startX === event.clientX) {
    sidebarWidth.value = previousWidth
  } else {
    sidebarWidth.value = Math.max(SIDEBAR_MIN_WIDTH, sidebarWidth.value)
  }
}

function cancelSidebarResize(event) {
  if (sidebarResize?.pointerId !== event.pointerId) return
  sidebarWidth.value = sidebarResize.previousWidth
  sidebarResize = null
  sidebarResizing.value = false
}

function resizeSidebarByKey(delta) {
  const width = sidebarPanel.value.getBoundingClientRect().width
  if (delta < 0 && width <= SIDEBAR_MIN_WIDTH) {
    collapseSidebar()
  } else {
    sidebarWidth.value = limitSidebarWidth(Math.max(SIDEBAR_MIN_WIDTH, width + delta))
  }
}

function collapseSidebar() {
  sidebarCollapsed.value = true
  nextTick(() => sidebarRestore.value?.focus())
}

function restoreSidebar() {
  sidebarWidth.value = null
  sidebarCollapsed.value = false
  nextTick(() => sidebarHandle.value?.focus())
}

function createConversation() {
  return manageConversations(async () => {
    const id = await conversationRequest('/create', 'POST')
    await showConversation(id)
    await loadConversations()
    closeConversations(true)
  })
}

function renameConversation(item) {
  conversationActionsId.value = null
  const input = window.prompt('输入新的会话名称', item.title)
  if (input === null) return
  const title = input.trim()
  if (title === item.title) return
  if (!title || title.length > 64) {
    errorMessage.value = '请输入 1 到 64 个字符的会话名称。'
    return
  }
  return manageConversations(async () => {
    await conversationRequest('/rename', 'PUT', { id: item.id, title })
    item.title = title
  })
}

function deleteConversation(item) {
  conversationActionsId.value = null
  if (!window.confirm(`删除「${item.title}」及其聊天记录？`)) return
  return manageConversations(async () => {
    await conversationRequest(`/delete?id=${encodeURIComponent(item.id)}`, 'DELETE')
    conversations.value = conversations.value.filter(conversation => conversation.id !== item.id)
    if (conversationId.value === item.id) {
      await showConversation()
      await showConversation(conversations.value[0]?.id)
    }
  })
}

function checkLoginIdle(recordActivity = false) {
  clearTimeout(loginIdleTimer)
  if (!accessToken.value) return false

  const lastActivity = Number(localStorage.getItem(LOGIN_ACTIVITY_KEY))
  const now = Date.now()
  if (now - lastActivity >= LOGIN_IDLE_LIMIT && !streaming.value && !managing.value) {
    void logout('超过 10 分钟未操作，请重新登录。')
    return false
  }

  if (recordActivity) {
    localStorage.setItem(LOGIN_ACTIVITY_KEY, String(now))
  }
  const remaining = recordActivity ? LOGIN_IDLE_LIMIT : LOGIN_IDLE_LIMIT - (now - lastActivity)
  if (remaining > 0) loginIdleTimer = setTimeout(checkLoginIdle, remaining)
  return true
}

function recordLoginActivity() {
  checkLoginIdle(true)
}

watch([streaming, managing], () => checkLoginIdle())
onUnmounted(() => {
  clearTimeout(loginIdleTimer)
  clearScreenshots()
})

onMounted(() => {
  if (!accessToken.value) return
  // 已登录的旧页面首次更新时还没有活动时间，从本次打开开始计时。
  if (!localStorage.getItem(LOGIN_ACTIVITY_KEY)) {
    localStorage.setItem(LOGIN_ACTIVITY_KEY, String(Date.now()))
  }
  if (!checkLoginIdle()) return
  void loadCurrentUser()
  void manageConversations(async () => {
    await loadConversations()
    await showConversation(conversations.value[0]?.id)
  })
})

function addScreenshots(event) {
  const files = Array.from(event.target.files || [])
  event.target.value = ''
  if (files.length + screenshots.value.length > 2) {
    errorMessage.value = '一次最多发送两张订单截图。'
    return
  }
  if (files.some(file => !['image/png', 'image/jpeg'].includes(file.type) || !file.size || file.size > 2 * 1024 * 1024)) {
    errorMessage.value = '请选择 2 MB 以内的 PNG 或 JPEG 截图。'
    return
  }
  errorMessage.value = ''
  screenshots.value.push(...files.map(file => ({ file, url: URL.createObjectURL(file) })))
}

function removeScreenshot(index) {
  const [image] = screenshots.value.splice(index, 1)
  if (image) URL.revokeObjectURL(image.url)
}

function clearScreenshots() {
  for (const image of screenshots.value) URL.revokeObjectURL(image.url)
  screenshots.value = []
}

async function sendMessage() {
  const text = question.value.trim()
  const attachments = screenshots.value.map(({ file }) => ({ file }))
  const hasImages = attachments.length > 0
  if ((!text && !hasImages) || streaming.value || managing.value || !conversationId.value) return
  const content = text || '查询截图里的订单'
  const headers = {
    accept: 'text/event-stream, application/json',
    Authorization: `Bearer ${accessToken.value}`,
    'tenant-id': tenantId.value
  }
  let body
  if (hasImages) {
    body = new FormData()
    body.append('conversationId', conversationId.value)
    body.append('content', content)
    for (const { file } of attachments) body.append('images', file)
  } else {
    headers['Content-Type'] = 'application/json'
    body = JSON.stringify({ content, conversationId: conversationId.value })
  }

  errorMessage.value = ''
  question.value = ''
  clearScreenshots()
  messages.value.push({ role: 'user', content, attachments })
  messages.value.push({ role: 'assistant', content: '' })
  const displayedAnswer = messages.value.at(-1)
  scrollMessagesToBottom()
  streaming.value = true

  const request = new AbortController()
  let idleTimer
  let timedOut = false
  function resetIdleTimer() {
    clearTimeout(idleTimer)
    idleTimer = setTimeout(() => {
      timedOut = true
      request.abort()
    }, hasImages ? 180_000 : 45_000)
  }

  resetIdleTimer()
  try {
    const endpoint = hasImages ? 'send-image-stream' : 'send-stream'
    await fetchEventSource(`${API_PREFIX}/ai/langchain/chat/${endpoint}`, {
      method: 'POST',
      signal: request.signal,
      openWhenHidden: true,
      headers,
      body,
      async onopen(response) {
        resetIdleTimer()
        const contentType = response.headers.get('content-type') || ''
        if (response.ok && contentType.startsWith('text/event-stream')) return

        const result = contentType.includes('json') ? await response.json().catch(() => null) : null
        const code = result?.code ?? response.status
        if (String(code) === '401') {
          throw new Error('登录已失效，请退出后重新登录。')
        }
        if (hasImages && ['404', '405', '501'].includes(String(code))) {
          throw new Error('Java 后端还未加载截图上传接口，请重启后端服务后重试。')
        }
        const detail = result?.msg ?? result?.message ?? result?.detail
        throw new Error(typeof detail === 'string' && detail
          ? `聊天请求失败（${code}）：${detail}`
          : `聊天请求失败（HTTP ${response.status}），未收到流式回答。`)
      },
      onmessage(event) {
        resetIdleTimer()
        // Python 以 { "type": "delta", "content": "..." } 的 SSE 消息逐段返回。
        // 只有收到 done 的问答才会进入后续请求的历史。
        let chunk
        try {
          chunk = JSON.parse(event.data)
        } catch {
          // 兼容将来 Python 直接返回纯文本的情况。
          displayedAnswer.content += event.data
          scrollMessagesToBottom()
          return
        }
        if (chunk?.type === 'delta' && typeof chunk.content === 'string') {
          displayedAnswer.content += chunk.content
          scrollMessagesToBottom()
        } else if (chunk?.type === 'done') {
          displayedAnswer.completed = true
        } else if (chunk?.type === 'error') {
          throw new Error(chunk.message || 'Python Agent 处理请求失败。')
        }
      },
      onerror(error) {
        throw error
      }
    })
    if (timedOut) {
      throw new Error(hasImages ? '截图查询超时，请稍后重试。' : '45 秒未收到聊天数据，请重试或检查 Python 服务。')
    }
    if (!displayedAnswer.completed) {
      throw new Error('聊天连接提前结束，请重试。')
    }
    await loadConversations()
  } catch (error) {
    errorMessage.value = error.message || 'LangChain 请求失败，请确认 Spring Boot 与 FastAPI 均已启动'
    if (!displayedAnswer.completed) {
      messages.value.splice(-2)
      question.value = text
      screenshots.value = attachments.map(({ file }) => ({ file, url: URL.createObjectURL(file) }))
    }
  } finally {
    clearTimeout(idleTimer)
    streaming.value = false
  }
}

function handleComposerKeydown(event) {
  if (event.key === 'Enter' && !event.shiftKey && !event.isComposing) {
    event.preventDefault()
    sendMessage()
  }
}

async function logout(message = '') {
  const token = accessToken.value
  const tenant = tenantId.value
  clearTimeout(loginIdleTimer)
  if (localStorage.getItem(TOKEN_KEY) === token) {
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(TENANT_KEY)
    localStorage.removeItem(LOGIN_ACTIVITY_KEY)
  }
  accessToken.value = ''
  tenantId.value = ''
  currentUser.value = ''
  conversationId.value = null
  conversations.value = []
  messages.value = []
  question.value = ''
  clearScreenshots()
  errorMessage.value = message
  closeConversations()

  if (token) {
    await fetch(`${API_PREFIX}/system/auth/logout`, {
      method: 'POST',
      headers: { Authorization: `Bearer ${token}`, 'tenant-id': tenant }
    }).catch(() => {})
  }
}
</script>

<style>
:root {
  font-family: Inter, "Microsoft YaHei", system-ui, sans-serif;
  color: #202020;
  background: #fff;
  --panel: #f6f6f6;
  --header-background: #efefef;
  --line: #e7e7e7;
  --button-line: #545454;
  --muted: #606060;
  --pink: #b85376;
  --pink-outline: #a83c65;
  --highlight-background: #f0eeeb;
  --gutter: clamp(16px, 4vw, 40px);
  --reading-width: 880px;
}

*, *::before, *::after { box-sizing: border-box; }
body { margin: 0; }
button, input, textarea { font: inherit; }
button {
  border: 0;
  border-radius: 9px;
  padding: 9px 14px;
  background: #222;
  color: #fff;
  cursor: pointer;
}
button:disabled { cursor: default; opacity: .55; }
button:focus-visible, input:focus-visible, textarea:focus-visible, a:focus-visible {
  outline: 2px solid var(--pink);
  outline-offset: 2px;
}
button svg {
  width: 18px;
  height: 18px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.6;
  stroke-linecap: round;
  stroke-linejoin: round;
}
h1 { margin: 0; font-size: 17px; font-weight: 650; }
.brand-wordmark {
  margin-inline-end: .14em;
  color: var(--pink-outline);
  font-family: "Century Gothic", "Avenir Next", "Bahnschrift", system-ui, sans-serif;
  font-size: 1.5em;
  font-weight: 700;
  letter-spacing: -.07em;
  line-height: 1.15;
  white-space: nowrap;
}

.page { min-height: 100dvh; }
.page:has(.login-card) {
  display: grid;
  place-items: center;
  padding: 24px 16px;
  background: var(--panel);
}
.login-card {
  width: min(100%, 400px);
  padding: clamp(20px, 6vw, 36px);
  border: 1px solid var(--line);
  border-radius: 18px;
  background: #fff;
}
.login-card h1 { font-size: 22px; }
.login-card p { color: var(--muted); font-size: 14px; line-height: 1.6; }
.login-card label { display: grid; gap: 7px; margin: 16px 0; font-size: 14px; }
.login-card input {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #d8d8d8;
  border-radius: 8px;
  background: #fff;
  color: inherit;
  font-size: 16px;
}
.login-card input:is(:autofill, :-webkit-autofill) {
  --autofill-shadow: inset 0 0 0 3em var(--highlight-background);
  box-shadow: var(--autofill-shadow);
  -webkit-text-fill-color: #202020;
}
.login-card > button { width: 100%; margin-top: 6px; }

.chat-card { display: flex; flex-direction: column; height: 100dvh; overflow: hidden; }
.chat-header {
  display: flex;
  align-items: center;
  gap: 12px;
  min-height: 58px;
  padding: 8px var(--gutter);
  border-bottom: 1px solid var(--line);
  background: var(--header-background);
}
.chat-brand { display: flex; align-items: center; gap: 10px; min-width: 0; }
.secondary, .sidebar-toggle, .new-conversation {
  border: 1px solid var(--button-line);
  color: #222;
  background: #fff;
}
.secondary, .sidebar-toggle { white-space: nowrap; }
.secondary, .new-conversation { border-color: #dedede; }
.secondary { font-size: 14px; }
.sidebar-toggle:hover {
  border-color: #222;
  background: #e9e9e9;
}
.secondary:hover:not(:disabled), .new-conversation:hover:not(:disabled) {
  border-color: var(--pink-outline);
  box-shadow: 0 0 0 0.5px var(--pink-outline);
}
.sidebar-toggle, .sidebar-backdrop, .sidebar-resize-handle { display: none; }

.chat-layout {
  position: relative;
  display: grid;
  grid-template-columns: min(var(--sidebar-width, var(--sidebar-default-width)), 45%) minmax(0, 1fr);
  flex: 1;
  min-height: 0;
}
.conversations {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  padding: 14px 10px env(safe-area-inset-bottom, 0px);
  border-right: 1px solid var(--line);
  background: var(--panel);
}
.conversation-list { flex: 1; min-height: 0; overflow: auto; }
.chat-account {
  --account-control-height: 40px;
  display: grid;
  grid-template-columns: var(--account-control-height) minmax(0, 1fr) auto;
  align-items: center;
  gap: 6px;
  margin-inline: -10px;
  padding: 7px 10px;
  border-block: 1px solid var(--line);
  background: var(--header-background);
}
.avatar.account-avatar {
  width: var(--account-control-height);
  height: var(--account-control-height);
  overflow: hidden;
  border-radius: 6px;
  color: #171717;
  background: transparent;
}
.avatar.account-avatar svg { width: 100%; height: 100%; }
.current-user-name { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 13px; }
.chat-account .secondary {
  height: var(--account-control-height);
  line-height: 20px;
}
@media (min-width: 681px) {
  .chat-header { padding-inline: 0; }
  .chat-brand { width: var(--sidebar-default-width); justify-content: center; }
  .chat-layout { --sidebar-motion: 220ms; transition: grid-template-columns var(--sidebar-motion) ease-out; }
  .chat-body { position: relative; }
  .sidebar-restore {
    position: absolute;
    z-index: 1;
    top: 12px;
    left: 12px;
    display: grid;
    place-items: center;
    width: 36px;
    height: 36px;
    padding: 0;
    border-color: #dedede;
  }
  .sidebar-restore:hover { border-color: #b7b7b7; }
  .sidebar-restore:focus-visible, .sidebar-resize-handle:focus-visible { outline-color: #757575; }
  .chat-layout.sidebar-collapsed { grid-template-columns: 0px minmax(0, 1fr); }
  .sidebar-collapsed .conversations {
    visibility: hidden;
    interactivity: inert;
    transition: visibility 0s var(--sidebar-motion);
  }
  .sidebar-collapsed .messages {
    padding-inline: max(56px, calc((100% - var(--reading-width)) / 2));
  }
  .chat-layout.sidebar-resizing { cursor: col-resize; user-select: none; transition: none; }
  .sidebar-resizing .conversations, .sidebar-collapsed .conversations { overflow: clip; }
  .sidebar-resize-handle {
    position: absolute;
    z-index: 2;
    grid-column: 1 / 2;
    inset: 0 -6px 0 auto;
    display: grid;
    justify-items: center;
    width: 12px;
    cursor: col-resize;
    touch-action: none;
  }
  .sidebar-resize-handle::after {
    width: 2px;
    background: transparent;
    content: "";
  }
  .sidebar-resize-handle:hover::after,
  .sidebar-resize-handle:focus-visible::after,
  .sidebar-resizing .sidebar-resize-handle::after { background: #a0a0a0; }
}
@media (min-width: 681px) and (prefers-reduced-motion: reduce) {
  .chat-layout { --sidebar-motion: 0ms; }
}
.new-conversation {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  width: 100%;
  margin-bottom: 14px;
  font-size: 14px;
  white-space: nowrap;
}
.conversation-row { position: relative; margin-bottom: 4px; }
.conversation-title {
  display: block;
  width: 100%;
  padding: 10px 12px;
  overflow: hidden;
  color: #444;
  background: transparent;
  text-overflow: ellipsis;
  white-space: nowrap;
  text-align: left;
  font-size: 14px;
}
.conversation-title:hover:not(:disabled) { background: #ededed; }
.conversation-title[aria-current="true"] {
  box-shadow: inset 2px 0 var(--pink);
  background: #eaeaea;
  color: #202020;
  font-weight: 600;
}
.conversation-more { display: none; }
.conversation-actions {
  position: absolute;
  z-index: 1;
  inset: 50% 4px auto auto;
  display: flex;
  gap: 2px;
  padding: 2px;
  transform: translateY(-50%);
  border: 1px solid var(--line);
  border-radius: 7px;
  background: #fff;
  box-shadow: 0 2px 6px #00000012;
  visibility: hidden;
}
.conversation-row:has(:focus-visible) .conversation-actions,
.conversation-actions.is-open { visibility: visible; }
@media (hover: hover) {
  .conversation-row:hover .conversation-actions { visibility: visible; }
}
.conversation-actions button {
  padding: 5px 6px;
  border-radius: 5px;
  color: #404040;
  background: transparent;
  font-size: 12px;
  white-space: nowrap;
}
.conversation-actions button:hover:not(:disabled) { background: #ededed; }

.chat-body { display: flex; flex-direction: column; min-width: 0; min-height: 0; }
.messages {
  flex: 1;
  min-height: 0;
  padding: 16px max(var(--gutter), calc((100% - var(--reading-width)) / 2));
  overflow-y: auto;
  scrollbar-color: #c9c9c9 transparent;
}
.empty-chat {
  display: grid;
  justify-items: center;
  align-content: center;
  gap: 12px;
  min-height: 100%;
  padding: 16px 0;
  text-align: center;
}
.empty-chat h2 { position: relative; margin: 0; font-size: clamp(21px, 4vw, 30px); font-weight: 500; }
.empty-chat-star {
  position: absolute;
  inset-block-start: -2px;
  inset-inline-end: -13px;
  width: 13px;
  height: 13px;
  fill: var(--pink-outline);
}
.empty-chat p { margin: 0; color: var(--muted); font-size: 14px; }
.chat-row { display: flex; align-items: flex-start; gap: 12px; margin: 16px 0 24px; }
.chat-row.user {
  --user-bubble: #f0f0f0;
  flex-direction: row-reverse;
}
.avatar {
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  flex: 0 0 32px;
  border-radius: 10px;
  color: #fff;
  background: #262626;
}
.avatar svg {
  width: 18px;
  height: 18px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.6;
  stroke-linecap: round;
  stroke-linejoin: round;
}
.avatar.user {
  overflow: hidden;
  border-radius: 6px;
  color: #171717;
  background: var(--user-bubble);
}
.avatar.user svg { width: 100%; height: 100%; }
.message { min-width: 0; max-width: 100%; padding: 3px 0; }
.message.user { max-width: 85%; padding: 9px 14px; border-radius: 14px; background: var(--user-bubble); }
.message-attachments { display: flex; flex-wrap: wrap; gap: 6px; margin-bottom: 6px; }
.message.assistant:has(.markdown:empty)::before {
  display: inline-block;
  width: 18px;
  height: 6px;
  border-radius: 999px;
  background: #b8b8b8;
  content: "";
}
.markdown { overflow-wrap: anywhere; line-height: 1.7; }
.markdown > :first-child { margin-top: 0; }
.markdown > :last-child { margin-bottom: 0; }
.markdown p, .markdown ul, .markdown ol { margin: 8px 0; }
.markdown ul, .markdown ol { padding-inline-start: 1.4em; }
.markdown h1, .markdown h2, .markdown h3 { margin: 12px 0 8px; font-size: 1.1em; }
.markdown code { padding: 2px 5px; border-radius: 4px; background: #ededed; font-family: Consolas, monospace; }
.markdown pre { overflow-x: auto; padding: 12px; border: 1px solid var(--line); border-radius: 8px; background: #f6f6f6; }
.markdown pre code { padding: 0; background: transparent; }
.markdown img { max-width: 100%; height: auto; }
.markdown table { display: block; max-width: 100%; overflow-x: auto; margin: 10px 0; border-collapse: collapse; font-size: 14px; }
.markdown th, .markdown td { padding: 7px 10px; border: 1px solid var(--line); text-align: left; white-space: nowrap; }
.markdown th { background: #f4f4f4; }
.markdown a { color: inherit; text-underline-offset: 3px; }

.composer {
  width: min(calc(100% - 2 * var(--gutter)), var(--reading-width));
  margin: 0 auto;
  padding: 8px 0 max(16px, env(safe-area-inset-bottom));
}
.composer-input {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  grid-template-rows: minmax(0, 1fr) 36px;
  align-items: center;
  height: 88px;
  gap: 1px 8px;
  padding: 6px 9px;
  border: 1px solid #d8d8d8;
  border-radius: 16px;
  background: #fff;
}
.login-card input:focus,
.composer-input:focus-within {
  border-color: var(--pink-outline);
  outline: none;
  box-shadow: 0 0 0 0.5px var(--pink-outline), var(--autofill-shadow, 0 0 0 transparent);
}
.composer-upload {
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  padding: 0;
  border-radius: 50%;
  color: #414141;
  background: transparent;
}
.composer-upload:hover:not(:disabled) { background: #f2f2f2; }
.composer-screenshots { display: flex; gap: 8px; margin-bottom: 8px; }
.composer-screenshot {
  position: relative;
  width: 76px;
  height: 56px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: var(--panel);
}
.composer-screenshot img { display: block; width: 100%; height: 100%; object-fit: contain; }
.composer-screenshot button {
  position: absolute;
  top: 3px;
  right: 3px;
  display: grid;
  place-items: center;
  width: 22px;
  height: 22px;
  padding: 0;
  border-radius: 50%;
  background: #262626c9;
}
.composer-screenshot button svg { width: 13px; height: 13px; }
@media (hover: hover) {
  .composer-screenshot button { opacity: 0; pointer-events: none; }
  .composer-screenshot:hover button, .composer-screenshot button:focus-visible {
    opacity: 1;
    pointer-events: auto;
  }
}
.composer textarea {
  grid-column: 1 / -1;
  height: 100%;
  min-width: 0;
  min-height: 0;
  padding: 2px 6px 1px;
  overflow-y: auto;
  border: 0;
  outline: none;
  resize: none;
  background: transparent;
  color: inherit;
  font-size: 16px;
  line-height: 1.4;
}
.composer textarea:focus-visible { outline: none; }
.composer textarea::placeholder {
  color: #525252;
  font-size: 13px;
  opacity: .64;
}
.send-button { min-width: 64px; height: 36px; white-space: nowrap; font-size: 14px; }
.send-button:hover:not(:disabled) { background: #414141; }
.send-button:disabled { background: #ededed; color: #595959; opacity: 1; }
.error, .login-card .error { color: #93415e; font-size: 14px; overflow-wrap: anywhere; }
.composer .error { max-height: 15dvh; overflow: auto; margin: 6px 0 0; }

@media (max-width: 680px) {
  .chat-header { min-height: 52px; }
  .sidebar-toggle { display: grid; place-items: center; width: 40px; height: 40px; padding: 0; }
  .sidebar-toggle.sidebar-restore { display: none; }
  .chat-layout { grid-template-columns: minmax(0, 1fr); }
  .sidebar-backdrop { position: absolute; z-index: 2; inset: 0; display: block; background: #0005; }
  .conversations {
    position: absolute;
    z-index: 3;
    inset: 0 auto 0 0;
    display: none;
    width: min(82%, 280px);
  }
  .conversations.is-open { display: flex; }
  .conversations.is-open + .chat-body { interactivity: inert; pointer-events: none; }
  .chat-row { gap: 8px; }
  .avatar { width: 26px; height: 26px; flex-basis: 26px; border-radius: 8px; }
  .avatar svg { width: 16px; height: 16px; }
  .message.user { max-width: calc(100% - 44px); }
}

@media (hover: none) {
  .conversation-title { padding-right: 45px; }
  .conversation-more {
    position: absolute;
    inset: 0 0 0 auto;
    display: grid;
    place-items: center;
    width: 42px;
    padding: 0;
    color: #555;
    background: transparent;
  }
  .conversation-more svg { stroke-width: 2.5; }
  .conversation-actions { right: 42px; }
}
</style>

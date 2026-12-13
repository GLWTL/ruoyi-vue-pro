<template>
  <main class="page">
    <section v-if="!accessToken" class="card login-card">
      <h1>LangChain 验证台</h1>
      <p>使用本系统账号登录；Token 和租户编号仅保存在当前浏览器。</p>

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

    <section v-else class="card chat-card">
      <header class="chat-header">
        <div>
          <h1>myAgent 验证平台</h1>
        </div>
        <button class="secondary" @click="logout">退出登录</button>
      </header>

      <div ref="messagesContainer" class="messages">
        <div v-for="(message, index) in messages" :key="index" :class="['chat-row', message.role]">
          <div :class="['avatar', message.role]" :title="message.role === 'user' ? '我' : 'LangChain'">
            <svg v-if="message.role === 'user'" viewBox="0 0 24 24" aria-hidden="true">
              <circle cx="12" cy="8" r="3.2" />
              <path d="M5.5 19c.8-3.2 3.2-5 6.5-5s5.7 1.8 6.5 5" />
            </svg>
            <svg v-else viewBox="0 0 24 24" aria-hidden="true">
              <path d="M12 4V2.5M9 2.5h6" />
              <rect x="4.5" y="6" width="15" height="13" rx="3" />
              <path d="M8 11h.01M16 11h.01M8.5 15h7M2.5 12h2M19.5 12h2" />
            </svg>
          </div>
          <article :class="['message', message.role]">
            <div class="markdown" v-html="renderMarkdown(message.content)" />
          </article>
        </div>
      </div>

      <form @submit.prevent="sendMessage">
        <div class="composer">
          <textarea
            v-model="question"
            :disabled="streaming"
            placeholder="例如：DEMO-SO-002 还有多少件待出库？（Enter 发送，Shift+Enter 换行）"
            @keydown="handleComposerKeydown"
          />
          <p v-if="errorMessage" class="error">{{ errorMessage }}</p>
        </div>
        <button class="send-button" :disabled="streaming || !question.trim()">
          {{ streaming ? '接收中' : '发送' }}
        </button>
      </form>
    </section>
  </main>
</template>

<script setup>
import { nextTick, ref } from 'vue'
import { fetchEventSource } from '@microsoft/fetch-event-source'
import MarkdownIt from 'markdown-it'

const API_PREFIX = '/admin-api'
const TOKEN_KEY = 'LANGCHAIN_ACCESS_TOKEN'
const TENANT_KEY = 'LANGCHAIN_TENANT_ID'

const accessToken = ref(localStorage.getItem(TOKEN_KEY) || '')
const tenantId = ref(localStorage.getItem(TENANT_KEY) || '')
const loading = ref(false)
const streaming = ref(false)
const errorMessage = ref('')
const question = ref('')
const messages = ref([])
const messagesContainer = ref(null)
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
    const token = await requestJson('/system/auth/login', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'tenant-id': String(id)
      },
      body: JSON.stringify({
        username: loginForm.value.username,
        password: loginForm.value.password,
        captchaVerification: ''
      })
    })
    accessToken.value = token.accessToken
    tenantId.value = String(id)
    localStorage.setItem(TOKEN_KEY, accessToken.value)
    localStorage.setItem(TENANT_KEY, tenantId.value)
  } catch (error) {
    errorMessage.value = error.message || '登录失败'
  } finally {
    loading.value = false
  }
}

async function sendMessage() {
  const content = question.value.trim()
  if (!content || streaming.value) return

  const history = messages.value
    .flatMap((message, index) => message.role === 'assistant' && message.completed
      ? [messages.value[index - 1], message]
      : [])
    .slice(-6)
    .map(({ role, content }) => ({ role, content }))

  errorMessage.value = ''
  question.value = ''
  messages.value.push({ role: 'user', content })
  const answer = { role: 'assistant', content: '' }
  messages.value.push(answer)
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
    }, 45_000)
  }

  resetIdleTimer()
  try {
    await fetchEventSource(`${API_PREFIX}/ai/langchain/chat/send-stream`, {
      method: 'POST',
      signal: request.signal,
      openWhenHidden: true,
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${accessToken.value}`,
        'tenant-id': tenantId.value
      },
      body: JSON.stringify({ content, conversationId: null, history }),
      async onopen(response) {
        resetIdleTimer()
        const contentType = response.headers.get('content-type') || ''
        if (response.ok && contentType.startsWith('text/event-stream')) return

        const result = contentType.includes('json') ? await response.json().catch(() => null) : null
        const code = result?.code ?? response.status
        if (String(code) === '401') {
          throw new Error('登录已失效，请退出后重新登录。')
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
          answer.content += event.data
          scrollMessagesToBottom()
          return
        }
        if (chunk?.type === 'delta' && typeof chunk.content === 'string') {
          answer.content += chunk.content
          scrollMessagesToBottom()
        } else if (chunk?.type === 'done') {
          answer.completed = Boolean(answer.content.trim())
        } else if (chunk?.type === 'error') {
          throw new Error(chunk.message || 'Python Agent 处理请求失败。')
        }
      },
      onerror(error) {
        throw error
      }
    })
    if (timedOut) {
      errorMessage.value = '45 秒未收到聊天数据，请重试或检查 Python 服务。'
    }
  } catch (error) {
    errorMessage.value = error.message || 'LangChain 请求失败，请确认 Spring Boot 与 FastAPI 均已启动'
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

async function logout() {
  try {
    if (accessToken.value) {
      await fetch(`${API_PREFIX}/system/auth/logout`, {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${accessToken.value}`,
          'tenant-id': tenantId.value
        }
      })
    }
  } finally {
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(TENANT_KEY)
    accessToken.value = ''
    tenantId.value = ''
    messages.value = []
    errorMessage.value = ''
  }
}
</script>

<style>
:root { font-family: Inter, "Microsoft YaHei", sans-serif; color: #f4f7ff; background: #0d1627; }
* { box-sizing: border-box; }
body { min-width: 320px; margin: 0; background: #0d1627; }
.page { min-height: 100dvh; display: grid; place-items: center; padding: 18px; background: radial-gradient(circle at 50% -30%, #263d67 0, #101b2e 42%, #0d1627 78%); }
.card { width: min(1024px, 100%); padding: 26px; background: #17243a; border: 1px solid #2b4269; border-radius: 20px; box-shadow: 0 20px 70px #02081775; }
.login-card { width: min(420px, 100%); }
.login-card > button { display: block; margin-left: auto; }
.chat-card { height: min(820px, calc(100dvh - 36px)); display: flex; flex-direction: column; padding: 0; overflow: hidden; }
h1 { margin: 0 0 6px; color: #f6f8ff; font-size: 27px; letter-spacing: -.5px; }
p { color: #acc1e5; margin: 4px 0; }
label { display: grid; gap: 8px; margin: 16px 0; color: #c6d5ef; font-size: 14px; }
input, textarea { width: 100%; border: 1px solid #3d557b; border-radius: 10px; padding: 11px 12px; color: #eef4ff; background: #101b2d; font: inherit; outline: none; }
input:focus, textarea:focus { border-color: #76a2ff; box-shadow: 0 0 0 3px #4a7fe333; }
textarea { display: block; min-height: 100px; padding: 14px; resize: vertical; }
textarea::placeholder { color: #7186aa; }
button { border: 0; border-radius: 10px; padding: 11px 20px; background: #4a7fe3; color: #fff; cursor: pointer; font: inherit; transition: background .2s, transform .2s; }
button:hover:not(:disabled) { background: #5b90f0; transform: translateY(-1px); }
button:disabled { opacity: .55; cursor: not-allowed; }
.secondary { padding: 9px 13px; color: #cbd8ee; background: #2a3e5e; white-space: nowrap; }
.chat-header { display: flex; justify-content: space-between; gap: 24px; align-items: center; padding: 26px 28px 22px; border-bottom: 1px solid #2a3e5e; }
.messages { flex: 1; min-height: 0; overflow-y: auto; padding: 18px 28px; background: #121e32; }
.messages::-webkit-scrollbar { width: 9px; }
.messages::-webkit-scrollbar-thumb { border: 2px solid #121e32; border-radius: 8px; background: #526783; }
.chat-row { display: flex; align-items: flex-start; gap: 11px; margin: 16px 0; }
.chat-row.user { flex-direction: row-reverse; }
.avatar { display: grid; width: 38px; height: 38px; flex: 0 0 38px; place-items: center; border: 1px solid #6a82ad; border-radius: 12px; box-shadow: 0 3px 9px #02081742; }
.avatar svg { width: 23px; height: 23px; fill: none; stroke: currentColor; stroke-width: 1.8; stroke-linecap: round; stroke-linejoin: round; }
.avatar.user { color: #e9f1ff; background: linear-gradient(145deg, #427ded, #2856b6); }
.avatar.assistant { color: #e9f1ff; background: linear-gradient(145deg, #516b94, #304563); }
.message { max-width: calc(85% - 48px); padding: 12px 17px; border-radius: 8px 18px 18px 18px; color: #eff5ff; background: #293f60; box-shadow: 0 4px 10px #050b1633; }
.message.user { border-radius: 18px 8px 18px 18px; background: #3567d4; }
.markdown { margin-top: 0; overflow-wrap: anywhere; line-height: 1.7; }
.markdown > :first-child { margin-top: 0; }
.markdown > :last-child { margin-bottom: 0; }
.markdown p { color: inherit; margin: 8px 0; }
.markdown h1, .markdown h2, .markdown h3 { margin: 12px 0 8px; font-size: 1.1em; }
.markdown ul, .markdown ol { margin: 8px 0; padding-left: 22px; }
.markdown li + li { margin-top: 4px; }
.markdown code { padding: 2px 5px; border-radius: 4px; background: #192b46; color: #c8dcff; font-family: Consolas, monospace; }
.message.user .markdown code { background: #2954ac; color: #f2f6ff; }
.markdown pre { overflow-x: auto; padding: 10px; border-radius: 6px; background: #0d1727; color: #e5edf9; }
.markdown pre code { padding: 0; background: transparent; color: inherit; }
.markdown table { width: 100%; margin: 10px 0; border-collapse: collapse; font-size: 14px; }
.markdown th, .markdown td { padding: 7px; border: 1px solid #506889; text-align: left; }
.markdown th { background: #203651; }
.markdown a { color: #91b5ff; }
form { display: flex; align-items: flex-end; gap: 12px; padding: 18px 20px 20px; background: #17243a; }
.error { color: #ff9b9b; font-size: 14px; }
.composer { flex: 1; min-width: 0; }
.composer .error { margin: 6px 0 0; }
.send-button { min-width: 86px; margin-bottom: 0; background: #4b7ee6; }
@media (max-width: 760px) { .page { padding: 0; } .card, .chat-card { height: 100dvh; border-radius: 0; } .chat-header { align-items: flex-start; flex-direction: column; padding: 20px; } .messages { padding: 16px; } form { gap: 8px; padding: 14px 16px; } .send-button { min-width: 80px; padding-right: 14px; padding-left: 14px; } }
</style>

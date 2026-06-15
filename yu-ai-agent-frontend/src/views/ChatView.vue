<template>
  <main class="chat-page" :class="`${appType}-theme`">
    <header class="chat-header">
      <RouterLink class="icon-button" to="/" aria-label="返回主页" title="返回主页">
        <ChevronLeft />
      </RouterLink>

      <div class="chat-title">
        <div class="title-row">
          <span class="app-mark" :class="config.markClass">
            <component :is="config.icon" />
          </span>
          <div class="title-copy">
            <h1>{{ config.title }}</h1>
            <p>{{ sessionLabel }}：{{ chatId }}</p>
          </div>
        </div>
      </div>

      <div class="header-actions">
        <span class="status-pill" :class="{ active: isStreaming }">
          <span class="status-dot"></span>
          {{ isStreaming ? '运行中' : '就绪' }}
        </span>
        <button class="icon-button" type="button" aria-label="新建会话" title="新建会话" @click="createNewSession">
          <Plus />
        </button>
      </div>
    </header>

    <div class="chat-workspace">
      <aside class="session-sidebar" aria-label="会话列表">
        <div class="session-sidebar-header">
          <span>会话</span>
          <button class="mini-button" type="button" @click="createNewSession">
            <Plus />
            新建
          </button>
        </div>

        <div class="session-list">
          <button
            v-for="session in sessions"
            :key="session.id"
            class="session-item"
            :class="{ active: session.id === activeSessionId }"
            type="button"
            @click="switchSession(session.id)"
          >
            <span class="session-name">{{ session.title }}</span>
            <span class="session-meta">{{ formatSessionTime(session.updatedAt) }}</span>
            <button
              class="session-delete"
              type="button"
              aria-label="删除会话"
              title="删除会话"
              @click.stop="deleteSession(session.id)"
            >
              <Trash2 />
            </button>
          </button>
        </div>
      </aside>

      <section ref="messagesPanel" class="messages-panel" aria-live="polite">
        <div v-for="item in messages" :key="item.id" class="message-row" :class="item.role">
          <div class="avatar" aria-hidden="true">
            <User v-if="item.role === 'user'" />
            <component :is="config.icon" v-else />
          </div>

          <article class="message-bubble" :class="[`${item.role}-bubble`, item.agentEvent && `agent-event-${item.agentEvent.type}`]">
            <div v-if="item.agentEvent" class="agent-event">
              <div class="agent-event-header">
                <span class="agent-event-icon">
                  <component :is="getEventIcon(item.agentEvent.type)" />
                </span>
                <span class="agent-event-title">{{ formatEventTitle(item.agentEvent) }}</span>
              </div>
              <p v-if="item.agentEvent.content" class="agent-event-content">{{ item.agentEvent.content }}</p>
              <div v-if="extractImageUrls(item.agentEvent.content).length" class="image-result-grid">
                <a
                  v-for="url in extractImageUrls(item.agentEvent.content)"
                  :key="url"
                  class="image-result"
                  :href="url"
                  target="_blank"
                  rel="noreferrer"
                >
                  <img :src="url" alt="搜索到的图片" loading="lazy" />
                </a>
              </div>
            </div>

            <template v-else>
              <p>
                {{ item.content }}<span v-if="isTypingMessage(item)" class="typing-caret" aria-hidden="true"></span>
              </p>
              <div v-if="extractImageUrls(item.content).length" class="image-result-grid">
                <a
                  v-for="url in extractImageUrls(item.content)"
                  :key="url"
                  class="image-result"
                  :href="url"
                  target="_blank"
                  rel="noreferrer"
                >
                  <img :src="url" alt="搜索到的图片" loading="lazy" />
                </a>
              </div>
            </template>
          </article>
        </div>

        <div v-if="messages.length === 0" class="empty-state">
          <component :is="config.icon" />
          <h2>{{ config.emptyTitle }}</h2>
          <p>{{ config.emptyText }}</p>
        </div>
      </section>
    </div>

    <form class="composer" @submit.prevent="sendMessage">
      <textarea
        v-model.trim="inputValue"
        rows="1"
        :placeholder="config.placeholder"
        :disabled="isStreaming"
        @keydown.enter.exact.prevent="sendMessage"
      />
      <button
        v-if="isStreaming"
        class="stop-button"
        type="button"
        aria-label="停止"
        title="停止"
        @click="stopStreaming"
      >
        <Square />
      </button>
      <button v-else class="send-button" type="submit" :disabled="!inputValue" aria-label="发送" title="发送">
        <SendHorizontal />
      </button>
    </form>
  </main>
</template>

<script setup>
import { computed, markRaw, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import {
  AlertTriangle,
  Bot,
  Brain,
  CheckCircle2,
  ChevronLeft,
  CircleDot,
  Heart,
  Plus,
  SendHorizontal,
  Square,
  Trash2,
  User,
  Wrench
} from '@lucide/vue'
import { clearManusSession, openChatStream } from '../services/sse'

const props = defineProps({
  appType: {
    type: String,
    required: true
  }
})

const appType = computed(() => props.appType)

const appConfigs = {
  love: {
    title: 'AI 恋爱大师',
    icon: markRaw(Heart),
    markClass: 'love',
    placeholder: '输入你的情感问题...',
    emptyTitle: '新的恋爱咨询已准备好',
    emptyText: '可以描述关系、沟通或情绪问题。',
    sessionLabel: '聊天 ID'
  },
  manus: {
    title: 'AI 超级智能体',
    icon: markRaw(Bot),
    markClass: 'manus',
    placeholder: '输入你希望智能体完成的任务...',
    emptyTitle: '新的智能体任务已准备好',
    emptyText: '可以直接说明目标、约束和已有信息。',
    sessionLabel: '会话 ID'
  }
}

const eventIcons = {
  step_start: markRaw(CircleDot),
  thinking: markRaw(Brain),
  tool_call: markRaw(Wrench),
  tool_result: markRaw(CheckCircle2),
  final_answer: markRaw(CheckCircle2),
  error: markRaw(AlertTriangle)
}

const config = computed(() => appConfigs[props.appType])
const sessionLabel = computed(() => config.value.sessionLabel)
const sessions = ref([])
const activeSessionId = ref('')
const currentSession = computed(() => sessions.value.find((session) => session.id === activeSessionId.value))
const chatId = computed(() => activeSessionId.value)
const messages = computed(() => currentSession.value?.messages ?? [])
const inputValue = ref('')
const isStreaming = ref(false)
const messagesPanel = ref(null)
let closeStream = null
const activeAssistantMessageId = ref('')

watch(
  () => props.appType,
  (nextAppType) => {
    closeActiveStream()
    loadSessions(nextAppType)
    inputValue.value = ''
    isStreaming.value = false
    activeAssistantMessageId.value = ''
  },
  { immediate: true }
)

onBeforeUnmount(() => {
  closeActiveStream()
})

function createChatId(type) {
  const randomPart = Math.random().toString(36).slice(2, 10)
  return `${type}-${Date.now()}-${randomPart}`
}

function getStorageKey(type = props.appType) {
  return `yu-ai-agent:sessions:${type}`
}

function loadSessions(type = props.appType) {
  const storedSessions = readStoredSessions(type)
  sessions.value = storedSessions.length > 0 ? storedSessions : [createSession(type)]
  activeSessionId.value = sessions.value[0].id
  persistSessions(type)
}

function readStoredSessions(type) {
  try {
    const raw = localStorage.getItem(getStorageKey(type))
    const parsed = raw ? JSON.parse(raw) : []
    return Array.isArray(parsed) ? parsed : []
  } catch {
    return []
  }
}

function createSession(type = props.appType) {
  const now = Date.now()
  return {
    id: createChatId(type),
    title: '新会话',
    messages: [],
    createdAt: now,
    updatedAt: now
  }
}

function persistSessions(type = props.appType) {
  localStorage.setItem(getStorageKey(type), JSON.stringify(sessions.value))
}

function touchCurrentSession() {
  if (!currentSession.value) {
    return
  }
  currentSession.value.updatedAt = Date.now()
  persistSessions()
}

function createNewSession() {
  closeActiveStream()
  const nextSession = createSession(props.appType)
  sessions.value.unshift(nextSession)
  activeSessionId.value = nextSession.id
  inputValue.value = ''
  isStreaming.value = false
  activeAssistantMessageId.value = ''
  persistSessions()
}

function switchSession(sessionId) {
  if (sessionId === activeSessionId.value) {
    return
  }
  closeActiveStream()
  activeSessionId.value = sessionId
  inputValue.value = ''
  isStreaming.value = false
  activeAssistantMessageId.value = ''
  scrollToBottom()
}

function deleteSession(sessionId) {
  closeActiveStream()
  if (props.appType === 'manus') {
    clearManusSession(sessionId).catch(() => {})
  }

  sessions.value = sessions.value.filter((session) => session.id !== sessionId)
  if (sessions.value.length === 0) {
    sessions.value.push(createSession(props.appType))
  }
  if (activeSessionId.value === sessionId) {
    activeSessionId.value = sessions.value[0].id
  }
  persistSessions()
}

function sendMessage() {
  if (!inputValue.value || isStreaming.value || !currentSession.value) {
    return
  }

  const content = inputValue.value
  inputValue.value = ''
  pushMessage(createMessage('user', content))
  updateCurrentSessionTitle(content)

  const aiMessageIndex = props.appType === 'love' ? createAssistantPlaceholder() : -1
  isStreaming.value = true
  scrollToBottom()

  closeStream = openChatStream({
    appType: props.appType,
    message: content,
    chatId: chatId.value,
    onMessage: (chunk, eventName) => {
      handleAssistantChunk(aiMessageIndex, chunk, eventName)
      scrollToBottom()
    },
    onError: () => {
      handleStreamError(aiMessageIndex)
      isStreaming.value = false
      activeAssistantMessageId.value = ''
      closeStream = null
    },
    onDone: () => {
      isStreaming.value = false
      activeAssistantMessageId.value = ''
      closeStream = null
      touchCurrentSession()
    },
    onOpen: () => {
      scrollToBottom()
    }
  })
}

function updateCurrentSessionTitle(content) {
  if (!currentSession.value || currentSession.value.title !== '新会话') {
    return
  }
  currentSession.value.title = content.length > 18 ? `${content.slice(0, 18)}...` : content
  persistSessions()
}

function createMessage(role, content, agentEvent = null) {
  return {
    id: `${role}-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`,
    role,
    content,
    agentEvent
  }
}

function pushMessage(message) {
  if (!currentSession.value) {
    return
  }
  currentSession.value.messages.push(message)
  touchCurrentSession()
}

function createAssistantPlaceholder() {
  const aiMessage = createMessage('assistant', '')
  pushMessage(aiMessage)
  activeAssistantMessageId.value = aiMessage.id
  return messages.value.length - 1
}

function handleAssistantChunk(aiMessageIndex, chunk, eventName) {
  if (props.appType === 'manus') {
    addAgentEventMessage(chunk, eventName)
    return
  }

  appendAssistantMessage(aiMessageIndex, chunk)
}

function addAgentEventMessage(chunk, eventName) {
  const event = parseAgentEvent(chunk, eventName)
  if (!event.content && event.type !== 'step_start') {
    return
  }

  const message = createMessage('assistant', '', event)
  pushMessage(message)
  activeAssistantMessageId.value = message.id
}

function parseAgentEvent(chunk, eventName) {
  const content = chunk.trim()
  if (!content) {
    return {
      type: eventName || 'message',
      step: null,
      title: '执行消息',
      content: ''
    }
  }

  try {
    const parsed = JSON.parse(content)
    return {
      type: parsed.type || eventName || 'message',
      step: parsed.step ?? null,
      title: parsed.title || getDefaultEventTitle(parsed.type || eventName),
      content: parsed.content || ''
    }
  } catch {
    return {
      type: eventName || 'message',
      step: null,
      title: getDefaultEventTitle(eventName),
      content
    }
  }
}

function getDefaultEventTitle(type) {
  const titles = {
    step_start: '开始执行',
    thinking: '思考过程',
    tool_call: '工具调用',
    tool_result: '工具结果',
    final_answer: '最终回答',
    error: '执行错误',
    message: '执行消息'
  }

  return titles[type] || '执行消息'
}

function formatEventTitle(event) {
  const prefix = event.step ? `Step ${event.step}` : 'Agent'
  return `${prefix} / ${event.title || getDefaultEventTitle(event.type)}`
}

function getEventIcon(type) {
  return eventIcons[type] || eventIcons.step_start
}

function extractImageUrls(text = '') {
  const normalizedText = String(text)
    .replaceAll('\\/', '/')
    .replaceAll('&amp;', '&')
  const imageUrlPattern = /https?:\/\/[^\s"',<>\\]+?\.(?:png|jpe?g|webp|gif)(?:\?[^\s"',<>\\]*)?/gi
  const urls = normalizedText.match(imageUrlPattern) || []

  return [...new Set(urls.map((url) => url.replace(/[),.;，。]+$/, '')))]
}

function handleStreamError(aiMessageIndex) {
  if (props.appType === 'manus') {
    addAgentEventMessage(
      JSON.stringify({
        type: 'error',
        title: '连接中断',
        content: '连接中断，请稍后重试。'
      }),
      'error'
    )
    return
  }

  if (!messages.value[aiMessageIndex]?.content) {
    appendAssistantMessage(aiMessageIndex, '连接中断，请稍后重试。')
  }
}

function stopStreaming() {
  closeActiveStream()
  isStreaming.value = false
  activeAssistantMessageId.value = ''
}

function isTypingMessage(message) {
  return message.role === 'assistant' && activeAssistantMessageId.value === message.id && isStreaming.value
}

function appendAssistantMessage(index, chunk) {
  const message = messages.value[index]
  if (!message) {
    return
  }
  currentSession.value.messages[index] = {
    ...message,
    content: message.content + chunk
  }
  touchCurrentSession()
}

function closeActiveStream() {
  if (closeStream) {
    closeStream()
    closeStream = null
  }
}

function formatSessionTime(timestamp) {
  if (!timestamp) {
    return ''
  }
  return new Date(timestamp).toLocaleTimeString('zh-CN', {
    hour: '2-digit',
    minute: '2-digit'
  })
}

function scrollToBottom() {
  nextTick(() => {
    if (messagesPanel.value) {
      messagesPanel.value.scrollTop = messagesPanel.value.scrollHeight
    }
  })
}
</script>

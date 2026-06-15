import { API_BASE_URL } from './http'

const ENDPOINTS = {
  love: '/ai/love_app/chat/sse',
  manus: '/ai/manus/chat'
}

export function openChatStream({ appType, message, chatId, onMessage, onError, onOpen, onDone }) {
  const endpoint = ENDPOINTS[appType]
  if (!endpoint) {
    throw new Error(`Unsupported app type: ${appType}`)
  }

  const url = createApiUrl(endpoint)
  url.searchParams.set('message', message)
  if (chatId) {
    url.searchParams.set('chatId', chatId)
  }

  const controller = new AbortController()
  readStream(url, controller, { onMessage, onError, onOpen, onDone })

  return () => controller.abort()
}

export async function clearManusSession(chatId) {
  if (!chatId) {
    return
  }

  const url = createApiUrl('/ai/manus/chat/clear')
  url.searchParams.set('chatId', chatId)
  await fetch(url.toString(), {
    method: 'GET'
  })
}

function createApiUrl(endpoint) {
  const baseUrl = API_BASE_URL.endsWith('/') ? API_BASE_URL.slice(0, -1) : API_BASE_URL
  const path = endpoint.startsWith('/') ? endpoint : `/${endpoint}`
  return new URL(`${baseUrl}${path}`, window.location.origin)
}

async function readStream(url, controller, { onMessage, onError, onOpen, onDone }) {
  try {
    const response = await fetch(url.toString(), {
      method: 'GET',
      headers: {
        Accept: 'text/event-stream'
      },
      signal: controller.signal
    })

    if (!response.ok || !response.body) {
      throw new Error(`SSE request failed: ${response.status}`)
    }

    onOpen?.()

    const reader = response.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''

    while (true) {
      const { done, value } = await reader.read()
      if (done) {
        break
      }

      buffer += decoder.decode(value, { stream: true })
      buffer = emitAvailableMessages(buffer, onMessage, onDone)
    }

    buffer += decoder.decode()
    emitAvailableMessages(buffer, onMessage, onDone, true)
    onDone?.()
  } catch (error) {
    if (controller.signal.aborted) {
      return
    }
    onError?.(error)
  }
}

function emitAvailableMessages(buffer, onMessage, onDone, flush = false) {
  const normalizedBuffer = buffer.replace(/\r\n/g, '\n')
  const events = normalizedBuffer.split('\n\n')
  const rest = flush ? '' : events.pop()

  for (const eventText of events) {
    emitEventText(eventText, onMessage, onDone)
  }

  if (flush && rest) {
    emitEventText(rest, onMessage, onDone)
  }

  return rest ?? ''
}

function emitEventText(eventText, onMessage, onDone) {
  const lines = eventText.split('\n')
  const eventName = lines
    .find((line) => line.startsWith('event:'))
    ?.slice(6)
    .trim()
  const dataLines = lines
    .filter((line) => line.startsWith('data:'))
    .map((line) => line.slice(5).trimStart())

  const data = dataLines.length > 0 ? dataLines.join('\n') : eventText.trim()
  if (!data) {
    return
  }

  if (data === '[DONE]') {
    onDone?.()
    return
  }

  onMessage?.(data, eventName)
}

<template>
  <main class="home-page">
    <section class="home-shell">
      <div class="home-heading">
        <p class="eyebrow">Yu AI Agent</p>
        <h1>选择一个 AI 应用</h1>
        <p class="subtitle">面向情感咨询与通用任务执行的实时 AI 工作台。</p>
      </div>

      <div class="app-grid" aria-label="应用列表">
        <RouterLink class="app-tile love-tile" to="/love">
          <div class="tile-icon" aria-hidden="true">
            <Heart />
          </div>
          <div class="tile-content">
            <span class="tile-kicker">Love App</span>
            <h2>AI 恋爱大师</h2>
            <p>情绪沟通、关系分析、恋爱建议。</p>
          </div>
          <ArrowRight class="tile-arrow" aria-hidden="true" />
        </RouterLink>

        <RouterLink class="app-tile manus-tile" to="/manus">
          <div class="tile-icon" aria-hidden="true">
            <Bot />
          </div>
          <div class="tile-content">
            <span class="tile-kicker">YuManus</span>
            <h2>AI 超级智能体</h2>
            <p>任务拆解、工具调用、过程可视化。</p>
          </div>
          <ArrowRight class="tile-arrow" aria-hidden="true" />
        </RouterLink>
      </div>
    </section>
  </main>
</template>

<script setup>
import { ArrowRight, Bot, Heart } from '@lucide/vue'
</script>

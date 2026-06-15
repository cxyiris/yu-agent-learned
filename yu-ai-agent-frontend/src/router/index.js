import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import ChatView from '../views/ChatView.vue'

const routes = [
  {
    path: '/',
    name: 'home',
    component: HomeView
  },
  {
    path: '/love',
    name: 'love',
    component: ChatView,
    props: {
      appType: 'love'
    }
  },
  {
    path: '/manus',
    name: 'manus',
    component: ChatView,
    props: {
      appType: 'manus'
    }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router

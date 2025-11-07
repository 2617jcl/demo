import { createRouter, createWebHistory } from 'vue-router'
import TestManagement from '@/views/TestManagement.vue'
import TestHistory from '@/views/TestHistory.vue'
import Settings from '@/views/Settings.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      redirect: '/testcases'
    },
    {
      path: '/testcases',
      name: 'TestManagement',
      component: TestManagement
    },
    {
      path: '/testcases/:id',
      name: 'TestCaseDetail',
      component: () => import('@/views/TestCaseDetail.vue')
    },
    {
      path: '/history',
      name: 'TestHistory',
      component: TestHistory
    },
    {
      path: '/settings',
      name: 'Settings',
      component: Settings
    }
  ]
})

export default router
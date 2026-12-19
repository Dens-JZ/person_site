import { ref } from 'vue'
import { auth } from '@/api/client'

/** 当前登录账号的显示名（昵称），修改后后台顶栏即时更新 */
export const accountName = ref(auth.name() || '管理员')

export function refreshAccountName(): void {
  accountName.value = auth.name() || '管理员'
}

export function setAccountName(name: string): void {
  const value = name?.trim() || '管理员'
  accountName.value = value
  auth.saveName(value)
}

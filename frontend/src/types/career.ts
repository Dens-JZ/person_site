export interface CareerTask {
  text: string
  done: boolean
}

export interface CareerNode {
  id: string
  title: string
  icon?: string
  color?: string
  bgColor?: string
  badgeName?: string
  badgeIcon?: string
  badgeDesc?: string
  rarity?: 'bronze' | 'silver' | 'gold' | 'legend' | string
  desc?: string
  done?: boolean
  completedAt?: string
  note?: string
  collapsed?: boolean
  tasks?: CareerTask[]
  children?: CareerNode[]
}

export interface GrandBadge {
  title: string
  icon: string
  rarity?: string
  desc?: string
}

export interface CareerMap {
  id: string
  name: string
  icon: string
  accent: string
  sortOrder?: number
  grandBadge: GrandBadge
  root: CareerNode
}

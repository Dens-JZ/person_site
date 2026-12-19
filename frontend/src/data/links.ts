/**
 * 页脚外链默认配置（后台未配置时的回退）
 * - title 分组标题，label 链接文案，url 目标地址，icon 可选品牌图标
 * - 实际内容以后台「底部链接」配置为准
 */
export interface FooterLink {
  label: string
  url: string
  icon?: 'github' | 'gitee' | 'none'
}

export interface FooterLinkGroup {
  title: string
  links: FooterLink[]
}

export const footerLinkGroups: FooterLinkGroup[] = [
  {
    title: '友情链接',
    links: [{ label: 'tgneo.com', url: 'https://tgneo.com', icon: 'none' }],
  },
  {
    title: '源码',
    links: [
      { label: 'GitHub', url: 'https://github.com', icon: 'github' },
      { label: 'Gitee', url: 'https://gitee.com', icon: 'gitee' },
    ],
  },
  {
    title: '工具与云',
    links: [
      { label: 'OpenCode', url: 'https://opencode.ai', icon: 'none' },
      { label: '阿里云', url: 'https://www.aliyun.com', icon: 'none' },
    ],
  },
]

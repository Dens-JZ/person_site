import { nextTick, onBeforeUnmount, onMounted } from 'vue'

/**
 * 滚动进入动效：
 * - IntersectionObserver 为主通道（进入视口 15% 触发，只播放一次）
 * - scroll / resize 兜底按视口位置判定（部分环境 IO 不触发时依然生效）
 * - 通过给元素加 `data-anim`（可选值 left / right 改变进入方向）+ `--i` 序号实现交错延迟
 *
 * 用法：元素加 data-anim 属性与 style="--i: 0"，在组件 setup 中调用 useReveal()；
 * 异步数据渲染后调用返回的 scan() 重新扫描新元素。
 */
export function useReveal(selector = '[data-anim]') {
  let io: IntersectionObserver | null = null

  function markInView(el: Element) {
    el.classList.add('in-view')
    io?.unobserve(el)
  }

  /** 按视口位置判定（兜底通道） */
  function check() {
    const vh = window.innerHeight
    document.querySelectorAll<HTMLElement>(`${selector}:not(.in-view)`).forEach((el) => {
      const r = el.getBoundingClientRect()
      if (r.top < vh * 0.88 && r.bottom > 0) markInView(el)
    })
  }

  /** 扫描并观察所有未触发元素 */
  function scan() {
    document.querySelectorAll<HTMLElement>(selector).forEach((el) => {
      if (!el.classList.contains('in-view')) io?.observe(el)
    })
    check()
  }

  onMounted(() => {
    if ('IntersectionObserver' in window) {
      io = new IntersectionObserver(
        (entries) => {
          entries.forEach((e) => {
            if (e.isIntersecting) markInView(e.target)
          })
        },
        { threshold: 0.15, rootMargin: '0px 0px -8% 0px' },
      )
    }
    scan()
    window.addEventListener('scroll', check, { passive: true })
    window.addEventListener('resize', check)
  })

  onBeforeUnmount(() => {
    io?.disconnect()
    io = null
    window.removeEventListener('scroll', check)
    window.removeEventListener('resize', check)
  })

  return { scan, checkAfterRender: () => nextTick(check) }
}

import { marked } from 'marked'
import hljs from 'highlight.js'
import 'highlight.js/styles/atom-one-dark.css'

const renderer = new marked.Renderer()

renderer.link = (href: string, title: string, text: string) => {
  return `<a href="${href}" title="${title ?? ''}" target="_blank" rel="noopener">${text}</a>`
}

marked.setOptions({
  renderer,
  gfm: true,
  breaks: false,
  pedantic: false,
  highlight(code: string, lang: string) {
    const language = hljs.getLanguage(lang) ? lang : 'plaintext'
    try {
      return hljs.highlight(code, { language }).value
    } catch {
      return code
    }
  },
})

export function renderMarkdown(md: string): string {
  return marked.parse(md) as string
}

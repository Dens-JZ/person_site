/** Markdown 工具栏动作 → 在 textarea 光标/选区处生成规范语法 */

export type MarkdownAction =
  | 'h1'
  | 'h2'
  | 'h3'
  | 'bold'
  | 'italic'
  | 'strike'
  | 'code'
  | 'code-block'
  | 'link'
  | 'ul'
  | 'ol'
  | 'quote'
  | 'table'
  | 'hr'
  | 'image'

export interface MarkdownEdit {
  value: string
  /** 操作后需要选中的区间（无选区时选中占位符，直接输入即可替换） */
  start: number
  end: number
}

const WRAP: Partial<Record<MarkdownAction, { before: string; after: string; placeholder: string }>> = {
  bold: { before: '**', after: '**', placeholder: '加粗文字' },
  italic: { before: '*', after: '*', placeholder: '斜体文字' },
  strike: { before: '~~', after: '~~', placeholder: '删除线文字' },
  code: { before: '`', after: '`', placeholder: 'code' },
  'code-block': { before: '```java\n', after: '\n```', placeholder: '// 在这里写代码' },
  link: { before: '[', after: '](https://)', placeholder: '链接文字' },
}

const LINE_PREFIX: Partial<Record<MarkdownAction, string>> = {
  h1: '# ',
  h2: '## ',
  h3: '### ',
  ul: '- ',
  ol: '1. ',
  quote: '> ',
}

const BLOCK: Partial<Record<MarkdownAction, string>> = {
  table: '| 列 1 | 列 2 |\n| --- | --- |\n| 内容 | 内容 |\n',
  hr: '---\n',
}

function applyLinePrefix(value: string, start: number, end: number, prefix: string): MarkdownEdit {
  const isHeading = prefix.startsWith('#')
  const blockStart = value.lastIndexOf('\n', Math.max(0, start - 1)) + 1
  let blockEnd = value.indexOf('\n', end)
  if (blockEnd === -1) blockEnd = value.length

  const chunk = value.slice(blockStart, blockEnd)
  const lines = chunk.split('\n').map((line) => (isHeading ? line.replace(/^#{1,6}\s+/, '') : line))
  const meaningful = lines.filter((line) => line.trim().length > 0)
  const allPrefixed = meaningful.length > 0 && meaningful.every((line) => line.startsWith(prefix))

  const nextLines = lines.map((line) => {
    if (!line.trim()) return line
    return allPrefixed ? line.slice(prefix.length) : prefix + line
  })
  const nextChunk = nextLines.join('\n')
  const delta = nextChunk.length - chunk.length
  const nextStart = allPrefixed ? Math.max(blockStart, start - prefix.length) : start + prefix.length

  return {
    value: value.slice(0, blockStart) + nextChunk + value.slice(blockEnd),
    start: nextStart,
    end: Math.max(nextStart, end + delta),
  }
}

export function applyMarkdownAction(
  value: string,
  start: number,
  end: number,
  action: MarkdownAction,
): MarkdownEdit {
  if (action === 'image') return { value, start, end }

  const wrap = WRAP[action]
  if (wrap) {
    const text = value.slice(start, end) || wrap.placeholder
    const insert = wrap.before + text + wrap.after
    return {
      value: value.slice(0, start) + insert + value.slice(end),
      start: start + wrap.before.length,
      end: start + wrap.before.length + text.length,
    }
  }

  const prefix = LINE_PREFIX[action]
  if (prefix) return applyLinePrefix(value, start, end, prefix)

  const block = BLOCK[action]
  if (block) {
    // 独立成块，避免直接粘在上一段文字后面
    const leading = start === 0 || value[start - 1] === '\n' ? '' : '\n'
    const trailing = end >= value.length || value[end] === '\n' ? '' : '\n'
    const insert = leading + block + trailing
    const pos = start + leading.length + block.length
    return { value: value.slice(0, start) + insert + value.slice(end), start: pos, end: pos }
  }

  return { value, start, end }
}

import { marked } from 'marked'
import DOMPurify from 'dompurify'

marked.setOptions({
  gfm: true,
  breaks: true,
})

export function renderMarkdown(source: string | null | undefined): string {
  if (!source || source.trim().length === 0) {
    return '<p>暂无正文</p>'
  }

  const html = marked.parse(source, { async: false }) as string
  return DOMPurify.sanitize(html)
}

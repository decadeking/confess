/**
 * 轻量级 Markdown 渲染器
 * 支持：标题、加粗/斜体、行内代码、代码块、引用、列表、链接、分隔线
 * 不引入外部依赖，安全转义 HTML
 */

function escapeHtml(text: string): string {
  return text
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;")
}

export function renderMarkdown(md: string): string {
  if (!md) return ""

  const lines = md.replace(/\r\n/g, "\n").split("\n")
  const out: string[] = []
  let inCode = false
  let codeBuf: string[] = []
  let inUl = false
  let inOl = false

  const closeLists = () => {
    if (inUl) { out.push("</ul>"); inUl = false }
    if (inOl) { out.push("</ol>"); inOl = false }
  }

  for (let i = 0; i < lines.length; i++) {
    const line = lines[i]

    // 代码块
    if (line.startsWith("```")) {
      if (inCode) {
        out.push(`<pre class="md-pre"><code>${escapeHtml(codeBuf.join("\n"))}</code></pre>`)
        codeBuf = []
        inCode = false
      } else {
        closeLists()
        inCode = true
      }
      continue
    }
    if (inCode) {
      codeBuf.push(line)
      continue
    }

    // 空行
    if (!line.trim()) {
      closeLists()
      out.push("")
      continue
    }

    // 标题
    const h = /^(#{1,6})\s+(.*)$/.exec(line)
    if (h) {
      closeLists()
      const level = h[1].length
      out.push(`<h${level} class="md-h${level}">${inline(h[2])}</h${level}>`)
      continue
    }

    // 分隔线
    if (/^(\*\*\*|---|___)\s*$/.test(line)) {
      closeLists()
      out.push('<hr class="md-hr" />')
      continue
    }

    // 引用
    if (line.startsWith(">")) {
      closeLists()
      out.push(`<blockquote class="md-quote">${inline(line.slice(1).trim())}</blockquote>`)
      continue
    }

    // 无序列表
    if (/^[-*+]\s+/.test(line)) {
      if (!inUl) { closeLists(); out.push('<ul class="md-ul">'); inUl = true }
      out.push(`<li>${inline(line.replace(/^[-*+]\s+/, ""))}</li>`)
      continue
    }

    // 有序列表
    const ol = /^\d+\.\s+(.*)$/.exec(line)
    if (ol) {
      if (!inOl) { closeLists(); out.push('<ol class="md-ol">'); inOl = true }
      out.push(`<li>${inline(ol[1])}</li>`)
      continue
    }

    // 普通段落
    closeLists()
    out.push(`<p class="md-p">${inline(line)}</p>`)
  }

  if (inCode) {
    out.push(`<pre class="md-pre"><code>${escapeHtml(codeBuf.join("\n"))}</code></pre>`)
  }
  closeLists()

  return out.join("\n")
}

/** 行内格式化：加粗 / 斜体 / 行内代码 / 链接 / 删除线 */
function inline(text: string): string {
  let s = escapeHtml(text)
  // 行内代码
  s = s.replace(/`([^`]+)`/g, '<code class="md-code">$1</code>')
  // 加粗 + 斜体
  s = s.replace(/\*\*\*([^*]+)\*\*\*/g, '<strong><em>$1</em></strong>')
  // 加粗
  s = s.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')
  // 斜体
  s = s.replace(/\*([^*]+)\*/g, '<em>$1</em>')
  // 删除线
  s = s.replace(/~~([^~]+)~~/g, '<del>$1</del>')
  // 链接 [text](url)
  s = s.replace(/\[([^\]]+)\]\(([^)\s]+)\)/g,
    '<a href="$2" target="_blank" rel="noopener" class="md-link">$1</a>')
  return s
}

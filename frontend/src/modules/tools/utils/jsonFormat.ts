export type JsonFormatResult =
  | { ok: true; text: string }
  | { ok: false; message: string }

export function formatJson(raw: string, pretty: boolean): JsonFormatResult {
  const trimmed = raw.trim()
  if (!trimmed) {
    return { ok: false, message: '请输入 JSON' }
  }
  try {
    const parsed: unknown = JSON.parse(trimmed)
    return {
      ok: true,
      text: pretty ? JSON.stringify(parsed, null, 2) : JSON.stringify(parsed),
    }
  } catch (e) {
    return {
      ok: false,
      message: e instanceof Error ? e.message : 'JSON 解析失败',
    }
  }
}

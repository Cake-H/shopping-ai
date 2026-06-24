/** 将问答文本拆成【结论】【数据明细】【简要分析】三段 */
export function splitAnswerSections(text) {
  const empty = { conclusion: '', detailText: '', analysis: '', hasDetailMarker: false }
  if (!text) return empty

  const normalized = String(text).replace(/\r\n/g, '\n').replace(/\\n/g, '\n')

  const conclusionMatch = normalized.match(/【结论】([\s\S]*?)(?=【数据明细】|【简要分析】|$)/)
  const detailMatch = normalized.match(/【数据明细】([\s\S]*?)(?=【简要分析】|$)/)
  const analysisMatch = normalized.match(/【简要分析】([\s\S]*?)$/)

  return {
    conclusion: (conclusionMatch?.[1] ?? '').trim(),
    detailText: (detailMatch?.[1] ?? '').trim(),
    analysis: (analysisMatch?.[1] ?? '').trim(),
    hasDetailMarker: normalized.includes('【数据明细】')
  }
}

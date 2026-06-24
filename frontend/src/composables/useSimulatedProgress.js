import { ref, onUnmounted } from 'vue'

/**
 * 长耗时操作的模拟进度（约 15～25 秒渐近 92%，任务完成后跳到 100%）
 */
export function useSimulatedProgress() {
  const visible = ref(false)
  const progress = ref(0)
  const statusText = ref('')
  const title = ref('')

  let progressTimer = null
  let stageTimer = null

  function cleanup() {
    if (progressTimer) {
      clearInterval(progressTimer)
      progressTimer = null
    }
    if (stageTimer) {
      clearInterval(stageTimer)
      stageTimer = null
    }
  }

  function startProgressBar() {
    const durationMs = 15000 + Math.random() * 10000
    const tickMs = 160
    const maxBeforeDone = 92
    const increment = maxBeforeDone / (durationMs / tickMs)

    progressTimer = setInterval(() => {
      if (progress.value < maxBeforeDone) {
        const next = progress.value + increment + Math.random() * 0.35
        progress.value = Math.min(maxBeforeDone, Math.round(next * 10) / 10)
      }
    }, tickMs)
  }

  function startStageRotation(stages, intervalMs = 3200) {
    if (!stages?.length) return
    let index = 0
    statusText.value = stages[0]
    stageTimer = setInterval(() => {
      index = (index + 1) % stages.length
      statusText.value = stages[index]
    }, intervalMs)
  }

  async function run(task, options = {}) {
    const {
      title: progressTitle = '处理中',
      hint = '请稍候，这可能需要 15～25 秒…',
      stages = []
    } = options

    cleanup()
    visible.value = true
    progress.value = 0
    title.value = progressTitle
    statusText.value = hint
    startProgressBar()
    startStageRotation(stages.length ? stages : [hint])

    try {
      const result = await task()
      cleanup()
      progress.value = 100
      statusText.value = '完成'
      await new Promise((r) => setTimeout(r, 450))
      return result
    } catch (err) {
      cleanup()
      throw err
    } finally {
      visible.value = false
      progress.value = 0
      statusText.value = ''
      title.value = ''
    }
  }

  onUnmounted(cleanup)

  return { visible, progress, statusText, title, run }
}

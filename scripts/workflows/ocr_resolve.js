export const meta = {
  name: 'knf-ocr-resolve',
  description: 'Resolve differences between vision and Tesseract reads by looking at the scan',
  phases: [{ title: 'Resolve', detail: 'one agent per file with differing questions' }],
}

// args: {r: [{s: stem, pages: [page numbers], nq: number of questions}]}
// Each agent reads data/ocr/<stem>/resolve_task.json (items: n, pg, pg2, q: current fields, d: diffs [{f, v, t, c}]).
const ROOT = 'C:/Users/jasio/Desktop/Claude Projects/Broker app'
const pad = n => String(n).padStart(2, '0')
const SUMMARY = {
  type: 'object',
  properties: { path: { type: 'string' }, count: { type: 'integer' }, notes: { type: 'string' } },
  required: ['path', 'count'],
}

function prompt(task) {
  const imgs = task.pages.flatMap(p => ['a', 'b'].map(h => `${ROOT}/data/crops/${task.s}/p${pad(p)}_${h}.png`))
  const out = `${ROOT}/data/ocr/${task.s}/resolved.json`
  return `Two independent readings of a scanned Polish KNF exam (${task.s}) disagree in some places. Decide, by LOOKING AT THE SCAN, what is actually printed.

Task file (read it first with the Read tool): ${ROOT}/data/ocr/${task.s}/resolve_task.json
It lists ${task.nq} questions. For each item: "n" = question number, "pg" = page with its label, "pg2" = next page (it may continue there), "q" = current transcription (text and options A-D), "d" = differences: "f" field (text or A-D), "v" vision reading, "t" Tesseract reading, "c" context words around it.

Page images (each page split into top _a and bottom _b crops that overlap). Read the pages you need with the Read tool; if a spot is hard to see, zoom by cropping with Python/PIL using the project venv ".venv/Scripts/python" (save zoomed crops only in your scratchpad/temp directory):
${imgs.join('\n')}

Reading "v" (vision) is the current transcription. Reading "t" (Tesseract) is machine OCR, which often misreads (e.g. "Il" for "II", "O" for "0", joined words, stray header text, skipped lines). Neither is trusted: the printed scan decides.
Rules:
- The result must be the literal printed text: keep KNF's own typos, grammar errors, missing diacritics and odd punctuation exactly as printed. Do not fix anything that is printed that way, and do not improve style.
- Pay special attention to negations, numbers, amounts, dates, article numbers and diacritics ą ć ę ł ń ó ś ź ż.
- Lines are joined with single spaces; enumerations/tables use "\\n" between items/rows (keep the current layout unless it is wrong).
- If the vision reading is right, keep it. If the Tesseract reading is right, or both are wrong, write what is printed.
- While looking at each listed question, re-check the whole question against the scan and fix any other error you notice.

Write the result with the Write tool to:
${out}
as JSON: {"stem": "${task.s}", "questions": {"<number>": {"fields": {"<text|A|B|C|D>": "<full corrected field text, only for fields you change>"}, "decisions": ["diff 1: vision correct, printed '...'"]}}}
Include every listed question (with empty "fields" if nothing changes). Return: path, number of questions, notes.`
}

const R = args.r || []
log(`${R.length} files, ${R.reduce((a, t) => a + t.nq, 0)} questions to resolve`)
const res = await parallel(R.map(t => () => agent(prompt(t), { label: `resolve ${t.s}`, phase: 'Resolve', schema: SUMMARY })
  .then(r => ({ s: t.s, r }))))
return res.map(x => x && x.r ? { s: x.s, count: x.r.count, notes: x.r.notes } : { failed: true })

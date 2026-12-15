export const meta = {
  name: 'knf-ocr-audit',
  description: 'Audit random transcribed questions against the scans (Stage 3 completion check)',
  phases: [{ title: 'Audit', detail: 'fresh agents compare 10 questions each with the scan' }],
}

// args: {batches: [[{s: stem, n: number, pg: page}]]}; question text is read from data/questions_raw/<stem>.json
const ROOT = 'C:/Users/jasio/Desktop/Claude Projects/Broker app'
const pad = n => String(n).padStart(2, '0')
const VERDICTS = {
  type: 'object',
  properties: {
    results: {
      type: 'array',
      items: {
        type: 'object',
        properties: {
          stem: { type: 'string' },
          number: { type: 'integer' },
          verdict: { type: 'string', enum: ['exact', 'cosmetic', 'meaning'] },
          details: { type: 'string' },
        },
        required: ['stem', 'number', 'verdict', 'details'],
      },
    },
  },
  required: ['results'],
}

function prompt(batch) {
  const list = batch.map(q => {
    const imgs = [q.pg, q.pg + 1].flatMap(p => ['a', 'b'].map(h => `${ROOT}/data/crops/${q.s}/p${pad(p)}_${h}.png`))
    return `- ${q.s} question ${q.n}: transcription in ${ROOT}/data/questions_raw/${q.s}.json (entry with "number": ${q.n}); scan: ${imgs.join(' , ')}`
  }).join('\n')
  return `You are auditing a transcription of scanned Polish KNF exam questions. For each question below, open the transcription (JSON file, find the entry with that number: "text" and "options" A-D) and the scan images (the question's label is on the first listed page; it may continue on the next page; each page is split into overlapping top _a / bottom _b crops). Use the Read tool for both. Zoom by cropping with Python/PIL (use the project venv ".venv/Scripts/python") if needed (save crops only in your scratchpad/temp directory). Some page files may not exist for the last page; ignore those.

Compare word by word: question text and all four options. The transcription is meant to be LITERAL, including KNF's own typos; it uses straight quotes, single spaces, and "\\n" for list items/table rows.
Verdict per question:
- "exact": identical to the print (ignoring quote style, line breaks and spacing).
- "cosmetic": differs only in ways that cannot change the meaning (punctuation, a typo-level letter that does not change which word it is).
- "meaning": any difference that could change the meaning or the answer: a missing/extra word, "nie", a number, amount, date, percentage, article number, a different word, a missing option, options swapped, wrong diacritic producing a different word.
Be strict and skeptical; look at every word. In "details" quote the exact differences (transcribed vs printed), or "none".

Questions:
${list}`
}

const B = args.batches || []
const res = await parallel(B.map((b, i) => () => agent(prompt(b), { label: `audit ${i + 1}`, phase: 'Audit', schema: VERDICTS })))
const all = res.filter(Boolean).flatMap(r => r.results)
log(`${all.length} audited: ${all.filter(r => r.verdict === 'exact').length} exact, ${all.filter(r => r.verdict === 'cosmetic').length} cosmetic, ${all.filter(r => r.verdict === 'meaning').length} meaning`)
return all

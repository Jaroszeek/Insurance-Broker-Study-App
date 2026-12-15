export const meta = {
  name: 'knf-ocr-vision',
  description: 'Vision transcription of KNF exam scans and independent answer-key reads',
  phases: [
    { title: 'Transcribe', detail: 'one agent per chunk of pages, writes vision_cN.json' },
    { title: 'Key', detail: 'two independent readers per answer key' },
  ],
}

// args: {t: [{s: stem, c: chunk, p: [pages], n: nextPage|null, v?: 'full'}], k: [{s: stem, r: 'A'|'B', kp: [keyPages]}]}
const ROOT = 'C:/Users/jasio/Desktop/Claude Projects/Broker app'
const pad = n => String(n).padStart(2, '0')

const SUMMARY = {
  type: 'object',
  properties: {
    path: { type: 'string' },
    count: { type: 'integer' },
    notes: { type: 'string' },
  },
  required: ['path', 'count'],
}

function transcribePrompt(t) {
  const full = t.v === 'full'
  const imgs = full
    ? t.p.map(p => `${ROOT}/data/pages/${t.s}/p${pad(p)}.png`)
    : t.p.flatMap(p => ['a', 'b'].map(h => `${ROOT}/data/crops/${t.s}/p${pad(p)}_${h}.png`))
  const next = t.n == null ? [] : full
    ? [`${ROOT}/data/pages/${t.s}/p${pad(t.n)}.png`]
    : ['a', 'b'].map(h => `${ROOT}/data/crops/${t.s}/p${pad(t.n)}_${h}.png`)
  const out = `${ROOT}/data/ocr/${t.s}/${full ? 'visionfull' : 'vision'}_c${t.c}.json`
  const split = full
    ? 'Each image is one full scanned page.'
    : 'Each page is split into two overlapping crops: top (_a) and bottom (_b). Lines in the overlap appear in both crops; transcribe them once.'
  const last = t.p[t.p.length - 1]
  return `You are transcribing scanned Polish exam questions (KNF exam for insurance brokers) EXACTLY as printed. This text will be used for exam study, so fidelity matters more than speed.

File: ${t.s}. Pages to transcribe: ${t.p.join(', ')}. ${split}
Read ALL of these images with the Read tool, in order:
${imgs.join('\n')}
${next.length ? `Continuation page (read ONLY to finish a question whose label is on page ${last} but whose text/options continue on the next page):\n${next.join('\n')}` : 'There is no continuation page.'}

Transcribe every question whose label "Pyt. N" is printed on pages ${t.p.join(', ')} (not questions whose label is only on the continuation page). For each: number N, the page where its label is printed, the question text, and the four options A/ B/ C/ D/.

Literal transcription rules:
- Copy character-for-character. Do NOT correct spelling, grammar, inflection, punctuation, capitalization, spacing errors or KNF's own typos (e.g. "pełnej zdolność" stays exactly so). Do not paraphrase, shorten, or modernize.
- Be especially careful with: negations ("nie", "nie jest", "nie może", "z wyjątkiem", "wyłącznie"), numbers, amounts, percentages, dates, article/paragraph numbers, units, abbreviations, and Polish diacritics ą ć ę ł ń ó ś ź ż (and their capitals).
- Join wrapped lines of one paragraph with a single space. If a word is broken across lines with a hyphen only because of wrapping, join it without the hyphen; keep real hyphens and dashes.
- Do not include the "Pyt. N" label or the "A/", "B/", "C/", "D/" markers in the text.
- Use straight quotes: " for double quotes and ' for single quotes, placed exactly where printed.
- If the question contains an enumerated list (1), 2), a), b), -, •) or a table, put each item/row on its own line separated by "\\n"; write table cells separated by " | ". Otherwise the text is one line.
- If something is genuinely hard to read, give your best reading and add an entry to "uncertain" (e.g. "Q17 option C: 'art. 12' or 'art. 72'?"). Never invent text.
- Ignore page headers ("PYTANIA EGZAMINACYJNE...", "Data :", "Nazwisko i Imię"), footers ("Wlasność Komisji...", "Strona x z y"), handwriting, stamps and marks.

Write the result with the Write tool to:
${out}
as JSON (UTF-8, no comments):
{"stem": "${t.s}", "pages": [${t.p.join(', ')}], "questions": [{"number": 1, "page": 1, "text": "...", "options": {"A": "...", "B": "...", "C": "...", "D": "..."}, "uncertain": []}]}
Questions in ascending order of number. Before finishing, re-read the file you wrote and check every question against the images once more, especially numbers, negations and diacritics; fix anything wrong.
Return: path written, number of questions, short notes (anything unusual on the pages).`
}

function keyPrompt(t) {
  const imgs = t.kp.flatMap(p => ['00', '01', '10', '11'].map(k => `${ROOT}/data/crops/${t.s}/p${pad(p)}_k${k}.png`))
  const out = `${ROOT}/data/ocr/${t.s}/key_vision_${t.r}.json`
  return `Read the official answer key of a KNF exam file (${t.s}). The key pages are grids: rows "pyt. N" (N = 1..100) each with four boxes labelled A/ B/ C/ D/. The correct answer's box contains an X. Some X's are small or faint; empty boxes have only their border.
The key pages are cut into crops (k<column><half>: left/right column x top/bottom half; the halves overlap, so some rows appear twice):
${imgs.join('\n')}
Read every image with the Read tool. For each question 1..100 report exactly which boxes contain a mark, reading each row on its own (never infer from neighbouring rows or patterns). If a row has no mark write "", if it has two marks write both letters (e.g. "BD").
Also report what the page header says: the set number ("ZESTAW 1" / "ZESTAW 2"), the date ("Data : ..."), and whether the word "KLUCZ" appears.
Write the result with the Write tool to:
${out}
as JSON: {"stem": "${t.s}", "reader": "${t.r}", "header": {"set": "1", "date": "YYYY-MM-DD", "klucz": true}, "rows": {"1": "B", "2": "C", "...": "...", "100": "A"}, "notes": []}
Before finishing, re-check every row against the images once more and fix mistakes.
Return: path written, number of rows (should be 100), notes.`
}

// Compact form: args.files = [{s: stem, q: number of question pages, kp: [key pages]}] -> chunks of 4 pages
const T = (args.t || []).slice()
const K = (args.k || []).slice()
for (const f of args.files || []) {
  const pages = Array.from({ length: f.q }, (_, i) => i + 1)
  const chunks = []
  for (let i = 0; i < pages.length; i += 4) chunks.push(pages.slice(i, i + 4))
  chunks.forEach((p, c) => T.push({ s: f.s, c, p, n: c + 1 < chunks.length ? chunks[c + 1][0] : null }))
  if (f.kp && f.kp.length) for (const r of ['A', 'B']) K.push({ s: f.s, r, kp: f.kp })
}
log(`${T.length} transcription tasks, ${K.length} key-read tasks`)

const results = await parallel([
  ...T.map(t => () => agent(transcribePrompt(t), {
    label: `ocr ${t.s} c${t.c}${t.v ? ' ' + t.v : ''}`, phase: 'Transcribe', schema: SUMMARY,
  }).then(r => ({ task: `${t.s} c${t.c}${t.v || ''}`, r }))),
  ...K.map(t => () => agent(keyPrompt(t), {
    label: `key ${t.s} ${t.r}`, phase: 'Key', schema: SUMMARY,
  }).then(r => ({ task: `${t.s} key ${t.r}`, r }))),
])
const ok = results.filter(x => x && x.r)
log(`done: ${ok.length} ok, ${results.length - ok.length} failed`)
return results.map((x, i) => x && x.r ? { task: x.task, count: x.r.count, notes: x.r.notes } : { failed: i })

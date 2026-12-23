export const meta = {
  name: 'knf-scancheck',
  description: 'Compare disputed KNF keys, question text and options with the original scans (reading-error check)',
  phases: [{ title: 'Scan', detail: 'one agent per file of up to 5 questions' }],
}

// args: {files: ["data/scancheck/items_01.json", ...]}
const ROOT = 'C:/Users/jasio/Desktop/Claude Projects/Broker app'
const MODEL = args.model || 'claude-sonnet-5-6'  // user's choice, 2026-12-23
const SCHEMA = {
  type: 'object',
  properties: { results: { type: 'array', items: { type: 'object', properties: {
    id: { type: 'string' },
    scanMatches: { type: 'boolean' },
    scanLetter: { type: 'string' },
    details: { type: 'string' } }, required: ['id', 'scanMatches', 'scanLetter', 'details'] } } },
  required: ['results'],
}

const prompt = f => `Check for reading errors against the original exam scans (Polish KNF broker exam). Read ${ROOT}/${f}.
For each question and each listed occurrence (session, question number):
1. Open the question page image (questionPage) with the Read tool, find question number "number" and compare its text and its four options (A–D) with storedText and storedOptionsByLetter. Report any difference that changes meaning (a word, number, negation, option assigned to the wrong letter).
2. Open the key images (keyCrops: the answer grid, one image per column/half; rows are question numbers, columns A–D, the marked cell has an X). Find the row for question "number" and read the marked letter. Compare with storedLetter.
scanMatches = true only if the text, the options and the key letter all match the scan for every occurrence. scanLetter = the letter you read (if occurrences differ, list them "session:letter"). details: what you compared and any difference. Do not edit files.`

return await pipeline(args.files, f => agent(prompt(f), { label: `scan ${f.split('/').pop()}`, phase: 'Scan', schema: SCHEMA, model: MODEL })
  .then(r => ({ file: f, results: r && r.results })))

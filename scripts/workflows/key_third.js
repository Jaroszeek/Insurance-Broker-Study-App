export const meta = {
  name: 'knf-key-third-read',
  description: 'Third, focused read of answer-key rows where the pixel and vision reads disagree',
  phases: [{ title: 'Key3', detail: 'one agent per file with disputed rows' }],
}
// args: {f: [{s: stem, kp: [key pages], rows: [numbers]}]}
const ROOT = 'C:/Users/jasio/Desktop/Claude Projects/Broker app'
const pad = n => String(n).padStart(2, '0')
const SUMMARY = { type: 'object', properties: { path: { type: 'string' }, count: { type: 'integer' }, notes: { type: 'string' } }, required: ['path', 'count'] }
function prompt(t) {
  const imgs = t.kp.map(p => `${ROOT}/data/pages/${t.s}/p${pad(p)}.png`)
  return `Read specific rows of the official answer key of a KNF exam (${t.s}). Key pages (full resolution 300 DPI scans; rows "pyt. N" with boxes A/ B/ C/ D/, the correct one marked with an X, sometimes small/faint):
${imgs.join('\n')}
Rows to read: ${t.rows.join(', ')}.
For EACH listed row, crop that row at full resolution with Python/PIL using the project venv ".venv/Scripts/python" (save crops only in your scratchpad/temp directory), view the crop with the Read tool, and report which boxes contain a mark ("" if none, two letters if two). Read each row on its own; do not infer from patterns. Describe anything unusual (correction, smudge, two marks).
Write JSON with the Write tool to ${ROOT}/data/ocr/${t.s}/key_vision_C.json:
{"stem": "${t.s}", "reader": "C", "rows": {"<n>": "<letters>"}, "notes": ["..."]}
Return: path, number of rows, notes.`
}
const F = args.f || []
const res = await parallel(F.map(t => () => agent(prompt(t), { label: `key3 ${t.s}`, phase: 'Key3', schema: SUMMARY })))
return res.map((r, i) => ({ s: F[i].s, r }))

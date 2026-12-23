export const meta = {
  name: 'knf-explanations-audit',
  description: 'Independent audit of random final questions: blind answer first, then review of answer, status and explanation (fresh agents)',
  phases: [
    { title: 'Blind', detail: 'fresh agent answers without seeing the app answer' },
    { title: 'Review', detail: 'fresh agent reviews answer, status and explanation' },
  ],
}

// args: {files: ["data/audit/audit_01"...], today: "YYYY-MM-DD"}; each base has <base>_q.json (questions only) and <base>_full.json.
const ROOT = 'C:/Users/jasio/Desktop/Claude Projects/Broker app'
const MODEL = args.model || 'claude-sonnet-5-6'  // user's choice, 2026-12-23
const BLIND = {
  type: 'object',
  properties: { answers: { type: 'array', items: { type: 'object', properties: {
    id: { type: 'string' }, optionId: { type: 'string' }, confidence: { type: 'string', enum: ['high', 'medium', 'low'] }, basis: { type: 'string' } },
    required: ['id', 'optionId', 'confidence', 'basis'] } } },
  required: ['answers'],
}
const REVIEW = {
  type: 'object',
  properties: { results: { type: 'array', items: { type: 'object', properties: {
    id: { type: 'string' },
    verdict: { type: 'string', enum: ['correct', 'minor_issue', 'substantive_error'] },
    answerCorrect: { type: 'boolean' },
    details: { type: 'string' } }, required: ['id', 'verdict', 'answerCorrect', 'details'] } } },
  required: ['results'],
}
const LIB = `Law library: ${ROOT}/research/law/INDEX.md and research/law/<slug>/text.txt (consolidated texts) plus amendments/; official web sources allowed (isap.sejm.gov.pl, eli.gov.pl, eur-lex.europa.eu, knf.gov.pl, ufg.pl, rf.gov.pl, insurers' current OWU).`

const blindPrompt = f => `Answer questions from the Polish KNF exam for insurance brokers, independently, from the sources. Read ONLY ${ROOT}/${f}_q.json and the law library; do not open anything else under data/ (other files contain the answers you must not see).
${LIB}
For each question choose the option correct under the law in force on ${args.today}; give confidence and a one-sentence basis (act + provision or source).`

const reviewPrompt = (f, blind) => `You are an independent auditor of a study app for the Polish KNF exam for insurance brokers. Judge every question yourself.
File: ${ROOT}/${f}_full.json — each entry has the question, options, the KNF key (officialOptionId; null = KNF published no key), the app's answer (currentOptionId), status, statusNote and the explanation shown to learners.
Another auditor answered blind (without seeing the app): ${JSON.stringify(blind)}. Where the blind answer differs from the app's answer, settle it from the sources.
${LIB}
For each question decide (law in force on ${args.today}):
1. Is the app's answer correct? If status is changed_by_law, is the described change real (act, date) and the current answer right? If needs_review/key_disputed, is the note fair?
2. Is the explanation substantively correct: every cited provision exists, is in force and says what is claimed; each "why wrong" is right; no false statements, wrong numbers, dates or amounts; no references to option letters/positions.
Verdict: "substantive_error" = wrong answer or wrong status, non-existent/misquoted provision, or a false statement that would mislead a learner; "minor_issue" = style or a small imprecision that does not mislead; "correct" otherwise.
Return results for every question, with concrete details (what is wrong and the correct provision).`

const files = args.files || []
const out = await pipeline(files,
  f => agent(blindPrompt(f), { label: `blind ${f.split('/').pop()}`, phase: 'Blind', schema: BLIND, model: MODEL }),
  (b, f) => agent(reviewPrompt(f, b ? b.answers.map(a => ({ id: a.id, optionId: a.optionId })) : []), { label: `review ${f.split('/').pop()}`, phase: 'Review', schema: REVIEW, model: MODEL })
    .then(r => ({ file: f, blind: b && b.answers, results: r && r.results })))
return out

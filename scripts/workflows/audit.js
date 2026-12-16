export const meta = {
  name: 'knf-explanations-audit',
  description: 'Independent audit of random final questions (answer, status, explanation, provisions) by fresh agents',
  phases: [{ title: 'Audit', detail: 'one fresh agent per 10 questions', model: 'fable' }],
}

// args: {files: ["data/audit/audit_01.json", ...], today: "YYYY-MM-DD"}
const ROOT = 'C:/Users/jasio/Desktop/Claude Projects/Broker app'
const SCHEMA = {
  type: 'object',
  properties: { results: { type: 'array', items: { type: 'object', properties: {
    id: { type: 'string' },
    verdict: { type: 'string', enum: ['correct', 'minor_issue', 'substantive_error'] },
    answerCorrect: { type: 'boolean' },
    details: { type: 'string' } }, required: ['id', 'verdict', 'answerCorrect', 'details'] } } },
  required: ['results'],
}

const prompt = f => `You are an independent auditor of a study app for the Polish KNF exam for insurance brokers. Nobody before you has looked at these questions in this audit; judge them yourself.
File: ${ROOT}/${f} — each entry has the question, options, the KNF key (officialOptionId; null = KNF published no key), the app's answer (currentOptionId), status, statusNote and the explanation shown to learners.
Law library: ${ROOT}/research/law/INDEX.md and research/law/<slug>/text.txt (consolidated texts) plus amendments; official web sources allowed (isap.sejm.gov.pl, eli.gov.pl, eur-lex.europa.eu, knf.gov.pl).

For each question decide independently from the sources (law in force on ${args.today}):
1. Is the app's answer (currentOptionId) correct? If status is changed_by_law, is the described change real (act, date) and is the current answer right? If needs_review/key_disputed, is the note fair?
2. Is the explanation substantively correct: every cited provision exists, is in force and says what is claimed; each "why wrong" is right; no false statements, wrong numbers, dates or amounts; no references to option letters/positions.
Verdict: "substantive_error" = wrong answer or wrong status, non-existent/misquoted provision, or a false statement that would mislead a learner; "minor_issue" = style, small imprecision that does not mislead; "correct" otherwise.
Return results for every question, with concrete details (what is wrong and the correct provision).`

const files = args.files || []
const out = await parallel(files.map(f => () => agent(prompt(f), { label: `audit ${f.split('/').pop()}`, phase: 'Audit', schema: SCHEMA, model: 'fable' })))
return out.map((r, i) => ({ file: files[i], results: r ? r.results : null }))

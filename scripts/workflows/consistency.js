export const meta = {
  name: 'knf-consistency',
  description: 'Check that related KNF questions (similar text, same options, EML/PML/MPL family) have consistent answers and explanations',
  phases: [{ title: 'Check', detail: 'one agent per group file' }],
}

// args: {today, files: ["data/consistency/group_01.json", ...]}
const ROOT = 'C:/Users/jasio/Desktop/Claude Projects/Broker app'
const MODEL = args.model || 'claude-sonnet-5-6'  // user's choice, 2026-12-23
const SCHEMA = {
  type: 'object',
  properties: { results: { type: 'array', items: { type: 'object', properties: {
    id: { type: 'string' },
    verdict: { type: 'string', enum: ['ok', 'wrong_answer', 'wrong_explanation', 'uncertain'] },
    correctOptionId: { type: 'string' },
    problem: { type: 'string' } }, required: ['id', 'verdict', 'problem'] } } },
  required: ['results'],
}

const prompt = f => `You check a study app for the Polish KNF exam for insurance brokers. Read ${ROOT}/${f}.
It holds groups of RELATED questions (near-identical wording, identical option sets, or one family of market terms such as EML/PML/MPL). Each was answered and explained independently, in different batches. Each entry has the question, options, the KNF key (officialOptionId; null = no key published), the app's answer (currentOptionId), status and the explanation shown to learners.
For every group:
1. Check the questions are answered consistently: the same fact or definition must lead to the same answer content; where wording differs, decide whether the difference really changes the answer.
2. Check the explanations do not contradict each other (definitions, amounts, deadlines, provisions).
3. Where they disagree, decide from the sources which is right: law library ${ROOT}/research/law/INDEX.md and research/law/<slug>/text.txt; official websites (isap.sejm.gov.pl, eur-lex.europa.eu, knf.gov.pl, ufg.pl, rf.gov.pl, insurers' current OWU) — law in force on ${args.today}. KNF keys from the exam day are strong evidence of the exam convention for market terms.
Return one result per question in the file: verdict "ok" (answer and explanation consistent and correct), "wrong_answer" (app answer wrong; give correctOptionId), "wrong_explanation" (answer right but the explanation contradicts a sibling or the sources; say exactly what), or "uncertain" (sources genuinely conflict; say why). Be concrete in "problem". Do not edit any files.`

return await pipeline(args.files, f => agent(prompt(f), { label: `consistency ${f.split('/').pop()}`, phase: 'Check', schema: SCHEMA, model: MODEL })
  .then(r => ({ file: f, results: r && r.results })))

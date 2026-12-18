export const meta = {
  name: 'knf-explanations',
  description: 'Write and verify explanations for KNF exam questions (blind writer, second solver, reconcile, adversarial checker, fixes)',
  phases: [
    { title: 'Write', detail: 'blind writer per batch of 10 (no key in prompt)' },
    { title: 'Solve2', detail: 'independent blind solver for questions without a KNF key' },
    { title: 'Reconcile', detail: 'disagreements with the KNF key / second solver' },
    { title: 'Check', detail: 'adversarial checker on the strongest available model' },
    { title: 'Fix', detail: 'writer fixes problems (max 2 rounds)' },
    { title: 'LawCheck', detail: 'second independent checker for changed_by_law' },
  ],
}

// args: {batches: [{b: number, keys: {qid: officialOptionId|null}}], today: 'YYYY-MM-DD', variant?: string}
// Keys stay in this script: they are never put into the blind writer/solver prompts.
const ROOT = 'C:/Users/jasio/Desktop/Claude Projects/Broker app'
const TODAY = args.today
const V = args.variant ? '.' + args.variant : ''
const p4 = n => String(n).padStart(4, '0')
const IN = b => `${ROOT}/data/explanations/input/batch_${p4(b)}.json`
const D = (b, kind) => `${ROOT}/data/explanations/drafts/batch_${p4(b)}${V}.${kind}.json`
// Strongest AVAILABLE model: Fable 5.2 until its usage limit ran out (2026-12-16 04:04, resets 2026-12-18 15:00);
// since then the session model (Opus 5.5). args.checkerModel can set it explicitly.
const CHECKER_MODEL = args.checkerModel === undefined ? 'fable' : (args.checkerModel || undefined)
// Checker/law checker: strongest model first; if that agent fails (e.g. its usage limit ran out), the session model.
async function strongAgent(prompt, opts) {
  if (CHECKER_MODEL) {
    const r = await agent(prompt, { ...opts, model: CHECKER_MODEL })
    if (r) return r
    log(`${opts.label}: ${CHECKER_MODEL} unavailable, fallback to the session model`)
  }
  return agent(prompt, { ...opts, label: opts.label + ' (fallback)' })
}

// Resume (after a usage limit): bt.r holds recorded results of finished steps (scripts/resume_state.py), replayed
// instead of calling an agent; only missing steps run live. Compact encoding, ids in Object.keys(keys) order:
// answers "3h2m--" (option digit + confidence, "--" = none), checks "1n-0Mu..." (ok, severity, uncertain; "..." = not checked).
const CONF = { h: 'high', m: 'medium', l: 'low' }, SEV = { n: 'none', m: 'minor', M: 'major', c: 'critical' }
function decodeResume(r, ids) {
  if (!r) return {}
  const ans = s => ({ answers: ids.map((id, i) => [id, s.substr(2 * i, 2)]).filter(([, t]) => t[0] !== '-').map(([id, t]) => ({ id, optionId: 'o' + t[0], confidence: CONF[t[1]] })) })
  const chk = s => ({ results: ids.map((id, i) => [id, s.substr(3 * i, 3)]).filter(([, t]) => t[0] !== '.').map(([id, t]) => ({ id, ok: t[0] === '1', severity: SEV[t[1]], answerUncertain: t[2] === 'u', problems: '' })) })
  const out = {}
  for (const [k, v] of Object.entries(r)) {
    if (k === 'write' || k === 'solve2' || k.startsWith('fix')) out[k] = v === null ? null : ans(v)
    else if (k.startsWith('check')) out[k] = chk(v)
    else if (k === 'reconcile') out[k] = { decisions: v.map(([i, o, verdict]) => ({ id: ids[i], finalOptionId: 'o' + o, verdict })) }
    else if (k === 'lawcheck') out[k] = { results: v.map(([i, agree, status]) => ({ id: ids[i], agree: !!agree, status, notes: '' })) }
  }
  return out
}

const ANSWERS = {
  type: 'object',
  properties: { answers: { type: 'array', items: { type: 'object', properties: {
    id: { type: 'string' }, optionId: { type: 'string', enum: ['o1', 'o2', 'o3', 'o4'] },
    confidence: { type: 'string', enum: ['high', 'medium', 'low'] },
    lawChangeSuspected: { type: 'boolean' } }, required: ['id', 'optionId', 'confidence'] } } },
  required: ['answers'],
}
const DECISIONS = {
  type: 'object',
  properties: { decisions: { type: 'array', items: { type: 'object', properties: {
    id: { type: 'string' }, finalOptionId: { type: 'string' },
    verdict: { type: 'string', enum: ['key_correct', 'law_changed', 'obsolete', 'key_disputed', 'uncertain', 'writer_correct', 'solver2_correct'] } },
    required: ['id', 'finalOptionId', 'verdict'] } } },
  required: ['decisions'],
}
const CHECKS = {
  type: 'object',
  properties: { results: { type: 'array', items: { type: 'object', properties: {
    id: { type: 'string' }, ok: { type: 'boolean' }, severity: { type: 'string', enum: ['none', 'minor', 'major', 'critical'] },
    answerUncertain: { type: 'boolean' },
    problems: { type: 'string' } }, required: ['id', 'ok', 'severity', 'answerUncertain', 'problems'] } } },
  required: ['results'],
}
const LAW = {
  type: 'object',
  properties: { results: { type: 'array', items: { type: 'object', properties: {
    id: { type: 'string' }, agree: { type: 'boolean' }, status: { type: 'string', enum: ['changed_by_law', 'obsolete', 'reject'] },
    notes: { type: 'string' } }, required: ['id', 'agree', 'status', 'notes'] } } },
  required: ['results'],
}

const EXPL_RULES = `Explanation rules (Polish language, plain words; explain any technical term briefly in the sentence where it first appears):
- "summary": exactly 1 sentence with the core rule.
- "whyCorrect": 3-6 sentences: why the correct option is right, naming the concrete provision.
- "whyOthersWrong": an object with EVERY other option id (3 entries), 1-3 sentences each, explaining why that option is wrong.
- Refer to options ONLY by their content (quote or paraphrase it). NEVER write "odpowiedź A/B/C/D", "a)", "pierwsza/ostatnia odpowiedź" or any letter/position: the app shuffles options. If an option itself says e.g. "odpowiedzi a i b są prawidłowe", describe the options it refers to by content.
- "sources": list of {"act", "slug", "provision", "url", "checkedOn"}: the exact act name, "slug" = the library folder name of the act (e.g. "kodeks_cywilny"; null for sources outside the library), the exact unit ("art. 805 § 1", "art. 30 ust. 1 pkt 2", "§ 3 ust. 2"), a working URL (ISAP/ELI link from the library index, EUR-Lex link for EU acts, or the official web page for non-legal sources), checkedOn = "${TODAY}". Never cite a provision you have not read in the library or at the URL. Never invent article numbers.
- For questions not governed by a legal provision (insurance practice, general terms of insurance, risk management, market statistics, history), give a reliable, verifiable source (KNF, UFG, PIU, Rzecznik Finansowy, EIOPA, Lloyd's, official OWU of a named insurer, a recognised textbook) with a URL, and set "nonLegal": true. When citing general terms of insurance (OWU), use the version currently in force (check the insurer's site/archive for the newest one) and cite it precisely (name, code, date, §). For market terms whose definitions differ between sources (e.g. EML/PML/MPL, franchise types), compare several reliable sources and say so; if sources conflict, set confidence "low" and explain in "notes".`

const LIBRARY = `Law library: ${ROOT}/research/law/INDEX.md lists every act with its folder, consolidated-text date, later amendments and in-force status. Texts: ${ROOT}/research/law/<slug>/text.txt (search with Grep for "Art. 805", key phrases, etc. and Read the surrounding lines); amendments made after the consolidated text: research/law/<slug>/amendments/*.txt and research/law/<slug>/meta.json ("laterAmendments"). Work from these texts, not from memory. Note the "Obowiązuje" column: some acts enter into force or are repealed soon; decide under the law in force today. Web tools (WebSearch/WebFetch, load via ToolSearch) may be used for non-legal sources or acts missing from the library; prefer official sites (isap.sejm.gov.pl, eli.gov.pl, eur-lex.europa.eu, knf.gov.pl, ufg.pl, piu.org.pl, rf.gov.pl).`

const BLIND = `Blind work: read ONLY your input file and files under research/law/ (plus official web sources). Do NOT open, list or grep anything else under data/ (other files there contain the answer keys; looking at them invalidates your work) and do not read other agents' drafts.`

function writerPrompt(b) {
  return `You write study explanations for questions from the Polish KNF exam for insurance brokers (exams 2019-2026). People will learn from them for the real exam, so legal accuracy matters more than anything; never guess.

Input (no answer key is given to you on purpose): ${IN(b)}
${BLIND}
${LIBRARY}

For EACH question:
1. First determine the correct option YOURSELF from the sources: find the governing provision in the library, read it, check later amendments. Decide under the law in force today (${TODAY}). If you believe the answer was different under the law at the time of the exam (examDates), set "lawChangeSuspected": true and describe in "lawChangeNote" which amending act changed it (title, Dz.U. reference, date in force, URL).
2. Then write the explanation for the option you determined.
${EXPL_RULES}
- "confidence": "high" (provision found and unambiguous), "medium" (some interpretation needed), "low" (could not confirm).
- "notes": anything a reviewer should know (ambiguity, poorly worded question, missing provision).

Write the result with the Write tool to ${D(b, 'writer')} as JSON:
{"batch": ${b}, "questions": [{"id": "q_000001", "answerOptionId": "o2", "confidence": "high", "nonLegal": false, "lawChangeSuspected": false, "lawChangeNote": null, "explanation": {"summary": "...", "whyCorrect": "...", "whyOthersWrong": {"o1": "...", "o3": "...", "o4": "..."}, "sources": [{"act": "...", "provision": "...", "url": "...", "checkedOn": "${TODAY}"}]}, "notes": ""}]}
Cover every question of the batch. Re-read the file once written and fix any mistakes. Return the answers.`
}

function solver2Prompt(b, ids) {
  return `Independently determine the correct answers to questions from the Polish KNF exam for insurance brokers. Nobody has given you an answer key; work from the sources.
Input: ${IN(b)} — answer ONLY the questions with these ids: ${ids.join(', ')}.
${BLIND}
${LIBRARY}
For each question find the governing provision (or reliable non-legal source), read it, and choose the option correct under the law in force today (${TODAY}).
Write with the Write tool to ${D(b, 'solver2')}: {"batch": ${b}, "answers": [{"id": "...", "optionId": "o3", "confidence": "high|medium|low", "basis": "act + provision or source URL + one-sentence reasoning"}]}
Return the answers.`
}

function reconcilePrompt(b, disputes) {
  const list = disputes.map(d => `- ${d.id}: writer chose ${d.writer}; ${d.otherLabel} is ${d.other}`).join('\n')
  return `Questions from the Polish KNF exam for insurance brokers where two answers disagree. Decide which answer is correct under the law in force today (${TODAY}), and why.
Input questions: ${IN(b)}. The writer's draft with explanations and sources: ${D(b, 'writer')}${disputes.some(d => d.otherLabel.startsWith('second')) ? ` ; the second solver's answers: ${D(b, 'solver2')}` : ''}.
${LIBRARY}
Disagreements:
${list}

For each disputed question read the governing provisions yourself and decide:
- For a KNF key disagreement: "key_correct" (the KNF key is right; the writer erred), "law_changed" (the KNF key was right under the law on the exam date, but an amendment changed the answer; you MUST name the amending act, its Dz.U./OJ reference, date of entry into force and URL), "obsolete" (after the change no option is correct, or the provision was repealed), "key_disputed" (the key appears wrong although the law did not change), "uncertain".
- For a disagreement between two independent solvers (no KNF key exists): "writer_correct", "solver2_correct" or "uncertain".
Then write the full explanation for the final answer.
${EXPL_RULES}

Write with the Write tool to ${D(b, 'reconcile')}:
{"batch": ${b}, "questions": [{"id": "...", "finalOptionId": "o1", "verdict": "...", "lawChange": null or {"amendingAct": "...", "reference": "...", "effectiveDate": "YYYY-MM-DD", "url": "...", "description": "what changed"}, "explanation": {"summary": "...", "whyCorrect": "...", "whyOthersWrong": {...}, "sources": [...]}, "notes": "..."}]}
Return the decisions.`
}

function checkPrompt(b, items, round) {
  const list = items.map(i => `- ${i.id}: final answer ${i.final}; KNF key: ${i.key || 'none published'}; proposed status: ${i.status}; explanation in ${i.file}`).join('\n')
  // note: needs_review questions are still shown to learners with a "do sprawdzenia" badge, so their explanation must be correct too
  return `You are an adversarial reviewer of study explanations for the Polish KNF exam for insurance brokers. Your job is to find errors, not to approve. Users will learn from these texts for a real exam.
Questions: ${IN(b)}
${LIBRARY}
Review these questions (the explanation for each is in the named JSON file, entry with that id; "explanation" field):
${list}

For each question:
1. Open every cited provision in the library (or the URL) and verify that it exists, says what the explanation claims, is in force today (${TODAY}) — check later amendments and repeal — and actually supports the final answer.
2. Try to refute the final answer: could another option be correct under current law? Check the KNF key: if the final answer differs from it, the reason (law change with a named amendment, or key error) must be convincing and documented.
3. Check every "whyOthersWrong" entry (all three other options present and correct).
4. Check the form: summary 1 sentence, whyCorrect 3-6 sentences, Polish plain language, no references to option letters or positions (A/B/C/D, "a)", "pierwsza odpowiedź"), concrete provisions with working URLs, no invented provisions, no wrong numbers/dates/amounts.
Severity: "critical" = wrong answer, non-existent or misquoted provision, factual error that would mislead a learner; "major" = wrong or missing provision, incomplete/incorrect "why wrong" for an option, letter references, or ANY statement (even one sentence or a parenthetical definition) that is legally imprecise or could mislead a learner; "minor" = wording/style only, with no effect on correctness. ok=false for critical/major. When unsure whether an imprecision matters, treat it as major.
answerUncertain: set true when the chosen answer is the best-supported one but the sources do not settle it (e.g. no KNF key and conflicting market definitions or insurers' OWU) — the question will then be shown to learners as "do sprawdzenia" (needs_review). This is about the ANSWER, not about fixable text errors; do not use ok=false only to change the status: if the text is accurate and does not overstate certainty, set ok=true with answerUncertain=true. Text that presents a debatable answer as certain still needs a fix (ok=false).
Write your full review with the Write tool to ${D(b, 'check' + round)}: {"batch": ${b}, "results": [{"id": "...", "ok": true, "severity": "none", "answerUncertain": false, "problems": "...", "suggestedFix": "..."}]}
Return the results (problems: concrete and short, or "none").`
}

function fixPrompt(b, items, round) {
  const list = items.map(i => `- ${i.id}: current explanation in ${i.file}; reviewer's problems in ${D(b, 'check' + round)}`).join('\n')
  return `A reviewer found problems in study explanations for the Polish KNF exam for insurance brokers. Fix them properly, verifying every claim in the sources.
Questions: ${IN(b)}
${LIBRARY}
To fix:
${list}
If the reviewer convinces you that the answer itself is wrong, you may change "finalOptionId", but only with a documented legal basis; otherwise keep it and correct the explanation.
${EXPL_RULES}
Write with the Write tool to ${D(b, 'fix' + round)}: {"batch": ${b}, "questions": [{"id": "...", "finalOptionId": "o2", "explanation": {...complete corrected explanation...}, "changes": "what you changed and why"}]}
Return the answers (id, optionId = finalOptionId, confidence).`
}

function lawPrompt(b, items) {
  const list = items.map(i => `- ${i.id}: KNF key (exam dates: see "examDates" in the input file): ${i.key}; proposed current answer: ${i.final}; proposed status: ${i.verdict}; claim in ${D(b, 'reconcile')}`).join('\n')
  return `Independently verify claimed changes of law for KNF exam questions. A second reviewer already looked at them; you must reach your own conclusion from the sources.
Questions: ${IN(b)}
${LIBRARY}
Claims:
${list}
For each: find the amending act yourself (title, Dz.U./OJ reference, date of entry into force), compare the provision before and after, and decide whether (a) the KNF key was correct on the exam date and (b) under the law in force today (${TODAY}) the proposed answer is correct ("changed_by_law"), or no option is correct ("obsolete"), or the claim fails ("reject").
Write with the Write tool to ${D(b, 'lawcheck')}: {"batch": ${b}, "results": [{"id": "...", "agree": true, "status": "changed_by_law", "notes": "amending act, date, link, reasoning"}]}
Return the results.`
}

async function runBatch(bt) {
  const b = bt.b, keys = bt.keys, ids = Object.keys(keys)
  const R0 = decodeResume(bt.r, ids)
  const run = (kind, fn) => (kind in R0 ? Promise.resolve(R0[kind]) : fn())
  const solveIds = args.solveAll ? ids : ids.filter(id => !keys[id])
  const [W, S] = await Promise.all([
    run('write', () => agent(writerPrompt(b), { label: `write ${b}`, phase: 'Write', schema: ANSWERS })),
    solveIds.length ? run('solve2', () => agent(solver2Prompt(b, solveIds), { label: `solve2 ${b}`, phase: 'Solve2', schema: ANSWERS })) : Promise.resolve(null),
  ])
  if (!W) return { b, failed: 'writer' }
  const wa = Object.fromEntries(W.answers.map(a => [a.id, a.optionId]))
  const s2all = S ? Object.fromEntries(S.answers.map(a => [a.id, a.optionId])) : {}
  const s2 = Object.fromEntries(Object.entries(s2all).filter(([id]) => !keys[id]))
  const disputes = []
  for (const id of ids) {
    if (keys[id] && wa[id] !== keys[id]) disputes.push({ id, writer: wa[id], other: keys[id], otherLabel: 'the official KNF key' })
    else if (!keys[id] && s2[id] && wa[id] !== s2[id]) disputes.push({ id, writer: wa[id], other: s2[id], otherLabel: 'second independent solver' })
  }
  const final = { ...wa }, file = Object.fromEntries(ids.map(id => [id, D(b, 'writer')])), verdict = {}
  if (disputes.length) {
    const R = await run('reconcile', () => agent(reconcilePrompt(b, disputes), { label: `reconcile ${b}`, phase: 'Reconcile', schema: DECISIONS }))
    if (R) for (const d of R.decisions) { final[d.id] = d.finalOptionId; file[d.id] = D(b, 'reconcile'); verdict[d.id] = d.verdict }
  }
  const lowConf = Object.fromEntries(W.answers.filter(a => a.confidence === 'low').map(a => [a.id, true]))
  if (S) S.answers.filter(a => a.confidence === 'low').forEach(a => { lowConf[a.id] = true })
  // Mirrors scripts/assemble_explanations.py (which decides the final status) so the checker reviews the right status.
  const statusOf = id => {
    const v = verdict[id]
    if (keys[id]) {
      if (v === 'law_changed') return 'changed_by_law'
      if (v === 'obsolete') return 'obsolete'
      if (v === 'key_disputed') return 'key_disputed'
      if (v === 'uncertain') return 'needs_review'
      return final[id] === keys[id] ? 'confirmed' : 'needs_review'
    }
    if (s2[id] === undefined || lowConf[id] || final[id] !== wa[id]) return 'needs_review'
    return disputes.some(d => d.id === id) ? 'needs_review' : 'confirmed'
  }
  let pending = ids, round = 1
  const checkLog = {}
  while (pending.length && round <= 3) {
    const items = pending.map(id => ({ id, final: final[id], key: keys[id], status: statusOf(id), file: file[id] }))
    const C = await run('check' + round, () => strongAgent(checkPrompt(b, items, round), { label: `check${round} ${b}`, phase: 'Check', schema: CHECKS }))
    if (!C) break
    const failed = C.results.filter(r => !r.ok).map(r => r.id).filter(id => pending.includes(id))
    for (const r of C.results) checkLog[r.id] = { round, ok: r.ok, severity: r.severity, answerUncertain: !!r.answerUncertain }
    if (!failed.length || round === 3) { pending = failed; break }
    const F = await run('fix' + round, () => agent(fixPrompt(b, failed.map(id => ({ id, file: file[id] })), round), { label: `fix${round} ${b}`, phase: 'Fix', schema: ANSWERS }))
    if (F) for (const a of F.answers) { if (failed.includes(a.id)) { final[a.id] = a.optionId; file[a.id] = D(b, 'fix' + round) } }
    pending = failed; round++
  }
  const lawItems = ids.filter(id => ['law_changed', 'obsolete'].includes(verdict[id]) && !pending.includes(id))
    .map(id => ({ id, key: keys[id], final: final[id], verdict: verdict[id], dates: '' }))
  let law = null
  if (lawItems.length) law = await run('lawcheck', () => strongAgent(lawPrompt(b, lawItems), { label: `lawcheck ${b}`, phase: 'LawCheck', schema: LAW }))
  return { b, final, verdict, unresolved: pending, checks: checkLog, law: law && law.results, solver2: s2all, writer: wa }
}

const B = args.batches || []
log(`${B.length} batches, ${B.reduce((a, x) => a + Object.keys(x.keys).length, 0)} questions`)
const results = await pipeline(B, bt => runBatch(bt))
log(`done: ${results.filter(r => r && !r.failed).length}/${B.length} batches`)
return results

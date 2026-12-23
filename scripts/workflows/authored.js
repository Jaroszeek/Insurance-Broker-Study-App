export const meta = {
  name: 'knf-authored',
  description: 'Write own practice questions for exam topics without KNF questions; blind solver and adversarial checker filter them',
  phases: [{ title: 'Write' }, { title: 'Solve', detail: 'blind, without the answer' }, { title: 'Check' }, { title: 'Fix' }, { title: 'Dedupe', detail: 'per topic' }],
}

// args: {today}
const ROOT = 'C:/Users/jasio/Desktop/Claude Projects/Broker app'
const TODAY = args.today
const MODEL = args.model || 'claude-sonnet-5-6'  // user's choice
const LIBRARY = `Law library: ${ROOT}/research/law/INDEX.md lists every act with its folder, consolidated-text date, later amendments and in-force status. Texts: ${ROOT}/research/law/<slug>/text.txt (search with Grep for "Art. 805", key phrases, etc. and Read the surrounding lines); amendments made after the consolidated text: research/law/<slug>/amendments/*.txt and research/law/<slug>/meta.json ("laterAmendments"). Work from these texts, not from memory. Note the "Obowiązuje" column: some acts enter into force or are repealed soon; decide under the law in force today. Web tools (WebSearch/WebFetch, load via ToolSearch) may be used for non-legal sources or acts missing from the library; prefer official sites (isap.sejm.gov.pl, eli.gov.pl, eur-lex.europa.eu, knf.gov.pl, ufg.pl, piu.org.pl, rf.gov.pl).`
const EXPL_RULES = `Explanation rules (Polish language, plain words; explain any technical term briefly in the sentence where it first appears):
- "summary": exactly 1 sentence with the core rule.
- "whyCorrect": 3-6 sentences: why the correct option is right, naming the concrete provision.
- "whyOthersWrong": an object with EVERY other option id (3 entries), 1-3 sentences each, explaining why that option is wrong.
- Refer to options ONLY by their content (quote or paraphrase it). NEVER write "odpowiedź A/B/C/D", "a)", "pierwsza/ostatnia odpowiedź" or any letter/position: the app shuffles options. If an option itself says e.g. "odpowiedzi a i b są prawidłowe", describe the options it refers to by content.
- "sources": list of {"act", "slug", "provision", "url", "checkedOn"}: the exact act name, "slug" = the library folder name of the act (e.g. "kodeks_cywilny"; null for sources outside the library), the exact unit ("art. 805 § 1", "art. 30 ust. 1 pkt 2", "§ 3 ust. 2"), a working URL (ISAP/ELI link from the library index, EUR-Lex link for EU acts, or the official web page for non-legal sources), checkedOn = "${TODAY}". Never cite a provision you have not read in the library or at the URL. Never invent article numbers.
- For questions not governed by a legal provision (insurance practice, general terms of insurance, risk management, market statistics, history), give a reliable, verifiable source (KNF, UFG, PIU, Rzecznik Finansowy, EIOPA, Lloyd's, official OWU of a named insurer, a recognised textbook) with a URL, and set "nonLegal": true. When citing general terms of insurance (OWU), use the version currently in force (check the insurer's site/archive for the newest one) and cite it precisely (name, code, date, §). For market terms whose definitions differ between sources (e.g. EML/PML/MPL, franchise types), compare several reliable sources and say so; if sources conflict, set confidence "low" and explain in "notes".`

const T = {
  'I.3': 'gospodarcze i społeczne znaczenie ubezpieczeń',
  'I.14': 'opodatkowanie działalności brokerskiej podatkiem od towarów i usług',
  'I.15': 'czytanie i analiza bilansu oraz ogólnego rachunku zysków i strat',
  'II.4': 'inne umowy związane z działalnością brokerską - umowa o współpracy z zakładem ubezpieczeń, umowa o wysokości prowizji i inne',
  'II.7': 'podstawowe dokumenty związane z działalnością brokerską - oferta brokerska, slip brokerski, nota prowizoryczna, dokument ubezpieczenia oraz rozliczenie się ze składek i z prowizji',
}
const BATCHES = [
  ['I.3', 'economic significance: compensation and continuity of business, financing/investment role of insurers, credit and trade support, effect on public finances, insurance and GDP measures (penetration, density), prevention'],
  ['I.3', 'social significance: protection of victims (compulsory liability insurance, UFG), life/health/pension protection and relation to social insurance, risk community and solidarity, moral hazard and adverse selection, protection gap, crop/catastrophe cover, financial education'],
  ['I.14', 'VAT exemption of insurance and intermediation services (art. 43 ust. 1 pkt 37 and ust. 13-14 and what the exemption does not cover), CJEU case law on insurance intermediation, services of a broker outside the exemption (e.g. pure advice, claims handling for insurers), place of supply for foreign clients/insurers'],
  ['I.14', 'consequences for a broker firm: input VAT deduction and proportion (art. 86, 90), subjective exemption and its current limit and exclusions (art. 113), documenting exempt sales and invoices, KSeF where it applies, registration, import of services, tax point, records/JPK'],
  ['I.15', 'balance sheet: structure, assets/liabilities classification, equity, provisions, balance equation, short calculation tasks, effect of business events, valuation basics (ustawa o rachunkowości)'],
  ['I.15', 'profit and loss account and analysis: variants of the account, operating/financial items, gross/net result, liquidity, debt, profitability ratios with short calculations, what a broker reads for sums insured, business interruption, D&O or guarantee risk; specifics of insurer/broker statements only if sourced'],
  ['II.4', 'cooperation agreement broker - insurer: what the insurance distribution act allows and forbids (independence, art. on prohibitions, remuneration, who pays), difference from agency agreement, authority to collect premiums, data exchange, liability, termination; clearly distinguish law from market practice'],
  ['II.4', 'commission agreements and others: kurtaż, commission base, when due, clawback, disclosure of remuneration to client, cooperation between brokers/co-brokerage, subcontracting, persons performing brokerage activities, power of attorney from client, data processing agreement, confidentiality'],
  ['II.7', 'broker offer/recommendation and slip: pre-contract duties and required documents, needs analysis, written recommendation, IPID, slip content and function, tender query to insurers, cover note / nota pokrycia (nota prowizoryczna) as provisional confirmation'],
  ['II.7', 'insurance document and settlements: polisa, certificate, legal weight of the document (KC art. 809, 811), general policies, delivery duties, premium settlement through the broker and effect of paying the premium to a broker, bordereaux, commission notes, storage of documents, complaints'],
]
const Q = { type: 'object', properties: { id: { type: 'string' }, text: { type: 'string' }, options: { type: 'array', minItems: 4, maxItems: 4, items: { type: 'object', properties: { id: { type: 'string', enum: ['o1', 'o2', 'o3', 'o4'] }, text: { type: 'string' } }, required: ['id', 'text'] } },
  currentOptionId: { type: 'string', enum: ['o1', 'o2', 'o3', 'o4'] }, summary: { type: 'string' }, whyCorrect: { type: 'string' },
  whyOthersWrong: { type: 'array', minItems: 3, maxItems: 3, items: { type: 'object', properties: { id: { type: 'string' }, why: { type: 'string' } }, required: ['id', 'why'] } },
  sources: { type: 'array', minItems: 1, items: { type: 'object', properties: { act: { type: 'string' }, slug: { type: ['string', 'null'] }, provision: { type: 'string' }, url: { type: 'string' }, checkedOn: { type: 'string' } }, required: ['act', 'provision', 'url', 'checkedOn'] } } },
  required: ['id', 'text', 'options', 'currentOptionId', 'summary', 'whyCorrect', 'whyOthersWrong', 'sources'] }
const QS = { type: 'object', properties: { questions: { type: 'array', items: Q } }, required: ['questions'] }
const ANS = { type: 'object', properties: { answers: { type: 'array', items: { type: 'object', properties: { id: { type: 'string' }, optionId: { type: 'string' }, ambiguous: { type: 'boolean' }, reason: { type: 'string' } }, required: ['id', 'optionId', 'ambiguous', 'reason'] } } }, required: ['answers'] }
const CHK = { type: 'object', properties: { results: { type: 'array', items: { type: 'object', properties: { id: { type: 'string' }, ok: { type: 'boolean' }, problems: { type: 'string' } }, required: ['id', 'ok', 'problems'] } } }, required: ['results'] }

const CRAFT = `Question quality: Polish, in the style and difficulty of the KNF broker exam, but your OWN wording - never copy exam or textbook questions. One fact or skill per question; exactly ONE option correct under the law in force on ${TODAY} and literally true; the three others clearly false for a stated reason yet plausible (typical mistakes). Options similar in length and form; the correct one must not stand out as longest or most hedged. No "wszystkie/żadna z powyższych", no references to other options, no trick negatives (a clearly worded "nie" is fine in at most 2 of 10). Mix definitions, application to a short case and, where natural, calculations with round numbers. Test only what a provision or a solid source settles; where only market practice exists, ask what a named source says or skip it. Avoid data that ages fast.`

const writePrompt = (i, t, focus) => `Write 10 practice questions for a study app for the Polish KNF exam for insurance brokers. KNF published none for this topic, so accuracy is everything; never guess.
Topic ${t}: "${T[t]}". Focus of this set (another author covers the rest of the topic): ${focus}.
${LIBRARY}
${CRAFT}
${EXPL_RULES}
Read the provisions first, then write. ids: "a${i}_1".."a${i}_10". Vary the position of the correct option. Return whyOthersWrong as a list {id, why} for the three wrong options. Do not write files.`

const bare = qs => JSON.stringify(qs.map(q => ({ id: q.id, text: q.text, options: q.options })))
const solvePrompt = qs => `Solve these draft exam questions (Polish insurance broker exam) independently from the sources; law in force on ${TODAY}.
${LIBRARY}
Questions: ${bare(qs)}
For each: the correct option, a one-sentence reason with the provision or source, and ambiguous=true if more than one option can be defended, none is correct, or the wording is unclear (say why). Read nothing under data/.`

const checkPrompt = (t, qs, solved) => `Adversarially review own practice questions for topic ${t} "${T[t]}" of the Polish KNF broker exam. Try to break each one.
${LIBRARY}
Questions with answers and explanations: ${JSON.stringify(qs)}
A blind solver answered: ${JSON.stringify(solved || [])}
Check in the sources for each: the answer is literally true under the law in force on ${TODAY} and the only defensible one; every distractor is really false; every statement, number, provision and quote in the explanation is right and the URL is the right document; the question belongs to the topic; the correct option does not give itself away; the Polish is natural; no references to option letters or positions.
ok=false for any factual, legal or ambiguity problem or a give-away; say concretely what to change. Pure taste is ok=true. Return a result for every question.`

const fixPrompt = (qs, res, solved) => `Correct own practice questions for the Polish KNF broker exam after review. Verify every remark in the sources; you may rewrite the question, options or explanation, or replace the question by a better one on the same subtopic (same id).
${LIBRARY}
${CRAFT}
${EXPL_RULES}
Questions: ${JSON.stringify(qs)}
Review: ${JSON.stringify(res)}
Blind solver: ${JSON.stringify(solved)}
Return all given questions, complete, in the same structure. Do not write files.`

const sound = q => new Set(q.options.map(o => o.id)).size === 4 && new Set(q.options.map(o => o.text.trim())).size === 4 &&
  q.whyOthersWrong.map(w => w.id).sort().join() === ['o1', 'o2', 'o3', 'o4'].filter(o => o !== q.currentOptionId).join()

async function run(b, i) {
  const [t, focus] = b, L = `${t} #${i}`
  const o = (label, phase, schema) => ({ label: `${label} ${L}`, phase, schema, model: MODEL })
  const W = await agent(writePrompt(i, t, focus), o('write', 'Write', QS))
  if (!W) return { t, i, good: [], dropped: ['writer failed'] }
  let pending = W.questions, good = [], dropped = []
  for (let round = 1; round <= 3 && pending.length; round++) {
    const S = await agent(solvePrompt(pending), o('solve' + round, 'Solve', ANS))
    const C = await agent(checkPrompt(t, pending, S && S.answers), o('check' + round, 'Check', CHK))
    const sol = Object.fromEntries(((S && S.answers) || []).map(a => [a.id, a])), chk = Object.fromEntries(((C && C.results) || []).map(r => [r.id, r]))
    const pass = q => sound(q) && sol[q.id] && sol[q.id].optionId === q.currentOptionId && !sol[q.id].ambiguous && chk[q.id] && chk[q.id].ok
    good.push(...pending.filter(pass))
    const bad = pending.filter(q => !pass(q))
    if (!bad.length) { pending = []; break }
    if (round === 3) { dropped = bad.map(q => ({ id: q.id, text: q.text, why: chk[q.id] && chk[q.id].problems, solver: sol[q.id] })); break }
    const F = await agent(fixPrompt(bad, bad.map(q => chk[q.id] || { id: q.id, problems: 'structure: four distinct options, reasons for exactly the three wrong ones' }), bad.map(q => sol[q.id])), o('fix' + round, 'Fix', QS))
    const ids = new Set(bad.map(q => q.id))
    pending = F ? F.questions.filter(q => ids.has(q.id)) : bad
  }
  return { t, i, good, dropped }
}

const R = (await parallel(BATCHES.map((b, i) => () => run(b, i + 1)))).filter(Boolean)
// Two authors per topic: remove questions that test the same thing twice.
const DUP = { type: 'object', properties: { remove: { type: 'array', items: { type: 'object', properties: { id: { type: 'string' }, sameAs: { type: 'string' } }, required: ['id', 'sameAs'] } } }, required: ['remove'] }
const dup = await parallel(Object.keys(T).map(t => () => {
  const qs = R.filter(r => r.t === t).flatMap(r => r.good)
  return agent(`Practice questions for one exam topic: ${JSON.stringify(qs.map(q => ({ id: q.id, text: q.text, answer: q.options.find(o => o.id === q.currentOptionId).text })))}\nList ids to remove because they test exactly the same fact as another question in the list (keep the better one). Related but different facts stay. Use no tools except the structured output.`, { label: `dedupe ${t}`, phase: 'Dedupe', schema: DUP, model: MODEL })
}))
return { batches: R, remove: dup.filter(Boolean).flatMap(d => d.remove) }

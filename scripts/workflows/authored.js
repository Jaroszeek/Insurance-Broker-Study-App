export const meta = {
  name: 'knf-authored',
  description: 'Write own practice questions for exam topics without KNF questions; blind solver and adversarial checker filter them',
  phases: [{ title: 'Write' }, { title: 'Solve', detail: 'blind, without the answer' }, { title: 'Check' }, { title: 'Fix' }, { title: 'Dedupe', detail: 'per topic' }],
}

// args: {today, topics: [...], extra?: [[topic, focus, id number >= 200], ...] (top-up round: only these)}
const ROOT = 'C:/Users/jasio/Desktop/Claude Projects/Broker app'
const TODAY = args.today
const MODEL = args.model || 'claude-sonnet-5-6'  // user's choice
const LIBRARY = `Law library: ${ROOT}/research/law/INDEX.md lists every act with its folder, consolidated-text date, later amendments and in-force status. Texts: ${ROOT}/research/law/<slug>/text.txt (search with Grep for "Art. 805", key phrases, etc. and Read the surrounding lines); amendments made after the consolidated text: research/law/<slug>/amendments/*.txt and research/law/<slug>/meta.json ("laterAmendments"). Work from these texts, not from memory. Note the "Obowiązuje" column: some acts enter into force or are repealed soon; decide under the law in force today. Web tools (WebSearch/WebFetch, load via ToolSearch) may be used for non-legal sources or acts missing from the library; never cite Wikipedia; prefer official sites (isap.sejm.gov.pl, eli.gov.pl, eur-lex.europa.eu, knf.gov.pl, ufg.pl, piu.org.pl, rf.gov.pl).`
const EXPL_RULES = `Explanation rules (Polish language, plain words; explain any technical term briefly in the sentence where it first appears):
- "summary": exactly 1 sentence with the core rule.
- "whyCorrect": 3-6 sentences: why the correct option is right, naming the concrete provision.
- "whyOthersWrong": an object with EVERY other option id (3 entries), 1-3 sentences each, explaining why that option is wrong.
- Refer to options ONLY by their content (quote or paraphrase it). NEVER write "odpowiedź A/B/C/D", "a)", "pierwsza/ostatnia odpowiedź" or any letter/position: the app shuffles options. If an option itself says e.g. "odpowiedzi a i b są prawidłowe", describe the options it refers to by content.
- "sources": list of {"act", "slug", "provision", "url", "checkedOn"}: the exact act name, "slug" = the library folder name of the act (e.g. "kodeks_cywilny"; null for sources outside the library), the exact unit ("art. 805 § 1", "art. 30 ust. 1 pkt 2", "§ 3 ust. 2"), a working URL (ISAP/ELI link from the library index, EUR-Lex link for EU acts, or the official web page for non-legal sources), checkedOn = "${TODAY}". Never cite a provision you have not read in the library or at the URL. Never invent article numbers.
- For questions not governed by a legal provision (insurance practice, general terms of insurance, risk management, market statistics, history), give a reliable, verifiable source (KNF, UFG, PIU, Rzecznik Finansowy, EIOPA, Lloyd's, official OWU of a named insurer, a recognised textbook) with a URL, and set "nonLegal": true. When citing general terms of insurance (OWU), use the version currently in force (check the insurer's site/archive for the newest one) and cite it precisely (name, code, date, §). For market terms whose definitions differ between sources (e.g. EML/PML/MPL, franchise types), compare several reliable sources and say so; if sources conflict, set confidence "low" and explain in "notes".`

const T = {
  "I.2": "cechy rozwoju współczesnych ubezpieczeń gospodarczych",
  "I.4": "funkcje i zasady ubezpieczeń",
  "I.13": "etyka zawodowa brokera",
  "II.3": "umowa brokerska i odpowiedzialność brokera",
  "II.5": "ubezpieczenia nietypowe",
  "I.3": "gospodarcze i społeczne znaczenie ubezpieczeń",
  "I.14": "opodatkowanie działalności brokerskiej podatkiem od towarów i usług",
  "I.15": "czytanie i analiza bilansu oraz ogólnego rachunku zysków i strat",
  "II.4": "inne umowy związane z działalnością brokerską - umowa o współpracy z zakładem ubezpieczeń, umowa o wysokości prowizji i inne",
  "II.7": "podstawowe dokumenty związane z działalnością brokerską - oferta brokerska, slip brokerski, nota prowizoryczna, dokument ubezpieczenia oraz rozliczenie się ze składek i z prowizji"
}
// Second set (2026-12-23): up to 50 own questions per topic with no or almost no KNF questions. [topic, focus, id number]
const BATCHES = [
 [
  "I.2",
  "stages of development of modern commercial insurance worldwide and their features: from marine insurance to industrial, liability, motor, social insurance; mass market; actuarial science",
  101
 ],
 [
  "I.2",
  "concentration, groups, bancassurance, globalisation and internationalisation; single EU market and passporting as development features; mutuals and their renaissance",
  102
 ],
 [
  "I.2",
  "digitalisation: insurtech, telematics/UBI, online distribution, big data and AI (AI Act in insurance, GDPR limits on profiling, art. on automated decisions), DORA",
  103
 ],
 [
  "I.2",
  "new and changing risks: cyber, climate and catastrophe, pandemic, ageing, ESG/SFDR sustainability disclosures, parametric insurance, protection gap",
  104
 ],
 [
  "I.2",
  "regulatory development: Solvency I to Solvency II, consumer protection, IDD, product governance, PRIIP/IPID; deregulation of prices and conditions; development of the Polish market after 1989 incl. acts of 1990, 2003, 2015, 2017",
  105
 ],
 [
  "I.4",
  "functions of insurance: compensation, prevention, financial/redistribution, savings, capital and control functions - recognising them in cases",
  106
 ],
 [
  "I.4",
  "principles: compensation principle and ban on enrichment (KC art. 824, 824[1]), full/real/certain cover, insurable interest, utmost good faith and duty of disclosure (art. 815)",
  107
 ],
 [
  "I.4",
  "principles of mutuality, equivalence of premium and risk, risk community, law of large numbers, spreading of risk; technical basis; short calculations of expected loss and net premium",
  108
 ],
 [
  "I.4",
  "classification of insurance: compulsory/voluntary, property/personal, div. I/II, economic/social, direct/indirect; features of an insurable risk and of an accident (random event)",
  109
 ],
 [
  "I.4",
  "principles in application: subrogation (art. 828), double insurance, proportional reduction, sum insured vs value, duty to mitigate (art. 826), causation, wilful act and gross negligence (art. 827), with short cases",
  110
 ],
 [
  "I.13",
  "statutory conduct standards: honest, fair, professional action in the client interest (insurance distribution act art. 7 and following), information clear and not misleading, marketing communication marked",
  111
 ],
 [
  "I.13",
  "conflicts of interest and remuneration: independence of the broker, prohibited ties, inducements, advice based on fair analysis, disclosure of links and remuneration; insurance-based investment products rules",
  112
 ],
 [
  "I.13",
  "confidentiality: broker secrecy, personal data, information about competitors; exceptions and their limits; whistleblowers act where it applies to the sector",
  113
 ],
 [
  "I.13",
  "codes and good practices: only texts you can open (e.g. codes of ethics of Polish broker associations - SPBUiR, Polbrokers; PIU good practices; BIPAR; KNF recommendations/positions) - ask what the named document says",
  114
 ],
 [
  "I.13",
  "integrity in practice: complaints handling, competence and mandatory training, honesty requirement (rękojmia), unfair competition and unfair market practices, AML duties where they apply to brokers, fraud prevention; case questions",
  115
 ],
 [
  "II.3",
  "brokerage agreement: legal nature (unnamed service agreement, mandate/agency elements, KC art. 750 and mandate rules), parties, form, content, difference from power of attorney",
  116
 ],
 [
  "II.3",
  "broker duties during and after placement: needs analysis, recommendation, policy administration, claims assistance, informing about terms, record keeping; standard of care (KC art. 355 § 2)",
  117
 ],
 [
  "II.3",
  "broker liability to the client: contractual (KC art. 471 ff.), scope of damage, causation, contributory negligence, contractual limits (art. 473), limitation periods, joint liability; short cases",
  118
 ],
 [
  "II.3",
  "compulsory professional liability insurance of brokers: act art. and regulation (scope, exclusions, minimum guarantee sums in force today, time of cover, start of obligation, consequences of absence), also reinsurance brokers",
  119
 ],
 [
  "II.3",
  "power of attorney: form, scope, substitution, revocation, declarations made by broker, knowledge of broker; termination of the brokerage agreement (KC art. 746), death/insolvency, transfer to another broker; administrative liability before KNF (fines, withdrawal of permit)",
  120
 ],
 [
  "II.5",
  "insurance of art, collections, cash in transit/fidelity, jewellers; valuables; agreed value",
  121
 ],
 [
  "II.5",
  "event and contingency insurance: cancellation, non-appearance, prize indemnity, weather/parametric, film production",
  122
 ],
 [
  "II.5",
  "D&O, W&I (warranty and indemnity in M&A), title insurance, tax risk insurance, cyber, K&R - purpose, insured, triggers claims-made",
  123
 ],
 [
  "II.5",
  "special property/technical and transport risks: nuclear liability (Prawo atomowe), space/satellite, drones, aviation, offshore wind, political risk, terrorism; use sourced texts",
  124
 ],
 [
  "II.5",
  "agriculture and animals (livestock, horses, pets), environmental liability, product recall, trade disruption, loss of licence, captive and alternative risk transfer (finite, cat bonds)",
  125
 ],
 [
  "I.3",
  "insurance and the economy II: technical provisions as capital, guarantees and trade credit, employment and exports, role in investment projects and bank credit, state as reinsurer; avoid data that ages",
  126
 ],
 [
  "I.3",
  "state and social tasks: compulsory insurances and why, UFG and PBUK tasks, information centre, fraud database, NFZ/ZUS relation to commercial insurance, PPK/IKE/IKZE and the role of insurers, flood relief and insurance (e.g. crop/building consequences of not insuring)",
  127
 ],
 [
  "I.3",
  "behaviour and protection: prevention incentives, moral hazard tools (deductible, bonus-malus), financial inclusion, protection of vulnerable and consumer, microinsurance, group insurance, insurance culture",
  128
 ],
 [
  "I.14",
  "exemption in detail with cases: composite services, ancillary services, commission from insurer vs fee from client, sub-brokers, lead generation/advertising, claims services, administration of group insurance; CJEU judgments you can open and Polish tax rulings only if you can open them",
  129
 ],
 [
  "I.14",
  "cross-border and procedure: art. 28b/28a, services to private persons abroad, import of services, VAT-EU summary information, registration, fixed establishment, right to deduct for non-EU insurance services, correction of deduction (art. 90a-91)",
  130
 ],
 [
  "I.14",
  "documents and formalities: invoice content for exempt services, corrections, cash register exemptions, tax point and advance payments, KSeF dates and exceptions in force today, limit counting under art. 113 (what is included), resignation from exemption, bad debt relief limits, white list",
  131
 ],
 [
  "I.15",
  "financial statement elements and rules: components, simplified statements, micro/small entities, true and fair view, going concern, prudence, accrual, materiality, audit duty, signing and filing deadlines, opening balance continuity",
  132
 ],
 [
  "I.15",
  "balance sheet analysis with short calculations: structure ratios, working capital, golden rule, debt ratio, receivable/inventory turnover, quality of assets, off-balance obligations; reading for credit insurance, guarantees",
  133
 ],
 [
  "I.15",
  "profit and loss analysis: EBIT/EBITDA, margins, cost structure, calculation vs comparative variant, depreciation, reserves for damages and claims, treatment of insurance costs and compensation (accruals), insurer accounts: technical account, loss ratio, combined ratio",
  134
 ],
 [
  "II.4",
  "agreements around cooperation II: data exchange and electronic access, confidentiality, outsourcing, IT services and DORA only where they concern brokers, reinsurance broker agreements, foreign brokers and freedom of services",
  135
 ],
 [
  "II.4",
  "commission and remuneration II: fee agreement with the client, mixed remuneration, invoices, commission calculations with instalments/refunds/annexes, change of broker during the policy and right to commission as contract matter, set-off, limitation, penalties",
  136
 ],
 [
  "II.4",
  "agreements with people and firms: employees, persons performing brokerage activities, register changes, non-compete in B2B/employment, experts and surveyors, claims handling cooperation, group insurance agreements and the ban on remuneration of the policyholder, agency agreement (KC art. 758 ff.) as a contrast",
  137
 ],
 [
  "II.7",
  "tender query, broker presentation and comparison of offers: underwriting information, loss record, lead insurer and co-insurance clauses on a slip, signing down (with calculations), validity of offers, KC rules on offers (art. 66-70, 811)",
  138
 ],
 [
  "II.7",
  "policy documents II: annex, certificate in group/foreign account insurance, duplicate, electronic form and durable medium, general policy declarations, Green Card, confirmation of motor TPL, proof for leasing/bank assignment, language and content requirements of general terms (insurance activity act art. 15-17)",
  139
 ],
 [
  "II.7",
  "settlement II: due dates, instalment non-payment (art. 814), refunds (art. 813), premium statements and reconciliation, bordereaux, commission notes, currency premiums, client money duties of the broker, record keeping, handover of documents on change of broker, complaint documentation",
  140
 ]
].concat(args.extra || []).filter(b => args.extra ? b[2] >= 200 : args.topics.includes(b[0]))
const Q = { type: 'object', properties: { id: { type: 'string' }, text: { type: 'string' }, options: { type: 'array', minItems: 4, maxItems: 4, items: { type: 'object', properties: { id: { type: 'string', enum: ['o1', 'o2', 'o3', 'o4'] }, text: { type: 'string' } }, required: ['id', 'text'] } },
  currentOptionId: { type: 'string', enum: ['o1', 'o2', 'o3', 'o4'] }, summary: { type: 'string' }, whyCorrect: { type: 'string' },
  whyOthersWrong: { type: 'array', minItems: 3, maxItems: 3, items: { type: 'object', properties: { id: { type: 'string' }, why: { type: 'string' } }, required: ['id', 'why'] } },
  sources: { type: 'array', minItems: 1, items: { type: 'object', properties: { act: { type: 'string' }, slug: { type: ['string', 'null'] }, provision: { type: 'string' }, url: { type: 'string' }, checkedOn: { type: 'string' } }, required: ['act', 'provision', 'url', 'checkedOn'] } } },
  required: ['id', 'text', 'options', 'currentOptionId', 'summary', 'whyCorrect', 'whyOthersWrong', 'sources'] }
const QS = { type: 'object', properties: { questions: { type: 'array', items: Q } }, required: ['questions'] }
const ANS = { type: 'object', properties: { answers: { type: 'array', items: { type: 'object', properties: { id: { type: 'string' }, optionId: { type: 'string' }, ambiguous: { type: 'boolean' }, reason: { type: 'string' } }, required: ['id', 'optionId', 'ambiguous', 'reason'] } } }, required: ['answers'] }
const CHK = { type: 'object', properties: { results: { type: 'array', items: { type: 'object', properties: { id: { type: 'string' }, ok: { type: 'boolean' }, problems: { type: 'string' } }, required: ['id', 'ok', 'problems'] } } }, required: ['results'] }

const CRAFT = `Question quality: Polish, in the style and difficulty of the KNF broker exam, but your OWN wording - never copy exam or textbook questions. One fact or skill per question; exactly ONE option correct under the law in force on ${TODAY} and literally true; the three others clearly false for a stated reason yet plausible (typical mistakes). Options similar in length and form; the correct one must not stand out as longest or most hedged. No "wszystkie/żadna z powyższych", no references to other options, no trick negatives (a clearly worded "nie" is fine in at most 2 of 10). Mix definitions, application to a short case and, where natural, calculations with round numbers. Test only what a provision or a solid source settles; where only market practice exists, ask what a named source says or skip it. Avoid data that ages fast.`

const writePrompt = (i, t, focus) => `Write 12 practice questions for a study app for the Polish KNF exam for insurance brokers. KNF published none or hardly any for this topic, so accuracy is everything; never guess.
Topic ${t}: "${T[t]}". Focus of this set (another author covers the rest of the topic): ${focus}.
First read ${ROOT}/data/authored/existing_${t}.txt (existing questions "id | text | answer"): do not test the same fact again. Read nothing else under data/.
${LIBRARY}
${CRAFT}
${EXPL_RULES}
Read the provisions first, then write. ids: "a${i}_1".."a${i}_12". Vary the position of the correct option. Return whyOthersWrong as a list {id, why} for the three wrong options. Do not write files.`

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

const R = (await parallel(BATCHES.map(b => () => run(b, b[2])))).filter(Boolean)
// Two authors per topic: remove questions that test the same thing twice.
const DUP = { type: 'object', properties: { remove: { type: 'array', items: { type: 'object', properties: { id: { type: 'string' }, sameAs: { type: 'string' } }, required: ['id', 'sameAs'] } } }, required: ['remove'] }
const dup = await parallel(args.topics.map(t => () => {
  const qs = R.filter(r => r.t === t).flatMap(r => r.good)
  return agent(`First read ${ROOT}/data/authored/existing_${t}.txt (older questions "id | text | answer"; never remove those). New practice questions for the same exam topic: ${JSON.stringify(qs.map(q => ({ id: q.id, text: q.text, answer: q.options.find(o => o.id === q.currentOptionId).text })))}\nList NEW ids to remove because they test exactly the same fact as another new question (keep the better one) or as an older question. Related but different facts stay. Open no other files.`, { label: `dedupe ${t}`, phase: 'Dedupe', schema: DUP, model: MODEL })
}))
return { batches: R, remove: dup.filter(Boolean).flatMap(d => d.remove) }

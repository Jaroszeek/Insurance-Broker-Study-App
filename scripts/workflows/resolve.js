export const meta = {
  name: 'knf-resolve',
  description: 'Re-examine at-risk questions found by the first audit: one agent settles answer, status and text, a second one verifies independently',
  phases: [{ title: 'Resolve', detail: 'settle answer, status, corrected text' }, { title: 'Verify', detail: 'independent adversarial check' }],
}

// args: {count: number of data/resolve/in_XX.json files, today, only?: [file numbers]}
const ROOT = 'C:/Users/jasio/Desktop/Claude Projects/Broker app'
const TODAY = args.today
const MODEL = args.model || 'claude-sonnet-5-6'  // user's choice, 2026-12-23
const p2 = n => String(n).padStart(2, '0')
const LIBRARY = `Law library: ${ROOT}/research/law/INDEX.md lists every act with its folder, consolidated-text date, later amendments and in-force status. Texts: ${ROOT}/research/law/<slug>/text.txt (search with Grep for "Art. 805", key phrases, etc. and Read the surrounding lines); amendments made after the consolidated text: research/law/<slug>/amendments/*.txt and research/law/<slug>/meta.json ("laterAmendments"). Work from these texts, not from memory. Note the "Obowiązuje" column: some acts enter into force or are repealed soon; decide under the law in force today. Web tools (WebSearch/WebFetch, load via ToolSearch) may be used for non-legal sources or acts missing from the library; prefer official sites (isap.sejm.gov.pl, eli.gov.pl, eur-lex.europa.eu, knf.gov.pl, ufg.pl, piu.org.pl, rf.gov.pl).`
const EXPL_RULES = `Explanation rules (Polish language, plain words; explain any technical term briefly in the sentence where it first appears):
- "summary": exactly 1 sentence with the core rule.
- "whyCorrect": 3-6 sentences: why the correct option is right, naming the concrete provision.
- "whyOthersWrong": an object with EVERY other option id (3 entries), 1-3 sentences each, explaining why that option is wrong.
- Refer to options ONLY by their content (quote or paraphrase it). NEVER write "odpowiedź A/B/C/D", "a)", "pierwsza/ostatnia odpowiedź" or any letter/position: the app shuffles options. If an option itself says e.g. "odpowiedzi a i b są prawidłowe", describe the options it refers to by content.
- "sources": list of {"act", "slug", "provision", "url", "checkedOn"}: the exact act name, "slug" = the library folder name of the act (e.g. "kodeks_cywilny"; null for sources outside the library), the exact unit ("art. 805 § 1", "art. 30 ust. 1 pkt 2", "§ 3 ust. 2"), a working URL (ISAP/ELI link from the library index, EUR-Lex link for EU acts, or the official web page for non-legal sources), checkedOn = "${TODAY}". Never cite a provision you have not read in the library or at the URL. Never invent article numbers.
- For questions not governed by a legal provision (insurance practice, general terms of insurance, risk management, market statistics, history), give a reliable, verifiable source (KNF, UFG, PIU, Rzecznik Finansowy, EIOPA, Lloyd's, official OWU of a named insurer, a recognised textbook) with a URL, and set "nonLegal": true. When citing general terms of insurance (OWU), use the version currently in force (check the insurer's site/archive for the newest one) and cite it precisely (name, code, date, §). For market terms whose definitions differ between sources (e.g. EML/PML/MPL, franchise types), compare several reliable sources and say so; if sources conflict, set confidence "low" and explain in "notes".`

const STATUS = `Statuses:
- "confirmed": the sources settle the answer under the law in force on ${TODAY}; with a KNF key (officialOptionId) it must equal the key. Never keep "confirmed" when the keyed option is false under current law.
- "changed_by_law": the key was correct on the exam dates, but a later amendment changed the answer; needs lawChange {amendingAct, reference, effectiveDate, url, description} that you verified in the texts.
- "obsolete": after a change of law no option is correct (also needs lawChange; currentOptionId = key).
- "key_disputed": the key contradicts the sources although the law did not change after the exam. currentOptionId = the option the sources support; if no option fits, the key.
- "needs_review": the sources genuinely conflict or do not settle it, or the keyed option is only partly right and no other option is better. Do not use it when an official source settles the matter.
statusNote (Polish, 1-2 short sentences for the learner, no internal process talk) is required for key_disputed and needs_review and must be true and consistent with the explanation; null otherwise.`

const PROPS = { type: 'object', properties: { results: { type: 'array', items: { type: 'object', properties: {
  id: { type: 'string' }, currentOptionId: { type: 'string' }, status: { type: 'string', enum: ['confirmed', 'changed_by_law', 'obsolete', 'key_disputed', 'needs_review'] }, changed: { type: 'boolean' } },
  required: ['id', 'currentOptionId', 'status', 'changed'] } } }, required: ['results'] }
const VER = { type: 'object', properties: { results: { type: 'array', items: { type: 'object', properties: {
  id: { type: 'string' }, ok: { type: 'boolean' }, problems: { type: 'string' } }, required: ['id', 'ok', 'problems'] } } }, required: ['results'] }

const resolvePrompt = n => `Settle at-risk questions of a study app for the Polish KNF exam for insurance brokers. Learners rely on it, so accuracy matters more than anything; never guess.
Read ${ROOT}/data/resolve/in_${p2(n)}.json. Each entry: question, options, examDates, KNF key (officialOptionId; null = none published), the app's answer, status, statusNote, explanation, and openRemarks (reviewers' unresolved remarks - verify them, they may be right or wrong).
${LIBRARY}
For EACH question:
1. Decide the answer from the sources under the law in force on ${TODAY}. Test the keyed option literally, including words such as "wyłącznie", "zawsze", amounts, deadlines and authority names. Do not rationalise a key that is false today.
2. Choose the status.
${STATUS}
3. Correct the explanation: resolve every valid open remark, remove or narrow every claim you cannot source, keep what is right. Prefer fewer, exact statements over extra glosses. If nothing needs changing, keep it verbatim.
${EXPL_RULES}
Write with the Write tool to ${ROOT}/data/resolve/out_${p2(n)}.json: {"questions": [{"id": "...", "currentOptionId": "o2", "status": "...", "statusNote": null, "lawChange": null, "explanation": {...complete explanation, same structure...}, "reason": "Polish, 1-3 sentences: what was settled or changed and on what source"}]} with every question of the input file. Do not edit other files. Return the short results.`

const verifyPrompt = n => `Adversarially verify another agent's decisions for a study app for the Polish KNF exam for insurance brokers. Try to refute each one.
Questions with the previous state and open remarks: ${ROOT}/data/resolve/in_${p2(n)}.json. Proposed final state: ${ROOT}/data/resolve/out_${p2(n)}.json.
${LIBRARY}
${STATUS}
For each question check independently in the sources: (1) the answer; (2) the status, and for changed_by_law/obsolete find the amending act, its date and the wording before and after yourself; (3) that statusNote is true and matches the explanation; (4) every claim, provision, number and date in summary, whyCorrect and each whyOthersWrong; exactly the wrong options are covered; no references to option letters or positions; (5) valid open remarks are resolved.
ok=false for a wrong answer or status, a false or misleading statement, or a misquoted provision; say what is wrong and the correct wording. Pure style or an omission that misleads nobody is ok=true. Do not edit files. Return a result for every question.`

const ns = Array.from({ length: args.count }, (_, i) => i + 1).filter(n => !args.only || args.only.includes(n))
return await pipeline(ns,
  n => agent(resolvePrompt(n), { label: `resolve ${n}`, phase: 'Resolve', schema: PROPS, model: MODEL }),
  (r, n) => r ? agent(verifyPrompt(n), { label: `verify ${n}`, phase: 'Verify', schema: VER, model: MODEL }).then(v => ({ n, proposed: r.results, verify: v && v.results })) : { n, proposed: null, verify: null })

export const meta = {
  name: 'knf-currency',
  description: 'Is the KNF-keyed option literally true under the law in force today? One narrow check for every confirmed keyed question',
  phases: [{ title: 'Currency', detail: 'one agent per 20 questions' }],
}

// args: {count, today}
const ROOT = 'C:/Users/jasio/Desktop/Claude Projects/Broker app'
const TODAY = args.today
const MODEL = args.model || 'claude-sonnet-5-6'  // user's choice, 2026-12-23
const LIBRARY = `Law library: ${ROOT}/research/law/INDEX.md lists every act with its folder, consolidated-text date, later amendments and in-force status. Texts: ${ROOT}/research/law/<slug>/text.txt (search with Grep for "Art. 805", key phrases, etc. and Read the surrounding lines); amendments made after the consolidated text: research/law/<slug>/amendments/*.txt and research/law/<slug>/meta.json ("laterAmendments"). Work from these texts, not from memory. Note the "Obowiązuje" column: some acts enter into force or are repealed soon; decide under the law in force today. Web tools (WebSearch/WebFetch, load via ToolSearch) may be used for non-legal sources or acts missing from the library; prefer official sites (isap.sejm.gov.pl, eli.gov.pl, eur-lex.europa.eu, knf.gov.pl, ufg.pl, piu.org.pl, rf.gov.pl).`
const S = { type: 'object', properties: { checked: { type: 'integer' }, flags: { type: 'array', items: { type: 'object', properties: {
  id: { type: 'string' }, kind: { type: 'string', enum: ['law_changed', 'key_false', 'explanation_wrong', 'doubtful'] }, problem: { type: 'string' } }, required: ['id', 'kind', 'problem'] } } }, required: ['checked', 'flags'] }
const prompt = n => `Polish KNF exam for insurance brokers, study app. Read ${ROOT}/data/currency/in_${String(n).padStart(2, '0')}.json: exam questions from ${'2019-2024'} with the answer from the official key (currentOptionId) that the app presents as confirmed and up to date.
${LIBRARY}
One narrow task: for EVERY question test whether the chosen option is LITERALLY true under the law and facts in force on ${TODAY}, as the question is worded. Keys come from the exam day; the law may have changed since. Look up the governing provision in the library for each legal question and compare it word by word with the option: amounts, currencies, percentages, deadlines, dates, names of authorities and bodies, lists, conditions, words such as "wyłącznie", "zawsze", "każdy", "musi", "może". Be especially careful when whyCorrect describes the law slightly differently from the option, defends the option, calls it a simplification, or mentions a repealed or amended rule. For questions about a stated past date (e.g. market data for 2021) judge that date. For market terms and history, flag only a clear contradiction with a source.
Return checked = number of questions examined (all of them) and flags only for real problems: "law_changed" (true on the exam date, no longer today; name the amending act and date), "key_false" (false also on the exam date), "explanation_wrong" (answer fine but whyCorrect states something false), "doubtful" (serious doubt you could not settle). Say concretely what the source says. Do not edit files.`
return await pipeline(Array.from({ length: args.count }, (_, i) => i + 1), n => agent(prompt(n), { label: `currency ${n}`, phase: 'Currency', schema: S, model: MODEL }).then(r => ({ n, r })))

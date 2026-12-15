export const meta = {
  name: 'knf-topics',
  description: 'Assign each merged question to one of the 22 exam topics (regulation annex 2, parts I and II)',
  phases: [{ title: 'Topics', detail: 'one agent per batch of ~40 questions' }],
}
// args: {batches: [batch numbers]}; batch file: data/tasks/topics/batch_NNN.json ([{id, text, options[]}])
const ROOT = 'C:/Users/jasio/Desktop/Claude Projects/Broker app'
const pad3 = n => String(n).padStart(3, '0')
const SUMMARY = { type: 'object', properties: { path: { type: 'string' }, count: { type: 'integer' } }, required: ['path', 'count'] }

const GUIDE = `Topic guidance (use the most specific topic; one topic per question):
- I.1 history of insurance (Poland, world). I.2 modern trends: concentration, state intervention, growth of reinsurance/investment, insurtech/new technologies, derivatives & alternative risk transfer (cat bonds, ART). I.3 economic and social role of insurance. I.4 functions (protective, financial, preventive) and principles of insurance.
- I.5 general civil/commercial law outside the insurance-contract rules: legal capacity, contracts, freedom of contract, abusive clauses, form, obligations, damage, defects of will, agency/representation, company representation, agency contract, mandate, civil liability, limitation, assignment, commercial companies.
- I.6 sources/principles of insurance law and rules of conducting insurance business: the insurance activity act (licensing, legal forms incl. TUW, classes/działy, management, outsourcing, EU law sources, passporting), AML duties, personal-data (RODO) duties of insurers, accounting/audit rules for insurers when not about reading statements.
- I.7 legal basis of broker activity: insurance distribution act provisions on brokers (permit, register, requirements for brokers and their staff, broker compulsory OC, duties under the act, KNF supervision of brokers, sanctions on brokers).
- I.8 legal basis of insurance agents (agent, agent oferujący ubezpieczenia uzupełniające, register, duties).
- I.9 insurance contract and relationship: Civil Code art. 805-834 and general rules of the insurance contract (conclusion, liability start, OWU legal meaning, insurance on behalf of another, notification duties, termination, life insurance contract rules, limitation of insurance claims).
- I.10 Polish/EU insurance market: market entities, insurance distribution rules common to all distributors (IDD, POG, IPID, demands-and-needs, cross-selling, remuneration disclosure), UFG, PBUK, Financial Ombudsman and complaints, KNF insurance supervision, claims representative, actuaries.
- I.11 reinsurance and coinsurance. I.12 assessing an insurer: solvency (SCR, MCR, own funds, technical provisions for solvency/accounting, SFCR), insurer financial statements and ratios, competitiveness of offer.
- I.13 broker professional ethics, conflicts of interest, rules of conduct and sanctions for breaching them. I.14 VAT taxation of broker services. I.15 reading/analysing a balance sheet and profit & loss account (calculations).
- II.1 basic terms/definitions used in general terms of insurance (sum insured, deductible, franchise, under-insurance, proportional rule, actual/new value, insurable interest, etc.). II.2 risk management (identification, assessment, PML/EML/MFL, risk elimination/transfer, designing an insurance programme). II.3 broker contract and broker liability (civil, administrative, criminal). II.4 other broker-related contracts (cooperation agreement with insurer, commission agreements). II.5 unusual/non-standard insurance. II.6 basic insurance products on the Polish market (property, BI, CAR/EAR, machinery, liability incl. compulsory OC, motor, cargo/marine/aviation, life/health, D&O, cyber, guarantees, credit, agricultural compulsory covers). II.7 broker documents (offer, slip, cover note, policy) and settlement of premiums and commissions.`

function prompt(b) {
  const f = `${ROOT}/data/tasks/topics/batch_${pad3(b)}.json`
  const out = `${ROOT}/data/tasks/topics/out_${pad3(b)}.json`
  return `Classify KNF insurance-broker exam questions into the 22 official exam topics.
Topics (verbatim names): ${ROOT}/data/topics.json
Questions: ${f} (each: id, text, options). Read both files with the Read tool.
${GUIDE}

Also decide for each question whether its options refer to other options (e.g. "wszystkie powyższe", "żadna z powyższych", "odpowiedzi a i b", "a-c", "b i c są prawidłowe"); if so the options must NOT be shuffled: "noShuffle": true.
Write JSON with the Write tool to ${out}: {"<id>": {"topic": "I.9", "noShuffle": false}, ...} covering every question in the batch.
Return: path and number of questions.`
}
const res = await parallel((args.batches || []).map(b => () => agent(prompt(b), { label: `topics ${b}`, phase: 'Topics', schema: SUMMARY })))
return res.map((r, i) => r ? r.count : `failed ${args.batches[i]}`)

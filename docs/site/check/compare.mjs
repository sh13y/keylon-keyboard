// node compare.mjs make <si.words>   prints typed words to try
// node compare.mjs check <si.words> <answers of Answers.java>
import { readFileSync } from 'node:fs';
import { CONSONANTS, VOWELS, Lexicon, readings, careful, combination } from '../engine.js';

const [, , job, dictionary, answers] = process.argv;
const words = new Lexicon(new Uint8Array(readFileSync(dictionary)).buffer);

if (job === 'make') {
  let seed = 7;
  const any = n => (seed = (seed * 1103515245 + 12345) % 2147483648) % n;
  const out = new Set(), latin = new Map(), sign = new Map();
  for (const [k, l] of CONSONANTS) if (!latin.has(l)) latin.set(l, k);
  for (const [k, l, s] of VOWELS) { if (!latin.has(l)) latin.set(l, k); if (s && !sign.has(s)) sign.set(s, k); }
  latin.set('ං', 'n');
  // real words the way people type them, whole and half-typed, with capitals and without, with the h of dh and without
  for (let i = 0; i < words.count; i += 9) {
    const w = words.word(i);
    let t = '';
    for (let k = 0; k < w.length; k++) {
      const c = w[k], n = w[k + 1];
      if (c === '\u0DCA' || c === '\u200D') continue;
      t += sign.get(c) ?? latin.get(c) ?? c;
      if (c >= 'ක' && c <= 'ෆ' && !(n >= '\u0DCA' && n <= '\u0DDF')) t += 'a';
    }
    out.add(t);
    if (i % 2) out.add(t.toLowerCase());
    if (i % 3 === 0) out.add(t.slice(0, 1 + any(t.length)));
    if (i % 5 === 0) out.add(t.toLowerCase().replaceAll('dh', 'd').replaceAll('th', 't'));
  }
  // and nonsense, for the rare branches
  for (let i = 0; i < 2500; i++) {
    let t = '';
    for (let k = 1 + any(4); k > 0; k--) t += (any(8) ? CONSONANTS[any(CONSONANTS.length)][0] : '') + (any(6) ? VOWELS[any(VOWELS.length)][0] : '') + (any(12) ? '' : 'nxHXzh'[any(6)]);
    if (t) out.add(t);
  }
  process.stdout.write([...out].join('\n') + '\n');
} else {
  let wrong = 0, n = 0;
  for (const line of readFileSync(answers, 'utf8').trim().split(/\r?\n/)) {
    const typed = line.split('\t')[0], r = readings(typed), shown = words.pick(r, careful(typed));
    const mine = [typed, r.join(), shown, words.alike(r, 3).join(), words.complete(shown, 5).join(), String(combination(typed.slice(0, -1), typed.slice(-1)))].join('\t');
    n++;
    if (mine !== line && wrong++ < 8) console.log('app  ' + line + '\nsite ' + mine);
  }
  console.log(`${n} typed words, ${wrong} different`);
  process.exitCode = wrong ? 1 : 0;
}

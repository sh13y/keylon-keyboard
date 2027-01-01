// Keylon's typing engine, translated line by line from the app:
// app/src/main/java/lk/offline/keyboard/{Translit,Lexicon}.java. Change those first, then this.
// check/compare.sh checks that both give the same answers.

const HAL = '\u0DCA', ZWJ = '\u200D', JOIN = HAL + ZWJ, MAX_READINGS = 32;

// ---- Singlish letters to Sinhala ----

export const CONSONANTS = [
  ['k','ක'],['g','ග'],['c','ක'],['j','ජ'],['t','ට'],['d','ඩ'],['n','න'],['p','ප'],['b','බ'],['m','ම'],
  ['y','ය'],['r','ර'],['l','ල'],['w','ව'],['v','ව'],['s','ස'],['h','හ'],['f','ෆ'],['q','ද'],['ck','ක'],
  ['ch','ච'],['th','ත'],['dh','ද'],['sh','ශ'],
  ['K','ඛ'],['G','ඝ'],['C','ඡ'],['J','ඣ'],['T','ඨ'],['D','ඪ'],['P','ඵ'],['B','භ'],['N','ණ'],['L','ළ'],['S','ෂ'],
  ['kh','ඛ'],['gh','ඝ'],['jh','ඣ'],['ph','ඵ'],['bh','භ'],['chh','ඡ'],['thh','ථ'],['dhh','ධ'],['shh','ෂ'],
  ['Kh','ඛ'],['Gh','ඝ'],['Ch','ඡ'],['Jh','ඣ'],['Th','ථ'],['Dh','ධ'],['Ph','ඵ'],['Bh','භ'],['Sh','ෂ'],
  ['zg','ඟ'],['zd','ඬ'],['zdh','ඳ'],['zq','ඳ'],['zb','ඹ'],['zj','ඦ'],['zk','ඤ'],['zh','ඥ'],
  ['nng','ඟ'],['nnd','ඬ'],['nndh','ඳ'],['mmb','ඹ'],['nnj','ඦ'],
  ['KN','ඤ'],['Kn','ඤ'],['GN','ඥ'],['Gn','ඥ']
];
export const VOWELS = [
  ['a','අ',''],['aa','ආ','ා'],['ae','ඇ','ැ'],['A','ඇ','ැ'],['aee','ඈ','ෑ'],['Aa','ඈ','ෑ'],['AA','ඈ','ෑ'],['Ae','ඈ','ෑ'],['i','ඉ','ි'],['ii','ඊ','ී'],['I','ඊ','ී'],['Ii','ඊ','ී'],['II','ඊ','ී'],['u','උ','ු'],['uu','ඌ','ූ'],['U','ඌ','ූ'],['Uu','ඌ','ූ'],['UU','ඌ','ූ'],['e','එ','ෙ'],['ee','ඒ','ේ'],['E','ඒ','ේ'],['ea','ඒ','ේ'],['Ee','ඒ','ේ'],['EE','ඒ','ේ'],['o','ඔ','ො'],['oo','ඕ','ෝ'],['O','ඕ','ෝ'],['Oo','ඕ','ෝ'],['OO','ඕ','ෝ'],['ai','ඓ','ෛ'],['au','ඖ','ෞ'],['R','ඍ','ෘ'],['Ru','ඎ','ෲ'],['RR','ඎ','ෲ']
];
const SIGNS = [['x','ං'],['zn','ං'],['H','ඃ'],['X','ඞ']];

const C = new Map(CONSONANTS), SIGN = new Map(SIGNS), V = new Map(VOWELS.map(r => [r[0], r]));
const PLAIN_CAPITALS = 'FMQVWYZ';

export function readings(typed) {
  const r = new Reader(tidy(typed));
  r.at(0);
  return [...r.all];
}

function tidy(typed) {
  const s = [...typed].join('').split('');
  for (let i = 0; i < s.length; i++) {
    const c = s[i];
    if (PLAIN_CAPITALS.includes(c)) s[i] = c.toLowerCase();
    else if (c === 'H' && i > 0 && 'KGCJTDPBSkgcjtdpbszh'.includes(s[i - 1])) {
      if (s[i - 1] !== 'z' && s[i - 1] !== 'h') s[i - 1] = s[i - 1].toUpperCase();
      s[i] = 'h';
    }
  }
  return s.join('');
}

export const careful = typed => /[A-Z\u0080-\uFFFF]/.test(typed);

/** What the next key would make of the letters before it: "t" then h is ත. Null when they do not combine. */
export function combination(typed, next) {
  const r = new Reader(tidy(typed + next));
  let i = 0, key = r.key(0);
  while (i + key.length < r.s.length) { i += key.length; key = r.key(i); }
  return i < typed.length ? meaning(key) : null;
}

export function meaning(letter) {
  if (SIGN.has(letter)) return SIGN.get(letter);
  if (V.has(letter)) return V.get(letter)[1];
  if (C.has(letter)) return C.get(letter);
  const small = letter.toLowerCase();
  return small === letter ? null : meaning(small);
}

const isConsonant = c => c >= 'ක' && c <= 'ෆ';

/** Walks the typed letters and branches wherever Sinhala has more than one spelling for them. */
class Reader {
  constructor(s) { this.s = s; this.all = new Set(); this.out = ''; }

  take(table, i, longest) {
    for (let n = Math.min(longest, this.s.length - i); n > 0; n--) {
      const key = this.s.substr(i, n);
      if (table.has(key)) return key;
    }
    return null;
  }
  consonant(i) { return this.take(C, i, 4); }
  vowel(i) { return this.take(V, i, 3); }

  key(i) {
    const c = this.consonant(i), sign = this.take(SIGN, i, 2), v = this.vowel(i);
    if (sign !== null && (c === null || sign.length >= c.length)) return sign;
    return c !== null ? c : v !== null ? v : this.s.substr(i, 1);
  }

  at(i) {
    const s = this.s;
    if (this.all.size >= MAX_READINGS) return;
    if (i >= s.length) { this.all.add(this.out); return; }
    const c = this.consonant(i), sign = this.take(SIGN, i, 2);
    if (sign !== null && (c === null || sign.length >= c.length)) { this.put(SIGN.get(sign), i + sign.length); return; }
    if (c !== null) { this.letter(c, i, i + c.length); return; }
    const v = this.vowel(i);
    if (v !== null) { this.sound(v, i, false); return; }
    const ch = s[i];
    if (ch === 'z' && i + 1 < s.length) { this.base('ස', i + 1); return; }
    if (isConsonant(ch)) {
      const after = this.vowel(i + 1), keep = this.out;
      this.out += ch;
      if (after !== null) this.sound(after, i + 1, true); else this.at(i + 1);
      this.out = keep;
      return;
    }
    this.put(ch, i + 1);
  }

  put(text, next) {
    const keep = this.out;
    this.out += text;
    this.at(next);
    this.out = keep;
  }

  letter(key, i, next) {
    const own = C.get(key), after = this.consonant(next), follows = after === null ? '' : C.get(after);
    const open = after !== null && this.vowel(next + after.length) !== null;
    switch (key) {
      case 'n': this.nasal(after, follows, open, next); return;
      case 'm': if (follows === 'බ' && open) this.base('ඹ', next + after.length); break;
      case 'k':
        if (follows === 'න' && open && after === 'n') {
          const first = this.out.length === 0;
          if (first) this.base('ඤ', next + 1);
          this.base(own, next);
          if (!first) this.base('ඤ', next + 1);
          return;
        }
        break;
      case 'g': if (follows === 'න' && open && after === 'n') this.base('ඥ', next + 1); break;
      case 'sh': {
        const retroflex = this.out.endsWith('ක' + HAL) || this.out.endsWith('ෘ') || follows === 'ට' || follows === 'ඨ' || follows === 'ණ';
        this.base(retroflex ? 'ෂ' : 'ශ', next);
        this.base(retroflex ? 'ශ' : 'ෂ', next);
        return;
      }
      case 'y':
        if (follows === 'ය' && open) { this.put('ය' + HAL, next); this.put('යි', next); return; }
        break;
      case 't': case 'd': case 'c': case 's':
        if (after !== null && after.startsWith(key + 'h')) { this.put(C.get(key + 'h') + HAL, next); if (key !== 's') return; }
        this.base(own, next);
        if (key === 'c') this.base('ච', next);
        return;
      case 'B': this.base(own, next); this.base('ඹ', next); return;
      case 'ph': this.base(own, next); this.base('ෆ', next); return;
      case 'thh': this.base(own, next); this.put('ත' + HAL, i + 2); return;
    }
    this.base(own, next);
  }

  nasal(after, follows, open, next) {
    const s = this.s;
    if (after !== null && !after.startsWith('z')) {
      const end = next + after.length;
      switch (follows) {
        case 'ග':
          if (end === s.length) this.put('ං', end);
          if (open && s[end] === 'e') { this.base('න', next); this.base('ඟ', end); this.put('ං', next); return; }
          if (open) this.base('ඟ', end);
          this.put('ං', next); this.base('න', next);
          return;
        case 'ද':
          if (open) this.base('ඳ', end);
          this.base('න', next);
          return;
        case 'ඩ':
          if (open && end + 1 < s.length) { this.base('ණ', next); this.base('ඬ', end); this.base('න', next); }
          else { this.base('න', next); this.base('ණ', next); if (open) this.base('ඬ', end); }
          return;
        case 'ට': this.base('න', next); this.base('ණ', next); return;
        case 'ඝ':
          this.put('ං', next); this.base('න', next);
          if (after === 'gh') this.put('ං', next + 1);
          return;
        case 'ක': case 'ඛ': case 'ච': case 'ඡ': case 'ජ': case 'ඣ': case 'හ': case 'ශ': case 'ෂ':
          this.put('ං', next); this.base('න', next);
          return;
        case 'ස': case 'ව': case 'ය': case 'ර': case 'ල': case 'ම':
          this.base('න', next); this.put('ං', next);
          return;
      }
    }
    this.base('න', next);
  }

  base(letter, next) {
    const keep = this.out, s = this.s, v = this.vowel(next), n = next < s.length ? s[next] : '';
    this.out += letter;
    const joins = (n === 'r' || n === 'y') && this.vowel(next + 1) !== null && letter !== 'ර' && letter !== 'ය';
    if (v !== null) this.sound(v, next, true);
    else if (joins && n === 'r' && s.startsWith('ru', next)) {
      const r = this.vowel(next + 1);
      this.put(r !== 'u' ? 'ෲ' : 'ෘ', next + 1 + r.length);
    } else if (joins) {
      const loose = n === 'r' && 'නණලළම'.includes(letter);
      this.out += loose ? HAL : JOIN;
      this.base(n === 'r' ? 'ර' : 'ය', next + 1);
      if (loose && letter === 'ම') {
        this.out = keep + letter + JOIN;
        this.base('ර', next + 1);
      }
    } else this.put(HAL, next);
    this.out = keep;
  }

  sound(key, i, sign) {
    const row = V.get(key), s = this.s, next = i + key.length, form = sign ? 2 : 1;
    const last = next >= s.length, vowelNext = !last && this.vowel(next) !== null;
    if (key === 'ai' || key === 'au') {
      const a = sign ? '' : 'අ', split = key === 'ai' ? [a + 'යි'] : [a + 'වු', a + 'ව' + HAL];
      if (last) {
        for (let k = split.length - 1; k >= 0; k--) this.put(split[k], next);
        if (this.out.length < 2) this.put(row[form], next);
        return;
      }
      if (vowelNext) { for (const t of split) this.glide(t, key[1], next); return; }
      this.put(row[form], next);
      for (const t of split) this.put(t, next);
      return;
    }
    if (key === 'o' && s.startsWith('u', next) && !s.startsWith('uu', next)) {
      const o = V.get('o')[form], end = next + 1 >= s.length;
      this.put(o + (end ? 'ව' + HAL : 'වු'), next + 1);
      this.put(o + (end ? 'වු' : 'ව' + HAL), next + 1);
      this.put(V.get('au')[form], next + 1);
      return;
    }
    this.glide(row[form], key[key.length - 1], next);
  }

  glide(text, lastVowel, next) {
    const v = next < this.s.length ? this.vowel(next) : null;
    if (v === null || v.startsWith('R')) { this.put(text, next); return; }
    const c = lastVowel.toLowerCase(), n = v[0].toLowerCase();
    const between = n === c ? null : n === 'i' ? 'ය' : 'ie'.includes(c) ? 'ය' : 'uo'.includes(c) ? 'ව' : null;
    const keep = this.out;
    this.out += text;
    if (between !== null) {
      this.out += between;
      this.sound(v, next, true);
      this.out = keep + text;
    }
    this.at(next);
    this.out = keep;
  }
}

// ---- the dictionary ----

const code = c => c.charCodeAt(0);
const byteOf = c => c === ZWJ ? 0 : code(c) - 0x0D00;
const VOWEL_LETTERS = 'අආඇඈඉඊඋඌ එඒ ඔඕ';
const A = 0, AA = 1, AE = 2, AEE = 3, I = 4, II = 5, U = 6, UU = 7, E = 9, EE = 10, O = 12, OO = 13, NONE = 15;
const SIGN_VOWEL = { 'ා': AA, 'ැ': AE, 'ෑ': AEE, 'ි': I, 'ී': II, 'ු': U, 'ූ': UU, 'ෙ': E, 'ේ': EE, 'ො': O, 'ෝ': OO };
const HALF_NASAL = { 'ඟ': 'ග', 'ඦ': 'ජ', 'ඬ': 'ඩ', 'ඳ': 'ද', 'ඹ': 'බ' };
const piece = (c, vowel, flags = 0) => code(c) | vowel << 16 | flags;
const letterOf = p => String.fromCharCode(p & 0xFFFF);

/** The spoken pieces of a word. See Lexicon.pieces for the bits. */
function pieces(w) {
  const out = [];
  let doubled = false;
  for (let i = 0; i < w.length; i++) {
    let c = w[i];
    const letter = VOWEL_LETTERS.indexOf(c);
    if (letter >= 0 && c !== ' ') {
      const last = out.length - 1, v = last < 0 ? 0 : out[last] >> 16 & 15;
      if (last >= 0 && (v === NONE || v === A && (letter === A || letter === E)))
        out[last] = out[last] & ~(15 << 16) | (v === NONE ? letter : letter === A ? AA : AE) << 16 | 1 << 22;
      else out.push(piece('-', letter));
      continue;
    }
    let nasal = 0;
    switch (c) {
      case 'ඓ': out.push(piece('-', A), piece('ය', I)); continue;
      case 'ඖ': out.push(piece('-', A), piece('ව', U)); continue;
      case 'ඍ': case 'ඎ': out.push(piece('ර', U)); continue;
      case 'ං': case 'ඞ': out.push(piece('න', NONE, 1 << 20)); continue;
      case 'ඥ': out.push(piece('ග', NONE)); c = 'න'; break;
      case 'ඤ': out.push(piece('ක', NONE)); c = 'න'; break;
      default: if (HALF_NASAL[c]) { nasal = 1 << 20; c = HALF_NASAL[c]; }
    }
    if (!isConsonant(c)) continue;
    const next = w[i + 1] ?? '';
    let vowel = A, extra = '', known = true;
    if (next === HAL) vowel = NONE;
    else if (next in SIGN_VOWEL) vowel = SIGN_VOWEL[next];
    else if (next === 'ෘ' || next === 'ෲ') { vowel = NONE; extra = 'ර'; }
    else if (next === 'ෛ') extra = 'ය';
    else if (next === 'ෞ') extra = 'ව';
    else known = false;
    if (known) i++;
    if (next === HAL && i + 1 < w.length && w[i + 1] !== ZWJ && family(w[i + 1]) === family(c)) { doubled = true; continue; }
    out.push(piece(c, vowel, nasal | (doubled ? 1 << 21 : 0)));
    doubled = false;
    if (extra) out.push(piece(extra, extra === 'ය' ? I : next === 'ෲ' ? UU : U));
  }
  return out;
}

const FAMILY = new Map();
for (const [f, letters] of Object.entries({ k: 'කඛ', g: 'ගඝ', c: 'චඡ', j: 'ජඣ', t: 'ටඨතථ', d: 'ඩඪදධ', n: 'නණ', p: 'පඵ', b: 'බභ', l: 'ලළ', s: 'සශෂ' }))
  for (const l of letters) FAMILY.set(l, f);
const family = c => FAMILY.get(c) ?? c;
const keyOf = word => pieces(word).map(p => family(letterOf(p))).join('');

const PLAIN = Uint8Array.from({ length: 256 }, (_, i) => i), HARD = new Uint8Array(256);
{
  const pairs = 'ණනළලෂශඛකඝගඡචඣජඨටඪඩථතධදඵපභබඳදඟගඬඩඹබඦජ';
  for (let i = 0; i < pairs.length; i += 2) PLAIN[byteOf(pairs[i])] = byteOf(pairs[i + 1]);
  HARD[byteOf('ද')] = byteOf('ඩ'); HARD[byteOf('ඳ')] = byteOf('ඬ'); HARD[byteOf('ත')] = byteOf('ට');
}
const none = (word, letters) => ![...word].some(c => letters.includes(c));
const softD = t => none(t, 'දධඳ') ? 'ඩඬ' : '', softT = t => none(t, 'තථ') ? 'ට' : '';
const softened = (letter, typed, soft) => (HARD[letter] === typed || HARD[PLAIN[letter]] === typed) && soft.includes(String.fromCharCode(0x0D00 + typed));
const size = c => c === ZWJ ? 0 : 'ඟඬඳඹඦ'.includes(c) ? 5 : c === 'ං' ? 3 : isConsonant(c) ? 2 : 1;

const STRONG = 'ඛඝඡඣඨඪථධඵභ';
const dental = c => c >= 'ත';

function vowelDistance(x, y, last) {
  if (x === y) return 0;
  const lo = Math.min(x, y), hi = Math.max(x, y);
  if (hi === NONE) return lo === A ? 0.9 : 1.6;
  if (hi - lo === 1 && [A, AE, I, U, E, O].includes(lo)) return last ? 0.3 : 0.4;
  if (hi <= AEE) return 0.6;
  if ((lo === AE || lo === AEE) && (hi === E || hi === EE)) return 0.6;
  return 1.6;
}

function distance(a, b) {
  let d = 0;
  for (let i = 0; i < a.length; i++) {
    const x = a[i], y = b[i], cx = letterOf(x), cy = letterOf(y);
    if (cx !== cy) {
      const f = family(cx);
      if (f === 'n' || f === 'l') d += 0.2;
      else if (f === 's') d += cx === 'ස' || cy === 'ස' ? 0.7 : 0.15;
      else {
        if (STRONG.includes(cx) !== STRONG.includes(cy)) d += 0.35;
        if ((f === 't' || f === 'd') && dental(cx) !== dental(cy)) d += 0.45;
      }
    }
    d += vowelDistance(x >> 16 & 15, y >> 16 & 15, i === a.length - 1);
    if ((x >> 20 & 1) !== (y >> 20 & 1)) d += family(cx) === 'n' ? 0.15 : 0.35;
    if ((x >> 21 & 1) !== (y >> 21 & 1)) d += 0.5;
    if ((x >> 22 & 1) !== (y >> 22 & 1)) d += 0.3;
  }
  return d;
}

const AS_TYPED = 5, EXACT = 30, LOST_TH = 0.05, MIN_START = 4, LIMIT = 0.8, PENALTY = 4;

export class Lexicon {
  constructor(buffer) {
    const data = this.data = new Uint8Array(buffer), start = [];
    for (let i = 0; i < data.length; i++) if (data[i] > 0 && data[i] < 128) start.push(i);
    this.count = start.length;
    start.push(data.length);
    this.start = Int32Array.from(start);
    this.keys = new Array(this.count);
    this.joined = [];
    for (let i = 0; i < this.count; i++)
      for (let k = start[i] + 2; k < start[i + 1]; k++) if (data[k] >= 0x85 && data[k] <= 0x96) { this.joined.push(i); break; }
  }

  word(i) {
    let w = '';
    for (let k = this.start[i] + 1; k < this.start[i + 1]; k++) w += this.data[k] === 0 ? ZWJ : String.fromCharCode(0x0D00 + this.data[k]);
    return w;
  }
  weight(i) { return this.data[this.start[i]]; }
  key(i) { return this.keys[i] ??= keyOf(this.word(i)); }
  length(i) { return this.start[i + 1] - this.start[i] - 1; }
  usesAt(i) { return Math.pow(2, this.weight(i) / 4); }

  startsWith(i, prefix) {
    const at = this.start[i] + 1;
    if (this.start[i + 1] - at < prefix.length) return false;
    for (let k = 0; k < prefix.length; k++) if (this.data[at + k] !== byteOf(prefix[k])) return false;
    return true;
  }

  find(key) {
    let lo = 0, hi = this.count;
    while (lo < hi) { const mid = lo + hi >>> 1; if (this.key(mid) < key) lo = mid + 1; else hi = mid; }
    return lo;
  }
  end(key) { return this.find(key + '\uFFFF'); }

  /** How often a word is used, 0 when it is not in the list. */
  uses(word) {
    const key = keyOf(word);
    for (let i = this.find(key); i < this.count && this.key(i) === key; i++) if (this.length(i) === word.length && this.startsWith(i, word)) return this.usesAt(i);
    return 0;
  }

  /** The reading people most likely mean. seen(i) is told about every word that could still be meant. */
  pick(list, isCareful = false, seen = null) {
    if (keyOf(list[0]).length < 2) {
      if (seen) this.begin(list, isCareful, seen);
      return list[0];
    }
    const likely = list.filter(r => !'ඓඖෛෞ'.includes(r[r.length - 1]));
    if (likely.length) list = likely;
    const scores = new Map(), add = (w, s) => scores.set(w, (scores.get(w) ?? 0) + s);
    let key = null, from = 0, to = 0;
    for (const r of list) {
      const k = keyOf(r);
      if (k !== key) { key = k; from = this.find(k); to = this.end(k); }
      const open = r.endsWith(HAL), stem = open ? r.slice(0, -1) : r, soft = isCareful ? '' : softD(r) + softT(r);
      let typed = 0;
      for (let i = from; i < to; i++) {
        if (!open && !this.goesOn(i, stem.length)) continue;
        const same = this.startsWith(i, stem), fit = same ? AS_TYPED : isCareful ? 0 : this.fit(i, stem, soft);
        if (fit === 0) continue;
        const whole = this.length(i) === r.length && (!open || this.data[this.start[i + 1] - 1] === 0xCA);
        const score = this.usesAt(i) * (whole ? EXACT : 1) * fit;
        if (seen && fit >= 1) seen(i);
        if (same) typed += score;
        else add(this.word(i).slice(0, stem.length) + (open ? HAL : ''), score);
      }
      if (typed > 0) add(r, typed);
      if (key.length > 2) for (const i of this.joined) if (typedTogether(r, this.word(i), isCareful)) scores.set(this.word(i), this.usesAt(i) * EXACT * AS_TYPED);
    }
    if (scores.size === 0) return this.unknown(list, isCareful);
    let best = list[0], top = 0;
    for (const [w, s] of scores) if (s > top) { top = s; best = w; }
    return best;
  }

  /** One typed letter: every word that begins with it. Only for the lights on the island. */
  begin(list, isCareful, seen) {
    for (const r of list) {
      const open = r.endsWith(HAL), stem = open ? r.slice(0, -1) : r, k = keyOf(r), soft = isCareful ? '' : softD(r) + softT(r);
      if (!k) continue;
      for (let i = this.find(k), to = this.end(k); i < to; i++)
        if ((open || this.goesOn(i, stem.length)) && (this.startsWith(i, stem) || !isCareful && this.fit(i, stem, soft) >= 1)) seen(i);
    }
  }

  unknown(list, isCareful) {
    let best = list[0], key = null, from = 0, to = 0, left = Infinity, top = 0;
    for (const r of list) {
      const k = keyOf(r).slice(0, 3);
      if (k !== key) { key = k; from = this.find(k); to = this.end(k); }
      const soft = isCareful ? '' : softD(r);
      for (let i = from; i < to; i++) {
        const n = this.agrees(i, r, !isCareful, soft);
        if (n < MIN_START) continue;
        let rest = 0;
        for (let c = n; c < r.length; c++) rest += size(r[c]);
        const score = this.usesAt(i) * (this.startsWith(i, r.slice(0, n)) ? AS_TYPED : 1);
        if (rest < left || rest === left && score > top) {
          left = rest; top = score;
          best = this.word(i).slice(0, n) + r.slice(n);
          if (soft) best = soften(best, n);
        }
      }
    }
    if (left === Infinity) {
      for (const r of list) for (const s of this.near(r)) if (s.score > top) { top = s.score; best = r; }
      if (!isCareful && best.endsWith('ඩ') && softD(best)) best = soften(best, best.length - 1);
    }
    return best;
  }

  agrees(i, typed, plain, soft) {
    const at = this.start[i] + 1, n = Math.min(this.start[i + 1] - at, typed.length);
    let k = 0;
    for (; k < n; k++) {
      const t = byteOf(typed[k]), letter = this.data[at + k];
      if (letter !== t && (!plain || PLAIN[letter] !== t) && !softened(letter, t, soft)) break;
    }
    return k;
  }

  goesOn(i, length) {
    const at = this.start[i] + 1 + length;
    if (at >= this.start[i + 1]) return true;
    const next = this.data[at];
    return next !== 0xCA && (next < 0xD2 || next > 0xDF);
  }

  fit(i, prefix, soft) {
    const at = this.start[i] + 1;
    if (this.start[i + 1] - at < prefix.length) return 0;
    let fit = 1;
    for (let k = 0; k < prefix.length; k++) {
      const typed = byteOf(prefix[k]), letter = this.data[at + k];
      if (letter === typed || PLAIN[letter] === typed) continue;
      if (!softened(letter, typed, soft)) return 0;
      if (prefix[k] === 'ට') fit = LOST_TH;
    }
    return fit;
  }

  alike(list, max) {
    const found = list.flatMap(r => this.near(r)), words = [];
    found.sort((a, b) => b.score - a.score);
    for (const f of found) { if (words.length >= max + list.length) break; if (!words.includes(f.word)) words.push(f.word); }
    return words.filter(w => !list.includes(w)).slice(0, max);
  }

  near(word) {
    const found = [], mine = pieces(word);
    if (!mine.length) return found;
    const key = keyOf(word);
    for (let i = this.find(key); i < this.count; i++) {
      if (this.key(i) !== key) break;
      const w = this.word(i), d = distance(mine, pieces(w));
      if (w !== word && d <= LIMIT + 0.25 * mine.length) found.push({ word: w, score: Math.log(this.usesAt(i)) / Math.log(2) - PENALTY * d });
    }
    return found;
  }

  complete(prefix, max) {
    const stem = prefix.endsWith(HAL) ? prefix.slice(0, -1) : prefix, key = keyOf(stem);
    if (key.length < 2 && stem.length < 3) return [];
    const top = [];
    for (let i = this.find(key), to = this.end(key); i < to; i++) {
      if (top.length === max && this.weight(i) <= this.weight(top[max - 1]) || !this.startsWith(i, stem)
        || this.length(i) === prefix.length && this.startsWith(i, prefix) || this.length(i) === stem.length && stem.length === prefix.length) continue;
      if (top.length === max) top.pop();
      let at = top.length;
      while (at > 0 && this.weight(top[at - 1]) < this.weight(i)) at--;
      top.splice(at, 0, i);
    }
    return top.map(i => this.word(i));
  }
}

function soften(word, from) {
  const w = word.split('');
  for (let i = from; i < w.length; i++) if (w[i] === 'ඩ' && (w[i - 1] !== HAL || !'නණ'.includes(w[i - 2]))) w[i] = 'ද';
  return w.join('');
}

function typedTogether(typed, word, isCareful) {
  if (typed[0] !== word[0]) return false;
  const a = pieces(typed), b = pieces(word);
  if (a.length !== b.length) return false;
  for (let i = 0; i < a.length; i++) {
    const x = a[i] & ~(1 << 22), y = b[i] & ~(1 << 22);
    if (x !== y && (isCareful || x >> 16 !== y >> 16 || PLAIN[y & 0xFF] !== (x & 0xFF))) return false;
  }
  return true;
}

/** The word under the fingers, and what waits above the keys, in the order of KeyboardService.suggest. */
export function suggest(words, typed) {
  const list = readings(typed), shown = words ? words.pick(list, careful(typed)) : list[0], out = [shown];
  const add = w => { if (!out.includes(w)) out.push(w); };
  if (!list.includes(shown)) add(list[0]);
  const rest = list.filter(r => words && words.uses(r) > 0 ? (add(r), false) : true);
  if (words) words.alike(list, 3).forEach(add);
  rest.slice(0, 2).forEach(add);
  if (words) words.complete(shown, 5).forEach(add);
  return { shown, list: out };
}

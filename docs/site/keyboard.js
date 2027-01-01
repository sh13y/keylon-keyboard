// The keyboard, with the sizes and the manners of KeyboardView.java: 1440 x 950 units, keys 126 x 150.
import { readings, suggest, combination, meaning } from './engine.js';
import { wear } from './themes.js';

const LATIN = ['qwertyuiop', 'asdfghjkl', 'zxcvbnm'], SIGNS = ['1234567890', '@#_&-+=()', '*"\':;!?'];
const SYMBOLS = [['1','2','3','4','5','6','7','8','9','0'], ['@','#','රු','_','&','-','+','(',')','/'], ['*','"',"'",':',';','=','!','?']];
const MORE = { q: 'දධඳ', w: 'ව', e: 'එඒඓ', r: 'රඍඎ', t: 'ටතථඨ', y: 'ය', u: 'උඌඖ', i: 'ඉඊ', o: 'ඔඕඖ', p: 'පඵ', a: 'අආඇඈඓඖ', s: 'සශෂ', d: 'ඩදධඪඬඳ', f: 'ෆ', g: 'ගඝඟඥ', h: 'හඃ',
  j: 'ජඣඦ', k: 'කඛඤ', l: 'ලළඏඐ', z: 'ඟඬඳඹඦඤඥ', x: 'ංඞඃ', c: 'කචඡ', v: 'ව', b: 'බභඹ', n: 'නණංඤඥඟ', m: 'මඹං' };
const SHORTCUTS = { gm: 'Good morning!', gn: 'Good night!', kk: 'Keylon Keyboard' };
const HAL = '\u0DCA', ZWJ = '\u200D';

const line = (d, w = 2) => `<path d="${d}" fill="none" stroke="currentColor" stroke-width="${w}" stroke-linecap="round" stroke-linejoin="round"/>`;
const solid = d => `<path d="${d}" fill="currentColor" fill-rule="evenodd"/>`;
const svg = body => `<svg viewBox="0 0 24 24" aria-hidden="true">${body}</svg>`;
export const LOGO = line('M8,4.4v15.2M10,13l7.4,6.6', 3.1) + solid('M9.9,12C9.7,6.7 13,3.2 19.4,2.9c0.3,6.2 -3.2,9.6 -9.5,9.1z');
const ICON = {
  shift: line('M12,19.5V5M5.6,11.4L12,5l6.4,6.4'), caps: line('M12,16V5M5.6,11.4L12,5l6.4,6.4M6,20h12'), delete: line('M19.5,12H5M11.4,5.6L5,12l6.4,6.4'),
  done: line('M4.8,12.8l4.7,4.6L19.2,7.4', 2.2), symbols: line('M9.2,4.6v14.8M14.8,4.6v14.8M4.6,9.2h14.8M4.6,14.8h14.8'),
  smile: line('M3.4,12a8.6,8.6 0 1 0 17.2,0a8.6,8.6 0 1 0 -17.2,0zM8.2,14.2a4.6,4.6 0 0 0 7.6,0', 1.9) + solid('M7.7,10a1.3,1.3 0 1 0 2.6,0a1.3,1.3 0 1 0 -2.6,0zM13.7,10a1.3,1.3 0 1 0 2.6,0a1.3,1.3 0 1 0 -2.6,0z')
};
const TOOLS = [LOGO,
  line('M8,10.5V7a4,4 0 0 1 8,0v3.5', 2.2) + solid('M6.8,9.8h10.4a2.3,2.3 0 0 1 2.3,2.3v6.9a2.5,2.5 0 0 1 -2.5,2.5h-10a2.5,2.5 0 0 1 -2.5,-2.5v-6.9a2.3,2.3 0 0 1 2.3,-2.3zM10.3,15.6a1.7,1.7 0 1 0 3.4,0a1.7,1.7 0 1 0 -3.4,0z'),
  line('M2.8,5.6h10.4M8,3.2v2.4M11.2,5.6c-1.1,4.2 -4,7.6 -8,9.2M5,8.6c1.3,2.8 3.4,4.8 6.2,6M12.8,21l4,-10h0.7l4,10M14.3,17.6h5.7', 1.9),
  solid('M5,17.4v-3.3l9.6,-9.6a1.7,1.7 0 0 1 2.4,0l1.5,1.5a1.7,1.7 0 0 1 0,2.4l-9,9zM14.8,7.4a0.8,0.8 0 1 0 1.6,0a0.8,0.8 0 1 0 -1.6,0z') + line('M4.6,20.8h14.8', 2.2),
  solid('M2.5,12a9.5,9.5 0 1 0 19,0a9.5,9.5 0 1 0 -19,0zM10.8,6.8h2.4l4,10.2h-2.3l-0.8,-2.2h-4.2l-0.8,2.2h-2.3zM12,9.3l-1.4,3.7h2.8z'),
  solid('M7,3.6h2.3a2.8,2.8 0 0 1 5.4,0H17a2.5,2.5 0 0 1 2.5,2.5v12.9a2.5,2.5 0 0 1 -2.5,2.5H7a2.5,2.5 0 0 1 -2.5,-2.5V6.1a2.5,2.5 0 0 1 2.5,-2.5zM11.2,4.4a0.8,0.8 0 1 0 1.6,0a0.8,0.8 0 1 0 -1.6,0zM8.9,8.6h6.2a0.9,0.9 0 0 1 0,1.8h-6.2a0.9,0.9 0 0 1 0,-1.8zM8.9,12.2h6.2a0.9,0.9 0 0 1 0,1.8h-6.2a0.9,0.9 0 0 1 0,-1.8zM8.9,15.8h3.4a0.9,0.9 0 0 1 0,1.8h-3.4a0.9,0.9 0 0 1 0,-1.8z'),
  solid('M12,2.4a3.1,3.1 0 0 1 3.1,3.1v6a3.1,3.1 0 0 1 -6.2,0v-6a3.1,3.1 0 0 1 3.1,-3.1z') + line('M5.6,11.4a6.4,6.4 0 0 0 12.8,0M12,17.8v3.4', 1.9)];

/** Sums and units, like Calc.java. Returns what to add, or null. */
export function calculate(before) {
  const sum = before.match(/(?<![\p{L}\d.])[-(]*\d[0-9.+\-*/×÷() ]*=$/u);
  if (sum) {
    const e = sum[0].slice(0, -1).replace(/ /g, '').replace(/×/g, '*').replace(/÷/g, '/');
    if (e.length > 40 || !/[\d)][-+*/]./.test(e)) return null;
    let at = 0;
    const value = () => {
      if (e[at] === '-') { at++; return -value(); }
      if (e[at] === '(') { at++; const v = add(); return e[at++] === ')' ? v : NaN; }
      const n = e.slice(at).match(/^\d*\.?\d+|^\d+\.?/);
      if (!n) return NaN;
      at += n[0].length;
      return +n[0];
    };
    const times = () => { let v = value(); while (e[at] === '*' || e[at] === '/') v = e[at++] === '*' ? v * value() : v / value(); return v; };
    const add = () => { let v = times(); while (e[at] === '+' || e[at] === '-') v = e[at++] === '+' ? v + times() : v - times(); return v; };
    const v = add();
    return at === e.length && Number.isFinite(v) ? tidy(v) : null;
  }
  const u = before.match(/(?<![\d.])(\d+(?:\.\d+)?) ?([a-z]{1,2}) to ([a-z]{1,2})$/i);
  if (!u) return null;
  const n = +u[1], from = u[2].toLowerCase(), to = u[3].toLowerCase();
  if (from === 'c' && to === 'f') return ` = ${tidy(n * 9 / 5 + 32)} f`;
  if (from === 'f' && to === 'c') return ` = ${tidy((n - 32) * 5 / 9)} c`;
  const units = [{ mm: .001, cm: .01, m: 1, km: 1000, in: .0254, ft: .3048, yd: .9144, mi: 1609.344 }, { mg: .001, g: 1, kg: 1000, oz: 28.349523125, lb: 453.59237 }, { ml: 1, l: 1000 }];
  const kind = units.find(k => from in k && to in k);
  return kind ? ` = ${tidy(n * kind[from] / kind[to])} ${to}` : null;
}
const tidy = v => String(+v.toFixed(8));

/** One letter with its signs goes at once, so no stray sign or invisible joiner stays behind. */
function lastUnit(text) {
  const parts = 'Segmenter' in Intl ? [...new Intl.Segmenter('si', { granularity: 'grapheme' }).segment(text)].map(s => s.segment) : [...text];
  return parts.at(-1)?.length ?? 0;
}

export class Keyboard {
  /** options: theme, words (may come later), change(text, typed), touch(element, byPerson) */
  constructor(el, options) {
    Object.assign(this, { el, words: null, change() {}, touch() {}, text: '', typed: '', sinhala: true, shift: 0, page: 'letters' }, options);
    el.classList.add('kb');
    el.innerHTML = '<div class="bar"></div><div class="keys"></div>';
    [this.bar, this.field] = el.children;
    this.setTheme(this.theme);
    this.build();
    this.listen();
  }

  setTheme(theme) { this.theme = theme; wear(this.el, theme); }

  // ---- what is on the keys ----

  build() {
    const keys = [], add = (x, y, w, h, o) => keys.push({ x, y, w, h, ...o });
    const from = [9, 81, 225], top = 196;
    if (this.page === 'letters') LATIN.forEach((row, r) => [...row].forEach((c, i) => add(from[r] + i * 144, top + r * 191, 126, 150, { code: c, letter: true, sign: SIGNS[r][i] })));
    else SYMBOLS.forEach((row, r) => row.forEach((c, i) => add((r === 2 ? 225 : 9) + i * (r === 2 ? 126 : 144), top + r * 191, r === 2 ? 110 : 126, 150, { code: c, label: c })));
    add(20, top + 382, 184, 150, this.page === 'letters' ? { code: 'shift', icon: 'shift', flat: true } : { code: 'none', label: '', small: true, flat: true });
    add(1236, top + 382, 184, 150, { code: 'delete', icon: 'delete', flat: true });
    const y = top + 573;
    add(20, y, 184, 150, this.page === 'letters' ? { code: 'symbols', icon: 'symbols', flat: true } : { code: 'symbols', label: 'ABC', small: true, flat: true });
    add(212, y, 150, 150, { code: 'smile', icon: 'smile', flat: true });
    add(369, y, 126, 150, { code: 'lang', small: true });
    add(513, y, 558, 150, { code: ' ', small: true });
    add(1085, y, 140, 150, { code: '.', label: '.', flat: true });
    add(1236, y, 184, 150, { code: 'enter', icon: 'done', flat: true });
    this.field.innerHTML = keys.map(k => `<div class="key${k.flat ? ' flat' : ''}${k.small ? ' small' : ''}" data-code="${k.code.replace('"', '&quot;')}" style="left:${k.x / 14.4}%;top:${k.y / 9.5}%;width:${k.w / 14.4}%;height:${k.h / 9.5}%;--x:${(k.x + k.w / 2) / 1440}">`
      + (k.icon ? svg(ICON[k.icon]) : `<b>${k.label ?? ''}</b>`) + (k.letter ? `<i data-sign="${k.sign.replace('"', '&quot;')}"></i>` : '') + '</div>').join('');
    this.key = new Map([...this.field.children].map(k => [k.dataset.code, k]));
    this.label();
  }

  /** Letters, hints and lights after every change. */
  label() {
    if (this.page === 'letters') for (const c of 'qwertyuiopasdfghjklzxcvbnm') {
      const k = this.key.get(c), shown = this.shift ? c.toUpperCase() : c, makes = this.sinhala && this.typed ? combination(this.typed, shown) : null;
      k.firstChild.textContent = shown;
      k.lastChild.textContent = this.sinhala ? makes ?? meaning(shown) ?? '' : k.lastChild.dataset.sign;
      k.classList.toggle('on', makes !== null);
    }
    const shift = this.key.get('shift');
    if (shift) { shift.innerHTML = svg(this.shift === 2 ? ICON.caps : ICON.shift); shift.classList.toggle('on', this.shift > 0); }
    this.key.get(' ').firstChild.textContent = this.sinhala ? 'සිංහල' : 'English';
    this.key.get('lang').firstChild.textContent = this.sinhala ? 'En' : 'සි';
  }

  update() {
    let list = [], shown = '';
    this.sum = null;
    if (this.typed) {
      const s = suggest(this.words, this.typed);
      ({ shown, list } = s);
      if (SHORTCUTS[this.typed]) list = [SHORTCUTS[this.typed], ...list];
    } else {
      this.sum = calculate(this.text);
      const last = this.text.match(/[a-z]+$/i)?.[0].toLowerCase();
      if (this.sum !== null) list = [this.sum.trim()];
      else if (last && SHORTCUTS[last]) list = [SHORTCUTS[last]];
    }
    this.shown = shown;
    const main = list.indexOf(shown);
    this.bar.classList.toggle('full', list.length > 0);
    this.bar.innerHTML = list.length ? list.slice(0, 7).map((w, i) => `<span class="word${i === (this.sum !== null || SHORTCUTS[this.typed] ? 0 : main) ? ' main' : ''}">${w.replace(/&/g, '&amp;').replace(/</g, '&lt;')}</span>`).join('')
      : TOOLS.map((t, i) => `<span class="tool" style="--x:${(i + .5) / 7}">${svg(t)}</span>`).join('');
    this.bar.scrollLeft = 0;
    this.list = list;
    this.label();
    this.change(this.text + shown, this.typed);
  }

  // ---- writing ----

  press(code, byPerson = false) {
    const k = this.key.get(code.toLowerCase());
    if (k) { k.classList.add('down'); clearTimeout(k.up); k.up = setTimeout(() => k.classList.remove('down'), 130); this.touch(k, byPerson); }
    this.write(code);
  }

  write(code) {
    if (code === 'delete') this.back();
    else if (code === 'shift') this.shift = (this.shift + 1) % 3;
    else if (code === 'lang') { this.finish(); this.sinhala = !this.sinhala; }
    else if (code === 'symbols') { this.finish(); this.page = this.page === 'letters' ? 'symbols' : 'letters'; this.build(); }
    else if (code === 'smile') { this.finish(); this.text += ['😄', '🇱🇰', '☕', '🥥', '🐘', '🏏'][this.smiles = ((this.smiles ?? -1) + 1) % 6]; }
    else if (code === ' ') this.space();
    else if (code === 'enter') { this.finish(); }
    else if (code !== 'none') this.letter(code);
    this.update();
  }

  letter(c) {
    if (this.shift && c.length === 1) c = c.toUpperCase();
    if (this.shift === 1) this.shift = 0;
    if (this.sinhala && (/^[a-z]$/i.test(c) || c >= 'ං' && c <= 'ෆ')) this.typed += c;
    else { this.finish(); this.text += c; }
    if (this.text.length + this.typed.length > 60) { this.text = this.text.slice(-40); }
  }

  finish() {
    if (this.typed) this.text += suggest(this.words, this.typed).shown;
    this.typed = '';
  }

  space() {
    const last = (this.typed || this.text.match(/[a-z]+$/i)?.[0] || '').toLowerCase();
    if (SHORTCUTS[last]) {
      if (!this.typed) this.text = this.text.slice(0, -last.length);
      this.typed = '';
      this.text += SHORTCUTS[last];
    } else if (this.sum && !this.typed) this.text += this.sum;
    else this.finish();
    if (this.text) this.text += ' ';
  }

  back() {
    if (this.typed) this.typed = this.typed.slice(0, -1);
    else this.text = this.text.slice(0, this.text.length - lastUnit(this.text));
  }

  choose(i) {
    const w = this.list[i], last = this.text.match(/[a-z]+$/i)?.[0] ?? '';
    if (this.sum !== null) this.text += this.sum;
    else { if (!this.typed && SHORTCUTS[last.toLowerCase()]) this.text = this.text.slice(0, -last.length); this.text += w + ' '; }
    this.typed = '';
    this.update();
  }

  deleteWord() { this.finish(); this.gone = this.text; this.text = this.text.replace(/\S+\s*$/, ''); this.gone = this.gone.slice(this.text.length); this.update(); }
  restore() { if (this.gone) { this.text += this.gone; this.gone = ''; this.update(); } }
  clear() { this.text = this.typed = ''; this.update(); }

  // ---- fingers ----

  listen() {
    const fingers = new Map();
    this.el.addEventListener('pointerdown', e => {
      if (e.button) return;
      const word = e.target.closest('.word');
      if (word) { fingers.set(e.pointerId, { word, x: e.clientX, y: e.clientY }); return; }
      const key = e.target.closest('.key');
      if (!key) return;
      const f = { key, code: key.dataset.code, x: e.clientX, y: e.clientY };
      fingers.set(e.pointerId, f);
      key.classList.add('down');
      this.touch(key, true);
      if (e.pointerType === 'touch') navigator.vibrate?.(8);
      if (f.code === 'delete') { f.hold = setTimeout(() => { f.again = setInterval(() => { this.write('delete'); f.used = true; }, 70); }, 380); return; }
      if (this.page === 'letters' && /^[a-z]$/.test(f.code)) f.hold = setTimeout(() => this.openChoices(f), 360);
    });
    const end = (e, done) => {
      const f = fingers.get(e.pointerId);
      if (!f) return;
      fingers.delete(e.pointerId);
      clearTimeout(f.hold); clearInterval(f.again);
      const dx = e.clientX - f.x, dy = e.clientY - f.y;
      if (f.word) { if (done && Math.hypot(dx, dy) < 12) { this.touch(f.word, true); this.choose([...this.bar.children].indexOf(f.word)); } return; }
      f.key.classList.remove('down');
      if (f.choices) { const c = f.choices.querySelector('.on')?.textContent; f.choices.remove(); if (done && c) this.write(c); return; }
      if (!done || f.used) return;
      const far = this.el.clientWidth * 0.12;
      if (f.code === ' ' && Math.abs(dx) > far) this.write('lang');
      else if (dx < -far * 1.6 && Math.abs(dy) < -dx / 2) this.deleteWord();
      else if (Math.hypot(dx, dy) < 22) this.write(f.code);
    };
    addEventListener('pointerup', e => end(e, true));
    addEventListener('pointercancel', e => end(e, false));
    addEventListener('pointermove', e => {
      const f = fingers.get(e.pointerId);
      if (f?.choices) this.pickChoice(f, e.clientX);
      else if (f && Math.hypot(e.clientX - f.x, e.clientY - f.y) > 22) clearTimeout(f.hold);
    });
    this.el.addEventListener('contextmenu', e => e.preventDefault());
  }

  /** Hold a key: every Sinhala letter that belongs to it. */
  openChoices(f) {
    const box = document.createElement('div'), all = this.sinhala ? [...MORE[f.code]] : [f.key.lastChild.dataset.sign];
    box.className = 'choices';
    box.innerHTML = all.map(c => `<span>${c}</span>`).join('');
    box.style.top = f.key.style.top;
    this.field.append(box);
    const r = f.key.getBoundingClientRect(), p = this.field.getBoundingClientRect(), w = box.offsetWidth;
    box.style.left = Math.max(4, Math.min(p.width - w - 4, r.left - p.left + r.width / 2 - w / all.length / 2)) + 'px';
    f.choices = box;
    this.pickChoice(f, f.x);
  }
  pickChoice(f, x) {
    const all = [...f.choices.children], r = f.choices.getBoundingClientRect(), at = Math.floor((x - r.left) / r.width * all.length);
    all.forEach((c, i) => c.classList.toggle('on', i === Math.max(0, Math.min(all.length - 1, at))));
  }
}

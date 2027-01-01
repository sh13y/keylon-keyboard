import { Lexicon, readings, suggest, careful } from './engine.js';
import { THEMES, themeCalled, backdrop, backdrop2 } from './themes.js';
import { Keyboard, calculate } from './keyboard.js';
import { Stars } from './stars.js';

const $ = id => document.getElementById(id), all = (q, from = document) => [...from.querySelectorAll(q)];
const still = matchMedia('(prefers-reduced-motion: reduce)').matches;
const clamp = (v, a = 0, b = 1) => Math.min(b, Math.max(a, v)), ease = t => t * t * (3 - 2 * t);
const wait = ms => new Promise(done => setTimeout(done, ms));
let words = null, stars = null;

// ---- the landscape ----

{
  const rock = 'M70,760 C92,690 104,640 118,560 C126,500 128,452 142,392 C148,352 152,300 166,246 C170,214 176,186 196,170 C214,158 236,160 262,152 C300,140 332,146 372,134 C420,122 452,128 498,118 C540,110 566,122 606,120 C640,120 664,128 690,146 C712,160 716,196 724,232 C730,276 726,318 736,366 C744,414 760,452 770,504 C782,566 806,620 830,676 C842,706 850,734 858,760 Z';
  const streaks = Array.from({ length: 26 }, (_, i) => { const x = 150 + i * 23 + (i * 31) % 13, y = 175 + (i * 97) % 190, long = 90 + (i * 71) % 260, lean = (x - 430) * .12;
    return `<path d="M${x},${y} c${4 - i % 7},${long * .3} ${i % 5 - 3},${long * .6} ${lean},${long}" stroke="${i % 4 ? '#1d0d26' : '#f0a07c'}" stroke-opacity="${i % 4 ? .16 : .1}" stroke-width="${3 + (i * 7) % 9}" stroke-linecap="round" fill="none"/>`; }).join('');
  const trees = Array.from({ length: 34 }, (_, i) => `<circle cx="${190 + i * 15.4}" cy="${166 - Math.sin(i / 33 * 2.6) * 40 + (i * 37) % 9}" r="${6 + (i * 23) % 9}"/>`).join('');
  document.querySelector('.rock').innerHTML = `<defs><linearGradient id="r1"><stop stop-color="#B4566A"/><stop offset=".22" stop-color="#7A3550"/><stop offset="1" stop-color="#24122E"/></linearGradient>
    <linearGradient id="r2" x2="0" y2="1"><stop offset=".55" stop-color="#6D2F5C" stop-opacity="0"/><stop offset="1" stop-color="#8d3f63"/></linearGradient><clipPath id="r3"><path d="${rock}"/></clipPath></defs>
    <g fill="#2A1236">${trees}</g><path d="${rock}" fill="url(#r1)"/><g clip-path="url(#r3)">${streaks}</g><path d="${rock}" fill="url(#r2)"/>`;
  let seed = 7;
  const any = (a, b) => a + (seed = (seed * 16807) % 2147483647) / 2147483647 * (b - a);
  const canopy = (y, r, colour) => { let d = ''; for (let x = -40; x < 1660; x += 30) { const q = any(r * .6, r), cy = y + any(-18, 18); d += `M${x - q},${cy}a${q},${q * 1.05} 0 1 1 ${2 * q},0V420H${x - q}z`; } return `<path d="${d}" fill="${colour}"/>`; };
  document.querySelector('.jungle').innerHTML = canopy(70, 52, '#4A1F4B') + canopy(118, 56, '#2A1236') + canopy(190, 60, '#150A1E');
  const ridge = (x, base, k) => 420 * (base - .1 * (.5 * Math.sin(x * 5.03 + k * 1.7) + .3 * Math.sin(x * 10.7 + k * 2.9) + .12 * Math.sin(x * 21.4 + k)));
  const along = (base, k, more = 0, flat = 1) => Array.from({ length: 73 }, (_, i) => `${i ? 'L' : 'M'}${i * 20},${(ridge(i / 72, base, k) * flat + 420 * base * (1 - flat) + more).toFixed(1)}`).join('');
  document.querySelector('.hills').innerHTML = [['#9CC79C', .2], ['#6FAE7C', .34], ['#45915C', .5], ['#2A7345', .66], ['#17532F', .84]].map(([c, base], k) => `<path d="${along(base, k + 1)}V420H0z" fill="${c}"/>`
    + (k > 1 && k < 4 ? [1, 2, 3, 4, 5].map(r => `<path d="${along(base, k + 1, r * 12, 1 - r * .1)}" fill="none" stroke="#0A2E18" stroke-opacity=".26" stroke-width="2.4"/>`).join('') : '')).join('');
}

// ---- the first screen ----

const out = $('out'), text = out.querySelector('.text'), hero = $('hero');
let visitor = false;                                     // somebody is typing, so the demonstration stops

/** As large as it can be and still fit. Long sentences get two lines. */
function fit() {
  text.style.fontSize = '';
  text.style.maxWidth = '';
  const room = out.clientWidth - 24, wide = text.offsetWidth;
  if (wide <= room) return;
  const one = room / wide;
  if (one > .5) text.style.fontSize = one * 100 + '%';
  else { text.style.fontSize = Math.max(28, Math.min(50, one * 185)) + '%'; text.style.maxWidth = room + 'px'; }
}
function ripple(el) {
  if (!stars?.gl) return;
  const r = el.getBoundingClientRect();
  stars.ripple(r.left + r.width / 2, r.top);
}
function takeOver() {
  if (visitor) return;
  visitor = true;
  first.text = first.typed = '';
  $('means').textContent = '';
  $('nudge').classList.add('off');
}
const first = new Keyboard($('keyboard'), {
  theme: { ...themeCalled('Sigiriya'), top: '#FFFFFF33', bottom: '#FFFFFF1F' },
  change(now, typed) {
    text.textContent = now;
    $('typed').textContent = typed;
    $('copy').hidden = $('clear').hidden = !visitor || !now;
    fit();
  },
  touch(el, byPerson) { if (byPerson) takeOver(); ripple(el); }
});
$('copy').onclick = async () => {
  first.finish(); first.update();
  try { await navigator.clipboard.writeText(first.text.trim()); $('copy').textContent = 'Copied'; } catch { $('copy').textContent = 'Could not copy'; }
  setTimeout(() => { $('copy').textContent = 'Copy'; }, 1600);
};
$('clear').onclick = () => { first.clear(); out.focus(); };

const LINES = [['kohomada', 'How are you?'], ['thee ekak bomuda', 'Shall we have a tea?'], ['aayuboovan', 'Hello, the polite way'], ['mata salli naee', 'I have no money'], ['badagini', 'Hungry. Literally “stomach fire”']];
async function demonstrate() {
  for (let n = 0; !visitor; n = (n + 1) % LINES.length) {
    const [keys, means] = LINES[n];
    first.clear();
    $('means').textContent = '';
    for (const c of keys) {
      while (!visitor && (document.hidden || scrollY > innerHeight * .8)) await wait(400);
      if (visitor) return;
      first.press(c);
      await wait(c === ' ' ? 260 : 165);
    }
    await wait(250);
    if (visitor) return;
    $('means').textContent = means;
    await wait(3400);
  }
}

// ---- themes ----

const looks = $('looks'), rail = $('rail');
let chosen = null, picked = false;
const second = new Keyboard($('keyboard2'), {
  theme: themeCalled('Sunset'),
  change(now) { $('theme-name').textContent = now || chosen?.name || ''; },
  touch(el, byPerson) { if (byPerson) picked = true; }
});
function dress(theme) {
  chosen = theme;
  second.setTheme(theme);
  const [back, over] = all('.behind');
  back.style.background = backdrop(theme);
  over.style.background = backdrop2(theme);
  over.style.display = theme.back2 ? '' : 'none';
  looks.style.setProperty('--ink', theme.text);
  looks.style.setProperty('--accent', theme.accent);
  if (!second.text && !second.typed) $('theme-name').textContent = theme.name;
  for (const b of rail.children) b.setAttribute('aria-pressed', b.theme === theme);
}
for (const theme of THEMES) {
  const b = document.createElement('button');
  b.type = 'button'; b.theme = theme; b.title = theme.name;
  b.setAttribute('aria-label', theme.name);
  b.style.background = backdrop(theme);
  b.style.setProperty('--chip', theme.rgb ? 'hsl(190 100% 60%)' : theme.keys === 'raised' || theme.keys === 'flat' ? theme.top : theme.edge);
  b.innerHTML = '<span></span><span></span>';
  b.onclick = () => { picked = true; dress(theme); };
  rail.append(b);
}
dress(themeCalled('Sunset'));
const SHOW = ['Sunset', 'Neon cells', 'Lagoon', 'Candy', 'Animated RGB', 'Palm beach', 'Honey', 'Shadow LED', 'Classic light', 'Violet', 'Deep sea', 'Lime', 'Dusk'];
let show = 0;
setInterval(() => { if (!picked && !still && !document.hidden && seen(looks) > .6) dress(themeCalled(SHOW[show = (show + 1) % SHOW.length])); }, 2600);

// ---- a real keyboard works too ----

const seen = el => { const r = el.getBoundingClientRect(); return clamp((Math.min(innerHeight, r.bottom) - Math.max(0, r.top)) / Math.min(innerHeight, r.height)); };
addEventListener('keydown', e => {
  if (e.ctrlKey || e.metaKey || e.altKey || e.isComposing || e.target.closest?.('input')) return;
  if ((e.key === ' ' || e.key === 'Enter') && e.target.closest?.('button, a')) return;
  const kb = seen(hero) > .55 ? first : seen($('keyboard2')) > .6 ? second : null;
  if (!kb) return;
  const busy = kb === first ? visitor && (kb.text || kb.typed) : kb.text || kb.typed;
  const code = e.key === 'Backspace' ? 'delete' : e.key === 'Enter' ? 'enter' : e.key.length === 1 ? e.key : null;
  if (code === null || (code === ' ' || code === 'enter' || code === 'delete') && !busy) return;      // an empty space still scrolls the page
  e.preventDefault();
  if (kb === first) takeOver(); else picked = true;
  if (/^[A-Z]$/.test(code) && !kb.shift) kb.shift = 1;
  kb.press(code);
});

// ---- the island ----

const island = $('island'), tip = $('tip'), narrow = $('narrow'), spell = all('.spell span');
const matches = typed => { const found = new Set(), best = words.pick(readings(typed), careful(typed), i => found.add(i)); return { best, found: [...found].sort((a, b) => words.weight(b) - words.weight(a)) }; };
let step = -1, counting = 0, label = null, steps = [], mine = null;

function showTip(i) { if (!stars?.gl) return; label = i; tip.classList.toggle('on', i !== null); if (i !== null) tip.textContent = words.word(i); }
function countTo(n) {
  const from = +$('count').textContent.replace(/\D/g, ''), start = performance.now(), me = ++counting;
  const tick = now => { if (me !== counting) return; const t = still ? 1 : clamp((now - start) / 420); $('count').textContent = Math.round(from + (n - from) * ease(t)).toLocaleString('en'); if (t < 1) requestAnimationFrame(tick); };
  requestAnimationFrame(tick);
}
/** Which lights are on depends on how far down the reader is. */
function islandStep() {
  if (!words) return;
  const r = narrow.getBoundingClientRect(), h = innerHeight, yours = $('yours').getBoundingClientRect(), winner = $('winner').getBoundingClientRect();
  let now = 0;
  if (yours.top < h * .55) now = 'yours';
  else if (winner.top < h * .6) now = 'winner';
  else if (r.top < h * .35) now = 1 + Math.min(6, Math.floor(clamp((h * .35 - r.top) / (r.height - h * .75)) * 7));
  if (now === step) return;
  step = now;
  spell.forEach((s, i) => s.classList.toggle('on', now === 'winner' || now === 'yours' || i < now));
  showTip(null);
  if (now === 0) stars.light(null);
  else if (now === 'winner') { stars.light([steps[6].found[0]]); showTip(steps[6].found[0]); }
  else if (now === 'yours') lookUp();
  else { stars.light(steps[now - 1].found); countTo(steps[now - 1].found.length); }
}
function lookUp() {
  const typed = $('try').value.toLowerCase().replace(/[^a-z]/g, '');
  if (!words) return;
  if (!typed) { stars.light(null); showTip(null); $('answer').textContent = $('left').textContent = ''; return; }
  mine = matches(typed);
  const whole = mine.found.find(i => words.word(i) === mine.best);
  stars.light(mine.found);
  showTip(whole ?? null);
  $('answer').textContent = mine.best;
  $('left').textContent = mine.found.length === 0 ? 'Not among the 40,000, so Keylon writes it by ear.' : mine.found.length === 1 ? 'One word fits.' : mine.found.length.toLocaleString('en') + ' words fit.';
}
$('try').oninput = lookUp;
$('words').addEventListener('pointermove', e => point(e));
$('words').addEventListener('pointerdown', e => point(e));
function point(e) {
  if (!stars?.gl || stars.state.gather < .98 || step === 'winner') return;
  const i = stars.nearest(e.clientX, e.clientY, e.pointerType === 'touch' ? 26 : 14);
  if (i >= 0) showTip(i); else if (step !== 'yours') showTip(null);
}

// ---- small jobs ----

const sum = $('sum-in');
function work() {
  const v = sum.value, short = { gm: 'Good morning!', gn: 'Good night!', kk: 'Keylon Keyboard' }[v.trim().toLowerCase()];
  $('sum-out').textContent = short ? '→ ' + short : calculate(v) ?? '';
  if (!CSS.supports('field-sizing', 'content')) sum.style.width = Math.max(2, v.length * .56) + 'em';
}
sum.oninput = work;
$('sum').onsubmit = e => e.preventDefault();
for (const b of all('.tries button')) b.onclick = () => { sum.value = b.textContent; work(); };
work();

// ---- gestures ----

const pad = new Keyboard($('keyboard3'), { theme: themeCalled('Tea') }), finger = $('touch'), padText = $('pad-text'), gestures = all('#gestures button');
pad.update();
let gesture = 0, playing = 0;
const write = (before, after = '') => { padText.replaceChildren(before, Object.assign(document.createElement('span'), { className: 'caret' }), after); };
const SENTENCE = 'හෙට උදේ 8ට එන්න';
/** Moves the finger from one place to another, in parts of the keyboard. */
async function slide(from, to, ms, each) {
  const box = finger.parentElement, at = t => { const x = from[0] + (to[0] - from[0]) * t, y = from[1] + (to[1] - from[1]) * t; finger.style.transform = `translate(${x * box.clientWidth}px, ${y * box.clientHeight}px)`; };
  const me = playing;
  at(0);
  finger.animate([{ opacity: 0, scale: 1.5 }, { opacity: 1, scale: 1 }], { duration: 250, fill: 'forwards' });
  await wait(420);
  for (let start = performance.now(), t = 0; t < 1 && me === playing;) { await new Promise(requestAnimationFrame); t = clamp((performance.now() - start) / ms); at(ease(t)); each?.(ease(t)); }
  if (me !== playing) return;
  await wait(160);
  finger.animate([{ opacity: 1, scale: 1 }, { opacity: 0, scale: 1.3 }], { duration: 220, fill: 'forwards' });
}
const PLAY = [
  async () => { pad.sinhala = true; pad.label(); write(SENTENCE); await slide([.42, .88], [.68, .88], 620); pad.sinhala = false; pad.label(); await wait(1000); await slide([.68, .88], [.42, .88], 620); pad.sinhala = true; pad.label(); },
  async () => { write(SENTENCE); const n = SENTENCE.length, stops = [...SENTENCE].reduce((a, c, i) => (/[\u0DCA-\u0DDF\u200D]/.test(SENTENCE[i + 1] ?? '') ? a : [...a, i + 1]), [0]); await slide([.66, .88], [.38, .88], 1800, t => { const at = stops[Math.round((stops.length - 1) * (1 - t * .6))] ?? n; write(SENTENCE.slice(0, at), SENTENCE.slice(at)); }); },
  async () => { write(SENTENCE); await slide([.86, .47], [.3, .47], 620); write(SENTENCE.replace(/\S+$/, '')); },
  async () => { write(SENTENCE.replace(/\S+$/, '')); await slide([.5, .3], [.5, .76], 560); write(SENTENCE); }
];
async function play(n, byPerson) {
  gesture = n;
  const me = ++playing;
  gestures.forEach((b, i) => b.setAttribute('aria-pressed', i === n));
  if (still && !byPerson) { write(SENTENCE); return; }
  await PLAY[n]();
  await wait(1500);
  while (me === playing && (document.hidden || seen(document.querySelector('.pad')) < .4)) await wait(300);
  if (me === playing && !still) play((n + 1) % 4);
}
gestures.forEach((b, i) => { b.onclick = () => play(i, true); });
write(SENTENCE);
new IntersectionObserver((e, me) => { if (e[0].isIntersecting) { me.disconnect(); play(0); } }, { threshold: .4 }).observe(document.querySelector('.pad'));

// ---- the story ----

const tale = $('story-title');
tale.setAttribute('aria-label', tale.textContent);
tale.innerHTML = tale.textContent.split(' ').map(w => `<span aria-hidden="true">${w}</span>`).join(' ');
const squares = (id, n, wrong) => { $(id).innerHTML = Array.from({ length: n }, (_, i) => `<i class="${wrong(i) ? 'bad' : ''}" style="transition-delay:${i * 12}ms"></i>`).join(''); };
squares('before', 36, i => i < 23);
squares('after', 100, i => i === 99);
if (!still) for (const id of ['before', 'after']) {
  $(id).style.setProperty('--s', 0);
  new IntersectionObserver((e, me) => { if (e[0].isIntersecting) { me.disconnect(); $(id).style.setProperty('--s', 1); } }, { threshold: .3 }).observe($(id));
}

// ---- every frame ----

const [sun, rocks, jungle] = ['.sun', '.rock', '.jungle'].map(q => hero.querySelector(q));
let mx = 0, goal = 0, before = performance.now(), last = -1;
addEventListener('pointermove', e => { if (e.pointerType === 'mouse') goal = (e.clientX / innerWidth - .5) * -26; }, { passive: true });
function frame(now) {
  requestAnimationFrame(frame);
  const passed = Math.min(.05, (now - before) / 1000), h = innerHeight, y = scrollY;
  before = now;
  const part = $('words').getBoundingClientRect(), end = $('get').getBoundingClientRect(), onSky = part.bottom > 0, atEnd = end.top < h;
  if (!onSky) tip.style.visibility = 'hidden';
  if (!onSky && !atEnd && last === y) { spin(now); return; }
  last = y;
  const down = clamp(y / h);
  if (down < 1 && !still) {
    mx += (goal - mx) * .06;
    sun.style.transform = `translate3d(0, ${(down * h * .4).toFixed(1)}px, 0)`;
    rocks.style.transform = `translate3d(${(-mx * .5).toFixed(2)}px, 0, 0)`;
    jungle.style.transform = `translate3d(${(-mx).toFixed(2)}px, 0, 0)`;
  }
  if (onSky) $('dusk').style.opacity = (1 - ease(clamp(down * 1.15))).toFixed(3);
  document.querySelector('.gold').style.opacity = onSky ? 0 : 1;
  if (onSky) islandStep();
  if (stars?.gl && (onSky || atEnd)) {
    const s = stars.state, i = island.getBoundingClientRect(), m = $('mark').getBoundingClientRect();
    s.lift = still ? 0 : Math.min(y, h) * .5;
    s.night = ease(down);
    s.gather = still ? +(part.top < h * .5) : clamp((h * .72 - part.top) / (h * .95));
    s.island = [i.left + i.width / 2, i.top + i.height / 2, i.height];
    s.mark = [m.left + m.width / 2, m.top + m.height / 2, m.height];
    s.logo = atEnd && !onSky ? still ? 1 : clamp((h * .8 - end.top) / (h * .75)) : 0;
    stars.draw(still ? 0 : now / 1000, passed);
    if (label !== null && onSky) { const [px, py] = stars.place(label), half = tip.offsetWidth / 2; tip.style.transform = `translate(${clamp(px, half + 8, innerWidth - half - 8) - half}px, ${py - tip.offsetHeight - 14}px)`; }
    tip.style.visibility = onSky && s.gather > .9 && part.bottom > h * .4 ? '' : 'hidden';
  }
  if (!still) {
    const t = tale.getBoundingClientRect(), n = tale.children.length;
    if (t.top < h && t.bottom > 0) { const p = clamp((h * .86 - t.top) / (h * .5 + t.height * .5)) * (n + 3); [...tale.children].forEach((w, i) => w.style.setProperty('--o', (.14 + .86 * clamp((p - i) / 3)).toFixed(2))); }
  }
  spin(now);
}
function spin(now) { if (chosen?.rgb && !still) $('keyboard2').style.setProperty('--turn', (now / 14 % 360).toFixed(0)); }
addEventListener('resize', () => { stars?.resize(); fit(); last = -1; });

// ---- start ----

const [dictionary, outline] = await Promise.all([fetch('site/si.words').then(r => r.arrayBuffer()), fetch('site/island.json').then(r => r.json()), document.fonts.load('800 80px Abhaya', 'කa').catch(() => {})]);
words = first.words = second.words = new Lexicon(dictionary);
try { stars = new Stars($('stars'), words, outline); } catch (e) { console.warn(e); }
if (!stars?.gl) stars = { light() {}, ripple() {}, resize() {}, draw() {}, state: {} };
steps = [1, 2, 3, 4, 5, 6, 7].map(n => matches('puluwan'.slice(0, n)));
second.update();
requestAnimationFrame(frame);
if (still) { first.text = ''; for (const c of 'kohomada') first.write(c); $('means').textContent = LINES[0][1]; } else demonstrate();

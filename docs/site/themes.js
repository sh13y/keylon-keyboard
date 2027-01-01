// The looks of the app, from app/src/main/java/lk/offline/keyboard/Theme.java. Colours are #RRGGBB or #RRGGBBAA.

const rows = { Lagoon: ['#008B8B', '#004B4B'], Raspberry: ['#FF0066', '#85003A'], Olive: ['#5A8400', '#2C4200'], Violet: ['#7B2FF7', '#35106F'],
  Ocean: ['#0077C8', '#003358'], Ember: ['#F06000', '#7A2E00'], Tea: ['#2E8B57', '#0E3B22'], Cocoa: ['#8D5A3B', '#3B2216'], Slate: ['#546E7A', '#1F2A30'] };
const gradients = { 'Mint sky': ['#B8F0A0', '#6FCBFF'], Reef: ['#00C9A7', '#0092B4'], Candy: ['#CDEBF8', '#F08FC0'], Sunset: ['#FFA64D', '#D6336C'],
  Grape: ['#8E54E9', '#4776E6'], Night: ['#2B3260', '#0B0D17'], Rose: ['#F9A8B8', '#B84C73'], Lime: ['#E3F56A', '#4FC46A'], Honey: ['#FFE29A', '#FF9F43'] };
const colours = { Ruby: '#AD1352', Aqua: '#80DEEA', Peach: '#FFCC99', Indigo: '#4527A0', Forest: '#1B5E3A', Blue: '#0D5C9E', Maroon: '#7B1530', Saffron: '#F2A324', Graphite: '#37474F' };
const pastelRows = { Pink: ['#F79AC4', '#FFB8E0'], Mint: ['#9CDD9B', '#C2FFC4'], Lilac: ['#CFA3F7', '#DDC1FF'], Sky: ['#9CCBF5', '#C9E6FF'], Butter: ['#EFDA80', '#FFF3B8'], Coral: ['#F7AFA0', '#FFD3C9'] };
const pastels = { Blush: '#F3C9E0', Dew: '#D6F2DC', Iris: '#C9D8FC', Sand: '#EFE3D8', Lavender: '#DCCFF7', Lemon: '#F9F3B0' };
const pictures = ['Tea hills', 'Sigiriya', 'Palm beach', 'Deep sea', 'Network', 'Meteors', 'Neon cells', 'Blue smoke', 'Stardust'];
const moving = { Orchid: ['#7D3C6E', '#8B1480', '#4A2CA8', '#1B1F9C'], Lava: ['#B35A38', '#C24A1E', '#D97706', '#B91C1C'], Deep: ['#4A2A86', '#3B2A9C', '#0E2BA8', '#0A6BB2'],
  Spring: ['#14B39A', '#CBFF70', '#2BC0E4', '#EAECC6'], Dusk: ['#FFA860', '#C95FA8', '#F857A6', '#FF7858'], River: ['#4F9C8A', '#35596B', '#2F7D92', '#23405E'] };

const rgb = h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16));
const blend = (a, b, t) => '#' + rgb(a).map((v, i) => Math.round(v * (1 - t) + rgb(b)[i] * t).toString(16).padStart(2, '0')).join('');
function luminance(h) {
  const c = rgb(h).map(v => (v /= 255) <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4);
  return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2];
}
const contrast = (a, b) => { const x = luminance(a), y = luminance(b); return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05); };
const GOLD = '#FFB627', CYAN = '#00EEFF';

function seeThrough(t) {
  const bright = luminance(t.middle) > 0.26;
  return { ...t, keys: 'flat', text: bright ? '#1B1B1D' : '#FFFFFF', top: bright ? '#FFFFFFB8' : '#FFFFFF38', bottom: bright ? '#FFFFFF9C' : '#FFFFFF2A', down: bright ? '#00000040' : '#FFFFFF78' };
}
const raised = (name, back, [top, bottom, edge, down, text], more) => ({ name, group: 'Special', back: [back], middle: back, keys: 'raised', top, bottom, edge, down, text, ...more });
const led = (name, keys, colour, more) => ({ name, group: 'LED', back: ['#000000'], middle: '#000000', keys, top: '#0B0B0B', bottom: '#0B0B0B', edge: colour, text: colour,
  accent: blend(colour, '#FFFFFF', 0.55), down: colour + '55', ...more });
const named = (list, make) => Object.entries(list).map(([name, c]) => seeThrough({ name, ...make(c) }));

export const THEMES = [
  raised('Classic', '#313131', ['#6B6B6B', '#505050', '#141414', '#8C8C8C', '#F2F2F2']),
  raised('Cupertino', '#D1D4DB', ['#FFFFFF', '#FFFFFF', '#8A8D93', '#B4B8C1', '#000000'], { special: '#ACB1BC', radius: 22 }),
  raised('Classic light', '#D5D8DD', ['#FFFFFF', '#F7F8FA', '#9AA0A8', '#B9BFC8', '#1D1F22']),
  raised('Black', '#000000', ['#2E2E2E', '#1F1F1F', '#000000', '#555555', '#F0F0F0']),
  raised('Neon', '#0B0B16', ['#1D1D36', '#151528', '#B03CFF', '#35356A', '#5CFFE1'], { accent: '#FF6BE8' }),
  led('Animated RGB', 'stroke', '#FFFFFF', { rgb: true }), led('Shadow LED', 'glow', CYAN), led('Stroke LED', 'stroke', CYAN), led('Simple LED', 'none', CYAN),
  ...named(rows, c => ({ group: 'Gradient rows', bands: true, back: [0, 1, 2, 3, 4].map(i => blend(c[0], c[1], i / 4)), middle: blend(c[0], c[1], 0.5) })),
  ...named(gradients, c => ({ group: 'Gradient', back: c, middle: blend(c[0], c[1], 0.5) })),
  ...named(colours, c => ({ group: 'Colours', back: [c], middle: c })),
  ...named(pastelRows, c => ({ group: 'Pastel rows', bands: true, back: [c[0], c[1], c[1], c[1], c[0]], middle: c[0] })),
  ...named(pastels, c => ({ group: 'Pastel', back: [c], middle: c })),
  ...pictures.map(name => ({ name, group: 'Pictures', picture: name.toLowerCase().replace(' ', '-'), back: ['#20262C'], middle: '#20262C', keys: 'flat', top: '#10141866', bottom: '#1014187A', down: '#FFFFFF88', text: '#FFFFFF' })),
  ...named(moving, c => ({ group: 'Moving gradient', back: c.slice(0, 2), back2: c.slice(2), middle: blend(blend(c[0], c[1], 0.5), blend(c[2], c[3], 0.5), 0.5) }))
].map(t => ({ ...t, accent: t.accent ?? (contrast(GOLD, t.middle) >= 2.6 ? GOLD : t.text) }));

export const themeCalled = name => THEMES.find(t => t.name === name);

const stack = (c, bands) => c.length === 1 ? c[0] : bands
  ? `linear-gradient(${c.map((x, i) => `${x} ${i * 100 / c.length}% ${(i + 1) * 100 / c.length}%`).join(',')})` : `linear-gradient(${c.join(',')})`;
/** What is behind the keys, as a CSS background. */
export const backdrop = t => t.picture ? `linear-gradient(#00000078, #0000 26%), url(site/pics/${t.picture}.webp) center / cover` : stack(t.back, t.bands);
export const backdrop2 = t => t.back2 ? stack(t.back2) : 'none';

/** Puts a theme's key colours on an element. */
export function wear(el, t) {
  const s = el.style;
  s.setProperty('--key', `linear-gradient(${t.top}, ${t.bottom})`);
  s.setProperty('--special', t.special ?? 'transparent');
  s.setProperty('--edge', t.edge ?? 'transparent');
  s.setProperty('--down', t.down);
  s.setProperty('--ink', t.text);
  s.setProperty('--accent', t.accent);
  s.setProperty('--round', t.radius ?? 34);
  el.dataset.keys = t.keys;
  el.toggleAttribute('data-rgb', !!t.rgb);
}

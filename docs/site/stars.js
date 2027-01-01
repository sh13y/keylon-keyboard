// One point of light for every word in Keylon's dictionary. They are the stars over Sigiriya, then the island, then the logo.

const VERTEX = `
attribute vec2 aSky, aIsland, aLogo;
attribute vec4 aRandom;                 // two random numbers, how common the word is, how far away the star is
attribute float aLit;
uniform vec2 uSize;
uniform float uDensity, uTime, uGather, uLogo, uLift, uNight, uSearch, uSpread, uBig, uCrowd;
uniform vec3 uIsland, uMark;            // middle in pixels, height in pixels
uniform vec3 uRipple[4];                // where a key was pressed, and how long ago
varying vec4 vColour;
varying float vSoft;
void main() {
  float common = aRandom.z, near = aRandom.w;
  vec2 sky = vec2(aSky.x * uSize.x, aSky.y * uSize.y - uLift * (0.25 + 0.55 * near));
  float wave = 0.0;
  for (int i = 0; i < 4; i++) {
    vec2 d = sky - uRipple[i].xy;
    float far = length(d), age = uRipple[i].z, ring = exp(-pow((far - age * 900.0) / 70.0, 2.0)) * exp(-age * 1.7);
    sky += normalize(d + 0.01) * ring * 18.0;
    wave += ring;
  }
  float go = smoothstep(aRandom.x * 0.55, aRandom.x * 0.55 + 0.45, uGather);
  vec2 island = uIsland.xy + aIsland * uIsland.z;
  vec2 path = island - sky;
  vec2 at = mix(sky, island, go) + vec2(-path.y, path.x) * sin(go * 3.14159) * (aRandom.y - 0.5) * 0.7;
  float end = smoothstep(aRandom.y * 0.5, aRandom.y * 0.5 + 0.5, uLogo);
  vec2 logo = uMark.xy + aLogo * uMark.z + vec2(sin(uTime * 0.7 + aRandom.x * 40.0), cos(uTime * 0.6 + aRandom.y * 40.0)) * 1.2;
  at = mix(at, logo, end) + vec2(aRandom.x - 0.5, aRandom.y - 0.5) * sin(end * 3.14159) * 600.0 * step(0.001, uLogo);

  float twinkle = 0.72 + 0.28 * sin(uTime * (0.6 + aRandom.y * 2.0) + aRandom.x * 60.0);
  float bright = pow(aRandom.y, 16.0);
  float low = 1.0 - smoothstep(0.24, 0.60, aSky.y) * (1.0 - uNight);
  float skyAlpha = (0.07 + 0.93 * bright + 0.16 * common * common) * twinkle * low * mix(uCrowd, 1.0, bright) + wave * 0.22 * low;
  float skySize = 0.8 + 3.0 * bright * near + wave * 0.8;
  float calm = mix(0.32 + 0.6 * common, 0.22, uSearch);
  float islandAlpha = mix(calm, 1.0, aLit), islandSize = mix(1.0 + 1.1 * common, (2.3 + 2.0 * common) * uBig, aLit) * uSpread;
  vec3 cool = mix(vec3(0.63, 0.66, 1.0), vec3(1.0, 0.95, 0.86), common);
  vec3 colour = mix(mix(vec3(1.0, 0.96, 0.90), cool, go), vec3(1.0, 0.714, 0.153), aLit * go);
  float alpha = mix(skyAlpha, islandAlpha, go), size = mix(skySize, islandSize, go);
  colour = mix(colour, vec3(0.106, 0.075, 0.02), end);
  alpha = mix(alpha, 0.92, end);
  size = mix(size, 1.5 + common, end);
  vColour = vec4(colour * alpha, alpha * end);
  vSoft = size * uDensity;
  gl_Position = vec4(at.x / uSize.x * 2.0 - 1.0, 1.0 - at.y / uSize.y * 2.0, 0.0, 1.0);
  gl_PointSize = max(1.6, size * uDensity * 1.5);
}`;
const FRAGMENT = `
precision mediump float;
varying vec4 vColour;
void main() {
  float d = length(gl_PointCoord - 0.5) * 2.0, a = smoothstep(1.0, 0.35, d);
  if (a <= 0.0) discard;
  gl_FragColor = vColour * a;
}`;

/** The same random numbers every time. */
function dice(seed) { return () => { seed = seed + 0x6D2B79F5 | 0; let t = Math.imul(seed ^ seed >>> 15, 1 | seed); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; }; }

/** Where a point is along a Hilbert curve: neighbours on the curve are neighbours on the map. */
function hilbert(x, y, n = 1024) {
  let d = 0;
  for (let s = n / 2; s > 0; s = s / 2 | 0) {
    const rx = (x & s) > 0 ? 1 : 0, ry = (y & s) > 0 ? 1 : 0;
    d += s * s * (3 * rx ^ ry);
    if (!ry) { if (rx) { x = n - 1 - x; y = n - 1 - y; } [x, y] = [y, x]; }
  }
  return d;
}

/** n points spread evenly inside a shape that draw(context, size) fills. Coordinates: height 1, middle 0. */
function fill(draw, n, random) {
  const size = 1024, c = document.createElement('canvas').getContext('2d', { willReadFrequently: true });
  c.canvas.width = c.canvas.height = size;
  draw(c, size);
  const pixels = c.getImageData(0, 0, size, size).data, inside = (x, y) => pixels[((y | 0) * size + (x | 0)) * 4 + 3] > 127;
  let area = 0;
  for (let i = 3; i < pixels.length; i += 4) if (pixels[i] > 127) area++;
  const step = Math.sqrt(area / n), points = [];
  for (let y = step / 2; y < size; y += step) for (let x = step / 2; x < size; x += step) {
    const px = x + (random() - .5) * step * .9, py = y + (random() - .5) * step * .9;
    if (px >= 0 && py >= 0 && px < size && py < size && inside(px, py)) points.push([px / size - .5, py / size - .5]);
  }
  while (points.length > n) points.splice(random() * points.length | 0, 1);
  while (points.length < n) { const x = random() * size, y = random() * size; if (inside(x, y)) points.push([x / size - .5, y / size - .5]); }
  return points;
}

export class Stars {
  constructor(canvas, words, island) {
    this.canvas = canvas;
    this.gl = canvas.getContext('webgl', { alpha: true, antialias: false, premultipliedAlpha: true });
    if (!this.gl) return;
    const n = this.count = words.count, random = dice(11);
    const land = fill((c, s) => { c.translate((s - s * .5668) / 2, 0); for (const ring of island) { c.beginPath(); ring.forEach(([x, y]) => c.lineTo(x * s, y * s)); c.fill(); } }, n, random);
    const order = land.map(p => [hilbert((p[0] + .5) * 1023 | 0, (p[1] + .5) * 1023 | 0), p]).sort((a, b) => a[0] - b[0]);
    const logo = fill((c, s) => {
      c.scale(s / 19.4, s / 19.4); c.translate(-3.2, -2.5); c.lineWidth = 3.1; c.lineCap = c.lineJoin = 'round';
      c.stroke(new Path2D('M8,4.4v15.2M10,13l7.4,6.6')); c.fill(new Path2D('M9.9,12C9.7,6.7 13,3.2 19.4,2.9c0.3,6.2 -3.2,9.6 -9.5,9.1z'));
    }, n, random);
    this.land = new Float32Array(n * 2);
    const sky = new Float32Array(n * 2), mark = new Float32Array(n * 2), chance = new Float32Array(n * 4);
    for (let i = 0; i < n; i++) {
      this.land.set(order[i][1], i * 2);
      mark.set(logo[i], i * 2);
      const band = random() < .68, x = random(), bell = (random() + random() + random()) / 3 - .5;
      sky[i * 2] = x;                                     // a little more than half of them make a milky way
      sky[i * 2 + 1] = band ? .5 - x * .46 + bell * (.34 + .2 * x) : random() * 1.02;
      chance.set([random(), random(), Math.max(0, Math.min(1, (words.weight(i) - 26) / 46)), random()], i * 4);
    }
    this.lit = new Float32Array(n);
    this.want = new Float32Array(n);
    this.ripples = Array.from({ length: 4 }, () => [0, 0, 99]);
    this.state = { gather: 0, big: 1, logo: 0, lift: 0, night: 0, search: 0, island: [0, 0, 1], mark: [0, 0, 1] };
    this.start({ aSky: [sky, 2], aIsland: [this.land, 2], aLogo: [mark, 2], aRandom: [chance, 4], aLit: [this.lit, 1] });
    this.resize();
  }

  start(attributes) {
    const gl = this.gl, program = gl.createProgram();
    for (const [type, source] of [[gl.VERTEX_SHADER, VERTEX], [gl.FRAGMENT_SHADER, FRAGMENT]]) {
      const s = gl.createShader(type);
      gl.shaderSource(s, source); gl.compileShader(s);
      if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(s));
      gl.attachShader(program, s);
    }
    gl.linkProgram(program); gl.useProgram(program);
    for (const [name, [data, size]] of Object.entries(attributes)) {
      const buffer = gl.createBuffer(), at = gl.getAttribLocation(program, name);
      gl.bindBuffer(gl.ARRAY_BUFFER, buffer);
      gl.bufferData(gl.ARRAY_BUFFER, data, name === 'aLit' ? gl.DYNAMIC_DRAW : gl.STATIC_DRAW);
      gl.enableVertexAttribArray(at); gl.vertexAttribPointer(at, size, gl.FLOAT, false, 0, 0);
      if (name === 'aLit') this.litBuffer = buffer;
    }
    this.at = name => this.places[name] ??= gl.getUniformLocation(program, name);
    this.places = {};
    gl.enable(gl.BLEND); gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
  }

  resize() {
    if (!this.gl) return;
    const d = Math.min(devicePixelRatio || 1, 1.75);
    this.w = this.canvas.clientWidth; this.h = this.canvas.clientHeight; this.density = d;
    this.canvas.width = this.w * d; this.canvas.height = this.h * d;
    this.gl.viewport(0, 0, this.canvas.width, this.canvas.height);
  }

  /** Lights these words and dims the rest. Null puts all of them back to normal. */
  light(list) {
    if (!this.gl) return;
    this.want.fill(0);
    if (list) for (const i of list) this.want[i] = 1;
    this.searching = !!list;
    this.state.big = list ? 1 + 1.5 / Math.max(1, list.length / 8) : 1;
    this.moving = true;
  }

  ripple(x, y) { this.ripples.pop(); this.ripples.unshift([x, y, 0]); }

  /** Where a word is now, in pixels. */
  place(i) { const [x, y, h] = this.state.island; return [x + this.land[i * 2] * h, y + this.land[i * 2 + 1] * h]; }

  nearest(x, y, reach = 14) {
    const [cx, cy, h] = this.state.island, px = (x - cx) / h, py = (y - cy) / h;
    let best = -1, top = (reach / h) ** 2;
    for (let i = 0; i < this.count; i++) {
      if (this.searching && !this.want[i]) continue;
      const d = (this.land[i * 2] - px) ** 2 + (this.land[i * 2 + 1] - py) ** 2;
      if (d < top) { top = d; best = i; }
    }
    return best;
  }

  draw(time, passed) {
    const gl = this.gl, s = this.state;
    if (!gl) return;
    if (this.moving) {
      this.moving = false;
      const k = 1 - Math.exp(-passed * 9);
      for (let i = 0; i < this.count; i++) {
        const d = this.want[i] - this.lit[i];
        if (d > .004 || d < -.004) { this.lit[i] += d * k; this.moving = true; } else this.lit[i] = this.want[i];
      }
      gl.bindBuffer(gl.ARRAY_BUFFER, this.litBuffer);
      gl.bufferSubData(gl.ARRAY_BUFFER, 0, this.lit);
    }
    s.search += ((this.searching ? 1 : 0) - s.search) * (1 - Math.exp(-passed * 7));
    for (const r of this.ripples) r[2] += passed;
    gl.clearColor(0, 0, 0, 0); gl.clear(gl.COLOR_BUFFER_BIT);
    gl.uniform2f(this.at('uSize'), this.w, this.h);
    for (const [name, v] of [['uDensity', this.density], ['uTime', time], ['uGather', s.gather], ['uLogo', s.logo], ['uLift', s.lift], ['uNight', s.night], ['uSearch', s.search], ['uBig', s.big], ['uCrowd', Math.min(1, Math.max(.4, this.w * this.h / 1.1e6))], ['uSpread', Math.min(1.15, Math.max(.62, s.island[2] / 760))]])
      gl.uniform1f(this.at(name), v);
    gl.uniform3fv(this.at('uIsland'), s.island); gl.uniform3fv(this.at('uMark'), s.mark);
    gl.uniform3fv(this.at('uRipple[0]'), this.ripples.flat());
    gl.drawArrays(gl.POINTS, 0, this.count);
  }
}

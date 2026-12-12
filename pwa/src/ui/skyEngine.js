// Living Real-Time Atmospheric Sky & Weather Canvas Engine for SakuKu v3.0.0
// Renders real-time Pagi / Siang / Sore / Malam (Terang Bulan + Bintang + Angin Malam)
// plus interactive WeatherMood overlays (Cerah, Berangin, Hujan, Berawan) and vivid Aurora Orbs
// so translucent Crystal Liquid Glass cards visibly refract living motion underneath.

import { AtmosphereCalculator, DayTimePhase, WeatherMood } from "../domain/finance.js";

let canvasEl = null;
let ctx = null;
let rafId = null;
let startTime = performance.now();

const skyState = {
  phase: AtmosphereCalculator.phaseFromHour(new Date().getHours()),
  mood: WeatherMood.AUTO,
  isDark: true,
  emphasizeSky: true,
  overrideHour: null,
};

const STARS = Array.from({ length: 42 }, (_, i) => ({
  x: ((i * 73 + 19) % 100) / 100,
  y: ((i * 41 + 11) % 62) / 100,
  r: 0.9 + (i % 4) * 0.55,
  speed: 1.1 + (i % 5) * 0.45,
  offset: i * 1.37,
}));

const RAINDROPS = Array.from({ length: 48 }, (_, i) => ({
  x: ((i * 53 + 7) % 100) / 100,
  y: ((i * 37 + 13) % 100) / 100,
  len: 14 + (i % 5) * 5,
  speed: 0.45 + (i % 4) * 0.14,
  alpha: 0.18 + (i % 4) * 0.08,
}));

const CLOUDS = [
  { x: 0.12, y: 0.13, scale: 1.05, speed: 0.008 },
  { x: 0.56, y: 0.21, scale: 1.25, speed: 0.0055 },
  { x: 0.84, y: 0.10, scale: 0.88, speed: 0.01 },
  { x: 0.32, y: 0.29, scale: 0.95, speed: 0.007 },
];

function resizeCanvas() {
  if (!canvasEl) return;
  const dpr = Math.min(window.devicePixelRatio || 1, 2);
  const w = window.innerWidth;
  const h = window.innerHeight;
  canvasEl.width = Math.max(1, Math.floor(w * dpr));
  canvasEl.height = Math.max(1, Math.floor(h * dpr));
  canvasEl.style.width = `${w}px`;
  canvasEl.style.height = `${h}px`;
  ctx?.setTransform(dpr, 0, 0, dpr, 0, 0);
}

function getSkyPalette(phase, isDark, mood) {
  const isRainy = mood === WeatherMood.RAINY;
  if (isDark) {
    if (isRainy) {
      return {
        sky: ["#060D1F", "#0D2042", "#09142B", "#050914"],
        orbs: ["rgba(56, 189, 248, 0.34)", "rgba(59, 130, 246, 0.28)", "rgba(99, 102, 241, 0.26)"],
      };
    }
    switch (phase) {
      case DayTimePhase.MORNING:
        return {
          sky: ["#1B4D89", "#2865A8", "#132952", "#070E20"],
          orbs: ["rgba(251, 146, 60, 0.34)", "rgba(56, 189, 248, 0.32)", "rgba(52, 211, 153, 0.24)"],
        };
      case DayTimePhase.NOON:
        return {
          sky: ["#1453B8", "#1B4A9C", "#0D214D", "#060D1F"],
          orbs: ["rgba(56, 189, 248, 0.38)", "rgba(37, 99, 235, 0.32)", "rgba(45, 212, 191, 0.26)"],
        };
      case DayTimePhase.EVENING:
        return {
          sky: ["#4C2368", "#8B3A62", "#1B1E4B", "#070C1E"],
          orbs: ["rgba(249, 115, 22, 0.34)", "rgba(168, 85, 247, 0.32)", "rgba(56, 189, 248, 0.22)"],
        };
      case DayTimePhase.NIGHT:
      default:
        return {
          sky: ["#07122E", "#0C1E4B", "#0A1436", "#050916"],
          orbs: ["rgba(59, 130, 246, 0.36)", "rgba(139, 92, 246, 0.32)", "rgba(20, 184, 166, 0.26)"],
        };
    }
  } else {
    if (isRainy) {
      return {
        sky: ["#8FB3D9", "#B4CBE6", "#D6E3F4", "#E6EFFA"],
        orbs: ["rgba(59, 130, 246, 0.28)", "rgba(14, 165, 233, 0.26)", "rgba(99, 102, 241, 0.22)"],
      };
    }
    switch (phase) {
      case DayTimePhase.MORNING:
        return {
          sky: ["#89C2FF", "#C4E0FF", "#FBE4D2", "#EDF4FF"],
          orbs: ["rgba(251, 146, 60, 0.28)", "rgba(59, 130, 246, 0.28)", "rgba(16, 185, 129, 0.22)"],
        };
      case DayTimePhase.NOON:
        return {
          sky: ["#74B3FF", "#A7D0FF", "#DCEBFF", "#EFF6FF"],
          orbs: ["rgba(37, 99, 235, 0.26)", "rgba(14, 165, 233, 0.28)", "rgba(16, 185, 129, 0.22)"],
        };
      case DayTimePhase.EVENING:
        return {
          sky: ["#C5A3F2", "#F7B596", "#FDE2CF", "#EEF2FF"],
          orbs: ["rgba(249, 115, 22, 0.30)", "rgba(139, 92, 246, 0.26)", "rgba(59, 130, 246, 0.22)"],
        };
      case DayTimePhase.NIGHT:
      default:
        return {
          sky: ["#9AB6E8", "#BED1F5", "#DCE7FC", "#EEF3FF"],
          orbs: ["rgba(99, 102, 241, 0.30)", "rgba(56, 189, 248, 0.26)", "rgba(168, 85, 247, 0.24)"],
        };
    }
  }
}

function drawRadialOrb(x, y, radius, colorStr) {
  const grad = ctx.createRadialGradient(x, y, 0, x, y, radius);
  grad.addColorStop(0, colorStr);
  grad.addColorStop(0.55, colorStr.replace(/[\d.]+\)$/, "0.10)"));
  grad.addColorStop(1, "rgba(0, 0, 0, 0)");
  ctx.fillStyle = grad;
  ctx.beginPath();
  ctx.arc(x, y, radius, 0, Math.PI * 2);
  ctx.fill();
}

function drawMoonAndStars(w, h, t, emphasize, isDark) {
  const starAlphaScale = isDark ? (emphasize ? 1 : 0.65) : (emphasize ? 0.55 : 0.3);
  for (const s of STARS) {
    const twinkle = 0.35 + 0.65 * (0.5 + 0.5 * Math.sin(t * s.speed + s.offset));
    ctx.fillStyle = `rgba(240, 248, 255, ${(twinkle * 0.9 * starAlphaScale).toFixed(3)})`;
    ctx.beginPath();
    ctx.arc(s.x * w, s.y * h, s.r, 0, Math.PI * 2);
    ctx.fill();
  }

  // Luminous Terang Bulan (Glowing Crescent Moon) anchored in open sky right of header greeting
  const frameRight = Math.min(w - 58, w / 2 + 158);
  const mx = frameRight;
  const my = emphasize ? 186 : 156;
  const r = emphasize ? 34 : 24;

  // Outer multi-ring lunar halo
  const halo = ctx.createRadialGradient(mx, my, r * 0.4, mx, my, r * 4.4);
  halo.addColorStop(0, "rgba(224, 242, 254, 0.62)");
  halo.addColorStop(0.28, "rgba(147, 197, 253, 0.28)");
  halo.addColorStop(0.62, "rgba(99, 102, 241, 0.10)");
  halo.addColorStop(1, "rgba(0, 0, 0, 0)");
  ctx.fillStyle = halo;
  ctx.beginPath();
  ctx.arc(mx, my, r * 4.4, 0, Math.PI * 2);
  ctx.fill();

  // Moon disc with crisp crescent glow
  const discGrad = ctx.createRadialGradient(mx - r * 0.25, my - r * 0.2, r * 0.1, mx, my, r);
  discGrad.addColorStop(0, "#FFFDF5");
  discGrad.addColorStop(0.65, "#E0F2FE");
  discGrad.addColorStop(1, "#BAE6FD");
  ctx.fillStyle = discGrad;
  ctx.beginPath();
  ctx.arc(mx, my, r, 0, Math.PI * 2);
  ctx.fill();

  // Soft subtle lunar shadow crescent for sculpted depth
  ctx.save();
  ctx.beginPath();
  ctx.arc(mx, my, r, 0, Math.PI * 2);
  ctx.clip();
  ctx.fillStyle = isDark ? "rgba(14, 30, 72, 0.34)" : "rgba(120, 152, 212, 0.26)";
  ctx.beginPath();
  ctx.arc(mx + r * 0.42, my - r * 0.14, r * 0.88, 0, Math.PI * 2);
  ctx.fill();
  ctx.restore();
}

function drawSunAndRays(w, h, t, phase, emphasize) {
  const frameRight = Math.min(w - 58, w / 2 + 158);
  const sx = frameRight;
  const sy = phase === DayTimePhase.EVENING ? 202 : 186;
  const r = emphasize ? 34 : 24;

  // Rotating soft sunbeams
  ctx.save();
  ctx.translate(sx, sy);
  ctx.rotate(t * 0.08);
  const rayCount = 12;
  for (let i = 0; i < rayCount; i++) {
    const angle = (i / rayCount) * Math.PI * 2;
    ctx.save();
    ctx.rotate(angle);
    const rg = ctx.createLinearGradient(0, 0, r * 4.2, 0);
    rg.addColorStop(0, phase === DayTimePhase.EVENING ? "rgba(253, 186, 116, 0.34)" : "rgba(254, 240, 138, 0.36)");
    rg.addColorStop(1, "rgba(255, 255, 255, 0)");
    ctx.fillStyle = rg;
    ctx.beginPath();
    ctx.moveTo(0, -6);
    ctx.lineTo(r * 4.2, -22);
    ctx.lineTo(r * 4.2, 22);
    ctx.lineTo(0, 6);
    ctx.closePath();
    ctx.fill();
    ctx.restore();
  }
  ctx.restore();

  // Warm solar glow
  const glow = ctx.createRadialGradient(sx, sy, r * 0.2, sx, sy, r * 3.8);
  glow.addColorStop(0, "rgba(255, 251, 235, 0.96)");
  glow.addColorStop(0.32, phase === DayTimePhase.EVENING ? "rgba(251, 146, 60, 0.48)" : "rgba(253, 224, 71, 0.46)");
  glow.addColorStop(0.7, "rgba(96, 165, 250, 0.12)");
  glow.addColorStop(1, "rgba(0, 0, 0, 0)");
  ctx.fillStyle = glow;
  ctx.beginPath();
  ctx.arc(sx, sy, r * 3.8, 0, Math.PI * 2);
  ctx.fill();
}

function drawWindRibbons(w, h, t, isDark, strong) {
  const count = strong ? 6 : 3;
  ctx.save();
  ctx.lineCap = "round";
  for (let i = 0; i < count; i++) {
    const yBase = h * (0.14 + i * 0.13);
    const speed = strong ? 0.58 : 0.28;
    const shift = ((t * speed + i * 0.31) % 1.45) - 0.22;
    const startX = shift * w - w * 0.24;
    const segLen = w * (0.42 + (i % 3) * 0.14);
    const amp = 14 + (i % 3) * 8;

    const grad = ctx.createLinearGradient(startX, yBase, startX + segLen, yBase);
    const alpha = isDark ? (strong ? 0.30 : 0.20) : (strong ? 0.42 : 0.26);
    const rgb = isDark ? "186, 230, 253" : "255, 255, 255";
    grad.addColorStop(0, `rgba(${rgb}, 0)`);
    grad.addColorStop(0.35, `rgba(${rgb}, ${alpha})`);
    grad.addColorStop(0.75, `rgba(${rgb}, ${(alpha * 0.85).toFixed(3)})`);
    grad.addColorStop(1, `rgba(${rgb}, 0)`);

    ctx.strokeStyle = grad;
    ctx.lineWidth = strong ? 2.4 : 1.8;
    ctx.beginPath();
    ctx.moveTo(startX, yBase);
    ctx.bezierCurveTo(
      startX + segLen * 0.33,
      yBase - amp * Math.sin(t * 1.4 + i),
      startX + segLen * 0.66,
      yBase + amp * Math.cos(t * 1.2 + i),
      startX + segLen,
      yBase - amp * 0.3
    );
    ctx.stroke();
  }
  ctx.restore();
}

function drawClouds(w, h, t, isDark, dense) {
  ctx.save();
  const baseColor = isDark ? (dense ? "rgba(148, 163, 184, 0.18)" : "rgba(186, 230, 253, 0.12)") : (dense ? "rgba(255, 255, 255, 0.64)" : "rgba(255, 255, 255, 0.48)");
  ctx.fillStyle = baseColor;
  for (const c of CLOUDS) {
    const cx = (((c.x + t * c.speed) % 1.32) - 0.16) * w;
    const cy = c.y * h;
    const s = 34 * c.scale;
    ctx.beginPath();
    ctx.arc(cx, cy, s, 0, Math.PI * 2);
    ctx.arc(cx + s * 0.9, cy - s * 0.25, s * 1.15, 0, Math.PI * 2);
    ctx.arc(cx + s * 1.9, cy, s * 0.92, 0, Math.PI * 2);
    ctx.fill();
  }
  ctx.restore();
}

function drawRain(w, h, t, isDark) {
  ctx.save();
  ctx.lineCap = "round";
  ctx.lineWidth = 1.4;
  for (const d of RAINDROPS) {
    const prog = (d.y + t * d.speed) % 1.15;
    const x = ((d.x * w + prog * 36) % (w + 40)) - 20;
    const y = prog * h - 20;
    ctx.strokeStyle = isDark
      ? `rgba(186, 230, 253, ${(d.alpha * 1.4).toFixed(3)})`
      : `rgba(59, 130, 246, ${(d.alpha * 1.15).toFixed(3)})`;
    ctx.beginPath();
    ctx.moveTo(x, y);
    ctx.lineTo(x - 4, y + d.len);
    ctx.stroke();
  }
  ctx.restore();
}

function renderFrame(nowMs) {
  if (!canvasEl || !ctx) return;
  const w = window.innerWidth;
  const h = window.innerHeight;
  const t = (nowMs - startTime) / 1000;
  const { phase, mood, isDark, emphasizeSky } = skyState;
  const palette = getSkyPalette(phase, isDark, mood);

  // 1. Living vertical sky gradient
  const grad = ctx.createLinearGradient(0, 0, 0, h);
  grad.addColorStop(0, palette.sky[0]);
  grad.addColorStop(0.32, palette.sky[1]);
  grad.addColorStop(0.68, palette.sky[2]);
  grad.addColorStop(1, palette.sky[3]);
  ctx.fillStyle = grad;
  ctx.fillRect(0, 0, w, h);

  // 2. Smoothly drifting vivid Aurora Orbs behind translucent glass
  const orb1X = w * (0.20 + 0.08 * Math.sin(t * 0.24));
  const orb1Y = h * (0.18 + 0.05 * Math.cos(t * 0.21));
  drawRadialOrb(orb1X, orb1Y, Math.max(w, h) * 0.42, palette.orbs[0]);

  const orb2X = w * (0.82 + 0.09 * Math.cos(t * 0.19));
  const orb2Y = h * (0.48 + 0.07 * Math.sin(t * 0.22));
  drawRadialOrb(orb2X, orb2Y, Math.max(w, h) * 0.38, palette.orbs[1]);

  const orb3X = w * (0.36 + 0.10 * Math.sin(t * 0.16 + 1.4));
  const orb3Y = h * (0.84 + 0.06 * Math.cos(t * 0.18));
  drawRadialOrb(orb3X, orb3Y, Math.max(w, h) * 0.40, palette.orbs[2]);

  // 3. Celestial body (Moon + Stars at Night, Sun + Rotating Rays at Day)
  if (phase === DayTimePhase.NIGHT) {
    drawMoonAndStars(w, h, t, emphasizeSky, isDark);
  } else if (mood !== WeatherMood.RAINY) {
    drawSunAndRays(w, h, t, phase, emphasizeSky);
  }

  // 4. Weather phenomena (Night Wind ribbons, Windy streams, Clouds, Crystal Rain)
  if (mood === WeatherMood.WINDY) {
    drawWindRibbons(w, h, t, isDark, true);
  } else if (mood === WeatherMood.AUTO && phase === DayTimePhase.NIGHT) {
    drawWindRibbons(w, h, t, isDark, false);
  }

  if (mood === WeatherMood.CLOUDY || mood === WeatherMood.RAINY) {
    drawClouds(w, h, t, isDark, mood === WeatherMood.CLOUDY);
  }

  if (mood === WeatherMood.RAINY) {
    drawRain(w, h, t, isDark);
  }

  if (!window.matchMedia?.("(prefers-reduced-motion: reduce)").matches) {
    rafId = requestAnimationFrame(renderFrame);
  }
}

export function getActiveDayPhase() {
  const h = skyState.overrideHour != null ? skyState.overrideHour : new Date().getHours();
  return AtmosphereCalculator.phaseFromHour(h);
}

export function updateSkyState({ mood, isDark, emphasizeSky, overrideHour } = {}) {
  if (overrideHour !== undefined) skyState.overrideHour = overrideHour;
  skyState.phase = getActiveDayPhase();
  if (mood !== undefined) skyState.mood = mood;
  if (isDark !== undefined) skyState.isDark = Boolean(isDark);
  if (emphasizeSky !== undefined) skyState.emphasizeSky = Boolean(emphasizeSky);
  if (canvasEl && ctx && window.matchMedia?.("(prefers-reduced-motion: reduce)").matches) {
    renderFrame(performance.now());
  }
}

export function initSkyEngine(onPhaseChange) {
  canvasEl = document.getElementById("sky-canvas");
  if (!canvasEl) return;
  ctx = canvasEl.getContext("2d");
  resizeCanvas();
  window.addEventListener("resize", resizeCanvas, { passive: true });

  skyState.phase = getActiveDayPhase();
  if (rafId) cancelAnimationFrame(rafId);
  renderFrame(performance.now());

  // Check real clock every 30s so Pagi/Siang/Sore/Malam updates live automatically
  setInterval(() => {
    const nextPhase = getActiveDayPhase();
    if (nextPhase !== skyState.phase) {
      skyState.phase = nextPhase;
      onPhaseChange?.(nextPhase);
    }
  }, 30_000);

  // Deterministic hook for E2E verification & preview captures
  window.__SAKUKU_SET_SKY__ = ({ hour = null, mood } = {}) => {
    skyState.overrideHour = hour;
    if (mood) skyState.mood = mood;
    skyState.phase = getActiveDayPhase();
    renderFrame(performance.now());
    onPhaseChange?.(skyState.phase, skyState.mood);
    return { phase: skyState.phase, mood: skyState.mood };
  };
}

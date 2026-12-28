import { ColorPalette, ThemeMode, WallpaperConfig } from '../types';
import { COLOR_PALETTES } from '../constants/presets';

const DARK_IDS = new Set(['midnight', 'obsidian', 'deep-pine', 'espresso']);

const DAY_TO_NIGHT: Record<string, string> = {
  'sage-green': 'deep-pine',
  'mint-fresh': 'deep-pine',
  lavender: 'midnight',
  'slate-blue': 'midnight',
  'sky-blue': 'midnight',
  sand: 'espresso',
  'peach-coral': 'espresso',
  terracotta: 'espresso',
  'butter-yellow': 'espresso',
  'plum-berry': 'obsidian',
  'rose-quartz': 'obsidian',
  'fog-charcoal': 'obsidian',
};

const NIGHT_TO_DAY: Record<string, string> = {
  'deep-pine': 'sage-green',
  midnight: 'lavender',
  espresso: 'sand',
  obsidian: 'fog-charcoal',
};

export function parseHexRgb(hex: string): [number, number, number] | null {
  const clean = hex.trim().replace(/^#/, '');
  if (!/^[0-9A-Fa-f]{6}$/.test(clean)) return null;
  return [
    parseInt(clean.slice(0, 2), 16),
    parseInt(clean.slice(2, 4), 16),
    parseInt(clean.slice(4, 6), 16),
  ];
}

export function isDarkColorHex(hex: string): boolean {
  const rgb = parseHexRgb(hex);
  if (!rgb) return false;
  const lum = (0.299 * rgb[0] + 0.587 * rgb[1] + 0.114 * rgb[2]) / 255;
  return lum < 0.5;
}

export function computeContrastRatio(bgHex: string, fgHex: string): number {
  const bg = parseHexRgb(bgHex);
  const fg = parseHexRgb(fgHex);
  if (!bg || !fg) return 1;
  const rel = (rgb: [number, number, number]) => {
    const ch = rgb.map((v) => {
      const s = v / 255;
      return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    });
    return 0.2126 * ch[0] + 0.7152 * ch[1] + 0.0722 * ch[2];
  };
  const l1 = rel(bg);
  const l2 = rel(fg);
  return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
}

function rgbToHsv(r: number, g: number, b: number): [number, number, number] {
  const rn = r / 255, gn = g / 255, bn = b / 255;
  const max = Math.max(rn, gn, bn), min = Math.min(rn, gn, bn);
  const d = max - min;
  let h = 0;
  if (d !== 0) {
    if (max === rn) h = ((gn - bn) / d) % 6;
    else if (max === gn) h = (bn - rn) / d + 2;
    else h = (rn - gn) / d + 4;
    h *= 60;
    if (h < 0) h += 360;
  }
  const s = max === 0 ? 0 : d / max;
  return [h, s, max];
}

export function hsvToHex(h: number, s: number, v: number): string {
  const c = v * s;
  const x = c * (1 - Math.abs(((h / 60) % 2) - 1));
  const m = v - c;
  let r = 0, g = 0, b = 0;
  if (h < 60) [r, g, b] = [c, x, 0];
  else if (h < 120) [r, g, b] = [x, c, 0];
  else if (h < 180) [r, g, b] = [0, c, x];
  else if (h < 240) [r, g, b] = [0, x, c];
  else if (h < 300) [r, g, b] = [x, 0, c];
  else [r, g, b] = [c, 0, x];
  const toHex = (n: number) => Math.round((n + m) * 255).toString(16).padStart(2, '0').toUpperCase();
  return `#${toHex(r)}${toHex(g)}${toHex(b)}`;
}

export function hexToHsv(hex: string): [number, number, number] {
  const rgb = parseHexRgb(hex);
  if (!rgb) return [140, 0.2, 0.75];
  return rgbToHsv(rgb[0], rgb[1], rgb[2]);
}

export function resolveThemeRender(config: WallpaperConfig, systemDark: boolean): {
  palette: ColorPalette;
  isDarkActive: boolean;
  brightnessFactor: number;
} {
  const mode: ThemeMode = config.themeMode || 'auto';
  const isDarkActive = mode === 'night' ? true : mode === 'day' ? false : systemDark;
  const brightnessFactor = isDarkActive ? Math.max(0.2, Math.min(1.0, config.darkBrightness ?? 0.75)) : 1.0;

  const isPreset = COLOR_PALETTES.some((p) => p.id === config.palette.id);
  let effectivePalette = config.palette;

  if (isPreset) {
    const presetIsDark = DARK_IDS.has(config.palette.id);
    if (presetIsDark !== isDarkActive) {
      const targetId = isDarkActive
        ? DAY_TO_NIGHT[config.palette.id] || 'midnight'
        : NIGHT_TO_DAY[config.palette.id] || 'sage-green';
      effectivePalette = COLOR_PALETTES.find((p) => p.id === targetId) || config.palette;
    }
  } else {
    const customIsDark = isDarkColorHex(config.palette.bg);
    if (customIsDark !== isDarkActive) {
      const bgHsv = hexToHsv(config.palette.bg);
      const outHsv = hexToHsv(config.palette.outline);
      if (isDarkActive) {
        effectivePalette = {
          ...config.palette,
          bg: hsvToHex(bgHsv[0], Math.max(0.08, Math.min(0.45, bgHsv[1] * 0.9)), 0.14),
          outline: hsvToHex(outHsv[0], Math.max(0.15, Math.min(0.65, outHsv[1] * 0.75)), 0.82),
        };
      } else {
        effectivePalette = {
          ...config.palette,
          bg: hsvToHex(bgHsv[0], Math.max(0.06, Math.min(0.32, bgHsv[1] * 0.65)), 0.9),
          outline: hsvToHex(outHsv[0], Math.max(0.25, Math.min(0.7, outHsv[1] * 1.1)), 0.46),
        };
      }
    }
  }

  return { palette: effectivePalette, isDarkActive, brightnessFactor };
}

import React, { useEffect, useRef, useState } from 'react';
import { ColorPalette } from '../types';
import { computeContrastRatio, hexToHsv, hsvToHex, isDarkColorHex, parseHexRgb } from '../services/themeResolver';

interface CustomColorPickerProps {
  palette: ColorPalette;
  onPaletteChange: (palette: ColorPalette) => void;
}

export const CustomColorPicker: React.FC<CustomColorPickerProps> = ({
  palette,
  onPaletteChange,
}) => {
  const [target, setTarget] = useState<'bg' | 'outline'>('bg');
  const activeHex = target === 'bg' ? palette.bg : palette.outline;
  const [hsv, setHsv] = useState<[number, number, number]>(() => hexToHsv(activeHex));
  const [hexInput, setHexInput] = useState(activeHex.toUpperCase());
  const svBoxRef = useRef<HTMLDivElement | null>(null);
  const draggingSv = useRef(false);

  useEffect(() => {
    setHsv(hexToHsv(activeHex));
    setHexInput(activeHex.toUpperCase());
  }, [activeHex, target]);

  const applyHsv = (h: number, s: number, v: number) => {
    setHsv([h, s, v]);
    const hex = hsvToHex(h, s, v);
    setHexInput(hex);
    onPaletteChange({
      ...palette,
      id: 'custom',
      name: '自定义配色',
      [target]: hex,
    });
  };

  const handleSvPointer = (clientX: number, clientY: number) => {
    const el = svBoxRef.current;
    if (!el) return;
    const rect = el.getBoundingClientRect();
    const s = Math.max(0, Math.min(1, (clientX - rect.left) / rect.width));
    const v = Math.max(0, Math.min(1, 1 - (clientY - rect.top) / rect.height));
    applyHsv(hsv[0], s, v);
  };

  const contrast = computeContrastRatio(palette.bg, palette.outline);
  const rgb = parseHexRgb(activeHex) || [180, 202, 184];

  return (
    <div className="p-3 rounded-2xl bg-zinc-100/80 dark:bg-zinc-800/70 border border-black/5 space-y-2.5">
      <div className="flex items-center justify-between">
        <span className="text-xs font-bold text-zinc-800 dark:text-zinc-100">自定义调色板</span>
        <span className={`text-[11px] font-semibold ${contrast >= 3 ? 'text-emerald-600' : 'text-amber-600'}`}>
          对比度 {contrast.toFixed(2)}:1
        </span>
      </div>

      <div className="grid grid-cols-2 gap-2">
        <button
          onClick={() => setTarget('bg')}
          className={`flex items-center justify-center space-x-1.5 py-1.5 rounded-xl text-xs font-semibold border cursor-pointer ${
            target === 'bg' ? 'bg-white dark:bg-zinc-900 border-zinc-900 dark:border-white shadow-xs' : 'border-transparent bg-white/50 dark:bg-zinc-900/40'
          }`}
        >
          <span className="w-3.5 h-3.5 rounded-full border border-black/20" style={{ backgroundColor: palette.bg }} />
          <span>背景色</span>
        </button>
        <button
          onClick={() => setTarget('outline')}
          className={`flex items-center justify-center space-x-1.5 py-1.5 rounded-xl text-xs font-semibold border cursor-pointer ${
            target === 'outline' ? 'bg-white dark:bg-zinc-900 border-zinc-900 dark:border-white shadow-xs' : 'border-transparent bg-white/50 dark:bg-zinc-900/40'
          }`}
        >
          <span className="w-3.5 h-3.5 rounded-full border border-black/20" style={{ backgroundColor: palette.outline }} />
          <span>线条/图标色</span>
        </button>
      </div>

      <div
        ref={svBoxRef}
        onMouseDown={(e) => {
          draggingSv.current = true;
          handleSvPointer(e.clientX, e.clientY);
        }}
        onMouseMove={(e) => {
          if (draggingSv.current) handleSvPointer(e.clientX, e.clientY);
        }}
        onMouseUp={() => (draggingSv.current = false)}
        onMouseLeave={() => (draggingSv.current = false)}
        className="relative w-full h-28 rounded-xl overflow-hidden cursor-crosshair select-none"
        style={{
          background: `linear-gradient(to top, #000, transparent), linear-gradient(to right, #fff, hsl(${hsv[0]}, 100%, 50%))`,
        }}
      >
        <div
          className="absolute w-4 h-4 -ml-2 -mt-2 rounded-full border-2 border-white shadow-md pointer-events-none"
          style={{ left: `${hsv[1] * 100}%`, top: `${(1 - hsv[2]) * 100}%` }}
        />
      </div>

      <input
        type="range"
        min={0}
        max={360}
        value={hsv[0]}
        onChange={(e) => applyHsv(parseFloat(e.target.value), hsv[1], hsv[2])}
        className="w-full h-3 rounded-full appearance-none cursor-pointer"
        style={{
          background: 'linear-gradient(to right, #f00, #ff0, #0f0, #0ff, #00f, #f0f, #f00)',
        }}
      />

      <div className="flex items-center justify-between gap-2">
        <input
          type="text"
          value={hexInput}
          maxLength={7}
          onChange={(e) => {
            const val = e.target.value.toUpperCase();
            setHexInput(val);
            const norm = val.startsWith('#') ? val : `#${val}`;
            if (/^#[0-9A-F]{6}$/.test(norm)) {
              setHsv(hexToHsv(norm));
              onPaletteChange({ ...palette, id: 'custom', name: '自定义配色', [target]: norm });
            }
          }}
          className="w-28 px-2.5 py-1.5 rounded-lg bg-white dark:bg-zinc-900 border border-black/10 text-xs font-mono"
          placeholder="#RRGGBB"
        />
        <span className="text-[11px] font-mono text-zinc-500">
          RGB({rgb[0]}, {rgb[1]}, {rgb[2]}) · {isDarkColorHex(activeHex) ? '深色' : '浅色'}
        </span>
      </div>
    </div>
  );
};

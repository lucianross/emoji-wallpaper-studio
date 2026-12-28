import React, { useState } from 'react';
import { ColorPalette } from '../types';
import { COLOR_PALETTES } from '../constants/presets';
import { Check, ArrowLeftRight, SlidersHorizontal } from 'lucide-react';
import { LangCode } from '../i18n';

interface ColorsTabProps {
  palette: ColorPalette;
  onPaletteChange: (palette: ColorPalette) => void;
  accentColor: string;
  lang?: LangCode;
  swapLabel?: string;
  presetsLabel?: string;
}

const COLOR_UI: Record<LangCode, {
  swap: string;
  presets: string;
  custom: string;
  bg: string;
  outline: string;
  customName: string;
  paletteNames: Record<string, string>;
}> = {
  EN: {
    swap: 'Swap',
    presets: 'Color Presets',
    custom: 'Custom Colors',
    bg: 'Background',
    outline: 'Outline Tint',
    customName: 'Custom',
    paletteNames: {
      'sage-green': 'Sage Green', lavender: 'Lavender', sand: 'Sand', 'slate-blue': 'Slate Blue',
      'peach-coral': 'Peach Coral', 'butter-yellow': 'Butter', 'mint-fresh': 'Mint', 'plum-berry': 'Plum Berry',
      'fog-charcoal': 'Charcoal', terracotta: 'Terracotta', 'rose-quartz': 'Rose Quartz', 'ocean-mist': 'Ocean Mist',
      'olive-grove': 'Olive', 'honey-amber': 'Honey', midnight: 'Midnight', 'pure-mono': 'Monochrome',
    },
  },
  'ZH-S': {
    swap: '互换',
    presets: '预设配色',
    custom: '自定义调色板',
    bg: '背景色',
    outline: '线条色',
    customName: '自定义',
    paletteNames: {
      'sage-green': '鼠尾草绿', lavender: '薰衣草紫', sand: '暖沙米色', 'slate-blue': '灰蓝雾色',
      'peach-coral': '蜜桃珊瑚', 'butter-yellow': '奶油黄', 'mint-fresh': '浅薄荷绿', 'plum-berry': '梅子莓红',
      'fog-charcoal': '炭灰雾感', terracotta: '陶土暖橘', 'rose-quartz': '玫瑰粉晶', 'ocean-mist': '海雾浅蓝',
      'olive-grove': '橄榄青绿', 'honey-amber': '琥珀蜂蜜', midnight: '午夜深蓝', 'pure-mono': '极简黑白',
    },
  },
  'ZH-T': {
    swap: '互換',
    presets: '預設配色',
    custom: '自訂調色盤',
    bg: '背景色',
    outline: '線條色',
    customName: '自訂',
    paletteNames: {
      'sage-green': '鼠尾草綠', lavender: '薰衣草紫', sand: '暖沙米色', 'slate-blue': '灰藍霧色',
      'peach-coral': '蜜桃珊瑚', 'butter-yellow': '奶油黃', 'mint-fresh': '淺薄荷綠', 'plum-berry': '梅子莓紅',
      'fog-charcoal': '炭灰霧感', terracotta: '陶土暖橘', 'rose-quartz': '玫瑰粉晶', 'ocean-mist': '海霧淺藍',
      'olive-grove': '橄欖青綠', 'honey-amber': '琥珀蜂蜜', midnight: '午夜深藍', 'pure-mono': '極簡黑白',
    },
  },
  ES: {
    swap: 'Invertir',
    presets: 'Paletas',
    custom: 'Colores personalizados',
    bg: 'Fondo',
    outline: 'Tinte de contorno',
    customName: 'Personalizado',
    paletteNames: {
      'sage-green': 'Verde Salvia', lavender: 'Lavanda', sand: 'Arena', 'slate-blue': 'Azul Pizarra',
      'peach-coral': 'Coral', 'butter-yellow': 'Mantequilla', 'mint-fresh': 'Menta', 'plum-berry': 'Ciruela',
      'fog-charcoal': 'Carbón', terracotta: 'Terracota', 'rose-quartz': 'Cuarzo Rosa', 'ocean-mist': 'Bruma Marina',
      'olive-grove': 'Oliva', 'honey-amber': 'Miel', midnight: 'Medianoche', 'pure-mono': 'Monocromo',
    },
  },
  JA: {
    swap: '反転',
    presets: 'プリセット',
    custom: 'カスタム配色',
    bg: '背景色',
    outline: 'ライン色',
    customName: 'カスタム',
    paletteNames: {
      'sage-green': 'セージグリーン', lavender: 'ラベンダー', sand: 'サンド', 'slate-blue': 'スレートブルー',
      'peach-coral': 'ピーチコーラル', 'butter-yellow': 'バター', 'mint-fresh': 'ミント', 'plum-berry': 'プラムベリー',
      'fog-charcoal': 'チャコール', terracotta: 'テラコッタ', 'rose-quartz': 'ローズクォーツ', 'ocean-mist': 'オーシャンミスト',
      'olive-grove': 'オリーブ', 'honey-amber': 'ハニー', midnight: 'ミッドナイト', 'pure-mono': 'モノクロ',
    },
  },
  KO: {
    swap: '반전',
    presets: '프리셋 색상',
    custom: '사용자 지정 색상',
    bg: '배경색',
    outline: '라인 색상',
    customName: '사용자 지정',
    paletteNames: {
      'sage-green': '세이지 그린', lavender: '라벤더', sand: '샌드', 'slate-blue': '슬레이트 블루',
      'peach-coral': '피치 코랄', 'butter-yellow': '버터', 'mint-fresh': '민트', 'plum-berry': '플럼 베리',
      'fog-charcoal': '차콜', terracotta: '테라코타', 'rose-quartz': '로즈 쿼츠', 'ocean-mist': '오션 미스트',
      'olive-grove': '올리브', 'honey-amber': '허니', midnight: '미드나잇', 'pure-mono': '모노크롬',
    },
  },
  FR: {
    swap: 'Inverser',
    presets: 'Palettes',
    custom: 'Couleurs personnalisées',
    bg: 'Arrière-plan',
    outline: 'Contour',
    customName: 'Personnalisé',
    paletteNames: {
      'sage-green': 'Sauge', lavender: 'Lavande', sand: 'Sable', 'slate-blue': 'Bleu Ardoise',
      'peach-coral': 'Corail Pêche', 'butter-yellow': 'Beurre', 'mint-fresh': 'Menthe', 'plum-berry': 'Prune',
      'fog-charcoal': 'Anthracite', terracotta: 'Terre Cuite', 'rose-quartz': 'Quartz Rose', 'ocean-mist': 'Brume Océan',
      'olive-grove': 'Olive', 'honey-amber': 'Miel', midnight: 'Minuit', 'pure-mono': 'Monochrome',
    },
  },
};

export const ColorsTab: React.FC<ColorsTabProps> = ({
  palette,
  onPaletteChange,
  accentColor,
  lang = 'EN',
}) => {
  const [showCustomPicker, setShowCustomPicker] = useState(false);
  const ui = COLOR_UI[lang] || COLOR_UI.EN;

  const getDisplayName = (p: ColorPalette) => ui.paletteNames[p.id] || (p.id === 'custom' ? ui.customName : p.name);

  const handleSwapColors = () => {
    onPaletteChange({
      ...palette,
      id: `${palette.id}-swapped`,
      name: palette.name,
      bg: palette.outline,
      outline: palette.bg,
    });
  };

  const handleCustomBgChange = (bg: string) => {
    onPaletteChange({ id: 'custom', name: 'Custom', bg, outline: palette.outline });
  };

  const handleCustomOutlineChange = (outline: string) => {
    onPaletteChange({ id: 'custom', name: 'Custom', bg: palette.bg, outline });
  };

  return (
    <div id="colors-tab-panel" className="space-y-4 overflow-x-hidden">
      {/* Active Color Preview & Actions */}
      <div className="bg-zinc-50 dark:bg-zinc-800/60 rounded-2xl p-3 border border-black/5 dark:border-white/10 flex items-center justify-between gap-2">
        <div className="flex items-center gap-2.5 min-w-0 flex-1">
          <div
            className="w-10 h-10 rounded-full shadow-inner border border-black/10 overflow-hidden relative shrink-0"
            style={{ backgroundColor: palette.bg }}
          >
            <div
              className="absolute inset-y-0 right-0 w-1/2 border-l border-black/10"
              style={{ backgroundColor: palette.outline }}
            />
          </div>

          <div className="min-w-0">
            <span className="font-bold text-sm text-zinc-900 dark:text-zinc-100 block truncate">
              {getDisplayName(palette)}
            </span>
            <span className="text-[11px] text-zinc-500 font-mono block truncate">
              {palette.bg.toUpperCase()} / {palette.outline.toUpperCase()}
            </span>
          </div>
        </div>

        <div className="flex items-center gap-1.5 shrink-0">
          <button
            id="swap-colors-button"
            type="button"
            onClick={handleSwapColors}
            title={ui.swap}
            className="px-3 py-1.5 rounded-xl bg-white dark:bg-zinc-900 hover:bg-zinc-100 border border-zinc-200 dark:border-zinc-700 text-xs font-semibold flex items-center gap-1.5 cursor-pointer shadow-xs whitespace-nowrap shrink-0"
          >
            <ArrowLeftRight size={13} />
            <span>{ui.swap}</span>
          </button>

          <button
            type="button"
            onClick={() => setShowCustomPicker(!showCustomPicker)}
            title={ui.custom}
            className={`p-2 rounded-xl border text-xs cursor-pointer shadow-xs shrink-0 ${
              showCustomPicker
                ? 'bg-zinc-900 text-white border-zinc-900 dark:bg-white dark:text-zinc-900'
                : 'bg-white dark:bg-zinc-900 border-zinc-200 dark:border-zinc-700 text-zinc-700 dark:text-zinc-300'
            }`}
          >
            <SlidersHorizontal size={14} />
          </button>
        </div>
      </div>

      {/* Custom Color Fine-Tuning */}
      {showCustomPicker && (
        <div className="p-3 bg-zinc-50 dark:bg-zinc-800/60 rounded-2xl border border-zinc-200 dark:border-zinc-700 space-y-2.5">
          <span className="text-xs font-semibold uppercase tracking-wider text-zinc-500 block">
            {ui.custom}
          </span>
          <div className="grid grid-cols-2 gap-2.5">
            <div>
              <label className="text-[11px] text-zinc-600 dark:text-zinc-400 block mb-1 font-medium">
                {ui.bg}
              </label>
              <div className="flex items-center gap-1.5">
                <input
                  type="color"
                  value={palette.bg}
                  onChange={(e) => handleCustomBgChange(e.target.value)}
                  className="w-8 h-8 rounded-lg border border-black/10 cursor-pointer shrink-0"
                />
                <input
                  type="text"
                  value={palette.bg}
                  onChange={(e) => handleCustomBgChange(e.target.value)}
                  className="w-full min-w-0 px-2 py-1.5 rounded-lg text-[11px] font-mono bg-white dark:bg-zinc-900 border border-zinc-200 dark:border-zinc-700"
                />
              </div>
            </div>

            <div>
              <label className="text-[11px] text-zinc-600 dark:text-zinc-400 block mb-1 font-medium">
                {ui.outline}
              </label>
              <div className="flex items-center gap-1.5">
                <input
                  type="color"
                  value={palette.outline}
                  onChange={(e) => handleCustomOutlineChange(e.target.value)}
                  className="w-8 h-8 rounded-lg border border-black/10 cursor-pointer shrink-0"
                />
                <input
                  type="text"
                  value={palette.outline}
                  onChange={(e) => handleCustomOutlineChange(e.target.value)}
                  className="w-full min-w-0 px-2 py-1.5 rounded-lg text-[11px] font-mono bg-white dark:bg-zinc-900 border border-zinc-200 dark:border-zinc-700"
                />
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Dual-Tone Preset Grid — Strict 2-column spacious cards, no horizontal or nested scroll */}
      <div className="space-y-2">
        <span className="text-xs font-semibold uppercase tracking-wider text-zinc-500 block">
          {ui.presets}
        </span>
        <div className="grid grid-cols-2 gap-2">
          {COLOR_PALETTES.map((item) => {
            const isSelected =
              palette.bg.toLowerCase() === item.bg.toLowerCase() &&
              palette.outline.toLowerCase() === item.outline.toLowerCase();

            return (
              <button
                key={item.id}
                type="button"
                onClick={() => onPaletteChange(item)}
                className={`flex items-center gap-2.5 p-2.5 rounded-2xl border text-left overflow-hidden transition-all cursor-pointer ${
                  isSelected
                    ? 'bg-white dark:bg-zinc-800 shadow-sm'
                    : 'bg-zinc-50/80 dark:bg-zinc-900/50 hover:bg-white dark:hover:bg-zinc-800/80 border-black/5 dark:border-white/5'
                }`}
                style={{ borderColor: isSelected ? accentColor : undefined }}
              >
                <div
                  className="w-8 h-8 rounded-full border border-black/10 relative overflow-hidden shrink-0"
                  style={{ backgroundColor: item.bg }}
                >
                  <div
                    className="absolute inset-y-0 right-0 w-1/2 border-l border-black/10"
                    style={{ backgroundColor: item.outline }}
                  />
                  {isSelected && (
                    <div className="absolute inset-0 flex items-center justify-center bg-black/20">
                      <Check size={14} className="text-white" />
                    </div>
                  )}
                </div>

                <div className="min-w-0 flex-1">
                  <span className="font-semibold text-xs text-zinc-900 dark:text-zinc-100 truncate block">
                    {getDisplayName(item)}
                  </span>
                  <span className="text-[10px] text-zinc-400 block font-mono truncate">
                    {item.bg.toUpperCase()}
                  </span>
                </div>
              </button>
            );
          })}
        </div>
      </div>
    </div>
  );
};

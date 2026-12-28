import React from 'react';
import { PatternType, ViewportOffset } from '../types';
import { RotateCcw } from 'lucide-react';
import { I18nStrings } from '../i18n';

interface PatternsTabProps {
  pattern: PatternType;
  scale: number;
  viewportOffset?: ViewportOffset;
  onPatternChange: (pattern: PatternType) => void;
  onResetViewport?: () => void;
  accentColor: string;
  t?: I18nStrings;
}

const PATTERN_ORDER: PatternType[] = [
  'mosaic',
  'lotus',
  'stacks',
  'scatter',
  'prism',
  'bloom',
  'constellation',
  'convex',
  'concave',
];

function renderPatternIcon(id: PatternType, color: string): React.ReactNode {
  switch (id) {
    case 'mosaic':
      return (
        <svg viewBox="0 0 48 48" className="w-8 h-8" fill="none">
          <circle cx="10" cy="11" r="4" fill={color} />
          <circle cx="24" cy="11" r="2.5" fill={color} />
          <circle cx="38" cy="11" r="3.2" fill={color} />
          <circle cx="17" cy="24" r="3.2" fill={color} />
          <circle cx="31" cy="24" r="4" fill={color} />
          <circle cx="10" cy="37" r="2.5" fill={color} />
          <circle cx="24" cy="37" r="3.2" fill={color} />
          <circle cx="38" cy="37" r="4" fill={color} />
        </svg>
      );
    case 'lotus':
      return (
        <svg viewBox="0 0 48 48" className="w-8 h-8" fill="none">
          <circle cx="24" cy="24" r="3.5" fill={color} />
          <circle cx="29" cy="20" r="2.4" fill={color} />
          <circle cx="28" cy="13" r="2.2" fill={color} />
          <circle cx="19" cy="10" r="2" fill={color} />
          <circle cx="19" cy="28" r="2.4" fill={color} />
          <circle cx="20" cy="35" r="2.2" fill={color} />
          <circle cx="29" cy="38" r="2" fill={color} />
        </svg>
      );
    case 'stacks':
      return (
        <svg viewBox="0 0 48 48" className="w-8 h-8" fill="none">
          <circle cx="12" cy="11" r="4.5" fill={color} opacity="0.8" />
          <circle cx="12" cy="22" r="4.5" fill={color} />
          <circle cx="12" cy="33" r="4.5" fill={color} />
          <circle cx="24" cy="16" r="4.5" fill={color} opacity="0.8" />
          <circle cx="24" cy="27" r="4.5" fill={color} />
          <circle cx="24" cy="38" r="4.5" fill={color} />
          <circle cx="36" cy="11" r="4.5" fill={color} opacity="0.8" />
          <circle cx="36" cy="22" r="4.5" fill={color} />
          <circle cx="36" cy="33" r="4.5" fill={color} />
        </svg>
      );
    case 'scatter':
      return (
        <svg viewBox="0 0 48 48" className="w-8 h-8" fill="none">
          <rect x="12" y="12" width="10" height="10" rx="3" transform="rotate(-18 17 17)" fill={color} />
          <rect x="29" y="11" width="7" height="7" rx="2" transform="rotate(25 32.5 14.5)" fill={color} />
          <rect x="28" y="29" width="8" height="8" rx="2.5" transform="rotate(-30 32 33)" fill={color} />
          <rect x="9" y="32" width="5" height="5" rx="1.5" transform="rotate(35 11.5 34.5)" fill={color} opacity="0.8" />
        </svg>
      );
    case 'prism':
      return (
        <svg viewBox="0 0 48 48" className="w-8 h-8" fill="none">
          <circle cx="24" cy="24" r="3.4" fill={color} />
          <circle cx="24" cy="14" r="2.5" fill={color} />
          <circle cx="33" cy="19" r="2.5" fill={color} />
          <circle cx="33" cy="29" r="2.5" fill={color} />
          <circle cx="24" cy="34" r="2.5" fill={color} />
          <circle cx="15" cy="29" r="2.5" fill={color} />
          <circle cx="15" cy="19" r="2.5" fill={color} />
        </svg>
      );
    case 'bloom':
      return (
        <svg viewBox="0 0 48 48" className="w-8 h-8" fill="none">
          <circle cx="24" cy="24" r="4" fill={color} />
          <circle cx="24" cy="11" r="3" fill={color} opacity="0.85" />
          <circle cx="35" cy="17" r="3" fill={color} opacity="0.85" />
          <circle cx="35" cy="31" r="3" fill={color} opacity="0.85" />
          <circle cx="24" cy="37" r="3" fill={color} opacity="0.85" />
          <circle cx="13" cy="31" r="3" fill={color} opacity="0.85" />
          <circle cx="13" cy="17" r="3" fill={color} opacity="0.85" />
        </svg>
      );
    case 'constellation':
      return (
        <svg viewBox="0 0 48 48" className="w-8 h-8" fill="none">
          <path d="M12 16L24 12L36 22L28 36L14 32Z" stroke={color} strokeWidth="1.5" opacity="0.45" />
          <circle cx="12" cy="16" r="2.8" fill={color} />
          <circle cx="24" cy="12" r="3.4" fill={color} />
          <circle cx="36" cy="22" r="2.6" fill={color} />
          <circle cx="28" cy="36" r="3" fill={color} />
          <circle cx="14" cy="32" r="2.2" fill={color} />
        </svg>
      );
    case 'convex':
      return (
        <svg viewBox="0 0 48 48" className="w-8 h-8" fill="none">
          <circle cx="24" cy="24" r="6" fill={color} />
          <circle cx="24" cy="11" r="2.4" fill={color} opacity="0.7" />
          <circle cx="24" cy="37" r="2.4" fill={color} opacity="0.7" />
          <circle cx="11" cy="24" r="2.4" fill={color} opacity="0.7" />
          <circle cx="37" cy="24" r="2.4" fill={color} opacity="0.7" />
        </svg>
      );
    case 'concave':
      return (
        <svg viewBox="0 0 48 48" className="w-8 h-8" fill="none">
          <circle cx="24" cy="24" r="2.4" fill={color} opacity="0.65" />
          <circle cx="24" cy="10" r="4.2" fill={color} />
          <circle cx="24" cy="38" r="4.2" fill={color} />
          <circle cx="10" cy="24" r="4.2" fill={color} />
          <circle cx="38" cy="24" r="4.2" fill={color} />
        </svg>
      );
  }
}

export const PatternsTab: React.FC<PatternsTabProps> = ({
  pattern,
  scale,
  viewportOffset,
  onPatternChange,
  onResetViewport,
  accentColor,
  t,
}) => {
  const currentScale = (scale || 1).toFixed(2);
  const panX = Math.round(viewportOffset?.x ?? 0);
  const panY = Math.round(viewportOffset?.y ?? 0);

  return (
    <div className="space-y-3 overflow-x-hidden">
      <div className="space-y-2">
        <div className="text-xs font-bold uppercase tracking-wider text-zinc-500 px-1">
          {t?.layoutHeader ?? 'LAYOUT'}
        </div>

        <div className="space-y-2">
          {PATTERN_ORDER.map((id) => {
            const isSelected = pattern === id;
            const info = t?.patterns?.[id] ?? { name: id, desc: '' };
            const badge =
              id === 'mosaic'
                ? t?.badgeClassic
                : id === 'convex' || id === 'concave'
                ? t?.badgeDepth
                : undefined;

            return (
              <button
                key={id}
                type="button"
                onClick={() => onPatternChange(id)}
                className={`w-full text-left flex items-center justify-between gap-2 p-2.5 rounded-2xl border overflow-hidden transition-all cursor-pointer ${
                  isSelected
                    ? 'bg-white dark:bg-zinc-800 shadow-sm border-zinc-300 dark:border-zinc-600'
                    : 'bg-zinc-50/80 dark:bg-zinc-900/50 border-black/5 dark:border-white/5 hover:bg-white dark:hover:bg-zinc-800/80'
                }`}
                style={isSelected ? { borderColor: accentColor } : undefined}
              >
                <div className="flex items-center gap-2.5 min-w-0 flex-1">
                  <div
                    className="w-10 h-10 rounded-xl flex items-center justify-center shrink-0"
                    style={{ backgroundColor: `${accentColor}16` }}
                  >
                    {renderPatternIcon(id, accentColor)}
                  </div>
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center flex-wrap gap-1.5">
                      <span className="text-xs font-bold text-zinc-900 dark:text-zinc-100">
                        {info.name}
                      </span>
                      {badge && (
                        <span
                          className="text-[10px] font-semibold px-1.5 py-0.5 rounded-full text-white whitespace-nowrap shrink-0"
                          style={{ backgroundColor: accentColor }}
                        >
                          {badge}
                        </span>
                      )}
                    </div>
                    <div className="text-[11px] text-zinc-500 dark:text-zinc-400 truncate">
                      {info.desc}
                    </div>
                  </div>
                </div>

                <div
                  className="w-4 h-4 rounded-full border-2 flex items-center justify-center shrink-0"
                  style={{ borderColor: isSelected ? accentColor : '#A1A1AA' }}
                >
                  {isSelected && (
                    <div className="w-2 h-2 rounded-full" style={{ backgroundColor: accentColor }} />
                  )}
                </div>
              </button>
            );
          })}
        </div>
      </div>

      {/* Compact Viewport Preview Bar */}
      <div className="bg-zinc-50 dark:bg-zinc-800/60 rounded-2xl p-3 border border-black/5 dark:border-white/5 flex items-center justify-between gap-2">
        <div className="min-w-0">
          <div className="text-xs font-bold text-zinc-700 dark:text-zinc-200 truncate">
            {t?.viewportPreview ?? 'Preview view'}
          </div>
          <div className="text-[11px] text-zinc-400 font-mono truncate">
            {currentScale}x · X:{panX} Y:{panY}
          </div>
        </div>

        {onResetViewport && (
          <button
            onClick={onResetViewport}
            type="button"
            className="flex items-center gap-1 px-3 py-1.5 rounded-full text-xs font-semibold bg-white dark:bg-zinc-900 border border-black/10 dark:border-white/10 text-zinc-700 dark:text-zinc-200 hover:bg-zinc-100 cursor-pointer whitespace-nowrap shrink-0"
          >
            <RotateCcw size={12} />
            <span>{t?.viewportReset ?? 'Reset'}</span>
          </button>
        )}
      </div>
    </div>
  );
};

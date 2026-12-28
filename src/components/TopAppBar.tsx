import React from 'react';
import { Download, Smartphone, Maximize2, Sparkles, AppWindow, Globe, FileDown, FileUp } from 'lucide-react';
import { I18nStrings, LANG_OPTIONS, LangCode } from '../i18n';

interface TopAppBarProps {
  showLockOverlay: boolean;
  onToggleLockOverlay: () => void;
  onToggleFullscreen: () => void;
  onOpenDownload: () => void;
  onOpenApps: () => void;
  onExportConfig: () => void;
  onImportConfig: () => void;
  lang: LangCode;
  onLangChange: (lang: LangCode) => void;
  t: I18nStrings;
  accentColor: string;
}

export const TopAppBar: React.FC<TopAppBarProps> = ({
  showLockOverlay,
  onToggleLockOverlay,
  onToggleFullscreen,
  onOpenDownload,
  onOpenApps,
  onExportConfig,
  onImportConfig,
  lang,
  onLangChange,
  t,
  accentColor,
}) => {
  return (
    <header
      id="top-app-bar"
      className="absolute top-0 inset-x-0 z-20 flex flex-wrap items-center justify-between gap-2 p-3 sm:p-4 pointer-events-auto transition-opacity duration-200"
    >
      {/* Brand Title Pill */}
      <div className="flex items-center space-x-2 px-3.5 py-1.5 rounded-full bg-white/80 dark:bg-zinc-900/75 backdrop-blur-md shadow-xs border border-black/5">
        <div
          className="w-2.5 h-2.5 rounded-full animate-pulse"
          style={{ backgroundColor: accentColor }}
        />
        <div className="flex items-center space-x-1.5">
          <Sparkles size={14} style={{ color: accentColor }} />
          <span className="text-xs font-bold tracking-tight text-zinc-900 dark:text-zinc-100">
            {t.appName}
          </span>
        </div>
      </div>

      {/* Action Buttons */}
      <div className="flex items-center flex-wrap gap-1.5">
        {/* Language Selector */}
        <label className="flex items-center gap-1 px-2.5 py-1.5 rounded-full bg-white/80 dark:bg-zinc-900/75 backdrop-blur-md shadow-xs border border-black/5 text-xs font-semibold text-zinc-700 dark:text-zinc-200 cursor-pointer">
          <Globe size={13} />
          <select
            aria-label={t.language}
            value={lang}
            onChange={(e) => onLangChange(e.target.value as LangCode)}
            className="bg-transparent outline-none text-xs font-semibold cursor-pointer"
          >
            {LANG_OPTIONS.map((opt) => (
              <option key={opt.code} value={opt.code} className="text-zinc-900 bg-white">
                {opt.label}
              </option>
            ))}
          </select>
        </label>

        {/* Export / Import config.json */}
        <button
          type="button"
          onClick={onExportConfig}
          title={t.exportConfig}
          className="w-8 h-8 rounded-full bg-white/80 dark:bg-zinc-900/75 backdrop-blur-md shadow-xs border border-black/5 flex items-center justify-center text-zinc-700 dark:text-zinc-200 hover:bg-white transition-all cursor-pointer"
        >
          <FileDown size={14} />
        </button>
        <button
          type="button"
          onClick={onImportConfig}
          title={t.importConfig}
          className="w-8 h-8 rounded-full bg-white/80 dark:bg-zinc-900/75 backdrop-blur-md shadow-xs border border-black/5 flex items-center justify-center text-zinc-700 dark:text-zinc-200 hover:bg-white transition-all cursor-pointer"
        >
          <FileUp size={14} />
        </button>

        {/* Get Apps / Release Portal Button */}
        <button
          type="button"
          id="get-apps-header-button"
          onClick={onOpenApps}
          title={t.getApps}
          className="flex items-center space-x-1.5 px-3 py-1.5 rounded-full bg-zinc-900 text-white text-xs font-semibold shadow-sm hover:brightness-110 transition-all cursor-pointer"
        >
          <AppWindow size={13} />
          <span className="hidden sm:inline">{t.getApps}</span>
        </button>

        {/* Toggle Lock Screen Simulation */}
        <button
          id="toggle-lock-screen-button"
          onClick={onToggleLockOverlay}
          title={t.lockScreen}
          className={`flex items-center space-x-1.5 px-3 py-1.5 rounded-full text-xs font-semibold backdrop-blur-md shadow-xs border border-black/5 transition-all cursor-pointer ${
            showLockOverlay
              ? 'bg-zinc-900 text-white'
              : 'bg-white/80 dark:bg-zinc-900/75 text-zinc-700 dark:text-zinc-200 hover:bg-white'
          }`}
        >
          <Smartphone size={14} />
          <span className="hidden md:inline">{t.lockScreen}</span>
        </button>

        {/* Fullscreen Clean View */}
        <button
          id="toggle-fullscreen-button"
          onClick={onToggleFullscreen}
          title="Fullscreen"
          className="w-8 h-8 rounded-full bg-white/80 dark:bg-zinc-900/75 backdrop-blur-md shadow-xs border border-black/5 flex items-center justify-center text-zinc-700 dark:text-zinc-200 hover:bg-white transition-all cursor-pointer"
        >
          <Maximize2 size={14} />
        </button>

        {/* Prominent Download Button */}
        <button
          id="download-wallpaper-header-button"
          onClick={onOpenDownload}
          title={t.download}
          className="flex items-center space-x-1.5 px-3.5 py-1.5 rounded-full text-white text-xs font-bold shadow-md transition-all hover:brightness-110 active:scale-95 cursor-pointer"
          style={{ backgroundColor: accentColor }}
        >
          <Download size={14} />
          <span>{t.download}</span>
        </button>
      </div>
    </header>
  );
};

import { useState, useCallback, useEffect, useRef } from 'react';
import { WallpaperConfig, PatternType, ActiveTab, EmojiStyle } from './types';
import { COLOR_PALETTES, EMOJI_CATEGORIES } from './constants/presets';
import { WallpaperCanvas } from './components/WallpaperCanvas';
import { EmojiTab } from './components/EmojiTab';
import { PatternsTab } from './components/PatternsTab';
import { ColorsTab } from './components/ColorsTab';
import { MotionTab } from './components/MotionTab';
import { SettingsModal } from './components/SettingsModal';
import { ErrorBoundary } from './components/ErrorBoundary';
import { Activity, Eye, Globe, Grid, HelpCircle, Palette, Settings, Shuffle, Smile, X } from 'lucide-react';
import { resolveThemeRender } from './services/themeResolver';
import { detectInitialLang, getStrings, LANG_OPTIONS, LangCode, saveLang } from './i18n';

declare global {
  interface Window {
    chrome?: {
      webview?: {
        postMessage: (msg: unknown) => void;
        addEventListener: (type: string, listener: (e: { data: unknown }) => void) => void;
        removeEventListener: (type: string, listener: (e: { data: unknown }) => void) => void;
      };
    };
  }
}

const ALL_EMOJIS = EMOJI_CATEGORIES.flatMap((c) => c.emojis);
const PATTERNS: PatternType[] = [
  'mosaic',
  'lotus',
  'bloom',
  'stacks',
  'prism',
  'scatter',
  'constellation',
  'convex',
  'concave',
];

const DEFAULT_MINT_PALETTE = COLOR_PALETTES.find((p) => p.id === 'mint-fresh') || COLOR_PALETTES[0];

const DEFAULT_CONFIG: WallpaperConfig = {
  emojis: [
    { id: '1', char: '🎈', style: 'vector' },
    { id: '2', char: '🧁', style: 'vector' },
    { id: '3', char: '🌲', style: 'vector' },
    { id: '4', char: '🍦', style: 'vector' },
  ],
  pattern: 'mosaic',
  density: 1.0,
  palette: DEFAULT_MINT_PALETTE,
  viewportOffset: { x: 0, y: 0 },
  scale: 1.0,
  driftSpeed: 0.25,
  driftAngleDeg: 45,
  driftDirectionMode: 'fixed_angle',
  themeMode: 'auto',
  darkBrightness: 0.75,
  targetFps: 24,
  pauseOnMaximized: true,
  offscreenCacheEnabled: true,
  batterySaveEnabled: true,
  batteryThreshold: 20,
};

export default function App() {
  const params = new URLSearchParams(window.location.search);
  const isWallpaperMode = params.get('mode') === 'wallpaper';

  const [config, setConfig] = useState<WallpaperConfig>(DEFAULT_CONFIG);
  const [systemDark, setSystemDark] = useState<boolean>(
    () => window.matchMedia?.('(prefers-color-scheme: dark)').matches ?? false
  );
  const [isVisible, setIsVisible] = useState<boolean>(true);
  const [batterySaveActive, setBatterySaveActive] = useState<boolean>(false);
  const [activeTab, setActiveTab] = useState<ActiveTab>('emoji');
  const [isCleanView, setIsCleanView] = useState<boolean>(false);
  const [isSettingsOpen, setIsSettingsOpen] = useState<boolean>(false);
  const [isHelpOpen, setIsHelpOpen] = useState<boolean>(false);
  const [lang, setLang] = useState<LangCode>(() => detectInitialLang());
  const i18n = getStrings(lang);
  const handleLangChange = useCallback((next: LangCode) => {
    setLang(next);
    saveLang(next);
  }, []);
  const hasHydratedRef = useRef<boolean>(!window.chrome?.webview);

  const updateAndSync = useCallback((updater: WallpaperConfig | ((prev: WallpaperConfig) => WallpaperConfig)) => {
    setConfig((prev) => {
      const next = typeof updater === 'function' ? updater(prev) : updater;
      if (!isWallpaperMode && hasHydratedRef.current) {
        window.chrome?.webview?.postMessage({ type: 'config', config: next });
      }
      return next;
    });
  }, [isWallpaperMode]);

  const handleRandomize = useCallback(() => {
    const count = 2 + Math.floor(Math.random() * 3);
    const styles: EmojiStyle[] = ['outline', 'vector', 'native'];
    const shuffled = [...ALL_EMOJIS].sort(() => 0.5 - Math.random());
    const randomEmojis = shuffled.slice(0, count).map((char, idx) => ({
      id: `${char}-${idx}-${Date.now()}`,
      char,
      style: styles[Math.floor(Math.random() * styles.length)],
    }));
    const randomPattern = PATTERNS[Math.floor(Math.random() * PATTERNS.length)];
    const randomPalette = COLOR_PALETTES[Math.floor(Math.random() * COLOR_PALETTES.length)];
    const randomScale = Math.round((0.8 + Math.random() * 0.7) * 20) / 20;

    updateAndSync((prev) => ({
      ...prev,
      emojis: randomEmojis,
      pattern: randomPattern,
      palette: randomPalette,
      density: randomScale,
      scale: randomScale,
      viewportOffset: { x: 0, y: 0 },
    }));
  }, [updateAndSync]);

  useEffect(() => {
    const wv = window.chrome?.webview;
    if (!wv) return;
    const handler = (event: { data: unknown }) => {
      const msg = event.data as {
        type?: string;
        config?: WallpaperConfig;
        systemDark?: boolean;
        visible?: boolean;
        batterySaveActive?: boolean;
        command?: string;
      };
      if (!msg || typeof msg !== 'object') return;
      if (msg.type === 'state') {
        if (msg.config) {
          hasHydratedRef.current = true;
          setConfig((prev) => ({ ...prev, ...msg.config }));
        }
        if (typeof msg.systemDark === 'boolean') setSystemDark(msg.systemDark);
        if (typeof msg.batterySaveActive === 'boolean') setBatterySaveActive(msg.batterySaveActive);
      } else if (msg.type === 'visibility' && typeof msg.visible === 'boolean') {
        setIsVisible(msg.visible);
      } else if (msg.type === 'command' && msg.command === 'randomize') {
        handleRandomize();
      }
    };
    wv.addEventListener('message', handler);
    // Notify C# host that React listener is mounted and ready to receive authoritative config.json
    wv.postMessage({ type: 'ready' });
    return () => wv.removeEventListener('message', handler);
  }, [handleRandomize]);

  const resolvedTheme = resolveThemeRender(config, systemDark);
  const accentColor = resolvedTheme.palette.outline;

  if (isWallpaperMode) {
    return (
      <div className="fixed inset-0 w-full h-full overflow-hidden select-none">
        <WallpaperCanvas
          config={config}
          systemDark={systemDark}
          isVisible={isVisible}
          isWallpaperHost={true}
          batterySaveActive={batterySaveActive}
          interactive={false}
        />
      </div>
    );
  }

  const tabs: { id: ActiveTab; label: string; icon: React.ReactNode }[] = [
    { id: 'emoji', label: i18n.tabEmoji, icon: <Smile size={15} /> },
    { id: 'patterns', label: i18n.tabPatterns, icon: <Grid size={15} /> },
    { id: 'colors', label: i18n.tabColors, icon: <Palette size={15} /> },
    { id: 'motion', label: i18n.tabMotion, icon: <Activity size={15} /> },
  ];

  // Desktop Horizontal Split-Pane Layout
  return (
    <ErrorBoundary>
      <div className="fixed inset-0 w-full h-full flex overflow-hidden select-none font-sans bg-zinc-100 dark:bg-zinc-950">
        {/* Left Pane: Wide Interactive Preview Canvas */}
        <div
          className="relative flex-1 h-full overflow-hidden"
          style={{ backgroundColor: resolvedTheme.palette.bg }}
        >
          <WallpaperCanvas
            config={config}
            systemDark={systemDark}
            isVisible={true}
            onClick={() => {
              if (isCleanView) setIsCleanView(false);
            }}
            onViewportChange={(offset, scale) =>
              updateAndSync((prev) => ({
                ...prev,
                viewportOffset: offset,
                scale: typeof scale === 'number' ? scale : prev.scale,
              }))
            }
          />

          <div className="absolute top-3 inset-x-3 z-20 flex flex-wrap items-center justify-between gap-2 pointer-events-none">
            <div className="px-3 py-1.5 rounded-full bg-white/85 backdrop-blur-md shadow-md text-xs font-bold text-zinc-900 pointer-events-auto whitespace-nowrap shrink-0">
              {i18n.appName}
            </div>

            <div className="flex items-center gap-2 pointer-events-auto">
              <button
                onClick={() => setIsCleanView(!isCleanView)}
                className="px-3 h-8 rounded-full bg-white/85 backdrop-blur-md shadow-md flex items-center space-x-1.5 text-xs font-semibold text-zinc-800 hover:bg-white cursor-pointer whitespace-nowrap shrink-0"
                title={isCleanView ? i18n.exitFullscreen : i18n.fullscreen}
              >
                <Eye size={14} />
                <span>{isCleanView ? i18n.exitFullscreen : i18n.fullscreen}</span>
              </button>
              <button
                onClick={handleRandomize}
                className="px-3 h-8 rounded-full text-white shadow-md flex items-center space-x-1.5 text-xs font-bold cursor-pointer whitespace-nowrap shrink-0"
                style={{ backgroundColor: accentColor }}
              >
                <Shuffle size={14} />
                <span>{i18n.randomize}</span>
              </button>
            </div>
          </div>
        </div>

        {/* Right Pane: Compact Desktop Control Sidebar */}
        {!isCleanView && (
          <aside
            className="w-[380px] lg:w-[420px] h-full flex flex-col overflow-x-hidden bg-white dark:bg-zinc-900 border-l border-black/10 dark:border-white/10 shadow-xl"
            style={{ zoom: config.uiScale ?? 1.0 } as React.CSSProperties}
          >
            {/* Sidebar Header */}
            <div className="px-4 py-3 border-b border-black/5 dark:border-white/10 flex items-center justify-between gap-2">
              <div className="min-w-0">
                <h1 className="text-sm font-bold text-zinc-900 dark:text-zinc-100 truncate">{i18n.workbenchTitle}</h1>
                <p className="text-[11px] text-zinc-500 truncate">{i18n.workbenchSubtitle}</p>
              </div>
              <div className="flex items-center gap-1.5">
                <label className="flex items-center gap-1 px-2 py-1 rounded-lg bg-zinc-100 dark:bg-zinc-800 text-xs font-semibold text-zinc-700 dark:text-zinc-200 cursor-pointer">
                  <Globe size={12} />
                  <select
                    aria-label={i18n.language}
                    value={lang}
                    onChange={(e) => handleLangChange(e.target.value as LangCode)}
                    className="bg-transparent outline-none text-[11px] font-semibold cursor-pointer"
                  >
                    {LANG_OPTIONS.map((opt) => (
                      <option key={opt.code} value={opt.code} className="text-zinc-900 bg-white">
                        {opt.label}
                      </option>
                    ))}
                  </select>
                </label>
                <button
                  onClick={() => setIsHelpOpen(true)}
                  className="w-8 h-8 rounded-xl bg-zinc-100 dark:bg-zinc-800 flex items-center justify-center text-zinc-700 dark:text-zinc-200 hover:bg-zinc-200 cursor-pointer"
                  title={i18n.help}
                >
                  <HelpCircle size={16} />
                </button>
                <button
                  onClick={() => setIsSettingsOpen(true)}
                  className="w-8 h-8 rounded-xl bg-zinc-100 dark:bg-zinc-800 flex items-center justify-center text-zinc-700 dark:text-zinc-200 hover:bg-zinc-200 cursor-pointer"
                  title={i18n.settings}
                >
                  <Settings size={16} />
                </button>
              </div>
            </div>

            {/* Top Segmented Tabs */}
            <div className="grid grid-cols-4 gap-1 p-2 bg-zinc-100/70 dark:bg-zinc-800/50 border-b border-black/5 dark:border-white/10">
              {tabs.map((t) => {
                const active = activeTab === t.id;
                return (
                  <button
                    key={t.id}
                    onClick={() => setActiveTab(t.id)}
                    className={`flex items-center justify-center space-x-1.5 py-2 rounded-xl text-xs font-semibold transition-all cursor-pointer ${
                      active
                        ? 'bg-white dark:bg-zinc-900 shadow-xs text-zinc-900 dark:text-white'
                        : 'text-zinc-500 hover:text-zinc-800'
                    }`}
                    style={active ? { color: accentColor } : undefined}
                  >
                    {t.icon}
                    <span>{t.label}</span>
                  </button>
                );
              })}
            </div>

            {/* Scrollable Tab Body */}
            <div className="flex-1 overflow-y-auto overflow-x-hidden p-4 space-y-4">
              {activeTab === 'emoji' && (
                <EmojiTab
                  emojis={config.emojis}
                  onChange={(newEmojis) => updateAndSync((prev) => ({ ...prev, emojis: newEmojis }))}
                  accentColor={accentColor}
                  t={i18n}
                />
              )}
              {activeTab === 'patterns' && (
                <PatternsTab
                  pattern={config.pattern}
                  scale={config.scale || 1.0}
                  viewportOffset={config.viewportOffset}
                  onPatternChange={(pattern) => updateAndSync((prev) => ({ ...prev, pattern }))}
                  onResetViewport={() =>
                    updateAndSync((prev) => ({
                      ...prev,
                      viewportOffset: { x: 0, y: 0 },
                      scale: 1.0,
                    }))
                  }
                  accentColor={accentColor}
                  t={i18n}
                />
              )}
              {activeTab === 'colors' && (
                <ColorsTab
                  palette={config.palette}
                  onPaletteChange={(palette) => updateAndSync((prev) => ({ ...prev, palette }))}
                  accentColor={accentColor}
                  lang={lang}
                />
              )}
              {activeTab === 'motion' && (
                <MotionTab
                  config={config}
                  onUpdateConfig={(next) => updateAndSync(next)}
                  accentColor={accentColor}
                  lang={lang}
                />
              )}
            </div>
          </aside>
        )}

        <SettingsModal
          isOpen={isSettingsOpen}
          onClose={() => setIsSettingsOpen(false)}
          config={config}
          systemDark={systemDark}
          lang={lang}
          onUpdateConfig={(next) => updateAndSync(next)}
        />

        {isHelpOpen && (
          <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 backdrop-blur-xs p-4">
            <div className="w-full max-w-md max-h-[84vh] overflow-y-auto rounded-3xl bg-white dark:bg-zinc-900 text-zinc-900 dark:text-zinc-100 p-5 shadow-2xl border border-black/10 dark:border-white/10 space-y-3 text-xs">
              <div className="flex items-center justify-between">
                <h3 className="text-base font-bold">{i18n.tutorialWinTitle}</h3>
                <button
                  onClick={() => setIsHelpOpen(false)}
                  className="w-8 h-8 rounded-full bg-zinc-100 dark:bg-zinc-800 flex items-center justify-center cursor-pointer"
                >
                  <X size={16} />
                </button>
              </div>
              <ul className="list-disc pl-4 space-y-1.5 text-zinc-700 dark:text-zinc-300">
                {i18n.tutorialWinItems.map((line, idx) => (
                  <li key={idx}>{line}</li>
                ))}
              </ul>
              <div className="border-t border-black/5 dark:border-white/10 pt-2.5">
                <div className="font-bold mb-1">{i18n.tutorialWebTitle}</div>
                <ul className="list-disc pl-4 space-y-1 text-zinc-600 dark:text-zinc-400">
                  {i18n.tutorialWebItems.map((line, idx) => (
                    <li key={idx}>{line}</li>
                  ))}
                </ul>
              </div>
            </div>
          </div>
        )}
      </div>
    </ErrorBoundary>
  );
}

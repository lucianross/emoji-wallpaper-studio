import React from 'react';
import { X } from 'lucide-react';
import { ThemeMode, WallpaperConfig } from '../types';
import { resolveThemeRender } from '../services/themeResolver';
import { LangCode } from '../i18n';

interface SettingsModalProps {
  isOpen: boolean;
  onClose: () => void;
  config: WallpaperConfig;
  systemDark: boolean;
  lang?: LangCode;
  onUpdateConfig: (next: WallpaperConfig) => void;
}

const SETTINGS_I18N: Record<LangCode, {
  title: string;
  themeLabel: string;
  nowDark: string;
  nowDay: string;
  day: string;
  night: string;
  auto: string;
  brightness: string;
  uiScale: string;
  powerSection: string;
  fpsCap: string;
  pauseMax: string;
  pauseMaxSub: string;
  cacheAccel: string;
  cacheAccelSub: string;
  batterySave: string;
  batterySaveSub: string;
  threshold: string;
}> = {
  EN: {
    title: 'Settings', themeLabel: 'Appearance', nowDark: 'Dark active', nowDay: 'Light active',
    day: 'Light', night: 'Dark', auto: 'Auto', brightness: 'Night brightness', uiScale: 'UI scale',
    powerSection: 'Performance', fpsCap: 'Desktop frame rate cap',
    pauseMax: 'Pause when covered', pauseMaxSub: 'Sleep when a maximized window covers the desktop',
    cacheAccel: 'Tile cache acceleration', cacheAccelSub: 'Pre-render repeating tiles to lower CPU usage',
    batterySave: 'Battery saver', batterySaveSub: 'Drop to 15fps on low battery', threshold: 'Threshold:',
  },
  'ZH-S': {
    title: '设置', themeLabel: '日夜主题', nowDark: '当前：黑夜', nowDay: '当前：白天',
    day: '白天', night: '黑夜', auto: '自适应', brightness: '黑夜亮度', uiScale: 'UI 缩放',
    powerSection: '省电与性能', fpsCap: '桌面帧率上限',
    pauseMax: '窗口最大化/遮挡暂停', pauseMaxSub: '桌面被盖住时自动休眠',
    cacheAccel: '离屏贴图缓存加速', cacheAccelSub: '预渲染循环贴图降低 CPU 占用',
    batterySave: '低电量自动省电', batterySaveSub: '拔电低于阈值时降至 15fps', threshold: '低电量阈值：',
  },
  'ZH-T': {
    title: '設定', themeLabel: '日夜主題', nowDark: '目前：黑夜', nowDay: '目前：白天',
    day: '白天', night: '黑夜', auto: '自適應', brightness: '黑夜亮度', uiScale: 'UI 縮放',
    powerSection: '省電與效能', fpsCap: '桌面影格率上限',
    pauseMax: '視窗最大化/遮蔽暫停', pauseMaxSub: '桌面被蓋住時自動休眠',
    cacheAccel: '離屏貼圖快取加速', cacheAccelSub: '預渲染循環貼圖降低 CPU 佔用',
    batterySave: '低電量自動省電', batterySaveSub: '拔電低於閾值時降至 15fps', threshold: '低電量閾值：',
  },
  ES: {
    title: 'Ajustes', themeLabel: 'Apariencia', nowDark: 'Oscuro activo', nowDay: 'Claro activo',
    day: 'Claro', night: 'Oscuro', auto: 'Auto', brightness: 'Brillo nocturno', uiScale: 'Escala de UI',
    powerSection: 'Rendimiento', fpsCap: 'Límite de FPS',
    pauseMax: 'Pausar al cubrir', pauseMaxSub: 'Pausa cuando una ventana maximizada tapa el escritorio',
    cacheAccel: 'Caché de mosaico', cacheAccelSub: 'Pre-renderiza patrones para reducir CPU',
    batterySave: 'Ahorro de batería', batterySaveSub: 'Bajar a 15fps con batería baja', threshold: 'Umbral:',
  },
  JA: {
    title: '設定', themeLabel: '外観モード', nowDark: '現在：ダーク', nowDay: '現在：ライト',
    day: 'ライト', night: 'ダーク', auto: '自動', brightness: 'ダーク時の明るさ', uiScale: 'UI 倍率',
    powerSection: '省電力・パフォーマンス', fpsCap: 'デスクトップ FPS 上限',
    pauseMax: '最大化時に自動停止', pauseMaxSub: '全画面や最大化ウィンドウで自動休止',
    cacheAccel: 'タイルキャッシュ高速化', cacheAccelSub: '事前描画で CPU 負荷を低減',
    batterySave: 'バッテリー節約', batterySaveSub: '低残量時は 15fps に制限', threshold: 'しきい値:',
  },
  KO: {
    title: '설정', themeLabel: '테마 모드', nowDark: '현재: 다크', nowDay: '현재: 라이트',
    day: '라이트', night: '다크', auto: '자동', brightness: '다크 모드 밝기', uiScale: 'UI 크기',
    powerSection: '성능 및 절전', fpsCap: '데스크톱 FPS 제한',
    pauseMax: '창 최대화 시 일시정지', pauseMaxSub: '바탕화면이 가려지면 자동 휴면',
    cacheAccel: '타일 캐시 가속', cacheAccelSub: '반복 타일을 미리 그려 CPU 사용량 절감',
    batterySave: '배터리 절전', batterySaveSub: '배터리 부족 시 15fps 로 제한', threshold: '임계값:',
  },
  FR: {
    title: 'Paramètres', themeLabel: 'Apparence', nowDark: 'Sombre actif', nowDay: 'Clair actif',
    day: 'Clair', night: 'Sombre', auto: 'Auto', brightness: 'Luminosité nocturne', uiScale: 'Échelle UI',
    powerSection: 'Performance', fpsCap: 'Limite FPS bureau',
    pauseMax: 'Pause si recouvert', pauseMaxSub: 'Veille lorsqu’une fenêtre maximisée couvre le bureau',
    cacheAccel: 'Cache de tuiles', cacheAccelSub: 'Pré-rendu des motifs pour réduire le CPU',
    batterySave: 'Économie batterie', batterySaveSub: 'Passe à 15fps sur batterie faible', threshold: 'Seuil :',
  },
};

export const SettingsModal: React.FC<SettingsModalProps> = ({
  isOpen,
  onClose,
  config,
  systemDark,
  lang = 'EN',
  onUpdateConfig,
}) => {
  if (!isOpen) return null;

  const ui = SETTINGS_I18N[lang] || SETTINGS_I18N.EN;
  const mode: ThemeMode = config.themeMode || 'auto';
  const brightness = config.darkBrightness ?? 0.75;
  const uiScale = config.uiScale ?? 1.0;
  const resolved = resolveThemeRender(config, systemDark);

  const targetFps = config.targetFps ?? 24;
  const pauseOnMaximized = config.pauseOnMaximized ?? true;
  const offscreenCacheEnabled = config.offscreenCacheEnabled ?? true;
  const batterySaveEnabled = config.batterySaveEnabled ?? true;
  const batteryThreshold = config.batteryThreshold ?? 20;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 backdrop-blur-xs p-4">
      <div className="w-full max-w-md max-h-[88vh] overflow-y-auto rounded-3xl bg-white dark:bg-zinc-900 p-5 shadow-2xl border border-black/10 dark:border-white/10 space-y-4">
        <div className="flex items-center justify-between">
          <h3 className="text-base font-bold text-zinc-900 dark:text-zinc-100">{ui.title}</h3>
          <button
            type="button"
            onClick={onClose}
            className="w-8 h-8 rounded-full bg-zinc-100 dark:bg-zinc-800 flex items-center justify-center cursor-pointer"
          >
            <X size={16} />
          </button>
        </div>

        {/* 1. Day/Night Theme */}
        <div className="space-y-2">
          <div className="flex items-center justify-between text-xs font-semibold">
            <span className="text-zinc-700 dark:text-zinc-200">{ui.themeLabel}</span>
            <span className="text-emerald-600">{resolved.isDarkActive ? ui.nowDark : ui.nowDay}</span>
          </div>
          <div className="grid grid-cols-3 gap-2">
            {[
              { id: 'day' as const, label: ui.day },
              { id: 'night' as const, label: ui.night },
              { id: 'auto' as const, label: ui.auto },
            ].map((m) => (
              <button
                key={m.id}
                type="button"
                onClick={() => onUpdateConfig({ ...config, themeMode: m.id })}
                className={`py-2 rounded-xl text-xs font-semibold cursor-pointer transition-all ${
                  mode === m.id
                    ? 'bg-zinc-900 text-white dark:bg-white dark:text-zinc-900'
                    : 'bg-zinc-100 dark:bg-zinc-800 text-zinc-700 dark:text-zinc-200'
                }`}
              >
                {m.label}
              </button>
            ))}
          </div>
        </div>

        {/* 2. Dark Brightness */}
        <div className="space-y-1.5 pt-2 border-t border-black/5 dark:border-white/10">
          <div className="flex items-center justify-between text-xs font-semibold">
            <span className="text-zinc-700 dark:text-zinc-200">{ui.brightness}</span>
            <span className="font-mono">{Math.round(brightness * 100)}%</span>
          </div>
          <input
            type="range"
            min={0.2}
            max={1.0}
            step={0.01}
            value={brightness}
            onChange={(e) => onUpdateConfig({ ...config, darkBrightness: parseFloat(e.target.value) })}
            className="w-full cursor-pointer"
          />
        </div>

        {/* 3. UI Scale (85% / 100% / 115%) */}
        <div className="space-y-2 pt-2 border-t border-black/5 dark:border-white/10">
          <span className="text-xs font-semibold text-zinc-700 dark:text-zinc-200 block">
            {ui.uiScale}
          </span>
          <div className="grid grid-cols-3 gap-2">
            {[0.85, 1.0, 1.15].map((s) => (
              <button
                key={s}
                type="button"
                onClick={() => onUpdateConfig({ ...config, uiScale: s })}
                className={`py-2 rounded-xl text-xs font-semibold cursor-pointer transition-all ${
                  Math.abs(uiScale - s) < 0.03
                    ? 'bg-zinc-900 text-white dark:bg-white dark:text-zinc-900'
                    : 'bg-zinc-100 dark:bg-zinc-800 text-zinc-700 dark:text-zinc-200'
                }`}
              >
                {Math.round(s * 100)}%
              </button>
            ))}
          </div>
        </div>

        {/* 4. Power-Saving & Performance Section */}
        <div className="space-y-3 pt-3 border-t border-black/5 dark:border-white/10">
          <h4 className="text-xs font-bold uppercase tracking-wider text-zinc-500">{ui.powerSection}</h4>

          <div className="space-y-1.5">
            <span className="text-xs font-semibold text-zinc-700 dark:text-zinc-200 block">
              {ui.fpsCap}
            </span>
            <div className="grid grid-cols-4 gap-1.5">
              {[15, 24, 30, 60].map((fps) => (
                <button
                  key={fps}
                  type="button"
                  onClick={() => onUpdateConfig({ ...config, targetFps: fps })}
                  className={`py-1.5 px-1 rounded-xl text-xs font-semibold cursor-pointer transition-all ${
                    targetFps === fps
                      ? 'bg-zinc-900 text-white dark:bg-white dark:text-zinc-900'
                      : 'bg-zinc-100 dark:bg-zinc-800 text-zinc-700 dark:text-zinc-200'
                  }`}
                >
                  {fps}fps
                </button>
              ))}
            </div>
          </div>

          <label className="flex items-center justify-between gap-3 cursor-pointer">
            <div>
              <div className="text-xs font-semibold text-zinc-800 dark:text-zinc-100">{ui.pauseMax}</div>
              <div className="text-[11px] text-zinc-500">{ui.pauseMaxSub}</div>
            </div>
            <input
              type="checkbox"
              checked={pauseOnMaximized}
              onChange={(e) => onUpdateConfig({ ...config, pauseOnMaximized: e.target.checked })}
              className="w-4 h-4 accent-emerald-600 cursor-pointer shrink-0"
            />
          </label>

          <label className="flex items-center justify-between gap-3 cursor-pointer">
            <div>
              <div className="text-xs font-semibold text-zinc-800 dark:text-zinc-100">{ui.cacheAccel}</div>
              <div className="text-[11px] text-zinc-500">{ui.cacheAccelSub}</div>
            </div>
            <input
              type="checkbox"
              checked={offscreenCacheEnabled}
              onChange={(e) => onUpdateConfig({ ...config, offscreenCacheEnabled: e.target.checked })}
              className="w-4 h-4 accent-emerald-600 cursor-pointer shrink-0"
            />
          </label>

          <div className="space-y-1.5">
            <label className="flex items-center justify-between gap-3 cursor-pointer">
              <div>
                <div className="text-xs font-semibold text-zinc-800 dark:text-zinc-100">{ui.batterySave}</div>
                <div className="text-[11px] text-zinc-500">{ui.batterySaveSub}</div>
              </div>
              <input
                type="checkbox"
                checked={batterySaveEnabled}
                onChange={(e) => onUpdateConfig({ ...config, batterySaveEnabled: e.target.checked })}
                className="w-4 h-4 accent-emerald-600 cursor-pointer shrink-0"
              />
            </label>
            {batterySaveEnabled && (
              <div className="flex items-center space-x-2 pl-1">
                <span className="text-[11px] text-zinc-500">{ui.threshold}</span>
                {[20, 30].map((t) => (
                  <button
                    key={t}
                    type="button"
                    onClick={() => onUpdateConfig({ ...config, batteryThreshold: t })}
                    className={`px-2.5 py-1 rounded-lg text-[11px] font-semibold cursor-pointer ${
                      batteryThreshold === t
                        ? 'bg-zinc-900 text-white dark:bg-white dark:text-zinc-900'
                        : 'bg-zinc-100 dark:bg-zinc-800 text-zinc-600 dark:text-zinc-300'
                    }`}
                  >
                    {t}%
                  </button>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};

import React from 'react';
import { X } from 'lucide-react';
import { ThemeMode, WallpaperConfig } from '../types';
import { resolveThemeRender } from '../services/themeResolver';

interface SettingsModalProps {
  isOpen: boolean;
  onClose: () => void;
  config: WallpaperConfig;
  systemDark: boolean;
  onUpdateConfig: (next: WallpaperConfig) => void;
}

export const SettingsModal: React.FC<SettingsModalProps> = ({
  isOpen,
  onClose,
  config,
  systemDark,
  onUpdateConfig,
}) => {
  if (!isOpen) return null;

  const mode: ThemeMode = config.themeMode || 'auto';
  const brightness = config.darkBrightness ?? 0.75;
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
          <h3 className="text-base font-bold text-zinc-900 dark:text-zinc-100">壁纸全局设置 (v2.5.6)</h3>
          <button
            onClick={onClose}
            className="w-8 h-8 rounded-full bg-zinc-100 dark:bg-zinc-800 flex items-center justify-center cursor-pointer"
          >
            <X size={16} />
          </button>
        </div>

        {/* 1. Day/Night Theme */}
        <div className="space-y-2">
          <div className="flex items-center justify-between text-xs font-semibold">
            <span className="text-zinc-700 dark:text-zinc-200">日夜主题模式</span>
            <span className="text-emerald-600">{resolved.isDarkActive ? '当前：黑夜' : '当前：白天'}</span>
          </div>
          <div className="grid grid-cols-3 gap-2">
            {[
              { id: 'day' as const, label: '白天' },
              { id: 'night' as const, label: '黑夜' },
              { id: 'auto' as const, label: '自适应' },
            ].map((m) => (
              <button
                key={m.id}
                onClick={() => onUpdateConfig({ ...config, themeMode: m.id })}
                className={`py-2 rounded-xl text-xs font-semibold border cursor-pointer transition-all ${
                  mode === m.id
                    ? 'bg-zinc-900 text-white dark:bg-white dark:text-zinc-900 border-transparent'
                    : 'bg-zinc-100 dark:bg-zinc-800 text-zinc-700 dark:text-zinc-200 border-transparent'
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
            <span className="text-zinc-700 dark:text-zinc-200">黑夜模式整体亮度</span>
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

        {/* 3. Power-Saving & Performance Section */}
        <div className="space-y-3 pt-3 border-t border-black/5 dark:border-white/10">
          <h4 className="text-xs font-bold uppercase tracking-wider text-zinc-500">省电与性能调节</h4>

          {/* FPS Cap */}
          <div className="space-y-1.5">
            <span className="text-xs font-semibold text-zinc-700 dark:text-zinc-200 block">
              桌面帧率上限
            </span>
            <div className="grid grid-cols-4 gap-1.5">
              {[
                { fps: 15, label: '15fps\n极省电' },
                { fps: 24, label: '24fps\n均衡' },
                { fps: 30, label: '30fps\n流畅' },
                { fps: 60, label: '60fps\n高刷' },
              ].map((opt) => (
                <button
                  key={opt.fps}
                  onClick={() => onUpdateConfig({ ...config, targetFps: opt.fps })}
                  className={`py-1.5 px-1 rounded-xl text-[11px] font-semibold whitespace-pre-line leading-tight cursor-pointer transition-all ${
                    targetFps === opt.fps
                      ? 'bg-zinc-900 text-white dark:bg-white dark:text-zinc-900'
                      : 'bg-zinc-100 dark:bg-zinc-800 text-zinc-700 dark:text-zinc-200'
                  }`}
                >
                  {opt.label}
                </button>
              ))}
            </div>
          </div>

          {/* Toggle: Pause on Maximized / Occluded */}
          <label className="flex items-center justify-between gap-3 cursor-pointer">
            <div>
              <div className="text-xs font-semibold text-zinc-800 dark:text-zinc-100">窗口最大化/遮挡自动暂停</div>
              <div className="text-[11px] text-zinc-500">工作软件最大化盖住桌面时停止渲染（零算力）</div>
            </div>
            <input
              type="checkbox"
              checked={pauseOnMaximized}
              onChange={(e) => onUpdateConfig({ ...config, pauseOnMaximized: e.target.checked })}
              className="w-4 h-4 accent-emerald-600 cursor-pointer"
            />
          </label>

          {/* Toggle: Offscreen Tile Cache */}
          <label className="flex items-center justify-between gap-3 cursor-pointer">
            <div>
              <div className="text-xs font-semibold text-zinc-800 dark:text-zinc-100">离屏贴图缓存加速</div>
              <div className="text-[11px] text-zinc-500">常规平铺图案预渲染缓存，大幅降低 CPU/GPU 占用</div>
            </div>
            <input
              type="checkbox"
              checked={offscreenCacheEnabled}
              onChange={(e) => onUpdateConfig({ ...config, offscreenCacheEnabled: e.target.checked })}
              className="w-4 h-4 accent-emerald-600 cursor-pointer"
            />
          </label>

          {/* Toggle: Battery Power Save */}
          <div className="space-y-1.5">
            <label className="flex items-center justify-between gap-3 cursor-pointer">
              <div>
                <div className="text-xs font-semibold text-zinc-800 dark:text-zinc-100">使用电池/低电量自动省电</div>
                <div className="text-[11px] text-zinc-500">笔记本拔电低于阈值时自动降频至 15fps</div>
              </div>
              <input
                type="checkbox"
                checked={batterySaveEnabled}
                onChange={(e) => onUpdateConfig({ ...config, batterySaveEnabled: e.target.checked })}
                className="w-4 h-4 accent-emerald-600 cursor-pointer"
              />
            </label>
            {batterySaveEnabled && (
              <div className="flex items-center space-x-2 pl-1">
                <span className="text-[11px] text-zinc-500">低电量阈值:</span>
                {[20, 30].map((t) => (
                  <button
                    key={t}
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

import React from 'react';
import { DriftDirectionMode, WallpaperConfig } from '../types';

interface MotionTabProps {
  config: WallpaperConfig;
  onUpdateConfig: (next: WallpaperConfig) => void;
  accentColor: string;
}

export const MotionTab: React.FC<MotionTabProps> = ({
  config,
  onUpdateConfig,
  accentColor,
}) => {
  const speed = config.driftSpeed ?? 0.25;
  const speedPct = Math.round(speed * 100);
  const angle = Math.round(config.driftAngleDeg ?? 45);
  const mode: DriftDirectionMode = config.driftDirectionMode || 'fixed_angle';

  return (
    <div className="space-y-4">
      <div className="space-y-2">
        <div className="flex items-center justify-between text-xs font-semibold text-zinc-700 dark:text-zinc-200">
          <span>无级漂移速度</span>
          <span className="font-mono">{speedPct}% ({speed <= 0.01 ? '已暂停' : speed <= 0.35 ? '慢速微漂移' : speed <= 0.7 ? '中速巡航' : '快速流动'})</span>
        </div>
        <input
          type="range"
          min={0}
          max={1}
          step={0.01}
          value={speed}
          onChange={(e) => onUpdateConfig({ ...config, driftSpeed: parseFloat(e.target.value) })}
          className="w-full accent-emerald-600 cursor-pointer"
          style={{ accentColor }}
        />
        <div className="grid grid-cols-4 gap-2">
          {[
            { label: '暂停', v: 0 },
            { label: '慢速', v: 0.25 },
            { label: '中速', v: 0.55 },
            { label: '快速', v: 0.9 },
          ].map((p) => {
            const active = Math.abs(speed - p.v) < 0.04;
            return (
              <button
                key={p.label}
                onClick={() => onUpdateConfig({ ...config, driftSpeed: p.v })}
                className={`py-1.5 rounded-xl text-xs font-semibold border transition-all cursor-pointer ${
                  active ? 'text-white border-transparent shadow-xs' : 'bg-white/70 dark:bg-zinc-800 border-black/10 text-zinc-700 dark:text-zinc-200'
                }`}
                style={active ? { backgroundColor: accentColor } : undefined}
              >
                {p.label}
              </button>
            );
          })}
        </div>
      </div>

      <div className="space-y-2">
        <span className="text-xs font-semibold text-zinc-500 uppercase tracking-wider">漂移模式</span>
        <div className="grid grid-cols-2 gap-2">
          {[
            { id: 'fixed_angle' as const, label: '定向巡航 (0°–360°)' },
            { id: 'breathing' as const, label: '自由呼吸漂移' },
          ].map((m) => {
            const active = mode === m.id;
            return (
              <button
                key={m.id}
                onClick={() => onUpdateConfig({ ...config, driftDirectionMode: m.id })}
                className={`py-2 px-3 rounded-xl text-xs font-semibold border transition-all cursor-pointer ${
                  active ? 'text-white border-transparent shadow-xs' : 'bg-white/70 dark:bg-zinc-800 border-black/10 text-zinc-700 dark:text-zinc-200'
                }`}
                style={active ? { backgroundColor: accentColor } : undefined}
              >
                {m.label}
              </button>
            );
          })}
        </div>
      </div>

      {mode === 'fixed_angle' && (
        <div className="space-y-2">
          <div className="flex items-center justify-between text-xs font-semibold text-zinc-700 dark:text-zinc-200">
            <span>漂移方向角</span>
            <span className="font-mono">{angle}°</span>
          </div>
          <input
            type="range"
            min={0}
            max={360}
            step={1}
            value={angle}
            onChange={(e) => onUpdateConfig({ ...config, driftAngleDeg: parseFloat(e.target.value) })}
            className="w-full cursor-pointer"
            style={{ accentColor }}
          />
          <div className="grid grid-cols-6 gap-1.5">
            {[
              { label: '↑ 上', deg: 270 },
              { label: '↓ 下', deg: 90 },
              { label: '← 左', deg: 180 },
              { label: '→ 右', deg: 0 },
              { label: '↗ 右上', deg: 315 },
              { label: '↘ 右下', deg: 45 },
            ].map((d) => {
              const active = Math.abs(angle - d.deg) < 5;
              return (
                <button
                  key={d.label}
                  onClick={() => onUpdateConfig({ ...config, driftAngleDeg: d.deg })}
                  className={`py-1.5 rounded-lg text-[11px] font-semibold border cursor-pointer ${
                    active ? 'text-white border-transparent' : 'bg-white/70 dark:bg-zinc-800 border-black/10 text-zinc-700 dark:text-zinc-200'
                  }`}
                  style={active ? { backgroundColor: accentColor } : undefined}
                >
                  {d.label}
                </button>
              );
            })}
          </div>
        </div>
      )}

      <div className="space-y-1">
        <div className="flex items-center justify-between text-xs font-semibold text-zinc-700 dark:text-zinc-200">
          <span>画幅缩放倍率 (支持滚轮缩放)</span>
          <span className="font-mono">{(config.scale || 1).toFixed(2)}x</span>
        </div>
        <input
          type="range"
          min={0.2}
          max={3.0}
          step={0.05}
          value={config.scale || 1.0}
          onChange={(e) => onUpdateConfig({ ...config, scale: parseFloat(e.target.value) })}
          className="w-full cursor-pointer"
          style={{ accentColor }}
        />
      </div>
    </div>
  );
};

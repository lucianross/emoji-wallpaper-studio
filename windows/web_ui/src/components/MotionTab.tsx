import React from 'react';
import { DriftDirectionMode, WallpaperConfig } from '../types';
import { LangCode } from '../i18n';

interface MotionTabProps {
  config: WallpaperConfig;
  onUpdateConfig: (next: WallpaperConfig) => void;
  accentColor: string;
  lang?: LangCode;
}

const MOTION_UI: Record<LangCode, {
  speed: string; paused: string; slow: string; medium: string; fast: string;
  mode: string; fixedAngle: string; breathing: string; angle: string;
  up: string; down: string; left: string; right: string; upRight: string; downRight: string;
}> = {
  EN: {
    speed: 'Drift speed', paused: 'Paused', slow: 'Slow', medium: 'Medium', fast: 'Fast',
    mode: 'Mode', fixedAngle: 'Cruise (0°–360°)', breathing: 'Breathing drift', angle: 'Direction angle',
    up: '↑', down: '↓', left: '←', right: '→', upRight: '↗', downRight: '↘',
  },
  'ZH-S': {
    speed: '漂移速度', paused: '暂停', slow: '慢速', medium: '中速', fast: '快速',
    mode: '漂移模式', fixedAngle: '定向巡航 (0°–360°)', breathing: '自由呼吸', angle: '方向角',
    up: '↑ 上', down: '↓ 下', left: '← 左', right: '→ 右', upRight: '↗ 右上', downRight: '↘ 右下',
  },
  'ZH-T': {
    speed: '漂移速度', paused: '暫停', slow: '慢速', medium: '中速', fast: '快速',
    mode: '漂移模式', fixedAngle: '定向巡航 (0°–360°)', breathing: '自由呼吸', angle: '方向角',
    up: '↑ 上', down: '↓ 下', left: '← 左', right: '→ 右', upRight: '↗ 右上', downRight: '↘ 右下',
  },
  ES: {
    speed: 'Velocidad', paused: 'Pausa', slow: 'Lenta', medium: 'Media', fast: 'Rápida',
    mode: 'Modo', fixedAngle: 'Crucero (0°–360°)', breathing: 'Respiración', angle: 'Ángulo',
    up: '↑', down: '↓', left: '←', right: '→', upRight: '↗', downRight: '↘',
  },
  JA: {
    speed: '移動速度', paused: '停止', slow: '低速', medium: '中速', fast: '高速',
    mode: 'モード', fixedAngle: '定方向 (0°–360°)', breathing: 'ゆらぎ移動', angle: '方向角',
    up: '↑', down: '↓', left: '←', right: '→', upRight: '↗', downRight: '↘',
  },
  KO: {
    speed: '이동 속도', paused: '정지', slow: '느리게', medium: '보통', fast: '빠르게',
    mode: '모드', fixedAngle: '방향 고정 (0°–360°)', breathing: '자유 부유', angle: '방향 각도',
    up: '↑', down: '↓', left: '←', right: '→', upRight: '↗', downRight: '↘',
  },
  FR: {
    speed: 'Vitesse', paused: 'Pause', slow: 'Lent', medium: 'Moyen', fast: 'Rapide',
    mode: 'Mode', fixedAngle: 'Croisière (0°–360°)', breathing: 'Respiration', angle: 'Angle',
    up: '↑', down: '↓', left: '←', right: '→', upRight: '↗', downRight: '↘',
  },
};

export const MotionTab: React.FC<MotionTabProps> = ({
  config,
  onUpdateConfig,
  accentColor,
  lang = 'EN',
}) => {
  const ui = MOTION_UI[lang] || MOTION_UI.EN;
  const speed = config.driftSpeed ?? 0.25;
  const speedPct = Math.round(speed * 100);
  const angle = Math.round(config.driftAngleDeg ?? 45);
  const mode: DriftDirectionMode = config.driftDirectionMode || 'fixed_angle';
  const speedLabel = speed <= 0.01 ? ui.paused : speed <= 0.35 ? ui.slow : speed <= 0.7 ? ui.medium : ui.fast;

  return (
    <div className="space-y-4 overflow-x-hidden">
      <div className="space-y-2">
        <div className="flex items-center justify-between text-xs font-semibold text-zinc-700 dark:text-zinc-200">
          <span>{ui.speed}</span>
          <span className="font-mono">{speedPct}% ({speedLabel})</span>
        </div>
        <input
          type="range"
          min={0}
          max={1}
          step={0.01}
          value={speed}
          onChange={(e) => onUpdateConfig({ ...config, driftSpeed: parseFloat(e.target.value) })}
          className="w-full cursor-pointer"
          style={{ accentColor }}
        />
        <div className="grid grid-cols-4 gap-2">
          {[
            { label: ui.paused, v: 0 },
            { label: ui.slow, v: 0.25 },
            { label: ui.medium, v: 0.55 },
            { label: ui.fast, v: 0.9 },
          ].map((p) => {
            const active = Math.abs(speed - p.v) < 0.04;
            return (
              <button
                key={p.label}
                type="button"
                onClick={() => onUpdateConfig({ ...config, driftSpeed: p.v })}
                className={`py-1.5 rounded-xl text-xs font-semibold border transition-all cursor-pointer whitespace-nowrap ${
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
        <span className="text-xs font-semibold text-zinc-500 uppercase tracking-wider">{ui.mode}</span>
        <div className="grid grid-cols-2 gap-2">
          {[
            { id: 'fixed_angle' as const, label: ui.fixedAngle },
            { id: 'breathing' as const, label: ui.breathing },
          ].map((m) => {
            const active = mode === m.id;
            return (
              <button
                key={m.id}
                type="button"
                onClick={() => onUpdateConfig({ ...config, driftDirectionMode: m.id })}
                className={`py-2 px-2 rounded-xl text-xs font-semibold border transition-all cursor-pointer ${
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
            <span>{ui.angle}</span>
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
              { label: ui.up, deg: 270 },
              { label: ui.down, deg: 90 },
              { label: ui.left, deg: 180 },
              { label: ui.right, deg: 0 },
              { label: ui.upRight, deg: 315 },
              { label: ui.downRight, deg: 45 },
            ].map((d) => {
              const active = Math.abs(angle - d.deg) < 5;
              return (
                <button
                  key={d.deg}
                  type="button"
                  onClick={() => onUpdateConfig({ ...config, driftAngleDeg: d.deg })}
                  className={`py-1.5 rounded-lg text-[11px] font-semibold border cursor-pointer whitespace-nowrap ${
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
    </div>
  );
};

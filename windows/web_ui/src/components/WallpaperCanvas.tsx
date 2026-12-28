import React, { useEffect, useRef, useCallback, useState } from 'react';
import { WallpaperConfig, ViewportOffset } from '../types';
import { renderWallpaper } from '../services/canvasRenderer';
import { precacheEmojis, subscribeEmojiAssetUpdate } from '../services/emojiService';
import { resolveThemeRender } from '../services/themeResolver';

interface WallpaperCanvasProps {
  config: WallpaperConfig;
  systemDark?: boolean;
  isVisible?: boolean;
  isWallpaperHost?: boolean;
  batterySaveActive?: boolean;
  className?: string;
  onClick?: () => void;
  onViewportChange?: (offset: ViewportOffset, scale?: number) => void;
  interactive?: boolean;
}

export const WallpaperCanvas: React.FC<WallpaperCanvasProps> = ({
  config,
  systemDark = false,
  isVisible = true,
  isWallpaperHost = false,
  batterySaveActive = false,
  className = '',
  onClick,
  onViewportChange,
  interactive = true,
}) => {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const containerRef = useRef<HTMLDivElement | null>(null);

  const isDraggingRef = useRef(false);
  const dragStartRef = useRef<{ clientX: number; clientY: number; startPanX: number; startPanY: number } | null>(null);
  const hasMovedRef = useRef<boolean>(false);
  const [isCursorGrabbing, setIsCursorGrabbing] = useState(false);

  const driftRef = useRef<{ x: number; y: number; phase: number; lastDrawMs: number }>({
    x: 0,
    y: 0,
    phase: 0,
    lastDrawMs: 0,
  });

  const offscreenRef = useRef<{
    canvas: HTMLCanvasElement;
    anchorX: number;
    anchorY: number;
    pad: number;
    contW: number;
    contH: number;
    dpr: number;
    dirty: boolean;
  } | null>(null);

  const resolvedTheme = resolveThemeRender(config, systemDark);
  const offscreenEnabled = config.offscreenCacheEnabled ?? true;

  useEffect(() => {
    if (offscreenRef.current) {
      offscreenRef.current.dirty = true;
    }
  }, [
    config.emojis,
    config.pattern,
    config.scale,
    config.viewportOffset.x,
    config.viewportOffset.y,
    resolvedTheme.palette.bg,
    resolvedTheme.palette.outline,
    resolvedTheme.brightnessFactor,
    offscreenEnabled,
  ]);

  const drawFrame = useCallback(
    (dtSec = 0) => {
      const canvas = canvasRef.current;
      const container = containerRef.current;
      if (!canvas || !container) return;

      const contW = container.clientWidth;
      const contH = container.clientHeight;
      if (!contW || !contH || contW <= 0 || contH <= 0 || isNaN(contW) || isNaN(contH)) return;

      const speed = config.driftSpeed ?? 0.25;
      const mode = config.driftDirectionMode || 'fixed_angle';
      const angleDeg = config.driftAngleDeg ?? 45;
      const isSingleCenter =
        config.pattern === 'lotus' || config.pattern === 'prism' || config.pattern === 'bloom';

      if (dtSec > 0 && speed > 0.01 && !isDraggingRef.current) {
        const safeDt = Math.min(0.15, dtSec);
        const rad = (angleDeg * Math.PI) / 180;
        if (mode === 'fixed_angle' && !isSingleCenter) {
          const pxPerSec = speed * 48;
          driftRef.current.x += Math.cos(rad) * pxPerSec * safeDt;
          driftRef.current.y += Math.sin(rad) * pxPerSec * safeDt;
        } else if (mode === 'fixed_angle' && isSingleCenter) {
          driftRef.current.phase += safeDt * speed * 0.55;
          const amp = 160 * Math.sin(driftRef.current.phase);
          driftRef.current.x = Math.cos(rad) * amp;
          driftRef.current.y = Math.sin(rad) * amp;
        } else {
          driftRef.current.phase += safeDt * speed * 0.55;
          driftRef.current.x = Math.sin(driftRef.current.phase) * 160;
          driftRef.current.y = Math.sin(driftRef.current.phase * 0.70710678 + Math.PI / 5) * 160;
        }
      }

      // Cap DPR on wallpaper host when power-save/offscreen mode is enabled to avoid 4x pixel overdraw on 2K/4K
      const rawDpr = window.devicePixelRatio || 1;
      const dpr = isWallpaperHost && offscreenEnabled ? Math.min(rawDpr, 1.25) : Math.min(rawDpr, 2);

      const effectiveConfig: WallpaperConfig = {
        ...config,
        palette: resolvedTheme.palette,
      };

      const isLens = config.pattern === 'convex' || config.pattern === 'concave';
      if (isLens || isDraggingRef.current || !offscreenEnabled) {
        renderWallpaper({
          canvas,
          config: effectiveConfig,
          customWidth: contW,
          customHeight: contH,
          resolutionScale: dpr,
          driftOffset: { x: driftRef.current.x, y: driftRef.current.y },
          brightnessFactor: resolvedTheme.brightnessFactor,
        });
        return;
      }

      // Offscreen buffered draw for 7 regular patterns
      const pad = 220;
      const bufW = contW + pad * 2;
      const bufH = contH + pad * 2;
      if (!offscreenRef.current) {
        offscreenRef.current = {
          canvas: document.createElement('canvas'),
          anchorX: driftRef.current.x,
          anchorY: driftRef.current.y,
          pad,
          contW,
          contH,
          dpr,
          dirty: true,
        };
      }
      const buf = offscreenRef.current;
      const dx = driftRef.current.x - buf.anchorX;
      const dy = driftRef.current.y - buf.anchorY;
      const outOfBounds = Math.abs(dx) > pad * 0.82 || Math.abs(dy) > pad * 0.82;

      if (buf.dirty || buf.contW !== contW || buf.contH !== contH || buf.dpr !== dpr || outOfBounds) {
        buf.anchorX = driftRef.current.x;
        buf.anchorY = driftRef.current.y;
        buf.contW = contW;
        buf.contH = contH;
        buf.dpr = dpr;
        renderWallpaper({
          canvas: buf.canvas,
          config: effectiveConfig,
          customWidth: bufW,
          customHeight: bufH,
          resolutionScale: dpr,
          driftOffset: { x: buf.anchorX, y: buf.anchorY },
          brightnessFactor: resolvedTheme.brightnessFactor,
        });
        buf.dirty = false;
      }

      const targetW = Math.round(contW * dpr);
      const targetH = Math.round(contH * dpr);
      if (canvas.width !== targetW || canvas.height !== targetH) {
        canvas.width = targetW;
        canvas.height = targetH;
      }
      const ctx = canvas.getContext('2d');
      if (!ctx) return;
      const curDx = (driftRef.current.x - buf.anchorX) * dpr;
      const curDy = (driftRef.current.y - buf.anchorY) * dpr;
      ctx.drawImage(buf.canvas, (-pad * dpr) + curDx, (-pad * dpr) + curDy);
    },
    [config, resolvedTheme.palette, resolvedTheme.brightnessFactor, isWallpaperHost, offscreenEnabled]
  );

  useEffect(() => {
    if (config.viewportOffset.x === 0 && config.viewportOffset.y === 0) {
      driftRef.current.x = 0;
      driftRef.current.y = 0;
      driftRef.current.phase = 0;
      if (offscreenRef.current) offscreenRef.current.dirty = true;
    }
  }, [config.viewportOffset.x, config.viewportOffset.y]);

  // Hard FPS-capped animation loop (stops completely when paused or occluded)
  useEffect(() => {
    drawFrame(0);
    const speed = config.driftSpeed ?? 0.25;
    if (!isVisible || speed <= 0.01) return;

    const baseFps = Math.max(15, Math.min(60, config.targetFps ?? 24));
    const effectiveFps = batterySaveActive ? Math.min(baseFps, 15) : baseFps;
    const minIntervalMs = 1000 / effectiveFps;

    let rafId = 0;
    driftRef.current.lastDrawMs = performance.now();

    const tick = (now: number) => {
      const elapsedMs = now - driftRef.current.lastDrawMs;
      if (elapsedMs >= minIntervalMs - 1.5) {
        driftRef.current.lastDrawMs = now;
        drawFrame(elapsedMs / 1000);
      }
      rafId = requestAnimationFrame(tick);
    };
    rafId = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(rafId);
  }, [drawFrame, isVisible, config.driftSpeed, config.targetFps, batterySaveActive]);

  useEffect(() => {
    precacheEmojis(config.emojis, resolvedTheme.palette.outline);
  }, [config.emojis, resolvedTheme.palette.outline]);

  useEffect(() => {
    const unsubscribe = subscribeEmojiAssetUpdate(() => {
      if (offscreenRef.current) offscreenRef.current.dirty = true;
      drawFrame(0);
    });
    return unsubscribe;
  }, [drawFrame]);

  useEffect(() => {
    const container = containerRef.current;
    if (!container) return;
    let ro: ResizeObserver | null = null;
    if (typeof ResizeObserver !== 'undefined') {
      ro = new ResizeObserver(() => {
        if (offscreenRef.current) offscreenRef.current.dirty = true;
        drawFrame(0);
      });
      ro.observe(container);
    }
    const onResize = () => {
      if (offscreenRef.current) offscreenRef.current.dirty = true;
      drawFrame(0);
    };
    window.addEventListener('resize', onResize);
    return () => {
      ro?.disconnect();
      window.removeEventListener('resize', onResize);
    };
  }, [drawFrame]);

  useEffect(() => {
    const container = containerRef.current;
    if (!container || !interactive) return;
    const handleWheel = (e: WheelEvent) => {
      e.preventDefault();
      if (!onViewportChange) return;
      const rect = container.getBoundingClientRect();
      const mouseX = e.clientX - rect.left - rect.width / 2;
      const mouseY = e.clientY - rect.top - rect.height / 2;
      const currentScale = Math.max(0.2, Math.min(5.0, config.scale || 1.0));
      const currentPanX = config.viewportOffset?.x || 0;
      const currentPanY = config.viewportOffset?.y || 0;
      const zoomFactor = 1 - e.deltaY * 0.0015;
      const newScale = Math.min(Math.max(0.2, currentScale * zoomFactor), 5.0);
      const scaleRatio = newScale / currentScale;
      const newPanX = mouseX - (mouseX - currentPanX) * scaleRatio;
      const newPanY = mouseY - (mouseY - currentPanY) * scaleRatio;
      onViewportChange({ x: newPanX, y: newPanY }, newScale);
    };
    container.addEventListener('wheel', handleWheel, { passive: false });
    return () => container.removeEventListener('wheel', handleWheel);
  }, [interactive, config.scale, config.viewportOffset, onViewportChange]);

  const handleMouseDown = (e: React.MouseEvent) => {
    if (!interactive || e.button !== 0) return;
    const currentOffset = config.viewportOffset || { x: 0, y: 0 };
    dragStartRef.current = {
      clientX: e.clientX,
      clientY: e.clientY,
      startPanX: currentOffset.x,
      startPanY: currentOffset.y,
    };
    isDraggingRef.current = true;
    hasMovedRef.current = false;
    setIsCursorGrabbing(true);
  };

  const handleMouseMove = (e: React.MouseEvent) => {
    if (!interactive || !isDraggingRef.current || !dragStartRef.current) return;
    const dx = e.clientX - dragStartRef.current.clientX;
    const dy = e.clientY - dragStartRef.current.clientY;
    if (Math.abs(dx) > 3 || Math.abs(dy) > 3) hasMovedRef.current = true;
    onViewportChange?.(
      { x: dragStartRef.current.startPanX + dx, y: dragStartRef.current.startPanY + dy },
      config.scale
    );
  };

  const handleMouseUp = () => {
    if (isDraggingRef.current) {
      isDraggingRef.current = false;
      dragStartRef.current = null;
      setIsCursorGrabbing(false);
    }
  };

  return (
    <div
      ref={containerRef}
      id="wallpaper-canvas-container"
      onMouseDown={handleMouseDown}
      onMouseMove={handleMouseMove}
      onMouseUp={handleMouseUp}
      onMouseLeave={handleMouseUp}
      onClick={() => {
        if (!hasMovedRef.current) onClick?.();
      }}
      className={`absolute inset-0 w-full h-full overflow-hidden select-none ${
        interactive ? (isCursorGrabbing ? 'cursor-grabbing' : 'cursor-grab') : ''
      } ${className}`}
      style={{ backgroundColor: resolvedTheme.palette.bg }}
    >
      <canvas
        ref={canvasRef}
        id="wallpaper-canvas"
        className="w-full h-full block"
        style={{ touchAction: 'none' }}
      />
    </div>
  );
};

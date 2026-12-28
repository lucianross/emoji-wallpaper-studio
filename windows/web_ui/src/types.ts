export type PatternType =
  | 'mosaic'
  | 'lotus'
  | 'bloom'
  | 'stacks'
  | 'prism'
  | 'scatter'
  | 'constellation'
  | 'convex'
  | 'concave';

export type EmojiStyle = 'outline' | 'vector' | 'native' | 'monochrome' | 'color';

export interface EmojiItem {
  id: string;
  char: string;
  style: EmojiStyle;
}

export interface ColorPalette {
  id: string;
  name: string;
  bg: string;
  outline: string;
}

export interface ViewportOffset {
  x: number;
  y: number;
}

export type DriftDirectionMode = 'fixed_angle' | 'breathing';
export type ThemeMode = 'day' | 'night' | 'auto';

export interface WallpaperConfig {
  emojis: EmojiItem[];
  pattern: PatternType;
  density: number;
  palette: ColorPalette;
  viewportOffset: ViewportOffset;
  scale: number;
  driftSpeed?: number;
  driftAngleDeg?: number;
  driftDirectionMode?: DriftDirectionMode;
  themeMode?: ThemeMode;
  uiScale?: number;
  darkBrightness?: number;
  targetFps?: number;
  pauseOnMaximized?: boolean;
  offscreenCacheEnabled?: boolean;
  batterySaveEnabled?: boolean;
  batteryThreshold?: number;
}

export type ActiveTab = 'emoji' | 'patterns' | 'colors' | 'motion';

export type DeviceCategory = 'phone' | 'desktop' | 'tablet' | 'square';
export type Orientation = 'portrait' | 'landscape';
export type ResolutionTier = '1080p' | '1.5k' | '2k' | '4k';

export interface AspectRatioPreset {
  id: string;
  label: string;
  category: DeviceCategory;
  ratioWidth: number;
  ratioHeight: number;
  description: string;
}

export interface ResolvedExportDimension {
  width: number;
  height: number;
  label: string;
  aspectRatio: number;
}

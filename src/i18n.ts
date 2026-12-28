export type LangCode = 'EN' | 'ZH-S' | 'ZH-T' | 'ES' | 'JA' | 'KO' | 'FR';

export const LANG_OPTIONS: { code: LangCode; label: string }[] = [
  { code: 'EN', label: 'EN' },
  { code: 'ZH-S', label: '简体中文' },
  { code: 'ZH-T', label: '繁體中文' },
  { code: 'ES', label: 'ES' },
  { code: 'JA', label: '日本語' },
  { code: 'KO', label: '한국어' },
  { code: 'FR', label: 'FR' },
];

export interface I18nStrings {
  appName: string;
  workbenchTitle: string;
  workbenchSubtitle: string;
  fullscreen: string;
  exitFullscreen: string;
  lockScreen: string;
  download: string;
  getApps: string;
  randomize: string;
  tabEmoji: string;
  tabPatterns: string;
  tabColors: string;
  tabMotion: string;
  selectedElements: string;
  reset: string;
  addMore: string;
  batchStyle: string;
  styleOutline: string;
  styleVector: string;
  styleNative: string;
  inputPlaceholder: string;
  styleCombos: string;
  layoutHeader: string;
  viewportPreview: string;
  viewportReset: string;
  badgeClassic: string;
  badgeDepth: string;
  patterns: Record<string, { name: string; desc: string }>;
  exportConfig: string;
  importConfig: string;
  configImported: string;
  configInvalid: string;
  appsModalTitle: string;
  appsTabDownload: string;
  appsTabTutorial: string;
  androidTitle: string;
  androidDesc: string;
  androidBtn: string;
  windowsTitle: string;
  windowsDesc: string;
  windowsBtn: string;
  allReleases: string;
  tutorialWebTitle: string;
  tutorialWebItems: string[];
  tutorialWinTitle: string;
  tutorialWinItems: string[];
  tutorialAndroidTitle: string;
  tutorialAndroidItems: string[];
  help: string;
  settings: string;
  language: string;
  close: string;
}

const DICT: Record<LangCode, I18nStrings> = {
  EN: {
    appName: 'Emoji Wallpaper Studio',
    workbenchTitle: 'Emoji Wallpaper Studio',
    workbenchSubtitle: 'Drag to pan · Scroll to zoom · Close to tray',
    fullscreen: 'Full preview',
    exitFullscreen: 'Show controls',
    lockScreen: 'Lock Screen',
    download: 'Download',
    getApps: 'Get Apps',
    randomize: 'Randomize',
    tabEmoji: 'Emoji',
    tabPatterns: 'Layout',
    tabColors: 'Colors',
    tabMotion: 'Motion',
    selectedElements: 'SELECTED ELEMENTS',
    reset: 'Reset',
    addMore: 'Add up to {n} more',
    batchStyle: 'Batch style',
    styleOutline: 'Outline',
    styleVector: 'Half-line',
    styleNative: 'Original',
    inputPlaceholder: 'Type emoji or short text...',
    styleCombos: 'STYLE COMBOS',
    layoutHeader: 'LAYOUT',
    viewportPreview: 'Preview view',
    viewportReset: 'Reset',
    badgeClassic: 'Classic',
    badgeDepth: 'Depth',
    patterns: {
      mosaic: { name: 'Mosaic', desc: 'Balanced staggered grid' },
      lotus: { name: 'Lotus', desc: 'Radiating spiral rings' },
      stacks: { name: 'Stacks', desc: 'Vertical wave columns' },
      scatter: { name: 'Scatter', desc: 'Playful mixed sizes' },
      prism: { name: 'Prism', desc: 'Concentric geometric rings' },
      bloom: { name: 'Bloom', desc: 'Flower petal rings' },
      constellation: { name: 'Starlight', desc: 'Light scattered stars' },
      convex: { name: 'Convex Depth', desc: 'Larger center, softer edges' },
      concave: { name: 'Concave Depth', desc: 'Larger edges, focused center' },
    },
    exportConfig: 'Export config.json',
    importConfig: 'Import config.json',
    configImported: 'config.json imported',
    configInvalid: 'Invalid config.json file',
    appsModalTitle: 'Apps & Guide',
    appsTabDownload: 'Downloads',
    appsTabTutorial: 'Tutorial',
    androidTitle: 'Android Live Wallpaper',
    androidDesc: 'v2.5.1 · 10.9 MB · Smooth caching & adaptive refresh rate',
    androidBtn: 'Download APK',
    windowsTitle: 'Windows Desktop Wallpaper',
    windowsDesc: 'v2.5.6 · 21.4 MB · Portable ZIP · Low CPU & auto-pause',
    windowsBtn: 'Download ZIP',
    allReleases: 'View all GitHub Releases',
    tutorialWebTitle: 'Web Studio',
    tutorialWebItems: [
      'Pick up to 14 emojis or short words and switch each between Outline, Half-line, or Original.',
      'Choose from 9 layouts (including Convex & Concave depth) and dual-tone color palettes.',
      'Export high-res PNG images or save/load config.json to sync with Windows & Android.',
    ],
    tutorialWinTitle: 'Windows Desktop App',
    tutorialWinItems: [
      'Extract EmojiWallpaper-Win-v2.5.6.zip and run EmojiWallpaper.exe (requires .NET 8 Desktop Runtime).',
      'Right-click the frog tray icon to open Workbench, randomize, pause, or change FPS cap.',
      'Press Win+R, type shell:startup, and place a shortcut to EmojiWallpaper.exe for auto-start.',
      'Maximized or fullscreen apps automatically pause the wallpaper to save resources.',
    ],
    tutorialAndroidTitle: 'Android Live Wallpaper',
    tutorialAndroidItems: [
      'Install EmojiWallpaper-Android-v2.5.1.apk and allow "Install unknown apps" if prompted.',
      'Tap "Set Wallpaper" inside the app to apply it via the system live wallpaper picker.',
      'In Settings, tune FPS cap, power-save caching, and AMOLED pure black mode.',
    ],
    help: 'Guide',
    settings: 'Settings',
    language: 'Language',
    close: 'Close',
  },
  'ZH-S': {
    appName: 'Emoji Wallpaper Studio',
    workbenchTitle: 'Emoji Wallpaper Studio',
    workbenchSubtitle: '拖动平移 · 滚轮缩放 · 关闭后最小化至托盘',
    fullscreen: '全屏预览',
    exitFullscreen: '显示面板',
    lockScreen: '锁屏预览',
    download: '下载图片',
    getApps: '下载客户端',
    randomize: '随机灵感',
    tabEmoji: '元素',
    tabPatterns: '排版',
    tabColors: '配色',
    tabMotion: '动效',
    selectedElements: '已选元素',
    reset: '重置',
    addMore: '还可添加 {n} 个',
    batchStyle: '全选风格',
    styleOutline: '线条化',
    styleVector: '半线条',
    styleNative: '原图',
    inputPlaceholder: '输入 Emoji 或短词...',
    styleCombos: '推荐组合',
    layoutHeader: '排版样式',
    viewportPreview: '预览视图',
    viewportReset: '重置',
    badgeClassic: '经典',
    badgeDepth: '景深',
    patterns: {
      mosaic: { name: '交错网格', desc: '均衡疏密的平铺排布' },
      lotus: { name: '旋涡莲华', desc: '自中心向外舒展的螺旋' },
      stacks: { name: '波浪纵列', desc: '轻盈起伏的纵向队列' },
      scatter: { name: '自由散落', desc: '大小错落的随性点缀' },
      prism: { name: '同心棱镜', desc: '层层递进的几何圆环' },
      bloom: { name: '绽放花环', desc: '对称优雅的花瓣阵列' },
      constellation: { name: '星河散落', desc: '轻盈交错的星点布局' },
      convex: { name: '凸面景深', desc: '中心放大，四周渐小' },
      concave: { name: '凹面景深', desc: '四周放大，中心收束' },
    },
    exportConfig: '导出 config.json',
    importConfig: '导入 config.json',
    configImported: '已导入 config.json',
    configInvalid: 'config.json 格式无效',
    appsModalTitle: '客户端下载与教程',
    appsTabDownload: '下载客户端',
    appsTabTutorial: '使用教程',
    androidTitle: 'Android 动态壁纸',
    androidDesc: 'v2.5.1 · 10.9 MB · 平滑省电缓存与自适应刷新率',
    androidBtn: '下载 APK',
    windowsTitle: 'Windows 桌面壁纸',
    windowsDesc: 'v2.5.6 · 21.4 MB · 绿色免安装 · 低占用与自动休眠',
    windowsBtn: '下载 ZIP',
    allReleases: '查看全部 GitHub Releases',
    tutorialWebTitle: '网页版',
    tutorialWebItems: [
      '选择最多 14 个 Emoji 或短词，支持单独或批量切换「线条化 / 半线条 / 原图」。',
      '切换 9 种排版与双色/自定义调色板。',
      '支持导出高清图片，也可导出或导入 config.json 与桌面/手机同步。',
    ],
    tutorialWinTitle: 'Windows 桌面版',
    tutorialWinItems: [
      '解压 EmojiWallpaper-Win-v2.5.6.zip 后运行 EmojiWallpaper.exe（需 .NET 8 桌面运行时）。',
      '右键右下角托盘小青蛙可打开工作台、随机切换、暂停或调整帧率。',
      '开机自启：按 Win+R 输入 shell:startup，将快捷方式放入该文件夹即可。',
      '窗口最大化或全屏遮挡桌面时，壁纸自动休眠节省资源。',
    ],
    tutorialAndroidTitle: 'Android 手机版',
    tutorialAndroidItems: [
      '安装 EmojiWallpaper-Android-v2.5.1.apk，首次请允许“安装未知来源应用”。',
      '点击 App 内「设为壁纸」，在系统动态壁纸选择器中应用即可实时同步。',
      '在设置中可调节帧率上限、省电缓存及夜间 AMOLED 纯黑底色。',
    ],
    help: '教程',
    settings: '设置',
    language: '语言',
    close: '关闭',
  },
  'ZH-T': {
    appName: 'Emoji Wallpaper Studio',
    workbenchTitle: 'Emoji Wallpaper Studio',
    workbenchSubtitle: '拖動平移 · 滾輪縮放 · 關閉後最小化至系統匣',
    fullscreen: '全螢幕預覽',
    exitFullscreen: '顯示面板',
    lockScreen: '鎖定畫面',
    download: '下載圖片',
    getApps: '下載客戶端',
    randomize: '隨機靈感',
    tabEmoji: '元素',
    tabPatterns: '排版',
    tabColors: '配色',
    tabMotion: '動態',
    selectedElements: '已選元素',
    reset: '重置',
    addMore: '還可新增 {n} 個',
    batchStyle: '全選風格',
    styleOutline: '線條化',
    styleVector: '半線條',
    styleNative: '原圖',
    inputPlaceholder: '輸入 Emoji 或短詞...',
    styleCombos: '推薦組合',
    layoutHeader: '排版樣式',
    viewportPreview: '預覽檢視',
    viewportReset: '重置',
    badgeClassic: '經典',
    badgeDepth: '景深',
    patterns: {
      mosaic: { name: '交錯網格', desc: '均衡疏密的平鋪排佈' },
      lotus: { name: '旋渦蓮華', desc: '自中心向外舒展的螺旋' },
      stacks: { name: '波浪縱列', desc: '輕盈起伏的縱向隊列' },
      scatter: { name: '自由散落', desc: '大小錯落的隨性點綴' },
      prism: { name: '同心稜鏡', desc: '層層遞進的幾何圓環' },
      bloom: { name: '綻放花環', desc: '對稱優雅的花瓣陣列' },
      constellation: { name: '星河散落', desc: '輕盈交錯的星點佈局' },
      convex: { name: '凸面景深', desc: '中心放大，四周漸小' },
      concave: { name: '凹面景深', desc: '四周放大，中心收束' },
    },
    exportConfig: '匯出 config.json',
    importConfig: '匯入 config.json',
    configImported: '已匯入 config.json',
    configInvalid: 'config.json 格式無效',
    appsModalTitle: '客戶端下載與教學',
    appsTabDownload: '下載客戶端',
    appsTabTutorial: '使用教學',
    androidTitle: 'Android 動態桌布',
    androidDesc: 'v2.5.1 · 10.9 MB · 平滑省電快取與自適應影格率',
    androidBtn: '下載 APK',
    windowsTitle: 'Windows 桌面桌布',
    windowsDesc: 'v2.5.6 · 21.4 MB · 綠色免安裝 · 低佔用與自動休眠',
    windowsBtn: '下載 ZIP',
    allReleases: '查看全部 GitHub Releases',
    tutorialWebTitle: '網頁版',
    tutorialWebItems: [
      '最多選擇 14 個 Emoji 或短詞，支援個別或批次切換「線條化 / 半線條 / 原圖」。',
      '切換 9 種排版與雙色/自訂調色盤。',
      '支援匯出高畫質圖片，亦可匯出或匯入 config.json 與桌面/手機同步。',
    ],
    tutorialWinTitle: 'Windows 桌面版',
    tutorialWinItems: [
      '解壓 EmojiWallpaper-Win-v2.5.6.zip 後執行 EmojiWallpaper.exe（需 .NET 8 桌面執行階段）。',
      '右鍵系統匣小青蛙可開啟工作台、隨機切換、暫停或調整影格率。',
      '開機自啟：按 Win+R 輸入 shell:startup，將快捷方式放入該資料夾即可。',
      '視窗最大化或全螢幕遮蔽桌面時，桌布自動休眠節省資源。',
    ],
    tutorialAndroidTitle: 'Android 手機版',
    tutorialAndroidItems: [
      '安裝 EmojiWallpaper-Android-v2.5.1.apk，首次請允許「安裝未知來源應用程式」。',
      '點擊 App 內「設為桌布」，於系統動態桌布選擇器中套用即可即時同步。',
      '設定中可調整影格率上限、省電快取及 AMOLED 純黑底色。',
    ],
    help: '教學',
    settings: '設定',
    language: '語言',
    close: '關閉',
  },
  ES: {
    appName: 'Emoji Wallpaper Studio',
    workbenchTitle: 'Emoji Wallpaper Studio',
    workbenchSubtitle: 'Arrastra para mover · Rueda para zoom · Cerrar minimiza',
    fullscreen: 'Vista previa',
    exitFullscreen: 'Mostrar panel',
    lockScreen: 'Bloqueo',
    download: 'Descargar',
    getApps: 'Apps',
    randomize: 'Aleatorio',
    tabEmoji: 'Emoji',
    tabPatterns: 'Diseño',
    tabColors: 'Colores',
    tabMotion: 'Movimiento',
    selectedElements: 'ELEMENTOS ELEGIDOS',
    reset: 'Restablecer',
    addMore: 'Añade hasta {n} más',
    batchStyle: 'Estilo global',
    styleOutline: 'Contorno',
    styleVector: 'Semilínea',
    styleNative: 'Original',
    inputPlaceholder: 'Escribe emoji o texto...',
    styleCombos: 'COMBINACIONES',
    layoutHeader: 'DISEÑO',
    viewportPreview: 'Vista previa',
    viewportReset: 'Restablecer',
    badgeClassic: 'Clásico',
    badgeDepth: 'Profundidad',
    patterns: {
      mosaic: { name: 'Mosaico', desc: 'Cuadrícula escalonada equilibrada' },
      lotus: { name: 'Loto', desc: 'Anillos en espiral' },
      stacks: { name: 'Columnas', desc: 'Columnas onduladas' },
      scatter: { name: 'Disperso', desc: 'Tamaños mixtos libres' },
      prism: { name: 'Prisma', desc: 'Anillos geométricos' },
      bloom: { name: 'Flor', desc: 'Anillos en pétalos' },
      constellation: { name: 'Estrellas', desc: 'Distribución ligera estelar' },
      convex: { name: 'Profundidad Convexa', desc: 'Centro grande, bordes suaves' },
      concave: { name: 'Profundidad Cóncava', desc: 'Bordes grandes, centro sutil' },
    },
    exportConfig: 'Exportar config.json',
    importConfig: 'Importar config.json',
    configImported: 'config.json importado',
    configInvalid: 'Archivo config.json inválido',
    appsModalTitle: 'Apps y Guía',
    appsTabDownload: 'Descargas',
    appsTabTutorial: 'Tutorial',
    androidTitle: 'Android Fondo Animado',
    androidDesc: 'v2.5.1 · 10.9 MB · Caché eficiente y tasa adaptable',
    androidBtn: 'Descargar APK',
    windowsTitle: 'Windows Fondo de Escritorio',
    windowsDesc: 'v2.5.6 · 21.4 MB · ZIP portátil · Bajo CPU y pausa auto',
    windowsBtn: 'Descargar ZIP',
    allReleases: 'Ver todas las Releases',
    tutorialWebTitle: 'Web',
    tutorialWebItems: [
      'Elige hasta 14 emojis o palabras y alterna Contorno, Semilínea u Original.',
      'Prueba 9 diseños y paletas personalizadas.',
      'Exporta PNG en alta resolución o sincroniza con config.json.',
    ],
    tutorialWinTitle: 'Windows',
    tutorialWinItems: [
      'Descomprime EmojiWallpaper-Win-v2.5.6.zip y abre EmojiWallpaper.exe.',
      'Clic derecho en la rana de la bandeja para ajustes o pausar.',
      'Inicio automático: Win+R → shell:startup y añade un acceso directo.',
      'Se pausa automáticamente cuando una ventana cubre el escritorio.',
    ],
    tutorialAndroidTitle: 'Android',
    tutorialAndroidItems: [
      'Instala el APK y permite "Orígenes desconocidos" si se solicita.',
      'Pulsa "Establecer fondo" para aplicarlo en el selector de fondos animados.',
      'Ajusta FPS, ahorro de energía y modo negro AMOLED en Configuración.',
    ],
    help: 'Guía',
    settings: 'Ajustes',
    language: 'Idioma',
    close: 'Cerrar',
  },
  JA: {
    appName: 'Emoji Wallpaper Studio',
    workbenchTitle: 'Emoji Wallpaper Studio',
    workbenchSubtitle: 'ドラッグで移動 · ホイールで拡大 · 閉じるとトレイ収納',
    fullscreen: '全画面プレビュー',
    exitFullscreen: 'パネル表示',
    lockScreen: 'ロック画面',
    download: '保存',
    getApps: 'アプリ入手',
    randomize: 'ランダム',
    tabEmoji: '要素',
    tabPatterns: '配置',
    tabColors: 'カラー',
    tabMotion: '動き',
    selectedElements: '選択中の要素',
    reset: 'リセット',
    addMore: 'あと {n} 個追加可能',
    batchStyle: '一括スタイル',
    styleOutline: 'ライン',
    styleVector: 'ハーフライン',
    styleNative: 'オリジナル',
    inputPlaceholder: '絵文字や短い文字を入力...',
    styleCombos: 'おすすめ',
    layoutHeader: 'レイアウト',
    viewportPreview: 'プレビュー',
    viewportReset: 'リセット',
    badgeClassic: '定番',
    badgeDepth: '立体',
    patterns: {
      mosaic: { name: 'モザイク', desc: '均整の取れた千鳥グリッド' },
      lotus: { name: 'ロータス', desc: '中心から広がるらせん配置' },
      stacks: { name: 'ウェーブ列', desc: '波のように並ぶ縦列' },
      scatter: { name: 'ランダム散開', desc: '大小を混ぜた軽快な配置' },
      prism: { name: 'プリズム', desc: '同心円状の幾何学リング' },
      bloom: { name: 'ブルーム', desc: '花びらのような対称配置' },
      constellation: { name: 'スターライト', desc: '軽やかな星屑レイアウト' },
      convex: { name: '凸面デプス', desc: '中央を大きく周囲を小さく' },
      concave: { name: '凹面デプス', desc: '周囲を大きく中央を小さく' },
    },
    exportConfig: 'config.json を出力',
    importConfig: 'config.json を読込',
    configImported: 'config.json を読み込みました',
    configInvalid: '無効な config.json です',
    appsModalTitle: 'アプリ＆ガイド',
    appsTabDownload: 'ダウンロード',
    appsTabTutorial: '使い方',
    androidTitle: 'Android ライブ壁紙',
    androidDesc: 'v2.5.1 · 10.9 MB · 省電力キャッシュ & 適応リフレッシュ',
    androidBtn: 'APK をダウンロード',
    windowsTitle: 'Windows デスクトップ壁紙',
    windowsDesc: 'v2.5.6 · 21.4 MB · ポータブル ZIP · 低CPU & 自動停止',
    windowsBtn: 'ZIP をダウンロード',
    allReleases: 'すべてのリリースを見る',
    tutorialWebTitle: 'Web 版',
    tutorialWebItems: [
      '最大 14 個の絵文字・テキストを選び、3つのスタイルを切替できます。',
      '9 種類の配置と配色を選択できます。',
      '高解像度 PNG や config.json を書き出して他端末と同期可能です。',
    ],
    tutorialWinTitle: 'Windows 版',
    tutorialWinItems: [
      'ZIP を解凍して EmojiWallpaper.exe を起動します（.NET 8 Desktop Runtime 必要）。',
      'トレイのカエルアイコンを右クリックして設定・ランダム・一時停止が可能です。',
      '自動起動：Win+R → shell:startup にショートカットを配置します。',
      'ウィンドウ最大化時は自動で休止して負荷を抑えます。',
    ],
    tutorialAndroidTitle: 'Android 版',
    tutorialAndroidItems: [
      'APK をインストールし、必要に応じて「不明なアプリ」を許可してください。',
      'アプリ内の「壁紙に設定」からライブ壁紙として適用します。',
      '設定から FPS 上限、省電力キャッシュ、AMOLED 純黒を調整できます。',
    ],
    help: 'ガイド',
    settings: '設定',
    language: '言語',
    close: '閉じる',
  },
  KO: {
    appName: 'Emoji Wallpaper Studio',
    workbenchTitle: 'Emoji Wallpaper Studio',
    workbenchSubtitle: '드래그 이동 · 휠 확대 · 닫으면 트레이로 최소화',
    fullscreen: '전체 미리보기',
    exitFullscreen: '패널 표시',
    lockScreen: '잠금화면',
    download: '다운로드',
    getApps: '앱 받기',
    randomize: '랜덤',
    tabEmoji: '요소',
    tabPatterns: '레이아웃',
    tabColors: '색상',
    tabMotion: '움직임',
    selectedElements: '선택된 요소',
    reset: '초기화',
    addMore: '{n}개 더 추가 가능',
    batchStyle: '전체 스타일',
    styleOutline: '라인',
    styleVector: '하프라인',
    styleNative: '원본',
    inputPlaceholder: '이모지나 짧은 단어 입력...',
    styleCombos: '추천 조합',
    layoutHeader: '레이아웃',
    viewportPreview: '미리보기',
    viewportReset: '초기화',
    badgeClassic: '클래식',
    badgeDepth: '입체',
    patterns: {
      mosaic: { name: '모자이크', desc: '균형 잡힌 교차 격자' },
      lotus: { name: '로터스', desc: '중심에서 퍼지는 나선형' },
      stacks: { name: '웨이브 열', desc: '물결치듯 이어지는 세로 열' },
      scatter: { name: '자유 분산', desc: '크기가 섞인 감각적 배치' },
      prism: { name: '프리즘', desc: '동심원 기하학 링' },
      bloom: { name: '블룸', desc: '꽃잎처럼 대칭되는 원형' },
      constellation: { name: '별빛 산포', desc: '가볍고 은은한 별자리 배열' },
      convex: { name: '볼록 깊이', desc: '중앙은 크게, 바깥은 작게' },
      concave: { name: '오목 깊이', desc: '바깥은 크게, 중앙은 작게' },
    },
    exportConfig: 'config.json 내보내기',
    importConfig: 'config.json 가져오기',
    configImported: 'config.json 가져오기 완료',
    configInvalid: '유효하지 않은 config.json',
    appsModalTitle: '앱 및 가이드',
    appsTabDownload: '다운로드',
    appsTabTutorial: '사용법',
    androidTitle: 'Android 라이브 배경화면',
    androidDesc: 'v2.5.1 · 10.9 MB · 절전 캐시 & 가변 주사율',
    androidBtn: 'APK 다운로드',
    windowsTitle: 'Windows 데스크톱 배경화면',
    windowsDesc: 'v2.5.6 · 21.4 MB · 무설치 ZIP · 저전력 & 자동 절전',
    windowsBtn: 'ZIP 다운로드',
    allReleases: '모든 릴리스 보기',
    tutorialWebTitle: '웹 버전',
    tutorialWebItems: [
      '최대 14개의 이모지/텍스트를 고르고 3가지 스타일을 전환하세요.',
      '9가지 레이아웃과 색상을 자유롭게 선택하세요.',
      '고해상도 PNG 또는 config.json 으로 내보내 PC/모바일과 동기화할 수 있습니다.',
    ],
    tutorialWinTitle: 'Windows 버전',
    tutorialWinItems: [
      'ZIP 압축 해제 후 EmojiWallpaper.exe 실행 (.NET 8 Desktop Runtime 필요).',
      '트레이의 개구리 아이콘 우클릭으로 설정, 랜덤, 일시정지가 가능합니다.',
      '자동 실행: Win+R → shell:startup 폴더에 바로가기를 넣으세요.',
      '최대화 창이 배경을 가리면 자동으로 절전 모드로 전환됩니다.',
    ],
    tutorialAndroidTitle: 'Android 버전',
    tutorialAndroidItems: [
      'APK 설치 시 "알 수 없는 앱 설치" 권한을 허용해 주세요.',
      '앱 내 "배경화면 설정"을 눌러 라이브 배경화면으로 적용합니다.',
      '설정에서 FPS 제한, 절전 캐시, AMOLED 순수 블랙을 조절하세요.',
    ],
    help: '가이드',
    settings: '설정',
    language: '언어',
    close: '닫기',
  },
  FR: {
    appName: 'Emoji Wallpaper Studio',
    workbenchTitle: 'Emoji Wallpaper Studio',
    workbenchSubtitle: 'Glisser pour déplacer · Molette pour zoomer · Fermer vers barre',
    fullscreen: 'Plein aperçu',
    exitFullscreen: 'Afficher panneau',
    lockScreen: 'Verrouillage',
    download: 'Télécharger',
    getApps: 'Applications',
    randomize: 'Aléatoire',
    tabEmoji: 'Emoji',
    tabPatterns: 'Disposition',
    tabColors: 'Couleurs',
    tabMotion: 'Mouvement',
    selectedElements: 'ÉLÉMENTS SÉLECTIONNÉS',
    reset: 'Réinitialiser',
    addMore: 'Ajouter jusqu’à {n}',
    batchStyle: 'Style global',
    styleOutline: 'Contour',
    styleVector: 'Demi-ligne',
    styleNative: 'Original',
    inputPlaceholder: 'Emoji ou court texte...',
    styleCombos: 'COMBINAISONS',
    layoutHeader: 'DISPOSITION',
    viewportPreview: 'Aperçu',
    viewportReset: 'Réinitialiser',
    badgeClassic: 'Classique',
    badgeDepth: 'Profondeur',
    patterns: {
      mosaic: { name: 'Mosaïque', desc: 'Grille décalée équilibrée' },
      lotus: { name: 'Lotus', desc: 'Spirale rayonnante' },
      stacks: { name: 'Colonnes', desc: 'Colonnes ondulées' },
      scatter: { name: 'Dispersion', desc: 'Tailles variées libres' },
      prism: { name: 'Prisme', desc: 'Anneaux géométriques' },
      bloom: { name: 'Floraison', desc: 'Couronnes en pétales' },
      constellation: { name: 'Étoiles', desc: 'Semis lumineux léger' },
      convex: { name: 'Profondeur Convexe', desc: 'Centre agrandi, bords doux' },
      concave: { name: 'Profondeur Concave', desc: 'Bords agrandis, centre fin' },
    },
    exportConfig: 'Exporter config.json',
    importConfig: 'Importer config.json',
    configImported: 'config.json importé',
    configInvalid: 'Fichier config.json invalide',
    appsModalTitle: 'Apps & Guide',
    appsTabDownload: 'Téléchargements',
    appsTabTutorial: 'Tutoriel',
    androidTitle: 'Fond animé Android',
    androidDesc: 'v2.5.1 · 10.9 MB · Cache économe & taux adaptatif',
    androidBtn: 'Télécharger APK',
    windowsTitle: 'Fond d’écran Windows',
    windowsDesc: 'v2.5.6 · 21.4 MB · ZIP portable · Faible CPU & veille auto',
    windowsBtn: 'Télécharger ZIP',
    allReleases: 'Voir toutes les Releases',
    tutorialWebTitle: 'Web',
    tutorialWebItems: [
      'Choisissez jusqu’à 14 emojis ou mots et basculez entre 3 styles.',
      'Testez 9 dispositions et vos propres palettes.',
      'Exportez en PNG haute résolution ou via config.json.',
    ],
    tutorialWinTitle: 'Windows',
    tutorialWinItems: [
      'Extrayez le ZIP et lancez EmojiWallpaper.exe (.NET 8 Desktop Runtime requis).',
      'Clic droit sur la grenouille dans la barre pour les réglages ou la pause.',
      'Démarrage auto : Win+R → shell:startup et placez-y un raccourci.',
      'Se met en veille automatiquement dès qu’une fenêtre recouvre le bureau.',
    ],
    tutorialAndroidTitle: 'Android',
    tutorialAndroidItems: [
      'Installez l’APK et autorisez les sources inconnues si nécessaire.',
      'Appuyez sur « Définir le fond » pour l’appliquer depuis le sélecteur système.',
      'Réglez les FPS, le cache économe et le noir pur AMOLED dans les paramètres.',
    ],
    help: 'Guide',
    settings: 'Paramètres',
    language: 'Langue',
    close: 'Fermer',
  },
};

const STORAGE_KEY = 'ews_lang';

export function detectInitialLang(): LangCode {
  try {
    const saved = localStorage.getItem(STORAGE_KEY) as LangCode | null;
    if (saved && saved in DICT) return saved;
  } catch {
    // ignore storage errors
  }
  const nav = (navigator.language || '').toLowerCase();
  if (nav.startsWith('zh-tw') || nav.startsWith('zh-hk') || nav.startsWith('zh-hant')) return 'ZH-T';
  if (nav.startsWith('zh')) return 'ZH-S';
  if (nav.startsWith('es')) return 'ES';
  if (nav.startsWith('ja')) return 'JA';
  if (nav.startsWith('ko')) return 'KO';
  if (nav.startsWith('fr')) return 'FR';
  return 'EN';
}

export function saveLang(lang: LangCode): void {
  try {
    localStorage.setItem(STORAGE_KEY, lang);
  } catch {
    // ignore storage errors
  }
}

export function getStrings(lang: LangCode): I18nStrings {
  return DICT[lang] || DICT.EN;
}

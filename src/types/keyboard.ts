export type ThemeMode = 'system' | 'light' | 'dark';

export type KeyboardLayoutId = 'qwerty' | 'colemak' | 'dvorak';

export type LanguageCode = 'pt-BR' | 'en-US' | 'es-ES';

export type KeyColorScheme =
  | 'modudock-pink'
  | 'adwaita-dark'
  | 'amoled-black'
  | 'material-dynamic';

export type CategoryId =
  | 'languages'
  | 'correction'
  | 'dictionaries'
  | 'appearance'
  | 'toolbar'
  | 'secondary'
  | 'modules'
  | 'preferences'
  | 'advanced'
  | 'about';

export interface LanguageConfig {
  code: LanguageCode;
  name: string;
  shortCode: string;
  enabled: boolean;
  layout: KeyboardLayoutId;
}

export interface DictionaryEntry {
  id: string;
  word: string;
  shortcut: string;
  addedAt: number;
}

export interface ToolbarIconsConfig {
  clipboard: boolean;
  emojis: boolean;
  settings: boolean;
  undoRedo: boolean;
  textCursor: boolean;
  oneHanded: boolean;
}

export type KeyboardModuleKey =
  | 'diagonalGestures'
  | 'offlineVoice'
  | 'devTerminalMode'
  | 'thumbKeyMode'
  | 'calculatorConverter'
  | 'moduDockSync';

export type KeyboardModulesConfig = Record<KeyboardModuleKey, boolean>;

export interface ModuBoardSettings {
  theme: ThemeMode;
  // 1. Idiomas & Layouts
  primaryLanguage: LanguageCode;
  languages: Record<LanguageCode, LanguageConfig>;
  multilingualTyping: boolean;
  // 2. Correção de texto
  showSuggestionStrip: boolean;
  autoCorrection: boolean;
  autoCapitalization: boolean;
  doubleSpacePeriod: boolean;
  blockOffensiveWords: boolean;
  // 3. Dicionários
  learnTypedWords: boolean;
  personalDictionary: DictionaryEntry[];
  // 4. Aparência
  keyColorScheme: KeyColorScheme;
  showKeyBorders: boolean;
  keyboardHeightPercent: number;
  // 5. Barra de Ferramentas
  toolbarEnabled: boolean;
  toolbarIcons: ToolbarIconsConfig;
  // 6. Layouts secundários
  numberRowEnabled: boolean;
  dedicatedEmojiKey: boolean;
  languageSwitchKey: boolean;
  longPressDelayMs: number;
  // 7. Preferências
  vibrateOnKeypress: boolean;
  vibrationDurationMs: number;
  soundOnKeypress: boolean;
  keyPressPopup: boolean;
  glideTyping: boolean;
  spacebarCursorSwipe: boolean;
  // 8. Avançado
  autoIncognitoPassword: boolean;
  showActionIconsOnEnter: boolean;
  // Módulos
  modules: KeyboardModulesConfig;
  // Test keyboard transient helper
  oneHandedSide: 'none' | 'left' | 'right';
}

export const DEFAULT_SETTINGS: ModuBoardSettings = {
  theme: 'system',
  primaryLanguage: 'pt-BR',
  languages: {
    'pt-BR': {
      code: 'pt-BR',
      name: 'Português (Brasil)',
      shortCode: 'PT',
      enabled: true,
      layout: 'qwerty',
    },
    'en-US': {
      code: 'en-US',
      name: 'Inglês (EUA)',
      shortCode: 'EN',
      enabled: true,
      layout: 'qwerty',
    },
    'es-ES': {
      code: 'es-ES',
      name: 'Espanhol',
      shortCode: 'ES',
      enabled: false,
      layout: 'qwerty',
    },
  },
  multilingualTyping: true,
  showSuggestionStrip: true,
  autoCorrection: true,
  autoCapitalization: true,
  doubleSpacePeriod: true,
  blockOffensiveWords: true,
  learnTypedWords: true,
  personalDictionary: [
    { id: 'dict-1', word: 'ModuBoard', shortcut: 'mb', addedAt: 1730000000000 },
    { id: 'dict-2', word: 'obrigado', shortcut: 'obg', addedAt: 1730000100000 },
    { id: 'dict-3', word: 'tudo bem', shortcut: 'tdb', addedAt: 1730000200000 },
  ],
  keyColorScheme: 'modudock-pink',
  showKeyBorders: true,
  keyboardHeightPercent: 100,
  toolbarEnabled: true,
  toolbarIcons: {
    clipboard: true,
    emojis: true,
    settings: true,
    undoRedo: true,
    textCursor: true,
    oneHanded: false,
  },
  numberRowEnabled: true,
  dedicatedEmojiKey: false,
  languageSwitchKey: true,
  longPressDelayMs: 300,
  vibrateOnKeypress: true,
  vibrationDurationMs: 18,
  soundOnKeypress: false,
  keyPressPopup: true,
  glideTyping: true,
  spacebarCursorSwipe: true,
  autoIncognitoPassword: true,
  showActionIconsOnEnter: true,
  modules: {
    diagonalGestures: true,
    offlineVoice: true,
    devTerminalMode: false,
    thumbKeyMode: false,
    calculatorConverter: true,
    moduDockSync: true,
  },
  oneHandedSide: 'none',
};

export interface KeyboardModuleMeta {
  key: KeyboardModuleKey;
  title: string;
  description: string;
  accentHex: string;
}

export const KEYBOARD_MODULES_META: KeyboardModuleMeta[] = [
  {
    key: 'diagonalGestures',
    title: 'Gestos Diagonais nas Teclas (Unexpected-style)',
    description:
      'Arrastar para os cantos das teclas insere números e símbolos sem abrir popup.',
    accentHex: '#FF6EA0',
  },
  {
    key: 'offlineVoice',
    title: 'Voz Offline (Whisper)',
    description:
      'Transcrição local de voz para texto no botão de microfone sem depender da nuvem.',
    accentHex: '#6366F1',
  },
  {
    key: 'devTerminalMode',
    title: 'Modo Dev & Terminal',
    description:
      'Fileira extra com Esc, Tab, Ctrl, Alt, setas e símbolos de código ({}, [], ;, |).',
    accentHex: '#26A269',
  },
  {
    key: 'thumbKeyMode',
    title: 'Modo Uma Mão / Teclas Gigantes (Thumb-Key style)',
    description:
      'Layout ampliado em grade para digitação rápida com um polegar.',
    accentHex: '#E66100',
  },
  {
    key: 'calculatorConverter',
    title: 'Calculadora & Conversor',
    description:
      'Resolve contas e conversões diretamente na barra superior do teclado.',
    accentHex: '#0891B2',
  },
  {
    key: 'moduDockSync',
    title: 'Ponte ModuDock (PC Sync)',
    description:
      'Sincroniza a área de transferência em tempo real com o computador e permite colar textos enviados pelo PC.',
    accentHex: '#D93870',
  },
];

export interface CategorySearchMeta {
  id: CategoryId;
  group: string;
  title: string;
  subtitle: string;
  keywords: string[];
}

export const CATEGORY_SEARCH_INDEX: CategorySearchMeta[] = [
  {
    id: 'languages',
    group: 'Escrita e Idiomas',
    title: 'Idiomas & Layouts',
    subtitle: 'Português (Brasil), layouts e multilíngue',
    keywords: [
      'idioma',
      'idiomas',
      'layout',
      'layouts',
      'português',
      'inglês',
      'espanhol',
      'qwerty',
      'colemak',
      'dvorak',
      'multilíngue',
    ],
  },
  {
    id: 'correction',
    group: 'Escrita e Idiomas',
    title: 'Correção de texto',
    subtitle: 'Autocorreção, sugestões e capitalização',
    keywords: [
      'correção',
      'autocorreção',
      'sugestões',
      'barra de sugestões',
      'capitalização',
      'maiúscula',
      'ponto final',
      'espaço duplo',
      'ofensivas',
    ],
  },
  {
    id: 'dictionaries',
    group: 'Escrita e Idiomas',
    title: 'Dicionários',
    subtitle: 'Dicionário pessoal e aprendizado',
    keywords: [
      'dicionário',
      'dicionários',
      'pessoal',
      'atalho',
      'atalhos',
      'palavras',
      'aprendizado',
      'aprender',
    ],
  },
  {
    id: 'appearance',
    group: 'Visual e Layout do Teclado',
    title: 'Aparência',
    subtitle: 'Temas do teclado, bordas e altura',
    keywords: [
      'aparência',
      'tema',
      'claro',
      'escuro',
      'sistema',
      'cores',
      'adwaita',
      'amoled',
      'material dinâmico',
      'bordas',
      'altura',
      'tamanho',
    ],
  },
  {
    id: 'toolbar',
    group: 'Visual e Layout do Teclado',
    title: 'Barra de Ferramentas',
    subtitle: 'Atalhos rápidos acima das teclas',
    keywords: [
      'barra de ferramentas',
      'atalhos',
      'área de transferência',
      'clipboard',
      'emojis',
      'configurações',
      'desfazer',
      'refazer',
      'cursor',
      'uma mão',
    ],
  },
  {
    id: 'secondary',
    group: 'Visual e Layout do Teclado',
    title: 'Layouts secundários',
    subtitle: 'Teclado numérico, símbolos e emojis',
    keywords: [
      'layouts secundários',
      'numérico',
      'linha numérica',
      'números',
      'símbolos',
      'emoji',
      'troca de idioma',
      'long press',
      'atraso',
      'pressionar e segurar',
    ],
  },
  {
    id: 'modules',
    group: 'Visual e Layout do Teclado',
    title: 'Módulos',
    subtitle: 'Extensões modulares do teclado',
    keywords: [
      'módulos',
      'extensões',
      'gestos diagonais',
      'unexpected',
      'voz offline',
      'whisper',
      'microfone',
      'dev',
      'terminal',
      'thumb-key',
      'teclas gigantes',
      'calculadora',
      'conversor',
      'ponte modudock',
      'pc sync',
    ],
  },
  {
    id: 'preferences',
    group: 'Preferências e Sistema',
    title: 'Preferências',
    subtitle: 'Som, vibração e gestos de deslizar',
    keywords: [
      'preferências',
      'som',
      'áudio',
      'vibração',
      'vibrar',
      'háptico',
      'pop-up',
      'popup',
      'deslize',
      'glide',
      'swipe',
      'barra de espaço',
      'cursor',
    ],
  },
  {
    id: 'advanced',
    group: 'Preferências e Sistema',
    title: 'Avançado',
    subtitle: 'Backup, depuração e comportamento',
    keywords: [
      'avançado',
      'backup',
      'exportar',
      'importar',
      'zip',
      'incógnito',
      'senha',
      'privacidade',
      'enter',
      'ação',
    ],
  },
  {
    id: 'about',
    group: 'Preferências e Sistema',
    title: 'Sobre',
    subtitle: 'Versão, licença open-source e créditos',
    keywords: [
      'sobre',
      'versão',
      'licença',
      'open-source',
      'código aberto',
      'créditos',
      'gpl',
      'modudock',
      'gnome',
    ],
  },
];

export const LAYOUT_LABELS: Record<KeyboardLayoutId, string> = {
  qwerty: 'QWERTY',
  colemak: 'Colemak',
  dvorak: 'Dvorak',
};

export const COLOR_SCHEME_LABELS: Record<
  KeyColorScheme,
  { name: string; desc: string }
> = {
  'modudock-pink': {
    name: 'ModuDock Pink',
    desc: 'Rosa destaque ModuDock com superfícies Adwaita neutras',
  },
  'adwaita-dark': {
    name: 'Adwaita Dark',
    desc: 'Grafite profundo com destaque suave em rosa',
  },
  'amoled-black': {
    name: 'AMOLED Preto Puro',
    desc: 'Fundo #000000 para economia máxima em telas OLED',
  },
  'material-dynamic': {
    name: 'Material Dinâmico',
    desc: 'Tons adaptativos inspirados no papel de parede',
  },
};

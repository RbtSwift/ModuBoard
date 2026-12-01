import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowLeft,
  ArrowRight,
  ArrowUp,
  Calculator,
  Clipboard,
  Delete,
  EyeOff,
  Globe,
  Grid2x2,
  Maximize2,
  Mic,
  Minimize2,
  MonitorSmartphone,
  MoveUpRight,
  Redo2,
  Send,
  Settings,
  Smile,
  Terminal,
  Undo2,
} from 'lucide-react';
import {
  DEFAULT_SETTINGS,
  KeyboardLayoutId,
  LanguageCode,
  ModuBoardSettings,
} from '../types/keyboard';
import { playKeyClick, triggerHaptic } from '../utils/sound';

const LAYOUT_ROWS: Record<KeyboardLayoutId, string[][]> = {
  qwerty: [
    ['q', 'w', 'e', 'r', 't', 'y', 'u', 'i', 'o', 'p'],
    ['a', 's', 'd', 'f', 'g', 'h', 'j', 'k', 'l'],
    ['z', 'x', 'c', 'v', 'b', 'n', 'm'],
  ],
  colemak: [
    ['q', 'w', 'f', 'p', 'g', 'j', 'l', 'u', 'y', ';'],
    ['a', 'r', 's', 't', 'd', 'h', 'n', 'e', 'i', 'o'],
    ['z', 'x', 'c', 'v', 'b', 'k', 'm'],
  ],
  dvorak: [
    ["'", ',', '.', 'p', 'y', 'f', 'g', 'c', 'r', 'l'],
    ['a', 'o', 'e', 'u', 'i', 'd', 'h', 't', 'n', 's'],
    [';', 'q', 'j', 'k', 'x', 'b', 'm', 'w', 'v', 'z'],
  ],
};

const SYMBOL_ROWS: string[][] = [
  ['1', '2', '3', '4', '5', '6', '7', '8', '9', '0'],
  ['@', '#', '$', '%', '&', '-', '+', '(', ')'],
  ['*', '"', "'", ':', ';', '!', '?'],
];

const DIAGONAL_CORNER_MAP: Record<string, string> = {
  q: '1',
  w: '2',
  e: '3',
  r: '4',
  t: '5',
  y: '6',
  u: '7',
  i: '8',
  o: '9',
  p: '0',
  a: '@',
  s: '#',
  d: '$',
  f: '%',
  g: '&',
  h: '-',
  j: '+',
  k: '(',
  l: ')',
  z: '*',
  x: '"',
  c: "'",
  v: ':',
  b: ';',
  n: '!',
  m: '?',
  ';': '~',
  ',': '<',
  '.': '>',
  "'": '`',
};

interface ThumbKeyTile {
  center: string;
  topLeft: string;
  topRight: string;
}

const THUMB_KEY_TILES: ThumbKeyTile[] = [
  { center: 'e', topLeft: 'q', topRight: 'w' },
  { center: 'a', topLeft: 'r', topRight: 'y' },
  { center: 'i', topLeft: 'u', topRight: 'p' },
  { center: 's', topLeft: 'd', topRight: 'f' },
  { center: 't', topLeft: 'g', topRight: 'h' },
  { center: 'o', topLeft: 'j', topRight: 'k' },
  { center: 'n', topLeft: 'z', topRight: 'x' },
  { center: 'l', topLeft: 'c', topRight: 'v' },
  { center: 'm', topLeft: 'b', topRight: 'ç' },
];

const DEV_TERMINAL_KEYS: { label: string; insert?: string; action?: 'esc' | 'tab' | 'ctrl' | 'alt' | 'left' | 'right' }[] = [
  { label: 'Esc', action: 'esc' },
  { label: 'Tab', action: 'tab' },
  { label: 'Ctrl', action: 'ctrl' },
  { label: 'Alt', action: 'alt' },
  { label: '{', insert: '{' },
  { label: '}', insert: '}' },
  { label: '[', insert: '[' },
  { label: ']', insert: ']' },
  { label: ';', insert: ';' },
  { label: '|', insert: '|' },
  { label: '←', action: 'left' },
  { label: '→', action: 'right' },
];

const ACCENT_MAP: Record<string, string[]> = {
  a: ['á', 'à', 'â', 'ã', 'ä'],
  e: ['é', 'ê', 'è', 'ë'],
  i: ['í', 'ì', 'î', 'ï'],
  o: ['ó', 'ô', 'õ', 'ò', 'ö'],
  u: ['ú', 'ü', 'ù', 'û'],
  c: ['ç'],
  n: ['ñ'],
  s: ['ß', 'ś'],
};

const COMMON_WORDS: Record<LanguageCode, string[]> = {
  'pt-BR': [
    'olá',
    'moduboard',
    'teclado',
    'gnome',
    'obrigado',
    'configurações',
    'mensagem',
    'projeto',
    'trabalho',
    'celular',
    'rápido',
    'bom',
    'dia',
    'tudo',
    'certo',
    'agora',
    'você',
    'não',
    'também',
    'sim',
  ],
  'en-US': [
    'hello',
    'moduboard',
    'keyboard',
    'gnome',
    'thanks',
    'settings',
    'message',
    'project',
    'mobile',
    'quick',
    'good',
    'morning',
    'great',
    'today',
  ],
  'es-ES': [
    'hola',
    'moduboard',
    'teclado',
    'gracias',
    'mensaje',
    'proyecto',
    'buenos',
    'días',
    'rápido',
    'ahora',
  ],
};

const AUTOCORRECT_MAP: Record<string, string> = {
  vc: 'você',
  nao: 'não',
  tb: 'também',
  tbm: 'também',
  eh: 'é',
  pq: 'porque',
  obg: 'obrigado',
  tdb: 'tudo bem',
  mb: 'ModuBoard',
  teh: 'the',
  adn: 'and',
};

const OFFENSIVE_LIST = new Set(['droga', 'idiota', 'merda', 'porra']);

const EMOJI_GRID = [
  '😊', '😂', '❤️', '👍', '🔥', '✨', '🚀', '🎉',
  '⌨️', '📱', '🐧', '💙', '🙌', '😎', '🤔', '👀',
  '✅', '⚡', '💡', '🎯', '🇧🇷', '💬', '🔒', '🛠️',
];

const CLIPBOARD_ITEMS = [
  'ModuBoard + Libadwaita',
  'Olá! Testando o teclado agora.',
  'gnome-shell --modular',
];

const WHISPER_PHRASES = [
  'Olá! Ditado offline via Whisper no ModuBoard.',
  'Reunião confirmada para amanhã às 10h.',
  'Transcrição local concluída sem usar a nuvem.',
];

const INITIAL_PC_CLIPS = [
  { id: 'pc-1', device: 'Fedora Workstation', text: 'git pull origin main' },
  { id: 'pc-2', device: 'Fedora Workstation', text: 'sudo dnf upgrade --refresh' },
  { id: 'pc-3', device: 'ModuDock Desktop', text: 'https://modudock.org/releases' },
];

const CALC_PRESETS = ['24 * 15', '100 km em mi', '25 c em f', '50 usd em brl'];

// Safe arithmetic + unit converter parser (no eval)
function evaluateCalculatorExpression(raw: string): string | null {
  const input = raw.trim().toLowerCase().replace(',', '.');
  if (!input) return null;

  const convMatch = input.match(
    /^(-?\d+(?:\.\d+)?)\s*(km|mi|m|cm|kg|lb|c|f|usd|eur|brl|gb|mb)\s+(?:em|to|para|->)\s+(km|mi|m|cm|kg|lb|c|f|usd|eur|brl|gb|mb)$/,
  );
  if (convMatch) {
    const val = parseFloat(convMatch[1]);
    const from = convMatch[2];
    const to = convMatch[3];
    if (Number.isNaN(val)) return null;
    const fmt = (n: number, unit: string) =>
      `${Number.isInteger(n) ? n : n.toFixed(2).replace(/\.?0+$/, '')} ${unit}`;

    if (from === to) return fmt(val, to);
    if (from === 'km' && to === 'mi') return fmt(val * 0.621371, 'mi');
    if (from === 'mi' && to === 'km') return fmt(val * 1.60934, 'km');
    if (from === 'm' && to === 'cm') return fmt(val * 100, 'cm');
    if (from === 'cm' && to === 'm') return fmt(val / 100, 'm');
    if (from === 'kg' && to === 'lb') return fmt(val * 2.20462, 'lb');
    if (from === 'lb' && to === 'kg') return fmt(val * 0.453592, 'kg');
    if (from === 'c' && to === 'f') return fmt((val * 9) / 5 + 32, '°F');
    if (from === 'f' && to === 'c') return fmt(((val - 32) * 5) / 9, '°C');
    if (from === 'gb' && to === 'mb') return fmt(val * 1024, 'MB');
    if (from === 'mb' && to === 'gb') return fmt(val / 1024, 'GB');
    if (from === 'usd' && to === 'brl') return `R$ ${(val * 5.75).toFixed(2)}`;
    if (from === 'brl' && to === 'usd') return `US$ ${(val / 5.75).toFixed(2)}`;
    if (from === 'eur' && to === 'brl') return `R$ ${(val * 6.15).toFixed(2)}`;
    if (from === 'brl' && to === 'eur') return `€ ${(val / 6.15).toFixed(2)}`;
    return null;
  }

  // Tokenize safe math expression
  const sanitized = input.replace(/\s+/g, '').replace(/×/g, '*').replace(/÷/g, '/');
  if (!/^[0-9+\-*/().%]+$/.test(sanitized)) return null;

  let pos = 0;
  const peek = () => sanitized[pos];
  const consume = () => sanitized[pos++];

  const parseNumber = (): number => {
    let start = pos;
    if (peek() === '+' || peek() === '-') consume();
    while (pos < sanitized.length && /[0-9.]/.test(sanitized[pos])) pos++;
    const numStr = sanitized.slice(start, pos);
    const num = Number(numStr);
    if (!numStr || Number.isNaN(num)) throw new Error('NaN');
    if (peek() === '%') {
      consume();
      return num / 100;
    }
    return num;
  };

  const parseFactor = (): number => {
    if (peek() === '(') {
      consume();
      const v = parseExpr();
      if (peek() === ')') consume();
      return v;
    }
    if (peek() === '-') {
      consume();
      return -parseFactor();
    }
    if (peek() === '+') {
      consume();
      return parseFactor();
    }
    return parseNumber();
  };

  const parseTerm = (): number => {
    let val = parseFactor();
    while (peek() === '*' || peek() === '/') {
      const op = consume();
      const right = parseFactor();
      if (op === '*') val *= right;
      else {
        if (right === 0) throw new Error('DivZero');
        val /= right;
      }
    }
    return val;
  };

  const parseExpr = (): number => {
    let val = parseTerm();
    while (peek() === '+' || peek() === '-') {
      const op = consume();
      const right = parseTerm();
      val = op === '+' ? val + right : val - right;
    }
    return val;
  };

  try {
    const result = parseExpr();
    if (pos !== sanitized.length || !Number.isFinite(result)) return null;
    return Number.isInteger(result)
      ? String(result)
      : result.toFixed(4).replace(/\.?0+$/, '');
  } catch {
    return null;
  }
}

interface KeyboardPreviewProps {
  settings: ModuBoardSettings;
  isAppDark: boolean;
  interactive?: boolean;
  isPasswordField?: boolean;
  textValue?: string;
  cursorPos?: number;
  canUndo?: boolean;
  canRedo?: boolean;
  onInsertText?: (text: string) => void;
  onBackspace?: () => void;
  onReplaceCurrentWord?: (replacement: string, addSpace?: boolean) => void;
  onMoveCursor?: (delta: number) => void;
  onEnter?: () => void;
  onUndo?: () => void;
  onRedo?: () => void;
  onCycleLanguage?: () => void;
  onToggleOneHanded?: () => void;
  onOpenSettingsShortcut?: () => void;
  onToast?: (msg: string) => void;
}

type ActiveSubPanel =
  | 'none'
  | 'emoji'
  | 'clipboard'
  | 'voice'
  | 'calculator'
  | 'modudock';

export function KeyboardPreview({
  settings,
  isAppDark,
  interactive = true,
  isPasswordField = false,
  textValue = '',
  cursorPos = 0,
  canUndo = false,
  canRedo = false,
  onInsertText,
  onBackspace,
  onReplaceCurrentWord,
  onMoveCursor,
  onEnter,
  onUndo,
  onRedo,
  onCycleLanguage,
  onToggleOneHanded,
  onOpenSettingsShortcut,
  onToast,
}: KeyboardPreviewProps) {
  const [shiftMode, setShiftMode] = useState<'off' | 'once' | 'caps'>('once');
  const [symbolLayer, setSymbolLayer] = useState(false);
  const [activeSubPanel, setActiveSubPanel] = useState<ActiveSubPanel>('none');
  const [pressedKey, setPressedKey] = useState<string | null>(null);
  const [longPressChoices, setLongPressChoices] = useState<{
    key: string;
    options: string[];
  } | null>(null);
  const [glidePoints, setGlidePoints] = useState<{ x: number; y: number }[]>([]);
  const [isGliding, setIsGliding] = useState(false);

  // Module interactive states
  const [calcInput, setCalcInput] = useState('24 * 15');
  const [isListeningVoice, setIsListeningVoice] = useState(false);
  const [devCtrlActive, setDevCtrlActive] = useState(false);
  const [devAltActive, setDevAltActive] = useState(false);
  const [pcClips, setPcClips] = useState(INITIAL_PC_CLIPS);
  const [diagonalHintFlash, setDiagonalHintFlash] = useState<string | null>(null);

  const longPressTimerRef = useRef<number | null>(null);
  const longPressTriggeredRef = useRef(false);
  const diagonalStartRef = useRef<{
    key: string;
    x: number;
    y: number;
    cornerChar?: string;
  } | null>(null);
  const lastSpaceTapRef = useRef<number>(0);
  const spaceSwipeStartXRef = useRef<number | null>(null);
  const spaceSwipeMovedRef = useRef(false);
  const glideContainerRef = useRef<HTMLDivElement | null>(null);
  const glideWordKeysRef = useRef<string[]>([]);

  const modules = settings.modules ?? DEFAULT_SETTINGS.modules;
  const primaryLang = settings.languages[settings.primaryLanguage];
  const activeLayout = primaryLang?.layout ?? 'qwerty';
  const incognitoActive = isPasswordField && settings.autoIncognitoPassword;

  // Reset active sub-panel if its module gets turned off
  useEffect(() => {
    if (activeSubPanel === 'voice' && !modules.offlineVoice) setActiveSubPanel('none');
    if (activeSubPanel === 'calculator' && !modules.calculatorConverter) setActiveSubPanel('none');
    if (activeSubPanel === 'modudock' && !modules.moduDockSync) setActiveSubPanel('none');
  }, [
    activeSubPanel,
    modules.offlineVoice,
    modules.calculatorConverter,
    modules.moduDockSync,
  ]);

  // Auto-capitalization effect when text is empty or ends with sentence terminator
  useEffect(() => {
    if (!interactive || !settings.autoCapitalization) return;
    const beforeCursor = textValue.slice(0, cursorPos);
    if (beforeCursor.length === 0 || /[.!?]\s+$|\n$/.test(beforeCursor)) {
      if (shiftMode === 'off') setShiftMode('once');
    }
  }, [textValue, cursorPos, interactive, settings.autoCapitalization, shiftMode]);

  // Extract current partial word before cursor for suggestions & autocorrect
  const currentWord = useMemo(() => {
    const before = textValue.slice(0, cursorPos);
    const match = before.match(/([A-Za-zÀ-ÿ0-9]+)$/);
    return match ? match[1] : '';
  }, [textValue, cursorPos]);

  const calcResult = useMemo(
    () => evaluateCalculatorExpression(calcInput),
    [calcInput],
  );

  const suggestions = useMemo(() => {
    if (incognitoActive || !settings.showSuggestionStrip) return [];
    const lower = currentWord.toLowerCase();

    const dictMatches = settings.personalDictionary
      .filter((d) => {
        if (!lower) return true;
        return (
          d.shortcut.toLowerCase() === lower ||
          d.word.toLowerCase().startsWith(lower)
        );
      })
      .map((d) => d.word);

    const langPool = settings.multilingualTyping
      ? Object.values(settings.languages)
          .filter((l) => l.enabled)
          .flatMap((l) => COMMON_WORDS[l.code])
      : COMMON_WORDS[settings.primaryLanguage];

    const poolMatches = langPool.filter((w) => {
      if (settings.blockOffensiveWords && OFFENSIVE_LIST.has(w.toLowerCase())) {
        return false;
      }
      if (!lower) return true;
      return w.toLowerCase().startsWith(lower) && w.toLowerCase() !== lower;
    });

    const autoMatch =
      settings.autoCorrection && lower && AUTOCORRECT_MAP[lower]
        ? [AUTOCORRECT_MAP[lower]]
        : [];

    const merged = Array.from(
      new Set([...autoMatch, ...dictMatches, ...poolMatches]),
    );

    if (merged.length === 0 && lower) {
      return [currentWord, `${currentWord}s`, `${currentWord}ndo`];
    }
    return merged.slice(0, 3);
  }, [
    incognitoActive,
    settings.showSuggestionStrip,
    settings.personalDictionary,
    settings.multilingualTyping,
    settings.languages,
    settings.primaryLanguage,
    settings.blockOffensiveWords,
    settings.autoCorrection,
    currentWord,
  ]);

  // Color scheme computation
  const palette = useMemo(() => {
    const scheme = settings.keyColorScheme;
    if (scheme === 'amoled-black') {
      return {
        tray: 'bg-black border-t border-white/10',
        key: 'bg-[#141414] text-[#F3F4F6] active:bg-[#262626]',
        special: 'bg-[#1F1F1F] text-[#D1D5DB] active:bg-[#2E2E2E]',
        enter: 'bg-[#FF6EA0] text-white active:bg-[#E85B8D]',
        border: settings.showKeyBorders ? 'border border-white/12' : 'border border-transparent',
        toolbar: 'text-[#9CA3AF]',
        popup: 'bg-[#262626] text-white border-[#3A3A3A]',
      };
    }
    if (scheme === 'adwaita-dark') {
      return {
        tray: 'bg-[#181818] border-t border-[#2E2E2E]',
        key: 'bg-[#2B2B2B] text-[#F3F4F6] active:bg-[#3A3A3A]',
        special: 'bg-[#222222] text-[#D1D5DB] active:bg-[#333333]',
        enter: 'bg-[#FF6EA0] text-white active:bg-[#E85B8D]',
        border: settings.showKeyBorders
          ? 'border border-white/10 shadow-[0_1px_0_rgba(0,0,0,0.45)]'
          : 'border border-transparent',
        toolbar: 'text-[#9CA3AF]',
        popup: 'bg-[#383838] text-white border-[#4B4B4B]',
      };
    }
    if (scheme === 'material-dynamic') {
      return isAppDark
        ? {
            tray: 'bg-[#251D22] border-t border-[#3B2B34]',
            key: 'bg-[#342830] text-[#F8EDF2] active:bg-[#463641]',
            special: 'bg-[#2C2128] text-[#DFC4D2] active:bg-[#3D2F38]',
            enter: 'bg-[#FF8BB3] text-[#1E1E1E] active:bg-[#FFA3C2]',
            border: settings.showKeyBorders
              ? 'border border-[#5A4250]/45 shadow-[0_1px_0_rgba(0,0,0,0.3)]'
              : 'border border-transparent',
            toolbar: 'text-[#D3B5C4]',
            popup: 'bg-[#44333D] text-white border-[#5E4755]',
          }
        : {
            tray: 'bg-[#F8ECF1] border-t border-[#EED7E1]',
            key: 'bg-[#FFFFFF] text-[#281820] active:bg-[#FCE2EC]',
            special: 'bg-[#F2DCE5] text-[#57283D] active:bg-[#EACAD7]',
            enter: 'bg-[#FF6EA0] text-white active:bg-[#E85B8D]',
            border: settings.showKeyBorders
              ? 'border border-[#E8CCD8] shadow-[0_1px_0_rgba(100,30,60,0.12)]'
              : 'border border-transparent',
            toolbar: 'text-[#7A4B61]',
            popup: 'bg-[#FFFFFF] text-[#281820] border-[#E8CCD8]',
          };
    }
    // modudock-pink (default)
    return isAppDark
      ? {
          tray: 'bg-[#1B1B1E] border-t border-[#2F2F35]',
          key: 'bg-[#2D2D32] text-[#F3F4F6] active:bg-[#3C3C42]',
          special: 'bg-[#232328] text-[#CBD5E1] active:bg-[#323238]',
          enter: 'bg-[#FF6EA0] text-white active:bg-[#E85B8D]',
          border: settings.showKeyBorders
            ? 'border border-white/10 shadow-[0_1px_0_rgba(0,0,0,0.4)]'
            : 'border border-transparent',
          toolbar: 'text-[#9CA3AF]',
          popup: 'bg-[#38383E] text-white border-[#4B4B54]',
        }
      : {
          tray: 'bg-[#F2EFF2] border-t border-[#E4DCE1]',
          key: 'bg-[#FFFFFF] text-[#1E1E1E] active:bg-[#F5E8EE]',
          special: 'bg-[#E5DDE2] text-[#3B3338] active:bg-[#D7CCD3]',
          enter: 'bg-[#FF6EA0] text-white active:bg-[#E85B8D]',
          border: settings.showKeyBorders
            ? 'border border-[#E2D5DC] shadow-[0_1px_0_rgba(30,15,23,0.12)]'
            : 'border border-transparent',
          toolbar: 'text-[#645760]',
          popup: 'bg-[#FFFFFF] text-[#1E1E1E] border-[#E2D5DC]',
        };
  }, [settings.keyColorScheme, settings.showKeyBorders, isAppDark]);

  const heightScale = settings.keyboardHeightPercent / 100;
  const keyHeightPx = interactive
    ? Math.round(42 * heightScale)
    : Math.round(25 * heightScale);

  const triggerFeedback = () => {
    triggerHaptic(settings.vibrateOnKeypress, settings.vibrationDurationMs);
    playKeyClick(settings.soundOnKeypress);
  };

  const commitCharacter = (rawChar: string, skipShiftUpper = false) => {
    if (!interactive) return;
    triggerFeedback();

    if (devCtrlActive || devAltActive) {
      const prefix = `${devCtrlActive ? 'Ctrl+' : ''}${devAltActive ? 'Alt+' : ''}`;
      setDevCtrlActive(false);
      setDevAltActive(false);
      onToast?.(`Atalho ${prefix}${rawChar.toUpperCase()} enviado`);
      return;
    }

    const char =
      !skipShiftUpper && !symbolLayer && shiftMode !== 'off'
        ? rawChar.toUpperCase()
        : rawChar;

    onInsertText?.(char);
    if (!skipShiftUpper && !symbolLayer && shiftMode === 'once') {
      setShiftMode('off');
    }
  };

  const handleSpacePress = () => {
    if (!interactive) return;
    triggerFeedback();

    const now = Date.now();
    // Double-space period check
    if (
      settings.doubleSpacePeriod &&
      now - lastSpaceTapRef.current < 340 &&
      textValue.slice(0, cursorPos).endsWith(' ') &&
      !textValue.slice(0, cursorPos).endsWith('. ')
    ) {
      lastSpaceTapRef.current = 0;
      onBackspace?.();
      onInsertText?.('. ');
      if (settings.autoCapitalization) setShiftMode('once');
      return;
    }
    lastSpaceTapRef.current = now;

    // Auto-correction on space
    const lower = currentWord.toLowerCase();
    const dictShortcut = settings.personalDictionary.find(
      (d) => d.shortcut && d.shortcut.toLowerCase() === lower,
    );
    if (dictShortcut && !incognitoActive) {
      onReplaceCurrentWord?.(dictShortcut.word, true);
      return;
    }
    if (settings.autoCorrection && !incognitoActive && AUTOCORRECT_MAP[lower]) {
      onReplaceCurrentWord?.(AUTOCORRECT_MAP[lower], true);
      return;
    }

    onInsertText?.(' ');
  };

  const handleKeyPointerDown = (
    keyChar: string,
    e: React.PointerEvent<HTMLButtonElement>,
  ) => {
    if (!interactive) return;
    setPressedKey(keyChar);
    longPressTriggeredRef.current = false;

    const cornerChar =
      modules.diagonalGestures && !symbolLayer
        ? DIAGONAL_CORNER_MAP[keyChar.toLowerCase()]
        : undefined;
    diagonalStartRef.current = {
      key: keyChar,
      x: e.clientX,
      y: e.clientY,
      cornerChar,
    };

    const accents = ACCENT_MAP[keyChar.toLowerCase()];
    if (!symbolLayer && accents && accents.length > 0) {
      if (longPressTimerRef.current) window.clearTimeout(longPressTimerRef.current);
      longPressTimerRef.current = window.setTimeout(() => {
        longPressTriggeredRef.current = true;
        triggerHaptic(
          settings.vibrateOnKeypress,
          Math.min(40, settings.vibrationDurationMs + 8),
        );
        setLongPressChoices({
          key: keyChar,
          options:
            shiftMode !== 'off'
              ? accents.map((a) => a.toUpperCase())
              : accents,
        });
      }, settings.longPressDelayMs);
    }
  };

  const handleKeyPointerUp = (
    keyChar: string,
    e: React.PointerEvent<HTMLButtonElement>,
  ) => {
    if (!interactive) return;
    if (longPressTimerRef.current) {
      window.clearTimeout(longPressTimerRef.current);
      longPressTimerRef.current = null;
    }
    setPressedKey(null);

    const start = diagonalStartRef.current;
    diagonalStartRef.current = null;

    if (
      start &&
      start.key === keyChar &&
      start.cornerChar &&
      modules.diagonalGestures &&
      !symbolLayer
    ) {
      const dist = Math.hypot(e.clientX - start.x, e.clientY - start.y);
      if (dist >= 14) {
        setIsGliding(false);
        glideWordKeysRef.current = [];
        setGlidePoints([]);
        commitCharacter(start.cornerChar, true);
        setDiagonalHintFlash(start.cornerChar);
        window.setTimeout(() => setDiagonalHintFlash(null), 550);
        return;
      }
    }

    if (!longPressTriggeredRef.current && !longPressChoices) {
      commitCharacter(keyChar);
    }
  };

  const handleGlidePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!interactive) return;

    // Cancel long-press if user starts moving diagonally on a key
    if (diagonalStartRef.current && longPressTimerRef.current) {
      const dist = Math.hypot(
        e.clientX - diagonalStartRef.current.x,
        e.clientY - diagonalStartRef.current.y,
      );
      if (dist >= 10) {
        window.clearTimeout(longPressTimerRef.current);
        longPressTimerRef.current = null;
      }
    }

    if (!settings.glideTyping || !isGliding || symbolLayer) return;
    const rect = glideContainerRef.current?.getBoundingClientRect();
    if (!rect) return;
    const x = e.clientX - rect.left;
    const y = e.clientY - rect.top;
    setGlidePoints((prev) => [...prev.slice(-24), { x, y }]);

    const el = document.elementFromPoint(e.clientX, e.clientY);
    const keyAttr = el?.getAttribute('data-glide-key');
    if (
      keyAttr &&
      glideWordKeysRef.current[glideWordKeysRef.current.length - 1] !== keyAttr
    ) {
      glideWordKeysRef.current.push(keyAttr);
    }
  };

  const finishGlide = (e: React.PointerEvent<HTMLDivElement>) => {
    // Check diagonal gesture even if finger left the button bounding box
    const start = diagonalStartRef.current;
    if (
      interactive &&
      start &&
      start.cornerChar &&
      modules.diagonalGestures &&
      !symbolLayer &&
      glideWordKeysRef.current.length <= 2
    ) {
      const dist = Math.hypot(e.clientX - start.x, e.clientY - start.y);
      if (dist >= 14) {
        diagonalStartRef.current = null;
        if (longPressTimerRef.current) {
          window.clearTimeout(longPressTimerRef.current);
          longPressTimerRef.current = null;
        }
        setPressedKey(null);
        setIsGliding(false);
        glideWordKeysRef.current = [];
        setGlidePoints([]);
        commitCharacter(start.cornerChar, true);
        setDiagonalHintFlash(start.cornerChar);
        window.setTimeout(() => setDiagonalHintFlash(null), 550);
        return;
      }
    }

    diagonalStartRef.current = null;
    if (!isGliding) return;
    setIsGliding(false);
    const seq = glideWordKeysRef.current;
    glideWordKeysRef.current = [];
    setGlidePoints([]);

    if (seq.length >= 3) {
      const first = seq[0].toLowerCase();
      const last = seq[seq.length - 1].toLowerCase();
      const pool = [
        ...settings.personalDictionary.map((d) => d.word),
        ...COMMON_WORDS[settings.primaryLanguage],
      ];
      const match =
        pool.find(
          (w) =>
            w.toLowerCase().startsWith(first) && w.toLowerCase().endsWith(last),
        ) ||
        pool.find((w) => w.toLowerCase().startsWith(first)) ||
        seq.join('');
      triggerFeedback();
      onInsertText?.(`${match} `);
    }
  };

  const handleSimulatedVoiceDictation = (phrase?: string) => {
    if (!interactive) return;
    triggerFeedback();
    if (phrase) {
      onInsertText?.(`${phrase} `);
      setActiveSubPanel('none');
      return;
    }
    setIsListeningVoice(true);
    window.setTimeout(() => {
      setIsListeningVoice(false);
      const picked =
        WHISPER_PHRASES[Math.floor(Math.random() * WHISPER_PHRASES.length)];
      onInsertText?.(`${picked} `);
      onToast?.('Transcrição local (Whisper) inserida');
    }, 700);
  };

  const letterRows = symbolLayer ? SYMBOL_ROWS : LAYOUT_ROWS[activeLayout];
  const spaceLabel = settings.multilingualTyping
    ? `${primaryLang.name.split(' ')[0]} · ${LAYOUT_LABELS_SHORT[activeLayout]}`
    : primaryLang.name;

  const oneHandWidthClass =
    interactive && settings.oneHandedSide !== 'none'
      ? settings.oneHandedSide === 'left'
        ? 'w-[86%] mr-auto'
        : 'w-[86%] ml-auto'
      : 'w-full';

  const hasAnyActiveModule = Object.values(modules).some(Boolean);
  const toolbarVisible = settings.toolbarEnabled || (interactive && hasAnyActiveModule);
  const activeToolbarItems = [
    settings.toolbarIcons.clipboard && 'clipboard',
    settings.toolbarIcons.emojis && 'emojis',
    settings.toolbarIcons.undoRedo && 'undo',
    settings.toolbarIcons.undoRedo && 'redo',
    settings.toolbarIcons.textCursor && 'cursorLeft',
    settings.toolbarIcons.textCursor && 'cursorRight',
    settings.toolbarIcons.oneHanded && 'oneHanded',
    settings.toolbarIcons.settings && 'settings',
  ].filter(Boolean) as string[];

  return (
    <div
      className={`select-none transition-all duration-150 ${palette.tray} ${
        interactive ? 'px-1.5 pb-2 pt-1.5 sm:px-3' : 'rounded-2xl border p-2'
      }`}
    >
      <div className={oneHandWidthClass}>
        {/* Toolbar row + active module shortcuts/indicators */}
        {toolbarVisible && (
          <div
            className={`flex items-center justify-between gap-1 px-1 pb-1.5 ${
              interactive ? 'min-h-[34px]' : 'min-h-[24px]'
            } ${palette.toolbar}`}
          >
            <div className="no-scrollbar flex items-center gap-1 overflow-x-auto">
              {settings.toolbarEnabled && activeToolbarItems.includes('clipboard') && (
                <button
                  type="button"
                  disabled={!interactive}
                  onClick={() =>
                    setActiveSubPanel((p) => (p === 'clipboard' ? 'none' : 'clipboard'))
                  }
                  className={`flex shrink-0 items-center justify-center rounded-full transition-colors ${
                    interactive ? 'h-8 w-8 hover:bg-black/5 dark:hover:bg-white/10' : 'h-6 w-6'
                  } ${
                    activeSubPanel === 'clipboard'
                      ? 'bg-[#FF6EA0]/15 text-[#D93870] dark:text-[#FF8BB3]'
                      : ''
                  }`}
                  title="Área de Transferência"
                >
                  <Clipboard className={interactive ? 'h-4 w-4' : 'h-3 w-3'} />
                </button>
              )}
              {settings.toolbarEnabled && activeToolbarItems.includes('emojis') && (
                <button
                  type="button"
                  disabled={!interactive}
                  onClick={() =>
                    setActiveSubPanel((p) => (p === 'emoji' ? 'none' : 'emoji'))
                  }
                  className={`flex shrink-0 items-center justify-center rounded-full transition-colors ${
                    interactive ? 'h-8 w-8 hover:bg-black/5 dark:hover:bg-white/10' : 'h-6 w-6'
                  } ${
                    activeSubPanel === 'emoji'
                      ? 'bg-[#FF6EA0]/15 text-[#D93870] dark:text-[#FF8BB3]'
                      : ''
                  }`}
                  title="Emojis"
                >
                  <Smile className={interactive ? 'h-4 w-4' : 'h-3 w-3'} />
                </button>
              )}
              {settings.toolbarEnabled && activeToolbarItems.includes('undo') && (
                <button
                  type="button"
                  disabled={!interactive || !canUndo}
                  onClick={() => {
                    triggerFeedback();
                    onUndo?.();
                  }}
                  className={`flex shrink-0 items-center justify-center rounded-full transition-colors disabled:opacity-35 ${
                    interactive ? 'h-8 w-8 hover:bg-black/5 dark:hover:bg-white/10' : 'h-6 w-6'
                  }`}
                  title="Desfazer"
                >
                  <Undo2 className={interactive ? 'h-4 w-4' : 'h-3 w-3'} />
                </button>
              )}
              {settings.toolbarEnabled && activeToolbarItems.includes('redo') && (
                <button
                  type="button"
                  disabled={!interactive || !canRedo}
                  onClick={() => {
                    triggerFeedback();
                    onRedo?.();
                  }}
                  className={`flex shrink-0 items-center justify-center rounded-full transition-colors disabled:opacity-35 ${
                    interactive ? 'h-8 w-8 hover:bg-black/5 dark:hover:bg-white/10' : 'h-6 w-6'
                  }`}
                  title="Refazer"
                >
                  <Redo2 className={interactive ? 'h-4 w-4' : 'h-3 w-3'} />
                </button>
              )}
              {settings.toolbarEnabled && activeToolbarItems.includes('cursorLeft') && (
                <button
                  type="button"
                  disabled={!interactive}
                  onClick={() => {
                    triggerFeedback();
                    onMoveCursor?.(-1);
                  }}
                  className={`flex shrink-0 items-center justify-center rounded-full transition-colors ${
                    interactive ? 'h-8 w-8 hover:bg-black/5 dark:hover:bg-white/10' : 'h-6 w-6'
                  }`}
                  title="Mover cursor à esquerda"
                >
                  <ArrowLeft className={interactive ? 'h-4 w-4' : 'h-3 w-3'} />
                </button>
              )}
              {settings.toolbarEnabled && activeToolbarItems.includes('cursorRight') && (
                <button
                  type="button"
                  disabled={!interactive}
                  onClick={() => {
                    triggerFeedback();
                    onMoveCursor?.(1);
                  }}
                  className={`flex shrink-0 items-center justify-center rounded-full transition-colors ${
                    interactive ? 'h-8 w-8 hover:bg-black/5 dark:hover:bg-white/10' : 'h-6 w-6'
                  }`}
                  title="Mover cursor à direita"
                >
                  <ArrowRight className={interactive ? 'h-4 w-4' : 'h-3 w-3'} />
                </button>
              )}

              {/* Modular Extension Shortcuts */}
              {modules.offlineVoice && (
                <button
                  type="button"
                  disabled={!interactive}
                  onClick={() =>
                    setActiveSubPanel((p) => (p === 'voice' ? 'none' : 'voice'))
                  }
                  className={`flex shrink-0 items-center justify-center rounded-full transition-colors ${
                    interactive ? 'h-8 w-8 hover:bg-black/5 dark:hover:bg-white/10' : 'h-6 w-6'
                  } ${
                    activeSubPanel === 'voice'
                      ? 'bg-[#6366F1]/18 text-[#4F46E5] dark:text-[#A5B4FC]'
                      : ''
                  }`}
                  title="Voz Offline (Whisper)"
                >
                  <Mic className={interactive ? 'h-4 w-4' : 'h-3 w-3'} />
                </button>
              )}

              {modules.calculatorConverter && (
                <button
                  type="button"
                  disabled={!interactive}
                  onClick={() =>
                    setActiveSubPanel((p) =>
                      p === 'calculator' ? 'none' : 'calculator',
                    )
                  }
                  className={`flex shrink-0 items-center justify-center rounded-full transition-colors ${
                    interactive ? 'h-8 w-8 hover:bg-black/5 dark:hover:bg-white/10' : 'h-6 w-6'
                  } ${
                    activeSubPanel === 'calculator'
                      ? 'bg-[#0891B2]/18 text-[#0E7490] dark:text-[#67E8F9]'
                      : ''
                  }`}
                  title="Calculadora & Conversor"
                >
                  <Calculator className={interactive ? 'h-4 w-4' : 'h-3 w-3'} />
                </button>
              )}

              {modules.moduDockSync && (
                <button
                  type="button"
                  disabled={!interactive}
                  onClick={() =>
                    setActiveSubPanel((p) =>
                      p === 'modudock' ? 'none' : 'modudock',
                    )
                  }
                  className={`relative flex shrink-0 items-center justify-center rounded-full transition-colors ${
                    interactive ? 'h-8 w-8 hover:bg-black/5 dark:hover:bg-white/10' : 'h-6 w-6'
                  } ${
                    activeSubPanel === 'modudock'
                      ? 'bg-[#FF6EA0]/18 text-[#D93870] dark:text-[#FF8BB3]'
                      : ''
                  }`}
                  title="Ponte ModuDock (PC Sync)"
                >
                  <MonitorSmartphone className={interactive ? 'h-4 w-4' : 'h-3 w-3'} />
                  <span
                    className={`absolute rounded-full bg-[#26A269] ${
                      interactive ? 'right-1.5 top-1.5 h-1.5 w-1.5' : 'right-1 top-1 h-1 w-1'
                    }`}
                  />
                </button>
              )}
            </div>

            <div className="flex shrink-0 items-center gap-1">
              {interactive && diagonalHintFlash && (
                <span className="rounded-full bg-[#FF6EA0] px-2 py-0.5 font-mono text-[10.5px] font-bold text-white">
                  ↗ {diagonalHintFlash}
                </span>
              )}
              {interactive && modules.diagonalGestures && !diagonalHintFlash && (
                <span
                  className="inline-flex items-center gap-0.5 rounded-full bg-[#FF6EA0]/14 px-1.5 py-0.5 text-[10px] font-semibold text-[#D93870] dark:bg-[#FF6EA0]/20 dark:text-[#FF8BB3]"
                  title="Gestos Diagonais ativos"
                >
                  <MoveUpRight className="h-2.5 w-2.5" />
                  <span className="hidden sm:inline">Gestos</span>
                </span>
              )}
              {interactive && modules.devTerminalMode && (
                <span
                  className="inline-flex items-center gap-0.5 rounded-full bg-[#26A269]/14 px-1.5 py-0.5 text-[10px] font-semibold text-[#1D7A4F] dark:bg-[#57E389]/18 dark:text-[#8FF0A4]"
                  title="Modo Dev & Terminal ativo"
                >
                  <Terminal className="h-2.5 w-2.5" />
                  <span className="hidden sm:inline">Dev</span>
                </span>
              )}
              {interactive && modules.thumbKeyMode && (
                <span
                  className="inline-flex items-center gap-0.5 rounded-full bg-[#E66100]/14 px-1.5 py-0.5 text-[10px] font-semibold text-[#C45200] dark:bg-[#FFA348]/20 dark:text-[#FFBE78]"
                  title="Teclas Gigantes (Thumb-Key) ativo"
                >
                  <Grid2x2 className="h-2.5 w-2.5" />
                  <span className="hidden sm:inline">Thumb</span>
                </span>
              )}
              {incognitoActive && (
                <span className="inline-flex items-center gap-1 rounded-full bg-purple-500/15 px-2 py-0.5 text-[10.5px] font-semibold text-purple-600 dark:text-purple-300">
                  <EyeOff className="h-3 w-3" />
                  Incógnito
                </span>
              )}
              {settings.toolbarEnabled && activeToolbarItems.includes('oneHanded') && (
                <button
                  type="button"
                  disabled={!interactive}
                  onClick={() => {
                    triggerFeedback();
                    onToggleOneHanded?.();
                  }}
                  className={`flex items-center justify-center rounded-full transition-colors ${
                    interactive ? 'h-8 w-8 hover:bg-black/5 dark:hover:bg-white/10' : 'h-6 w-6'
                  }`}
                  title="Modo Uma Mão"
                >
                  {settings.oneHandedSide === 'none' ? (
                    <Minimize2 className={interactive ? 'h-3.5 w-3.5' : 'h-3 w-3'} />
                  ) : (
                    <Maximize2 className={interactive ? 'h-3.5 w-3.5' : 'h-3 w-3'} />
                  )}
                </button>
              )}
              {settings.toolbarEnabled && activeToolbarItems.includes('settings') && (
                <button
                  type="button"
                  disabled={!interactive}
                  onClick={() => {
                    if (onOpenSettingsShortcut) onOpenSettingsShortcut();
                    else onToast?.('Configurações rápidas do ModuBoard');
                  }}
                  className={`flex items-center justify-center rounded-full transition-colors ${
                    interactive ? 'h-8 w-8 hover:bg-black/5 dark:hover:bg-white/10' : 'h-6 w-6'
                  }`}
                  title="Configurações"
                >
                  <Settings className={interactive ? 'h-4 w-4' : 'h-3 w-3'} />
                </button>
              )}
            </div>
          </div>
        )}

        {/* Suggestion strip */}
        {settings.showSuggestionStrip && interactive && activeSubPanel === 'none' && (
          <div className="mb-1.5 flex h-8 items-center divide-x divide-black/10 rounded-xl bg-black/[0.04] px-1 dark:divide-white/10 dark:bg-white/[0.05]">
            {incognitoActive ? (
              <div className="flex w-full items-center justify-center gap-1.5 text-[11.5px] font-medium opacity-75">
                <EyeOff className="h-3.5 w-3.5" />
                Modo incógnito ativo — sugestões e aprendizado pausados
              </div>
            ) : (
              suggestions.map((word, idx) => (
                <button
                  key={`${word}-${idx}`}
                  type="button"
                  onClick={() => {
                    triggerFeedback();
                    if (currentWord) onReplaceCurrentWord?.(word, true);
                    else onInsertText?.(`${word} `);
                  }}
                  className={`flex-1 truncate px-2 text-center text-[12.5px] transition-colors hover:text-[#D93870] dark:hover:text-[#FF8BB3] ${
                    idx === 0 && settings.autoCorrection && currentWord
                      ? 'font-bold text-[#D93870] dark:text-[#FF8BB3]'
                      : 'font-medium'
                  }`}
                >
                  {word}
                </button>
              ))
            )}
          </div>
        )}

        {/* Sub-panels: Emoji, Clipboard, Whisper Offline Voice, Calculator, ModuDock PC Sync */}
        {interactive && activeSubPanel === 'emoji' ? (
          <div className="space-y-2 py-1">
            <div className="grid grid-cols-8 gap-1.5 px-1">
              {EMOJI_GRID.map((emoji) => (
                <button
                  key={emoji}
                  type="button"
                  onClick={() => {
                    triggerFeedback();
                    onInsertText?.(emoji);
                  }}
                  className={`flex h-10 items-center justify-center rounded-xl text-xl transition-transform active:scale-90 ${palette.key} ${palette.border}`}
                >
                  {emoji}
                </button>
              ))}
            </div>
            <div className="flex items-center justify-between gap-2 px-1 pt-1">
              <button
                type="button"
                onClick={() => setActiveSubPanel('none')}
                className={`h-9 rounded-xl px-4 text-[12px] font-semibold ${palette.special} ${palette.border}`}
              >
                ABC
              </button>
              <button
                type="button"
                onClick={() => {
                  triggerFeedback();
                  onBackspace?.();
                }}
                className={`flex h-9 items-center justify-center rounded-xl px-4 ${palette.special} ${palette.border}`}
                aria-label="Apagar"
              >
                <Delete className="h-4 w-4" />
              </button>
            </div>
          </div>
        ) : interactive && activeSubPanel === 'clipboard' ? (
          <div className="space-y-1.5 px-1 py-1">
            <div className="flex items-center justify-between pb-1 text-[11.5px] font-semibold opacity-75">
              <span>Área de Transferência Recente</span>
              <button
                type="button"
                onClick={() => setActiveSubPanel('none')}
                className="text-[#D93870] dark:text-[#FF8BB3]"
              >
                Voltar ao teclado
              </button>
            </div>
            {CLIPBOARD_ITEMS.map((clip) => (
              <button
                key={clip}
                type="button"
                onClick={() => {
                  triggerFeedback();
                  onInsertText?.(clip);
                  setActiveSubPanel('none');
                }}
                className={`flex w-full items-center justify-between rounded-xl px-3 py-2.5 text-left text-[12.5px] font-medium ${palette.key} ${palette.border}`}
              >
                <span className="truncate">{clip}</span>
                <span className="ml-2 shrink-0 text-[11px] font-semibold text-[#D93870] dark:text-[#FF8BB3]">
                  Colar
                </span>
              </button>
            ))}
          </div>
        ) : interactive && activeSubPanel === 'voice' ? (
          <div className="space-y-2.5 px-1 py-1.5">
            <div className="flex items-center justify-between text-[11.5px] font-semibold">
              <span className="inline-flex items-center gap-1.5 text-[#4F46E5] dark:text-[#A5B4FC]">
                <Mic className="h-3.5 w-3.5" />
                Whisper Offline · Modelo Local PT-BR
              </span>
              <button
                type="button"
                onClick={() => setActiveSubPanel('none')}
                className="text-[#D93870] dark:text-[#FF8BB3]"
              >
                Teclado
              </button>
            </div>

            <div className="flex flex-col items-center justify-center rounded-2xl border border-[#6366F1]/25 bg-[#6366F1]/8 px-4 py-3 text-center">
              <button
                type="button"
                onClick={() => handleSimulatedVoiceDictation()}
                className={`flex h-12 w-12 items-center justify-center rounded-full bg-[#6366F1] text-white transition-transform active:scale-95 ${
                  isListeningVoice ? 'animate-pulse ring-4 ring-[#6366F1]/30' : ''
                }`}
                aria-label="Iniciar ditado offline"
              >
                <Mic className="h-5 w-5" />
              </button>
              <span className="mt-2 text-[12px] font-medium opacity-85">
                {isListeningVoice
                  ? 'Transcrevendo áudio localmente...'
                  : 'Toque para ditar ou escolha uma frase de teste'}
              </span>
            </div>

            <div className="flex flex-col gap-1.5">
              {WHISPER_PHRASES.slice(0, 2).map((phrase) => (
                <button
                  key={phrase}
                  type="button"
                  onClick={() => handleSimulatedVoiceDictation(phrase)}
                  className={`flex items-center justify-between rounded-xl px-3 py-2 text-left text-[12px] ${palette.key} ${palette.border}`}
                >
                  <span className="truncate">{phrase}</span>
                  <span className="ml-2 shrink-0 text-[11px] font-semibold text-[#4F46E5] dark:text-[#A5B4FC]">
                    Inserir
                  </span>
                </button>
              ))}
            </div>
          </div>
        ) : interactive && activeSubPanel === 'calculator' ? (
          <div className="space-y-2 px-1 py-1.5">
            <div className="flex items-center justify-between text-[11.5px] font-semibold">
              <span className="inline-flex items-center gap-1.5 text-[#0E7490] dark:text-[#67E8F9]">
                <Calculator className="h-3.5 w-3.5" />
                Calculadora & Conversor Rápido
              </span>
              <button
                type="button"
                onClick={() => setActiveSubPanel('none')}
                className="text-[#D93870] dark:text-[#FF8BB3]"
              >
                Teclado
              </button>
            </div>

            <div className="flex items-center gap-2">
              <input
                type="text"
                value={calcInput}
                onChange={(e) => setCalcInput(e.target.value)}
                placeholder="Ex: 24 * 15 ou 100 km em mi"
                className={`h-10 min-w-0 flex-1 rounded-xl px-3 font-mono text-[13px] focus:outline-none ${palette.key} ${palette.border}`}
              />
              <button
                type="button"
                disabled={!calcResult}
                onClick={() => {
                  if (!calcResult) return;
                  triggerFeedback();
                  onInsertText?.(calcResult);
                  setActiveSubPanel('none');
                }}
                className="inline-flex h-10 shrink-0 items-center gap-1.5 rounded-xl bg-[#0891B2] px-3.5 text-[12px] font-semibold text-white disabled:opacity-40"
              >
                <span>{calcResult ? `= ${calcResult}` : 'Inválido'}</span>
              </button>
            </div>

            <div className="no-scrollbar flex items-center gap-1.5 overflow-x-auto pb-0.5">
              {CALC_PRESETS.map((preset) => (
                <button
                  key={preset}
                  type="button"
                  onClick={() => setCalcInput(preset)}
                  className={`shrink-0 rounded-full px-2.5 py-1 font-mono text-[11px] font-medium ${palette.special} ${palette.border}`}
                >
                  {preset}
                </button>
              ))}
            </div>
          </div>
        ) : interactive && activeSubPanel === 'modudock' ? (
          <div className="space-y-1.5 px-1 py-1">
            <div className="flex items-center justify-between pb-1 text-[11.5px] font-semibold">
              <span className="inline-flex items-center gap-1.5 text-[#D93870] dark:text-[#FF8BB3]">
                <span className="h-2 w-2 rounded-full bg-[#26A269]" />
                Ponte ModuDock · PC Sincronizado
              </span>
              <div className="flex items-center gap-3">
                <button
                  type="button"
                  onClick={() => {
                    const id = `pc-${Date.now()}`;
                    setPcClips((prev) => [
                      {
                        id,
                        device: 'Fedora Workstation',
                        text: `modudock --sync #${prev.length + 1}`,
                      },
                      ...prev.slice(0, 3),
                    ]);
                    onToast?.('Novo texto recebido do PC via Ponte ModuDock');
                  }}
                  className="text-[11px] font-semibold opacity-80 hover:opacity-100"
                >
                  + Simular envio PC
                </button>
                <button
                  type="button"
                  onClick={() => setActiveSubPanel('none')}
                  className="text-[#D93870] dark:text-[#FF8BB3]"
                >
                  Teclado
                </button>
              </div>
            </div>
            {pcClips.map((clip) => (
              <button
                key={clip.id}
                type="button"
                onClick={() => {
                  triggerFeedback();
                  onInsertText?.(clip.text);
                  setActiveSubPanel('none');
                }}
                className={`flex w-full items-center justify-between rounded-xl px-3 py-2 text-left ${palette.key} ${palette.border}`}
              >
                <div className="min-w-0 flex-1">
                  <div className="truncate font-mono text-[12px] font-medium">
                    {clip.text}
                  </div>
                  <div className="text-[10.5px] opacity-65">{clip.device}</div>
                </div>
                <span className="ml-2 shrink-0 text-[11px] font-semibold text-[#D93870] dark:text-[#FF8BB3]">
                  Colar
                </span>
              </button>
            ))}
          </div>
        ) : (
          /* Main Keyboard Keys */
          <div
            ref={glideContainerRef}
            onPointerDown={() => {
              if (
                interactive &&
                settings.glideTyping &&
                !symbolLayer &&
                !modules.thumbKeyMode
              ) {
                setIsGliding(true);
                glideWordKeysRef.current = [];
              }
            }}
            onPointerMove={handleGlidePointerMove}
            onPointerUp={finishGlide}
            onPointerCancel={finishGlide}
            className="relative flex flex-col gap-1.5"
          >
            {/* Glide SVG Trail */}
            {interactive && glidePoints.length > 1 && (
              <svg
                className="pointer-events-none absolute inset-0 z-20 h-full w-full"
                aria-hidden="true"
              >
                <polyline
                  fill="none"
                  stroke="#FF6EA0"
                  strokeWidth="4"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  strokeOpacity="0.6"
                  points={glidePoints.map((p) => `${p.x},${p.y}`).join(' ')}
                />
              </svg>
            )}

            {/* Long-press accent popup */}
            {interactive && longPressChoices && (
              <div className="fixed inset-x-0 bottom-44 z-50 flex justify-center px-4">
                <div
                  className={`flex items-center gap-1 rounded-2xl border p-1.5 shadow-xl ${palette.popup}`}
                >
                  {longPressChoices.options.map((opt) => (
                    <button
                      key={opt}
                      type="button"
                      onClick={() => {
                        triggerFeedback();
                        onInsertText?.(opt);
                        if (shiftMode === 'once') setShiftMode('off');
                        setLongPressChoices(null);
                      }}
                      className="flex h-10 w-10 items-center justify-center rounded-xl text-[16px] font-semibold hover:bg-[#FF6EA0] hover:text-white"
                    >
                      {opt}
                    </button>
                  ))}
                  <button
                    type="button"
                    onClick={() => setLongPressChoices(null)}
                    className="ml-1 rounded-xl px-2.5 py-2 text-[11px] font-medium opacity-70 hover:opacity-100"
                  >
                    ✕
                  </button>
                </div>
              </div>
            )}

            {/* Module: Modo Dev & Terminal extra row */}
            {modules.devTerminalMode && (
              <div className="no-scrollbar flex items-center gap-1 overflow-x-auto">
                {DEV_TERMINAL_KEYS.map((dk) => {
                  const isActiveModifier =
                    (dk.action === 'ctrl' && devCtrlActive) ||
                    (dk.action === 'alt' && devAltActive);
                  return (
                    <button
                      key={dk.label}
                      type="button"
                      disabled={!interactive}
                      onClick={() => {
                        triggerFeedback();
                        if (dk.action === 'esc') {
                          setDevCtrlActive(false);
                          setDevAltActive(false);
                          setActiveSubPanel('none');
                          onToast?.('Esc enviado');
                        } else if (dk.action === 'tab') {
                          onInsertText?.('  ');
                        } else if (dk.action === 'ctrl') {
                          setDevCtrlActive((v) => !v);
                        } else if (dk.action === 'alt') {
                          setDevAltActive((v) => !v);
                        } else if (dk.action === 'left') {
                          onMoveCursor?.(-1);
                        } else if (dk.action === 'right') {
                          onMoveCursor?.(1);
                        } else if (dk.insert) {
                          onInsertText?.(dk.insert);
                        }
                      }}
                      style={{
                        height: `${Math.max(20, Math.round(keyHeightPx * 0.78))}px`,
                      }}
                      className={`flex min-w-[28px] flex-1 items-center justify-center rounded-lg px-1.5 font-mono font-semibold transition-colors active:scale-95 ${
                        interactive ? 'text-[11px]' : 'text-[8px]'
                      } ${
                        isActiveModifier
                          ? 'bg-[#FF6EA0] text-white'
                          : `${palette.special} ${palette.border}`
                      }`}
                    >
                      {dk.label}
                    </button>
                  );
                })}
              </div>
            )}

            {/* Module: Modo Uma Mão / Teclas Gigantes (Thumb-Key style) */}
            {modules.thumbKeyMode && !symbolLayer ? (
              <div className="flex flex-col gap-1.5">
                <div className="grid grid-cols-3 gap-1.5">
                  {THUMB_KEY_TILES.map((tile) => {
                    const cLabel =
                      shiftMode !== 'off' ? tile.center.toUpperCase() : tile.center;
                    const tlLabel =
                      shiftMode !== 'off' ? tile.topLeft.toUpperCase() : tile.topLeft;
                    const trLabel =
                      shiftMode !== 'off' ? tile.topRight.toUpperCase() : tile.topRight;
                    const cornerNum = modules.diagonalGestures
                      ? DIAGONAL_CORNER_MAP[tile.center]
                      : undefined;

                    return (
                      <div
                        key={tile.center}
                        style={{
                          height: interactive
                            ? `${Math.round(52 * heightScale)}px`
                            : `${Math.round(30 * heightScale)}px`,
                        }}
                        className={`relative flex items-center justify-center rounded-xl transition-transform ${palette.key} ${palette.border}`}
                      >
                        {/* Main center tap */}
                        <button
                          type="button"
                          disabled={!interactive}
                          onClick={() => commitCharacter(tile.center)}
                          className={`flex h-full w-full items-center justify-center rounded-xl font-semibold active:scale-95 ${
                            interactive ? 'text-[19px]' : 'text-[11px]'
                          }`}
                        >
                          {cLabel}
                        </button>

                        {/* Top-left corner sub-key */}
                        <button
                          type="button"
                          disabled={!interactive}
                          onClick={(e) => {
                            e.stopPropagation();
                            commitCharacter(tile.topLeft);
                          }}
                          className={`absolute left-1 top-0.5 rounded px-1 font-medium opacity-70 hover:bg-[#FF6EA0]/15 hover:opacity-100 ${
                            interactive ? 'text-[11px]' : 'text-[7.5px]'
                          }`}
                        >
                          {tlLabel}
                        </button>

                        {/* Top-right corner sub-key */}
                        <button
                          type="button"
                          disabled={!interactive}
                          onClick={(e) => {
                            e.stopPropagation();
                            commitCharacter(tile.topRight);
                          }}
                          className={`absolute right-1 top-0.5 rounded px-1 font-medium opacity-70 hover:bg-[#FF6EA0]/15 hover:opacity-100 ${
                            interactive ? 'text-[11px]' : 'text-[7.5px]'
                          }`}
                        >
                          {trLabel}
                        </button>

                        {/* Optional diagonal number/symbol badge */}
                        {cornerNum && (
                          <button
                            type="button"
                            disabled={!interactive}
                            onClick={(e) => {
                              e.stopPropagation();
                              commitCharacter(cornerNum, true);
                            }}
                            className={`absolute bottom-0.5 right-1 rounded px-1 font-mono opacity-55 hover:opacity-100 ${
                              interactive ? 'text-[9.5px]' : 'text-[6.5px]'
                            }`}
                          >
                            {cornerNum}
                          </button>
                        )}
                      </div>
                    );
                  })}
                </div>

                {/* Thumb-Key shift + backspace strip */}
                <div className="grid grid-cols-3 gap-1.5">
                  <button
                    type="button"
                    disabled={!interactive}
                    onClick={() => {
                      triggerFeedback();
                      setShiftMode((m) =>
                        m === 'off' ? 'once' : m === 'once' ? 'caps' : 'off',
                      );
                    }}
                    style={{ height: `${Math.round(keyHeightPx * 0.9)}px` }}
                    className={`flex items-center justify-center gap-1.5 rounded-xl font-semibold ${
                      interactive ? 'text-[12px]' : 'text-[8.5px]'
                    } ${
                      shiftMode !== 'off'
                        ? 'bg-[#FF6EA0] text-white'
                        : `${palette.special} ${palette.border}`
                    }`}
                  >
                    <ArrowUp className={interactive ? 'h-4 w-4' : 'h-3 w-3'} />
                    <span>Shift</span>
                  </button>
                  <button
                    type="button"
                    disabled={!interactive}
                    onClick={() => {
                      triggerFeedback();
                      onInsertText?.(',');
                    }}
                    style={{ height: `${Math.round(keyHeightPx * 0.9)}px` }}
                    className={`flex items-center justify-center rounded-xl font-semibold ${
                      interactive ? 'text-[15px]' : 'text-[9px]'
                    } ${palette.special} ${palette.border}`}
                  >
                    ,
                  </button>
                  <button
                    type="button"
                    disabled={!interactive}
                    onClick={() => {
                      triggerFeedback();
                      onBackspace?.();
                    }}
                    style={{ height: `${Math.round(keyHeightPx * 0.9)}px` }}
                    className={`flex items-center justify-center rounded-xl transition-transform active:scale-95 ${palette.special} ${palette.border}`}
                    aria-label="Apagar"
                  >
                    <Delete className={interactive ? 'h-4 w-4' : 'h-3 w-3'} />
                  </button>
                </div>
              </div>
            ) : (
              <>
                {/* Dedicated Number Row */}
                {settings.numberRowEnabled && !symbolLayer && (
                  <div className="grid grid-cols-10 gap-1">
                    {['1', '2', '3', '4', '5', '6', '7', '8', '9', '0'].map((num) => (
                      <button
                        key={num}
                        type="button"
                        disabled={!interactive}
                        onClick={() => commitCharacter(num)}
                        style={{
                          height: `${Math.max(20, Math.round(keyHeightPx * 0.84))}px`,
                        }}
                        className={`flex items-center justify-center rounded-lg font-mono font-medium transition-transform active:scale-95 ${
                          interactive ? 'text-[13px]' : 'text-[9.5px]'
                        } ${palette.key} ${palette.border}`}
                      >
                        {num}
                      </button>
                    ))}
                  </div>
                )}

                {/* Row 1 */}
                <div className="flex justify-center gap-1">
                  {letterRows[0].map((k) => {
                    const label = !symbolLayer && shiftMode !== 'off' ? k.toUpperCase() : k;
                    const corner =
                      modules.diagonalGestures && !symbolLayer
                        ? DIAGONAL_CORNER_MAP[k.toLowerCase()]
                        : undefined;
                    const isPressed = pressedKey === k;
                    return (
                      <button
                        key={k}
                        type="button"
                        disabled={!interactive}
                        data-glide-key={k}
                        onPointerDown={(e) => handleKeyPointerDown(k, e)}
                        onPointerUp={(e) => handleKeyPointerUp(k, e)}
                        onPointerLeave={() => {
                          if (longPressTimerRef.current) {
                            window.clearTimeout(longPressTimerRef.current);
                          }
                          setPressedKey(null);
                        }}
                        style={{ height: `${keyHeightPx}px` }}
                        className={`relative flex flex-1 items-center justify-center rounded-lg font-medium transition-transform active:scale-95 ${
                          interactive ? 'text-[16px]' : 'text-[10.5px]'
                        } ${palette.key} ${palette.border}`}
                      >
                        {label}
                        {corner && (
                          <span
                            className={`pointer-events-none absolute right-0.5 top-0.5 font-mono leading-none opacity-55 ${
                              interactive ? 'text-[8.5px]' : 'text-[6px]'
                            }`}
                          >
                            {corner}
                          </span>
                        )}
                        {interactive && settings.keyPressPopup && isPressed && (
                          <span
                            className={`pointer-events-none absolute -top-11 left-1/2 z-30 flex h-10 w-10 -translate-x-1/2 items-center justify-center rounded-xl border text-[18px] font-bold shadow-md ${palette.popup}`}
                          >
                            {label}
                          </span>
                        )}
                      </button>
                    );
                  })}
                </div>

                {/* Row 2 */}
                <div className="flex justify-center gap-1 px-2.5">
                  {letterRows[1].map((k) => {
                    const label = !symbolLayer && shiftMode !== 'off' ? k.toUpperCase() : k;
                    const corner =
                      modules.diagonalGestures && !symbolLayer
                        ? DIAGONAL_CORNER_MAP[k.toLowerCase()]
                        : undefined;
                    const isPressed = pressedKey === k;
                    return (
                      <button
                        key={k}
                        type="button"
                        disabled={!interactive}
                        data-glide-key={k}
                        onPointerDown={(e) => handleKeyPointerDown(k, e)}
                        onPointerUp={(e) => handleKeyPointerUp(k, e)}
                        onPointerLeave={() => {
                          if (longPressTimerRef.current) {
                            window.clearTimeout(longPressTimerRef.current);
                          }
                          setPressedKey(null);
                        }}
                        style={{ height: `${keyHeightPx}px` }}
                        className={`relative flex flex-1 items-center justify-center rounded-lg font-medium transition-transform active:scale-95 ${
                          interactive ? 'text-[16px]' : 'text-[10.5px]'
                        } ${palette.key} ${palette.border}`}
                      >
                        {label}
                        {corner && (
                          <span
                            className={`pointer-events-none absolute right-0.5 top-0.5 font-mono leading-none opacity-55 ${
                              interactive ? 'text-[8.5px]' : 'text-[6px]'
                            }`}
                          >
                            {corner}
                          </span>
                        )}
                        {interactive && settings.keyPressPopup && isPressed && (
                          <span
                            className={`pointer-events-none absolute -top-11 left-1/2 z-30 flex h-10 w-10 -translate-x-1/2 items-center justify-center rounded-xl border text-[18px] font-bold shadow-md ${palette.popup}`}
                          >
                            {label}
                          </span>
                        )}
                      </button>
                    );
                  })}
                </div>

                {/* Row 3 with Shift & Backspace */}
                <div className="flex items-center gap-1">
                  <button
                    type="button"
                    disabled={!interactive}
                    onClick={() => {
                      triggerFeedback();
                      if (symbolLayer) {
                        setSymbolLayer(false);
                      } else {
                        setShiftMode((m) =>
                          m === 'off' ? 'once' : m === 'once' ? 'caps' : 'off',
                        );
                      }
                    }}
                    style={{ height: `${keyHeightPx}px` }}
                    className={`flex min-w-[38px] items-center justify-center rounded-lg px-2.5 font-semibold transition-colors ${
                      interactive ? 'text-[13px]' : 'min-w-[24px] text-[9px]'
                    } ${
                      !symbolLayer && shiftMode !== 'off'
                        ? 'bg-[#FF6EA0] text-white'
                        : `${palette.special} ${palette.border}`
                    }`}
                    aria-label="Shift"
                  >
                    {symbolLayer ? (
                      'ABC'
                    ) : (
                      <ArrowUp
                        className={`${interactive ? 'h-4 w-4' : 'h-3 w-3'} ${
                          shiftMode === 'caps' ? 'stroke-[2.8]' : ''
                        }`}
                      />
                    )}
                  </button>

                  {letterRows[2].map((k) => {
                    const label = !symbolLayer && shiftMode !== 'off' ? k.toUpperCase() : k;
                    const corner =
                      modules.diagonalGestures && !symbolLayer
                        ? DIAGONAL_CORNER_MAP[k.toLowerCase()]
                        : undefined;
                    const isPressed = pressedKey === k;
                    return (
                      <button
                        key={k}
                        type="button"
                        disabled={!interactive}
                        data-glide-key={k}
                        onPointerDown={(e) => handleKeyPointerDown(k, e)}
                        onPointerUp={(e) => handleKeyPointerUp(k, e)}
                        onPointerLeave={() => {
                          if (longPressTimerRef.current) {
                            window.clearTimeout(longPressTimerRef.current);
                          }
                          setPressedKey(null);
                        }}
                        style={{ height: `${keyHeightPx}px` }}
                        className={`relative flex flex-1 items-center justify-center rounded-lg font-medium transition-transform active:scale-95 ${
                          interactive ? 'text-[16px]' : 'text-[10.5px]'
                        } ${palette.key} ${palette.border}`}
                      >
                        {label}
                        {corner && (
                          <span
                            className={`pointer-events-none absolute right-0.5 top-0.5 font-mono leading-none opacity-55 ${
                              interactive ? 'text-[8.5px]' : 'text-[6px]'
                            }`}
                          >
                            {corner}
                          </span>
                        )}
                        {interactive && settings.keyPressPopup && isPressed && (
                          <span
                            className={`pointer-events-none absolute -top-11 left-1/2 z-30 flex h-10 w-10 -translate-x-1/2 items-center justify-center rounded-xl border text-[18px] font-bold shadow-md ${palette.popup}`}
                          >
                            {label}
                          </span>
                        )}
                      </button>
                    );
                  })}

                  <button
                    type="button"
                    disabled={!interactive}
                    onClick={() => {
                      triggerFeedback();
                      onBackspace?.();
                    }}
                    style={{ height: `${keyHeightPx}px` }}
                    className={`flex min-w-[38px] items-center justify-center rounded-lg px-2.5 transition-transform active:scale-95 ${
                      interactive ? '' : 'min-w-[24px]'
                    } ${palette.special} ${palette.border}`}
                    aria-label="Apagar"
                  >
                    <Delete className={interactive ? 'h-4 w-4' : 'h-3 w-3'} />
                  </button>
                </div>
              </>
            )}

            {/* Bottom Row (?123, Emoji, Language, Spacebar, Period, Enter) */}
            <div className="flex items-center gap-1">
              <button
                type="button"
                disabled={!interactive}
                onClick={() => {
                  triggerFeedback();
                  setSymbolLayer((s) => !s);
                }}
                style={{ height: `${keyHeightPx}px` }}
                className={`flex items-center justify-center rounded-lg px-2.5 font-semibold ${
                  interactive ? 'min-w-[46px] text-[12px]' : 'min-w-[28px] text-[8.5px]'
                } ${palette.special} ${palette.border}`}
              >
                {symbolLayer ? 'ABC' : '?123'}
              </button>

              {settings.dedicatedEmojiKey && (
                <button
                  type="button"
                  disabled={!interactive}
                  onClick={() => {
                    triggerFeedback();
                    setActiveSubPanel('emoji');
                  }}
                  style={{ height: `${keyHeightPx}px` }}
                  className={`flex items-center justify-center rounded-lg px-2 ${
                    interactive ? 'min-w-[36px]' : 'min-w-[22px]'
                  } ${palette.special} ${palette.border}`}
                  aria-label="Emojis"
                >
                  <Smile className={interactive ? 'h-4 w-4' : 'h-3 w-3'} />
                </button>
              )}

              {settings.languageSwitchKey && (
                <button
                  type="button"
                  disabled={!interactive}
                  onClick={() => {
                    triggerFeedback();
                    onCycleLanguage?.();
                  }}
                  style={{ height: `${keyHeightPx}px` }}
                  className={`flex items-center justify-center rounded-lg px-2 ${
                    interactive ? 'min-w-[36px]' : 'min-w-[22px]'
                  } ${palette.special} ${palette.border}`}
                  aria-label="Trocar idioma"
                >
                  <Globe className={interactive ? 'h-4 w-4' : 'h-3 w-3'} />
                </button>
              )}

              {/* Spacebar with optional swipe-to-move-cursor */}
              <button
                type="button"
                disabled={!interactive}
                onPointerDown={(e) => {
                  if (!interactive) return;
                  spaceSwipeStartXRef.current = e.clientX;
                  spaceSwipeMovedRef.current = false;
                }}
                onPointerMove={(e) => {
                  if (
                    !interactive ||
                    !settings.spacebarCursorSwipe ||
                    spaceSwipeStartXRef.current === null
                  ) {
                    return;
                  }
                  const delta = e.clientX - spaceSwipeStartXRef.current;
                  if (Math.abs(delta) >= 18) {
                    spaceSwipeMovedRef.current = true;
                    spaceSwipeStartXRef.current = e.clientX;
                    onMoveCursor?.(delta > 0 ? 1 : -1);
                  }
                }}
                onPointerUp={() => {
                  const wasSwiping = spaceSwipeMovedRef.current;
                  spaceSwipeStartXRef.current = null;
                  spaceSwipeMovedRef.current = false;
                  if (!wasSwiping) {
                    handleSpacePress();
                  }
                }}
                style={{ height: `${keyHeightPx}px` }}
                className={`flex flex-1 items-center justify-center truncate rounded-lg px-2 font-medium ${
                  interactive ? 'text-[11.5px]' : 'text-[8.5px]'
                } ${palette.key} ${palette.border}`}
              >
                <span className="truncate opacity-80">{spaceLabel}</span>
              </button>

              <button
                type="button"
                disabled={!interactive}
                onClick={() => commitCharacter('.')}
                style={{ height: `${keyHeightPx}px` }}
                className={`flex items-center justify-center rounded-lg px-2.5 font-semibold ${
                  interactive ? 'min-w-[34px] text-[15px]' : 'min-w-[20px] text-[10px]'
                } ${palette.special} ${palette.border}`}
              >
                .
              </button>

              <button
                type="button"
                disabled={!interactive}
                onClick={() => {
                  triggerFeedback();
                  if (onEnter) onEnter();
                  else onInsertText?.('\n');
                }}
                style={{ height: `${keyHeightPx}px` }}
                className={`flex items-center justify-center rounded-lg px-3 font-semibold transition-transform active:scale-95 ${
                  interactive ? 'min-w-[54px] text-[12px]' : 'min-w-[32px] text-[8.5px]'
                } ${palette.enter}`}
                aria-label="Enter"
              >
                {settings.showActionIconsOnEnter ? (
                  <Send className={interactive ? 'h-4 w-4' : 'h-3 w-3'} />
                ) : (
                  'Enter'
                )}
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}

const LAYOUT_LABELS_SHORT: Record<KeyboardLayoutId, string> = {
  qwerty: 'QWERTY',
  colemak: 'Colemak',
  dvorak: 'Dvorak',
};

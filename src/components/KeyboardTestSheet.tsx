import React, { useEffect, useRef, useState } from 'react';
import { EyeOff, RotateCcw, X } from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import { CategoryId, LAYOUT_LABELS, ModuBoardSettings } from '../types/keyboard';
import { KeyboardPreview } from './KeyboardPreview';

interface KeyboardTestSheetProps {
  open: boolean;
  settings: ModuBoardSettings;
  isAppDark: boolean;
  onClose: () => void;
  onCycleLanguage: () => void;
  onToggleOneHanded: () => void;
  onOpenAppearance: (category: CategoryId) => void;
  onLearnWord: (word: string) => void;
  onToast: (msg: string) => void;
}

export function KeyboardTestSheet({
  open,
  settings,
  isAppDark,
  onClose,
  onCycleLanguage,
  onToggleOneHanded,
  onOpenAppearance,
  onLearnWord,
  onToast,
}: KeyboardTestSheetProps) {
  const [text, setText] = useState('Olá! Testando o ModuBoard ');
  const [cursorPos, setCursorPos] = useState(26);
  const [history, setHistory] = useState<string[]>([]);
  const [redoStack, setRedoStack] = useState<string[]>([]);
  const [isPasswordMode, setIsPasswordMode] = useState(false);

  const inputRef = useRef<HTMLTextAreaElement | null>(null);

  useEffect(() => {
    if (open) {
      const timer = window.setTimeout(() => {
        inputRef.current?.focus();
      }, 160);
      return () => window.clearTimeout(timer);
    }
  }, [open]);

  const pushText = (next: string, nextCursor: number) => {
    setHistory((prev) => [...prev.slice(-25), text]);
    setRedoStack([]);
    setText(next);
    setCursorPos(nextCursor);
  };

  const handleInsertText = (chunk: string) => {
    const before = text.slice(0, cursorPos);
    const after = text.slice(cursorPos);
    const next = `${before}${chunk}${after}`;
    pushText(next, cursorPos + chunk.length);

    if (chunk === ' ' || chunk === '. ') {
      const wordMatch = before.match(/([A-Za-zÀ-ÿ0-9]{3,})$/);
      if (wordMatch && !(isPasswordMode && settings.autoIncognitoPassword)) {
        onLearnWord(wordMatch[1]);
      }
    }
  };

  const handleBackspace = () => {
    if (cursorPos === 0) return;
    const before = text.slice(0, cursorPos - 1);
    const after = text.slice(cursorPos);
    pushText(`${before}${after}`, cursorPos - 1);
  };

  const handleReplaceCurrentWord = (replacement: string, addSpace = true) => {
    const before = text.slice(0, cursorPos);
    const after = text.slice(cursorPos);
    const replaced = before.replace(/([A-Za-zÀ-ÿ0-9]+)$/, replacement);
    const suffix = addSpace ? ' ' : '';
    const next = `${replaced}${suffix}${after}`;
    pushText(next, replaced.length + suffix.length);
  };

  const handleMoveCursor = (delta: number) => {
    setCursorPos((pos) => Math.max(0, Math.min(text.length, pos + delta)));
  };

  const handleUndo = () => {
    if (history.length === 0) return;
    const prev = history[history.length - 1];
    setRedoStack((r) => [...r, text]);
    setHistory((h) => h.slice(0, -1));
    setText(prev);
    setCursorPos(prev.length);
  };

  const handleRedo = () => {
    if (redoStack.length === 0) return;
    const next = redoStack[redoStack.length - 1];
    setHistory((h) => [...h, text]);
    setRedoStack((r) => r.slice(0, -1));
    setText(next);
    setCursorPos(next.length);
  };

  const activeLang = settings.languages[settings.primaryLanguage];

  return (
    <AnimatePresence>
      {open && (
        <div className="fixed inset-0 z-50 flex flex-col justify-end">
          {/* Backdrop */}
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.18 }}
            onClick={onClose}
            className="fixed inset-0 bg-black/45 backdrop-blur-[2px]"
          />

          {/* Bottom Sheet */}
          <motion.div
            initial={{ y: '100%' }}
            animate={{ y: 0 }}
            exit={{ y: '100%' }}
            transition={{ duration: 0.24, ease: [0.16, 1, 0.3, 1] }}
            role="dialog"
            aria-modal="true"
            aria-label="Testar Teclado ModuBoard"
            className="relative z-10 mx-auto flex w-full max-w-2xl flex-col overflow-hidden rounded-t-3xl border-t border-[#E2E8F0] bg-[#FAFAFA] pb-[env(safe-area-inset-bottom)] shadow-2xl dark:border-[#3A3A3A] dark:bg-[#262626]"
          >
            {/* Drag Handle */}
            <div className="flex justify-center pt-3 pb-1">
              <div className="h-[5px] w-10 rounded-full bg-[#CBD5E1] dark:bg-[#4B4B4B]" />
            </div>

            {/* Sheet Header */}
            <div className="flex items-center justify-between gap-3 px-5 pt-2 pb-3">
              <div className="min-w-0">
                <h2 className="text-[16px] font-bold text-[#1E1E1E] dark:text-[#F3F4F6]">
                  Testar Teclado
                </h2>
                <p className="truncate text-[12px] text-[#64748B] dark:text-[#9CA3AF]">
                  {activeLang.name} · {LAYOUT_LABELS[activeLang.layout]} · Altura{' '}
                  {settings.keyboardHeightPercent}%
                </p>
              </div>

              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => setIsPasswordMode((p) => !p)}
                  className={`flex h-9 items-center gap-1.5 rounded-full border px-3 text-[11.5px] font-semibold transition-colors ${
                    isPasswordMode
                      ? 'border-purple-500/40 bg-purple-500/15 text-purple-600 dark:text-purple-300'
                      : 'border-[#E2E8F0] bg-white text-[#64748B] hover:text-[#1E1E1E] dark:border-[#3A3A3A] dark:bg-[#303030] dark:text-[#9CA3AF] dark:hover:text-white'
                  }`}
                  title="Simular campo de senha (testar modo incógnito)"
                >
                  <EyeOff className="h-3.5 w-3.5" />
                  <span>{isPasswordMode ? 'Campo Senha' : 'Texto Normal'}</span>
                </button>

                <button
                  type="button"
                  onClick={onClose}
                  aria-label="Fechar"
                  className="flex h-9 w-9 items-center justify-center rounded-full bg-[#F1F5F9] text-[#1E1E1E] transition-colors hover:bg-[#E2E8F0] dark:bg-[#343434] dark:text-[#F3F4F6] dark:hover:bg-[#404040]"
                >
                  <X className="h-4 w-4" />
                </button>
              </div>
            </div>

            {/* Focused Input Preview */}
            <div className="px-4 pb-3">
              <div className="relative rounded-2xl border border-[#FF6EA0]/50 bg-white p-3 dark:bg-[#1E1E1E]">
                <textarea
                  ref={inputRef}
                  value={isPasswordMode ? '•'.repeat(text.length) : text}
                  onChange={(e) => {
                    if (isPasswordMode) return;
                    setText(e.target.value);
                    setCursorPos(e.target.selectionStart ?? e.target.value.length);
                  }}
                  onSelect={(e) => {
                    const target = e.target as HTMLTextAreaElement;
                    setCursorPos(target.selectionStart ?? text.length);
                  }}
                  rows={2}
                  placeholder="Toque nas teclas abaixo para testar o ModuBoard..."
                  className="w-full resize-none bg-transparent pr-8 text-[15px] leading-relaxed text-[#1E1E1E] placeholder:text-[#94A3B8] focus:outline-none dark:text-[#F3F4F6] dark:placeholder:text-[#6B7280]"
                />
                {text.length > 0 && (
                  <button
                    type="button"
                    onClick={() => {
                      pushText('', 0);
                      inputRef.current?.focus();
                    }}
                    aria-label="Limpar texto"
                    className="absolute top-2.5 right-2.5 flex h-7 w-7 items-center justify-center rounded-full bg-[#F1F5F9] text-[#64748B] hover:text-[#1E1E1E] dark:bg-[#2F2F2F] dark:text-[#9CA3AF] dark:hover:text-white"
                  >
                    <RotateCcw className="h-3.5 w-3.5" />
                  </button>
                )}
                <div className="mt-1 flex items-center justify-between text-[11px] text-[#64748B] dark:text-[#9CA3AF]">
                  <span>
                    {settings.glideTyping
                      ? 'Dica: deslize sobre as letras ou segure vogais para acentos'
                      : 'Dica: segure uma vogal para acentos'}
                  </span>
                  <span className="font-mono tabular-nums">
                    Cursor: {cursorPos}/{text.length}
                  </span>
                </div>
              </div>
            </div>

            {/* Interactive Virtual ModuBoard */}
            <KeyboardPreview
              settings={settings}
              isAppDark={isAppDark}
              interactive
              isPasswordField={isPasswordMode}
              textValue={text}
              cursorPos={cursorPos}
              canUndo={history.length > 0}
              canRedo={redoStack.length > 0}
              onInsertText={handleInsertText}
              onBackspace={handleBackspace}
              onReplaceCurrentWord={handleReplaceCurrentWord}
              onMoveCursor={handleMoveCursor}
              onEnter={() => {
                if (settings.showActionIconsOnEnter) {
                  onToast('Mensagem de teste enviada!');
                  pushText('', 0);
                } else {
                  handleInsertText('\n');
                }
              }}
              onUndo={handleUndo}
              onRedo={handleRedo}
              onCycleLanguage={onCycleLanguage}
              onToggleOneHanded={onToggleOneHanded}
              onOpenSettingsShortcut={() => {
                onClose();
                onOpenAppearance('appearance');
              }}
              onToast={onToast}
            />
          </motion.div>
        </div>
      )}
    </AnimatePresence>
  );
}

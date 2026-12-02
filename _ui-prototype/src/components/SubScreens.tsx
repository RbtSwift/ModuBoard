import React, { useRef, useState } from 'react';
import {
  ArrowLeft,
  ArrowRight,
  Blocks,
  Calculator,
  Check,
  Clipboard,
  Code2,
  Download,
  ExternalLink,
  FileText,
  Grid2x2,
  Maximize2,
  Mic,
  MonitorSmartphone,
  MoveUpRight,
  Plus,
  Redo2,
  RotateCcw,
  Scale,
  Settings,
  Smile,
  Terminal,
  Trash2,
  Undo2,
  Upload,
} from 'lucide-react';
import {
  COLOR_SCHEME_LABELS,
  CategoryId,
  DEFAULT_SETTINGS,
  KEYBOARD_MODULES_META,
  KeyboardLayoutId,
  KeyboardModuleKey,
  KeyColorScheme,
  LAYOUT_LABELS,
  LanguageCode,
  ModuBoardSettings,
} from '../types/keyboard';
import {
  AdwDivider,
  AdwPreferencesGroup,
  AdwSliderRow,
  AdwSwitch,
  AdwSwitchRow,
  ModuBoardLogo,
  ThemeSelector,
} from './AdwaitaUI';
import { KeyboardPreview } from './KeyboardPreview';
import { downloadBackupFile } from '../utils/sound';

interface SubScreenProps {
  category: CategoryId;
  settings: ModuBoardSettings;
  isAppDark: boolean;
  onUpdate: <K extends keyof ModuBoardSettings>(
    key: K,
    value: ModuBoardSettings[K],
  ) => void;
  onReplaceSettings: (next: ModuBoardSettings) => void;
  onResetDefaults: () => void;
  onToast: (msg: string) => void;
}

export function SettingsSubScreen(props: SubScreenProps) {
  switch (props.category) {
    case 'languages':
      return <LanguagesSubScreen {...props} />;
    case 'correction':
      return <CorrectionSubScreen {...props} />;
    case 'dictionaries':
      return <DictionariesSubScreen {...props} />;
    case 'appearance':
      return <AppearanceSubScreen {...props} />;
    case 'toolbar':
      return <ToolbarSubScreen {...props} />;
    case 'secondary':
      return <SecondaryLayoutsSubScreen {...props} />;
    case 'modules':
      return <ModulesSubScreen {...props} />;
    case 'preferences':
      return <PreferencesSubScreen {...props} />;
    case 'advanced':
      return <AdvancedSubScreen {...props} />;
    case 'about':
      return <AboutSubScreen onToast={props.onToast} />;
  }
}

/* 1. Idiomas & Layouts */
function LanguagesSubScreen({
  settings,
  onUpdate,
  onToast,
}: SubScreenProps) {
  const languageList = Object.values(settings.languages);
  const enabledCount = languageList.filter((l) => l.enabled).length;
  const primaryConfig = settings.languages[settings.primaryLanguage];

  const toggleLanguage = (code: LanguageCode, nextEnabled: boolean) => {
    if (!nextEnabled && enabledCount <= 1) {
      onToast('Mantenha pelo menos um idioma ativo.');
      return;
    }

    const updated = {
      ...settings.languages,
      [code]: { ...settings.languages[code], enabled: nextEnabled },
    };
    onUpdate('languages', updated);

    if (!nextEnabled && settings.primaryLanguage === code) {
      const fallback = Object.values(updated).find((l) => l.enabled);
      if (fallback) onUpdate('primaryLanguage', fallback.code);
    }
  };

  const setLayoutForPrimary = (layout: KeyboardLayoutId) => {
    onUpdate('languages', {
      ...settings.languages,
      [settings.primaryLanguage]: {
        ...primaryConfig,
        layout,
      },
    });
    onToast(`Layout alterado para ${LAYOUT_LABELS[layout]}`);
  };

  return (
    <div className="flex flex-col gap-5">
      <AdwPreferencesGroup title="Idiomas Ativos">
        {languageList.map((lang, idx) => {
          const isPrimary = settings.primaryLanguage === lang.code;
          return (
            <div key={lang.code}>
              <div className="flex min-h-[64px] items-center justify-between gap-3 px-4 py-3">
                <button
                  type="button"
                  disabled={!lang.enabled}
                  onClick={() => {
                    if (lang.enabled) {
                      onUpdate('primaryLanguage', lang.code);
                      onToast(`Idioma principal: ${lang.name}`);
                    }
                  }}
                  className="flex min-w-0 flex-1 items-center gap-3 text-left disabled:opacity-60"
                >
                  <div
                    className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-full font-mono text-[12px] font-bold ${
                      isPrimary
                        ? 'bg-[#FF6EA0] text-white'
                        : 'bg-[#F1F5F9] text-[#64748B] dark:bg-[#383838] dark:text-[#9CA3AF]'
                    }`}
                  >
                    {lang.shortCode}
                  </div>
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center gap-2">
                      <span className="truncate text-[14px] font-semibold text-[#1E1E1E] dark:text-[#F3F4F6]">
                        {lang.name}
                      </span>
                      {isPrimary && (
                        <span className="shrink-0 text-[11px] font-semibold text-[#D93870] dark:text-[#FF8BB3]">
                          · Principal
                        </span>
                      )}
                    </div>
                    <div className="mt-0.5 text-[12px] text-[#64748B] dark:text-[#9CA3AF]">
                      {lang.enabled
                        ? isPrimary
                          ? `Layout ${LAYOUT_LABELS[lang.layout]}`
                          : `Toque para definir como principal · ${LAYOUT_LABELS[lang.layout]}`
                        : 'Desativado'}
                    </div>
                  </div>
                </button>
                <AdwSwitch
                  checked={lang.enabled}
                  onChange={(val) => toggleLanguage(lang.code, val)}
                  ariaLabel={`Ativar ${lang.name}`}
                />
              </div>
              {idx < languageList.length - 1 && <AdwDivider inset />}
            </div>
          );
        })}
      </AdwPreferencesGroup>

      <AdwPreferencesGroup title={`Layout de Teclas (${primaryConfig.name})`}>
        <div className="grid grid-cols-3 gap-2.5 p-3.5">
          {(['qwerty', 'colemak', 'dvorak'] as KeyboardLayoutId[]).map((layout) => {
            const active = primaryConfig.layout === layout;
            return (
              <button
                key={layout}
                type="button"
                onClick={() => setLayoutForPrimary(layout)}
                className={`flex flex-col items-center justify-center rounded-xl border px-3 py-3 transition-all ${
                  active
                    ? 'border-[#FF6EA0] bg-[#FF6EA0]/10 text-[#D93870] dark:bg-[#FF6EA0]/15 dark:text-[#FF8BB3]'
                    : 'border-[#E2E8F0] bg-[#FAFAFA] text-[#1E1E1E] hover:bg-[#F1F5F9] dark:border-[#3A3A3A] dark:bg-[#222222] dark:text-[#F3F4F6] dark:hover:bg-[#303030]'
                }`}
              >
                <span className="text-[13.5px] font-bold">
                  {LAYOUT_LABELS[layout]}
                </span>
                <span className="mt-0.5 font-mono text-[10.5px] opacity-75">
                  {layout === 'qwerty'
                    ? 'Q W E R T Y'
                    : layout === 'colemak'
                      ? 'Q W F P G J'
                      : "', . P Y F"}
                </span>
              </button>
            );
          })}
        </div>
      </AdwPreferencesGroup>

      <AdwPreferencesGroup title="Comportamento Multilíngue">
        <AdwSwitchRow
          title="Digitação multilíngue simultânea"
          subtitle="Sugere e corrige palavras em todos os idiomas ativos sem trocar manualmente"
          checked={settings.multilingualTyping}
          onChange={(v) => onUpdate('multilingualTyping', v)}
        />
      </AdwPreferencesGroup>
    </div>
  );
}

/* 2. Correção de texto */
function CorrectionSubScreen({ settings, onUpdate }: SubScreenProps) {
  return (
    <div className="flex flex-col gap-5">
      <AdwPreferencesGroup title="Sugestões e Autocorreção">
        <AdwSwitchRow
          title="Mostrar barra de sugestões"
          subtitle="Exibe previsões de palavras e atalhos acima das teclas"
          checked={settings.showSuggestionStrip}
          onChange={(v) => onUpdate('showSuggestionStrip', v)}
          showDivider
        />
        <AdwSwitchRow
          title="Autocorreção"
          subtitle="Corrige erros comuns ao pressionar a barra de espaço"
          checked={settings.autoCorrection}
          onChange={(v) => onUpdate('autoCorrection', v)}
          showDivider
        />
        <AdwSwitchRow
          title="Bloquear palavras ofensivas"
          subtitle="Oculta termos impróprios das sugestões automáticas"
          checked={settings.blockOffensiveWords}
          onChange={(v) => onUpdate('blockOffensiveWords', v)}
        />
      </AdwPreferencesGroup>

      <AdwPreferencesGroup title="Formatação Automática">
        <AdwSwitchRow
          title="Capitalização automática"
          subtitle="Ativa Shift no início de frases e após pontuação final"
          checked={settings.autoCapitalization}
          onChange={(v) => onUpdate('autoCapitalization', v)}
          showDivider
        />
        <AdwSwitchRow
          title="Ponto final com espaço duplo"
          subtitle="Tocar duas vezes na barra de espaço insere um ponto seguido de espaço"
          checked={settings.doubleSpacePeriod}
          onChange={(v) => onUpdate('doubleSpacePeriod', v)}
        />
      </AdwPreferencesGroup>
    </div>
  );
}

/* 3. Dicionários */
function DictionariesSubScreen({
  settings,
  onUpdate,
  onToast,
}: SubScreenProps) {
  const [word, setWord] = useState('');
  const [shortcut, setShortcut] = useState('');

  const handleAdd = (e: React.FormEvent) => {
    e.preventDefault();
    const cleanWord = word.trim();
    if (!cleanWord) return;

    const cleanShortcut = shortcut.trim().toLowerCase();
    const nextEntry = {
      id: `dict-${Date.now()}`,
      word: cleanWord,
      shortcut: cleanShortcut,
      addedAt: Date.now(),
    };
    onUpdate('personalDictionary', [nextEntry, ...settings.personalDictionary]);
    setWord('');
    setShortcut('');
    onToast(`"${cleanWord}" adicionada ao dicionário`);
  };

  const handleRemove = (id: string) => {
    onUpdate(
      'personalDictionary',
      settings.personalDictionary.filter((entry) => entry.id !== id),
    );
    onToast('Palavra removida');
  };

  return (
    <div className="flex flex-col gap-5">
      <AdwPreferencesGroup title="Aprendizado">
        <AdwSwitchRow
          title="Aprender palavras digitadas"
          subtitle="Salva novas palavras usadas com frequência para melhorar previsões"
          checked={settings.learnTypedWords}
          onChange={(v) => onUpdate('learnTypedWords', v)}
        />
      </AdwPreferencesGroup>

      <AdwPreferencesGroup title="Adicionar ao Dicionário Pessoal">
        <form onSubmit={handleAdd} className="flex flex-col gap-3 p-4">
          <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
            <input
              type="text"
              value={word}
              onChange={(e) => setWord(e.target.value)}
              placeholder="Nova palavra ou frase..."
              className="h-11 rounded-xl border border-[#E2E8F0] bg-[#FAFAFA] px-3.5 text-[13.5px] text-[#1E1E1E] placeholder:text-[#94A3B8] focus:border-[#FF6EA0] focus:outline-none dark:border-[#3A3A3A] dark:bg-[#1E1E1E] dark:text-[#F3F4F6] dark:placeholder:text-[#6B7280] dark:focus:border-[#FF6EA0]"
            />
            <input
              type="text"
              value={shortcut}
              onChange={(e) => setShortcut(e.target.value)}
              placeholder="Atalho opcional (ex: obg)"
              className="h-11 rounded-xl border border-[#E2E8F0] bg-[#FAFAFA] px-3.5 text-[13.5px] text-[#1E1E1E] placeholder:text-[#94A3B8] focus:border-[#FF6EA0] focus:outline-none dark:border-[#3A3A3A] dark:bg-[#1E1E1E] dark:text-[#F3F4F6] dark:placeholder:text-[#6B7280] dark:focus:border-[#FF6EA0]"
            />
          </div>
          <button
            type="submit"
            disabled={!word.trim()}
            className="inline-flex h-10 items-center justify-center gap-2 self-end rounded-full bg-[#FF6EA0] px-5 text-[13px] font-semibold text-white transition-opacity disabled:opacity-40"
          >
            <Plus className="h-4 w-4" />
            <span>Adicionar palavra</span>
          </button>
        </form>
      </AdwPreferencesGroup>

      <AdwPreferencesGroup
        title={`Palavras Salvas (${settings.personalDictionary.length})`}
      >
        {settings.personalDictionary.length === 0 ? (
          <div className="p-6 text-center text-[13px] text-[#64748B] dark:text-[#9CA3AF]">
            Nenhuma palavra personalizada cadastrada ainda.
          </div>
        ) : (
          settings.personalDictionary.map((entry, idx) => (
            <div key={entry.id}>
              <div className="flex min-h-[56px] items-center justify-between gap-3 px-4 py-2.5">
                <div className="min-w-0 flex-1">
                  <div className="truncate text-[14px] font-semibold text-[#1E1E1E] dark:text-[#F3F4F6]">
                    {entry.word}
                  </div>
                  <div className="text-[12px] text-[#64748B] dark:text-[#9CA3AF]">
                    {entry.shortcut
                      ? `Atalho: "${entry.shortcut}"`
                      : 'Sem atalho definido'}
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => handleRemove(entry.id)}
                  aria-label={`Excluir ${entry.word}`}
                  className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full text-[#64748B] transition-colors hover:bg-red-500/10 hover:text-red-500 dark:text-[#9CA3AF] dark:hover:text-red-400"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
              {idx < settings.personalDictionary.length - 1 && <AdwDivider />}
            </div>
          ))
        )}
      </AdwPreferencesGroup>
    </div>
  );
}

/* 4. Aparência */
function AppearanceSubScreen({
  settings,
  isAppDark,
  onUpdate,
  onToast,
}: SubScreenProps) {
  const schemes: {
    id: KeyColorScheme;
    trayHex: string;
    keyHex: string;
    accentHex: string;
  }[] = [
    {
      id: 'modudock-pink',
      trayHex: '#F2EFF2',
      keyHex: '#FFFFFF',
      accentHex: '#FF6EA0',
    },
    {
      id: 'adwaita-dark',
      trayHex: '#181818',
      keyHex: '#2B2B2B',
      accentHex: '#FF6EA0',
    },
    {
      id: 'amoled-black',
      trayHex: '#000000',
      keyHex: '#141414',
      accentHex: '#FF6EA0',
    },
    {
      id: 'material-dynamic',
      trayHex: '#F2DCE5',
      keyHex: '#FFFFFF',
      accentHex: '#D93870',
    },
  ];

  return (
    <div className="flex flex-col gap-5">
      <AdwPreferencesGroup title="Tema do Aplicativo">
        <div className="p-3.5">
          <ThemeSelector
            value={settings.theme}
            onChange={(mode) => {
              onUpdate('theme', mode);
              onToast(
                `Tema: ${
                  mode === 'system'
                    ? 'Seguir Sistema'
                    : mode === 'light'
                      ? 'Claro'
                      : 'Escuro'
                }`,
              );
            }}
          />
        </div>
      </AdwPreferencesGroup>

      <AdwPreferencesGroup title="Esquema de Cores das Teclas">
        {schemes.map((scheme, idx) => {
          const selected = settings.keyColorScheme === scheme.id;
          const meta = COLOR_SCHEME_LABELS[scheme.id];
          return (
            <div key={scheme.id}>
              <button
                type="button"
                onClick={() => onUpdate('keyColorScheme', scheme.id)}
                className="flex min-h-[62px] w-full items-center gap-3.5 px-4 py-3 text-left transition-colors hover:bg-[#F4F6F9] dark:hover:bg-[#303030]"
              >
                <div
                  className="flex h-9 w-12 shrink-0 items-center justify-center gap-1 rounded-xl border border-black/10 p-1.5 dark:border-white/15"
                  style={{ backgroundColor: scheme.trayHex }}
                >
                  <span
                    className="h-4 flex-1 rounded-[4px]"
                    style={{ backgroundColor: scheme.keyHex }}
                  />
                  <span
                    className="h-4 w-3.5 rounded-[4px]"
                    style={{ backgroundColor: scheme.accentHex }}
                  />
                </div>
                <div className="min-w-0 flex-1">
                  <div className="text-[14px] font-semibold text-[#1E1E1E] dark:text-[#F3F4F6]">
                    {meta.name}
                  </div>
                  <div className="truncate text-[12px] text-[#64748B] dark:text-[#9CA3AF]">
                    {meta.desc}
                  </div>
                </div>
                <div
                  className={`flex h-5 w-5 shrink-0 items-center justify-center rounded-full border ${
                    selected
                      ? 'border-[#FF6EA0] bg-[#FF6EA0] text-white'
                      : 'border-[#CBD5E1] dark:border-[#4B5563]'
                  }`}
                >
                  {selected && <Check className="h-3 w-3" strokeWidth={3} />}
                </div>
              </button>
              {idx < schemes.length - 1 && <AdwDivider inset />}
            </div>
          );
        })}
      </AdwPreferencesGroup>

      <AdwPreferencesGroup title="Geometria e Bordas">
        <AdwSwitchRow
          title="Mostrar bordas nas teclas"
          subtitle="Delimita cada tecla com contorno e leve relevo tátil"
          checked={settings.showKeyBorders}
          onChange={(v) => onUpdate('showKeyBorders', v)}
          showDivider
        />
        <AdwSliderRow
          title="Altura do teclado"
          subtitle="Ajuste proporcional em relação à altura padrão"
          value={settings.keyboardHeightPercent}
          min={80}
          max={120}
          step={5}
          unit="%"
          onChange={(v) => onUpdate('keyboardHeightPercent', v)}
        />
      </AdwPreferencesGroup>

      <section className="flex flex-col gap-2">
        <div className="flex items-center justify-between px-1.5">
          <span className="text-[12px] font-semibold text-[#64748B] dark:text-[#9CA3AF]">
            Pré-visualização em tempo real
          </span>
          <span className="font-mono text-[11px] tabular-nums text-[#64748B] dark:text-[#9CA3AF]">
            {settings.keyboardHeightPercent}% ·{' '}
            {settings.showKeyBorders ? 'Com bordas' : 'Sem bordas'}
          </span>
        </div>
        <KeyboardPreview
          settings={settings}
          isAppDark={isAppDark}
          interactive={false}
        />
      </section>
    </div>
  );
}

/* 5. Barra de Ferramentas */
function ToolbarSubScreen({ settings, onUpdate }: SubScreenProps) {
  const icons = settings.toolbarIcons;
  const toggleIcon = (key: keyof typeof icons, value: boolean) => {
    onUpdate('toolbarIcons', { ...icons, [key]: value });
  };

  return (
    <div className="flex flex-col gap-5">
      <AdwPreferencesGroup title="Barra Superior do Teclado">
        <AdwSwitchRow
          title="Ativar barra de ferramentas"
          subtitle="Exibe atalhos rápidos acima das teclas e sugestões"
          checked={settings.toolbarEnabled}
          onChange={(v) => onUpdate('toolbarEnabled', v)}
        />
      </AdwPreferencesGroup>

      {/* Live strip preview */}
      <div className="flex flex-col gap-2">
        <span className="px-1.5 text-[12px] font-semibold text-[#64748B] dark:text-[#9CA3AF]">
          Prévia da barra ativa
        </span>
        <div
          className={`flex min-h-[48px] items-center justify-between rounded-2xl border border-[#E2E8F0] bg-white px-4 dark:border-[#3A3A3A] dark:bg-[#2A2A2A] ${
            settings.toolbarEnabled ? '' : 'opacity-45'
          }`}
        >
          {!settings.toolbarEnabled ? (
            <span className="text-[12.5px] text-[#64748B] dark:text-[#9CA3AF]">
              Barra de ferramentas desativada
            </span>
          ) : (
            <div className="flex w-full items-center justify-between gap-2 text-[#475569] dark:text-[#CBD5E1]">
              <div className="flex items-center gap-3">
                {icons.clipboard && <Clipboard className="h-4 w-4" />}
                {icons.emojis && <Smile className="h-4 w-4" />}
                {icons.undoRedo && (
                  <>
                    <Undo2 className="h-4 w-4" />
                    <Redo2 className="h-4 w-4" />
                  </>
                )}
                {icons.textCursor && (
                  <>
                    <ArrowLeft className="h-4 w-4" />
                    <ArrowRight className="h-4 w-4" />
                  </>
                )}
              </div>
              <div className="flex items-center gap-3">
                {icons.oneHanded && <Maximize2 className="h-4 w-4" />}
                {icons.settings && <Settings className="h-4 w-4" />}
              </div>
            </div>
          )}
        </div>
      </div>

      <AdwPreferencesGroup title="Ícones Disponíveis na Barra">
        <AdwSwitchRow
          title="Área de Transferência"
          subtitle="Acesso rápido aos textos copiados recentemente"
          checked={icons.clipboard}
          disabled={!settings.toolbarEnabled}
          onChange={(v) => toggleIcon('clipboard', v)}
          showDivider
        />
        <AdwSwitchRow
          title="Emojis"
          subtitle="Abre o painel rápido de emojis"
          checked={icons.emojis}
          disabled={!settings.toolbarEnabled}
          onChange={(v) => toggleIcon('emojis', v)}
          showDivider
        />
        <AdwSwitchRow
          title="Configurações"
          subtitle="Atalho direto para as preferências do ModuBoard"
          checked={icons.settings}
          disabled={!settings.toolbarEnabled}
          onChange={(v) => toggleIcon('settings', v)}
          showDivider
        />
        <AdwSwitchRow
          title="Desfazer / Refazer"
          subtitle="Botões para reverter ou refazer alterações no texto"
          checked={icons.undoRedo}
          disabled={!settings.toolbarEnabled}
          onChange={(v) => toggleIcon('undoRedo', v)}
          showDivider
        />
        <AdwSwitchRow
          title="Cursor de Texto"
          subtitle="Setas de precisão para mover o cursor caractere a caractere"
          checked={icons.textCursor}
          disabled={!settings.toolbarEnabled}
          onChange={(v) => toggleIcon('textCursor', v)}
          showDivider
        />
        <AdwSwitchRow
          title="Modo Uma Mão"
          subtitle="Alterna teclado compacto à esquerda ou à direita"
          checked={icons.oneHanded}
          disabled={!settings.toolbarEnabled}
          onChange={(v) => toggleIcon('oneHanded', v)}
        />
      </AdwPreferencesGroup>
    </div>
  );
}

/* 6. Layouts secundários */
function SecondaryLayoutsSubScreen({ settings, onUpdate }: SubScreenProps) {
  return (
    <div className="flex flex-col gap-5">
      <AdwPreferencesGroup title="Teclas Adicionais">
        <AdwSwitchRow
          title="Linha numérica dedicada no topo"
          subtitle="Exibe os números de 1 a 0 permanentemente acima das letras"
          checked={settings.numberRowEnabled}
          onChange={(v) => onUpdate('numberRowEnabled', v)}
          showDivider
        />
        <AdwSwitchRow
          title="Tecla de emoji dedicada"
          subtitle="Adiciona um botão exclusivo de emojis ao lado da barra de espaço"
          checked={settings.dedicatedEmojiKey}
          onChange={(v) => onUpdate('dedicatedEmojiKey', v)}
          showDivider
        />
        <AdwSwitchRow
          title="Tecla de troca de idioma"
          subtitle="Mostra o ícone de globo para alternar entre os idiomas ativos"
          checked={settings.languageSwitchKey}
          onChange={(v) => onUpdate('languageSwitchKey', v)}
        />
      </AdwPreferencesGroup>

      <AdwPreferencesGroup title="Acentos e Símbolos Secundários">
        <AdwSliderRow
          title="Atraso ao pressionar e segurar"
          subtitle="Tempo para exibir o menu de acentos e símbolos (Long press delay)"
          value={settings.longPressDelayMs}
          min={150}
          max={600}
          step={25}
          unit=" ms"
          onChange={(v) => onUpdate('longPressDelayMs', v)}
        />
      </AdwPreferencesGroup>
    </div>
  );
}

const MODULE_ICONS: Record<KeyboardModuleKey, React.ReactNode> = {
  diagonalGestures: <MoveUpRight className="h-[18px] w-[18px]" strokeWidth={2.2} />,
  offlineVoice: <Mic className="h-[18px] w-[18px]" strokeWidth={2.1} />,
  devTerminalMode: <Terminal className="h-[18px] w-[18px]" strokeWidth={2.1} />,
  thumbKeyMode: <Grid2x2 className="h-[18px] w-[18px]" strokeWidth={2.1} />,
  calculatorConverter: <Calculator className="h-[18px] w-[18px]" strokeWidth={2.1} />,
  moduDockSync: <MonitorSmartphone className="h-[18px] w-[18px]" strokeWidth={2.1} />,
};

const MODULE_ICON_STYLES: Record<KeyboardModuleKey, string> = {
  diagonalGestures:
    'bg-[#FF6EA0]/14 text-[#D93870] dark:bg-[#FF6EA0]/20 dark:text-[#FF8BB3]',
  offlineVoice:
    'bg-[#6366F1]/14 text-[#4F46E5] dark:bg-[#6366F1]/22 dark:text-[#A5B4FC]',
  devTerminalMode:
    'bg-[#26A269]/14 text-[#1E8756] dark:bg-[#57E389]/18 dark:text-[#7CE8A4]',
  thumbKeyMode:
    'bg-[#E66100]/14 text-[#C45200] dark:bg-[#FFA348]/20 dark:text-[#FFBE78]',
  calculatorConverter:
    'bg-[#0891B2]/14 text-[#0E7490] dark:bg-[#22D3EE]/18 dark:text-[#67E8F9]',
  moduDockSync:
    'bg-[#FF6EA0]/14 text-[#D93870] dark:bg-[#FF6EA0]/20 dark:text-[#FF8BB3]',
};

/* Módulos Modulares */
function ModulesSubScreen({ settings, onUpdate, onToast }: SubScreenProps) {
  const modulesState = settings.modules ?? DEFAULT_SETTINGS.modules;
  const totalCount = KEYBOARD_MODULES_META.length;
  const activeCount = KEYBOARD_MODULES_META.filter(
    (m) => modulesState[m.key],
  ).length;

  const toggleModule = (key: KeyboardModuleKey, enabled: boolean) => {
    onUpdate('modules', {
      ...modulesState,
      [key]: enabled,
    });
  };

  const handleRestoreDefaults = () => {
    onUpdate('modules', { ...DEFAULT_SETTINGS.modules });
    onToast('Módulos restaurados para o padrão (4 ativos)');
  };

  return (
    <div className="flex flex-col gap-5">
      {/* Status Banner */}
      <div className="flex items-center justify-between gap-3 rounded-2xl border border-[#E2E8F0] bg-white px-4 py-3.5 dark:border-[#3A3A3A] dark:bg-[#2A2A2A]">
        <div className="flex min-w-0 items-center gap-3">
          <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-[#FF6EA0]/14 text-[#D93870] dark:bg-[#FF6EA0]/20 dark:text-[#FF8BB3]">
            <Blocks className="h-[19px] w-[19px]" strokeWidth={2.1} />
          </div>
          <div className="min-w-0">
            <div className="text-[14px] font-bold text-[#1E1E1E] dark:text-[#F3F4F6]">
              {activeCount} de {totalCount} módulos ativos
            </div>
            <div className="truncate text-[12px] text-[#64748B] dark:text-[#9CA3AF]">
              Extensões aplicadas em tempo real ao testar o teclado
            </div>
          </div>
        </div>
        <button
          type="button"
          onClick={handleRestoreDefaults}
          className="inline-flex h-8 shrink-0 items-center gap-1.5 rounded-full bg-[#F1F5F9] px-3 text-[11.5px] font-semibold text-[#475569] transition-colors hover:bg-[#E2E8F0] dark:bg-[#383838] dark:text-[#D1D5DB] dark:hover:bg-[#444444]"
        >
          <RotateCcw className="h-3.5 w-3.5" />
          <span>Padrão</span>
        </button>
      </div>

      {/* Grouped Adwaita Modules List */}
      <AdwPreferencesGroup title="Extensões do Teclado">
        {KEYBOARD_MODULES_META.map((mod, idx) => {
          const enabled = Boolean(modulesState[mod.key]);
          return (
            <div key={mod.key}>
              <div className="flex min-h-[72px] items-center justify-between gap-3.5 px-4 py-3.5">
                <div className="flex min-w-0 flex-1 items-start gap-3.5">
                  <div
                    className={`mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-full ${MODULE_ICON_STYLES[mod.key]}`}
                  >
                    {MODULE_ICONS[mod.key]}
                  </div>
                  <div className="min-w-0 flex-1">
                    <div className="text-[14px] font-semibold leading-snug text-[#1E1E1E] dark:text-[#F3F4F6]">
                      {mod.title}
                    </div>
                    <div className="mt-0.5 text-[12.5px] leading-relaxed text-[#64748B] dark:text-[#9CA3AF]">
                      {mod.description}
                    </div>
                  </div>
                </div>
                <AdwSwitch
                  checked={enabled}
                  onChange={(v) => toggleModule(mod.key, v)}
                  ariaLabel={mod.title}
                />
              </div>
              {idx < KEYBOARD_MODULES_META.length - 1 && <AdwDivider inset />}
            </div>
          );
        })}
      </AdwPreferencesGroup>
    </div>
  );
}

/* 7. Preferências */
function PreferencesSubScreen({ settings, onUpdate }: SubScreenProps) {
  return (
    <div className="flex flex-col gap-5">
      <AdwPreferencesGroup title="Retorno Tátil e Sonoro">
        <AdwSwitchRow
          title="Vibrar ao tocar nas teclas"
          subtitle="Retorno háptico sutil a cada toque"
          checked={settings.vibrateOnKeypress}
          onChange={(v) => onUpdate('vibrateOnKeypress', v)}
          showDivider
        />
        <AdwSliderRow
          title="Intensidade da vibração"
          subtitle="Duração do pulso háptico em milissegundos"
          value={settings.vibrationDurationMs}
          min={5}
          max={50}
          step={1}
          unit=" ms"
          disabled={!settings.vibrateOnKeypress}
          onChange={(v) => onUpdate('vibrationDurationMs', v)}
          showDivider
        />
        <AdwSwitchRow
          title="Som ao pressionar teclas"
          subtitle="Reproduz clique acústico suave ao digitar"
          checked={settings.soundOnKeypress}
          onChange={(v) => onUpdate('soundOnKeypress', v)}
          showDivider
        />
        <AdwSwitchRow
          title="Pop-up ao pressionar tecla"
          subtitle="Mostra o caractere ampliado acima do dedo durante o toque"
          checked={settings.keyPressPopup}
          onChange={(v) => onUpdate('keyPressPopup', v)}
        />
      </AdwPreferencesGroup>

      <AdwPreferencesGroup title="Gestos de Deslizar">
        <AdwSwitchRow
          title="Digitação por deslize (Glide typing)"
          subtitle="Deslize o dedo entre as letras para formar palavras continuamente"
          checked={settings.glideTyping}
          onChange={(v) => onUpdate('glideTyping', v)}
          showDivider
        />
        <AdwSwitchRow
          title="Deslizar na barra de espaço para mover o cursor"
          subtitle="Arraste horizontalmente sobre a barra de espaço para navegar no texto"
          checked={settings.spacebarCursorSwipe}
          onChange={(v) => onUpdate('spacebarCursorSwipe', v)}
        />
      </AdwPreferencesGroup>
    </div>
  );
}

/* 8. Avançado */
function AdvancedSubScreen({
  settings,
  onUpdate,
  onReplaceSettings,
  onResetDefaults,
  onToast,
}: SubScreenProps) {
  const fileInputRef = useRef<HTMLInputElement | null>(null);

  const handleExport = () => {
    downloadBackupFile(settings, 'moduboard-backup-config.json');
    onToast('Backup exportado com sucesso (.json / pacote ModuBoard)');
  };

  const handleImportFile = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      try {
        const parsed = JSON.parse(String(reader.result));
        const candidate = parsed?.settings ?? parsed;
        if (candidate && typeof candidate === 'object' && 'languages' in candidate) {
          onReplaceSettings(candidate as ModuBoardSettings);
          onToast('Configurações importadas e aplicadas!');
        } else {
          onToast('Arquivo de backup inválido.');
        }
      } catch {
        onToast('Não foi possível ler o arquivo selecionado.');
      }
    };
    reader.readAsText(file);
    e.target.value = '';
  };

  return (
    <div className="flex flex-col gap-5">
      <AdwPreferencesGroup title="Backup e Restauração">
        <div className="flex flex-col gap-3 p-4">
          <p className="text-[12.5px] leading-relaxed text-[#64748B] dark:text-[#9CA3AF]">
            Exporte todas as preferências, layouts e seu dicionário pessoal para
            transferir facilmente entre dispositivos ou restaurar após reinstalar.
          </p>
          <div className="flex flex-wrap gap-2.5 pt-1">
            <button
              type="button"
              onClick={handleExport}
              className="inline-flex h-10 flex-1 items-center justify-center gap-2 rounded-full bg-[#FF6EA0] px-5 text-[13px] font-semibold text-white transition-colors hover:bg-[#E85B8D]"
            >
              <Download className="h-4 w-4 shrink-0" />
              <span className="whitespace-nowrap">
                Exportar configurações (Backup .zip)
              </span>
            </button>
            <button
              type="button"
              onClick={() => fileInputRef.current?.click()}
              className="inline-flex h-10 flex-1 items-center justify-center gap-2 rounded-full border border-[#FF6EA0] bg-transparent px-5 text-[13px] font-semibold text-[#D93870] transition-colors hover:bg-[#FF6EA0]/10 dark:text-[#FF8BB3] dark:hover:bg-[#FF6EA0]/15"
            >
              <Upload className="h-4 w-4 shrink-0" />
              <span className="whitespace-nowrap">Importar configurações</span>
            </button>
          </div>
          <input
            ref={fileInputRef}
            type="file"
            accept=".json,.zip,application/json"
            onChange={handleImportFile}
            className="hidden"
          />
        </div>
      </AdwPreferencesGroup>

      <AdwPreferencesGroup title="Privacidade e Comportamento">
        <AdwSwitchRow
          title="Modo incógnito automático em campos de senha"
          subtitle="Desativa aprendizado e histórico de sugestões em campos sensíveis"
          checked={settings.autoIncognitoPassword}
          onChange={(v) => onUpdate('autoIncognitoPassword', v)}
          showDivider
        />
        <AdwSwitchRow
          title="Mostrar ícones de ação no Enter"
          subtitle="Substitui o texto Enter por ícones contextuais (Enviar, Buscar, Concluir)"
          checked={settings.showActionIconsOnEnter}
          onChange={(v) => onUpdate('showActionIconsOnEnter', v)}
        />
      </AdwPreferencesGroup>

      <AdwPreferencesGroup title="Manutenção">
        <button
          type="button"
          onClick={onResetDefaults}
          className="flex min-h-[56px] w-full items-center justify-between px-4 py-3 text-left transition-colors hover:bg-[#F4F6F9] dark:hover:bg-[#303030]"
        >
          <div>
            <div className="text-[14px] font-semibold text-[#C01C28] dark:text-[#F66151]">
              Restaurar padrões de fábrica
            </div>
            <div className="text-[12px] text-[#64748B] dark:text-[#9CA3AF]">
              Redefine preferências de teclado mantendo a estabilidade do sistema
            </div>
          </div>
          <RotateCcw className="h-4 w-4 text-[#C01C28] dark:text-[#F66151]" />
        </button>
      </AdwPreferencesGroup>
    </div>
  );
}

/* 9. Sobre (AdwAboutWindow style) */
function AboutSubScreen({ onToast }: { onToast: (msg: string) => void }) {
  const [modalDoc, setModalDoc] = useState<'source' | 'license' | 'notes' | null>(
    null,
  );

  return (
    <div className="flex flex-col gap-5">
      {/* AdwAboutWindow Hero Header */}
      <div className="flex flex-col items-center rounded-3xl border border-[#E2E8F0] bg-white px-6 py-7 text-center dark:border-[#3A3A3A] dark:bg-[#2A2A2A]">
        <ModuBoardLogo size={64} />
        <h2 className="mt-4 text-[21px] font-bold tracking-tight text-[#1E1E1E] dark:text-[#F3F4F6]">
          ModuBoard
        </h2>
        <p className="mt-1 text-[13px] text-[#64748B] dark:text-[#9CA3AF]">
          Teclado modular inteligente da família ModuDock
        </p>

        <div className="mt-4 flex flex-wrap items-center justify-center gap-2">
          <span className="rounded-full bg-[#FF6EA0]/12 px-3 py-1 font-mono text-[12px] font-semibold text-[#D93870] dark:bg-[#FF6EA0]/20 dark:text-[#FF8BB3]">
            v1.0.0
          </span>
          <span className="rounded-full bg-[#26A269]/12 px-3 py-1 text-[12px] font-semibold text-[#1D7A4F] dark:bg-[#57E389]/18 dark:text-[#8FF0A4]">
            Código Aberto · GPL-3.0
          </span>
        </div>
      </div>

      <AdwPreferencesGroup title="Créditos e Base do Projeto">
        <div className="flex flex-col gap-3 p-4 text-[13px] leading-relaxed text-[#64748B] dark:text-[#9CA3AF]">
          <p>
            <strong className="font-semibold text-[#1E1E1E] dark:text-[#F3F4F6]">
              Ecossistema ModuDock:
            </strong>{' '}
            Interface construída sobre os princípios visuais do GNOME Libadwaita
            (Adwaita), priorizando superfícies em camadas limpas, legibilidade e
            ergonomia móvel.
          </p>
          <p>
            <strong className="font-semibold text-[#1E1E1E] dark:text-[#F3F4F6]">
              Arquitetura Funcional:
            </strong>{' '}
            Hierarquia de configurações e recursos de privacidade inspirados no
            teclado de código aberto HeliBoard, operando 100% offline sem
            telemetria.
          </p>
        </div>
      </AdwPreferencesGroup>

      <AdwPreferencesGroup title="Documentação e Repositório">
        <button
          type="button"
          onClick={() => setModalDoc('source')}
          className="flex min-h-[56px] w-full items-center justify-between px-4 py-3 text-left transition-colors hover:bg-[#F4F6F9] dark:hover:bg-[#303030]"
        >
          <div className="flex items-center gap-3">
            <Code2 className="h-4.5 w-4.5 text-[#FF6EA0]" />
            <div>
              <div className="text-[14px] font-semibold text-[#1E1E1E] dark:text-[#F3F4F6]">
                Código-fonte do projeto
              </div>
              <div className="text-[12px] text-[#64748B] dark:text-[#9CA3AF]">
                Repositório Git oficial do ModuBoard
              </div>
            </div>
          </div>
          <ExternalLink className="h-4 w-4 text-[#94A3B8]" />
        </button>
        <AdwDivider inset />
        <button
          type="button"
          onClick={() => setModalDoc('license')}
          className="flex min-h-[56px] w-full items-center justify-between px-4 py-3 text-left transition-colors hover:bg-[#F4F6F9] dark:hover:bg-[#303030]"
        >
          <div className="flex items-center gap-3">
            <Scale className="h-4.5 w-4.5 text-[#26A269] dark:text-[#57E389]" />
            <div>
              <div className="text-[14px] font-semibold text-[#1E1E1E] dark:text-[#F3F4F6]">
                Licença GNU GPL v3
              </div>
              <div className="text-[12px] text-[#64748B] dark:text-[#9CA3AF]">
                Software livre e auditável pela comunidade
              </div>
            </div>
          </div>
          <ExternalLink className="h-4 w-4 text-[#94A3B8]" />
        </button>
        <AdwDivider inset />
        <button
          type="button"
          onClick={() => setModalDoc('notes')}
          className="flex min-h-[56px] w-full items-center justify-between px-4 py-3 text-left transition-colors hover:bg-[#F4F6F9] dark:hover:bg-[#303030]"
        >
          <div className="flex items-center gap-3">
            <FileText className="h-4.5 w-4.5 text-[#6366F1] dark:text-[#A5B4FC]" />
            <div>
              <div className="text-[14px] font-semibold text-[#1E1E1E] dark:text-[#F3F4F6]">
                Notas da versão 1.0.0
              </div>
              <div className="text-[12px] text-[#64748B] dark:text-[#9CA3AF]">
                Lançamento inicial da família ModuDock
              </div>
            </div>
          </div>
          <ExternalLink className="h-4 w-4 text-[#94A3B8]" />
        </button>
      </AdwPreferencesGroup>

      {modalDoc && (
        <div className="rounded-2xl border border-[#FF6EA0]/35 bg-[#FF6EA0]/8 p-4 dark:border-[#FF6EA0]/35 dark:bg-[#FF6EA0]/10">
          <div className="flex items-center justify-between gap-2">
            <span className="text-[13.5px] font-bold text-[#1E1E1E] dark:text-[#F3F4F6]">
              {modalDoc === 'source'
                ? 'Repositório ModuBoard'
                : modalDoc === 'license'
                  ? 'GNU General Public License v3.0'
                  : 'Novidades da versão 1.0.0'}
            </span>
            <button
              type="button"
              onClick={() => setModalDoc(null)}
              className="rounded-full px-2.5 py-1 text-[11.5px] font-semibold text-[#D93870] hover:bg-[#FF6EA0]/10 dark:text-[#FF8BB3]"
            >
              Fechar
            </button>
          </div>
          <p className="mt-2 text-[12.5px] leading-relaxed text-[#475569] dark:text-[#CBD5E1]">
            {modalDoc === 'source' &&
              'Estrutura modular pronta para empacotamento nativo Android (WebView / Capacitor) e integração com a suíte ModuDock.'}
            {modalDoc === 'license' &&
              'Você tem liberdade para executar, estudar, modificar e redistribuir o ModuBoard sob os termos da licença GNU GPL v3.'}
            {modalDoc === 'notes' &&
              'Inclui suporte completo a temas Sistema/Claro/Escuro, layouts QWERTY/Colemak/Dvorak, dicionário pessoal, gestos e testador interativo ao vivo.'}
          </p>
          {modalDoc === 'source' && (
            <button
              type="button"
              onClick={() => onToast('Endereço copiado: git.modudock.org/moduboard')}
              className="mt-3 rounded-full bg-[#FF6EA0] px-3.5 py-1.5 text-[11.5px] font-semibold text-white"
            >
              Copiar endereço Git
            </button>
          )}
        </div>
      )}
    </div>
  );
}

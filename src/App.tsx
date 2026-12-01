import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowLeft,
  CheckCircle2,
  Keyboard,
  Monitor,
  Moon,
  Search,
  Sun,
  X,
} from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import {
  AdwActionRow,
  AdwPreferencesGroup,
  ModuBoardLogo,
  ToastBanner,
} from './components/AdwaitaUI';
import { CategoryIcon } from './components/CategoryIcons';
import { KeyboardTestSheet } from './components/KeyboardTestSheet';
import { SettingsSubScreen } from './components/SubScreens';
import {
  CATEGORY_SEARCH_INDEX,
  CategoryId,
  DEFAULT_SETTINGS,
  LAYOUT_LABELS,
  ModuBoardSettings,
  ThemeMode,
} from './types/keyboard';

const STORAGE_KEY = 'moduboard_settings_v1';

function loadInitialSettings(): ModuBoardSettings {
  if (typeof window === 'undefined') return DEFAULT_SETTINGS;
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return DEFAULT_SETTINGS;
    const parsed = JSON.parse(raw) as Partial<ModuBoardSettings>;
    const rawScheme = (parsed.keyColorScheme as string | undefined) ?? 'modudock-pink';
    const normalizedScheme =
      rawScheme === 'adwaita-blue' ? 'modudock-pink' : rawScheme;
    return {
      ...DEFAULT_SETTINGS,
      ...parsed,
      keyColorScheme: normalizedScheme as ModuBoardSettings['keyColorScheme'],
      languages: {
        ...DEFAULT_SETTINGS.languages,
        ...(parsed.languages ?? {}),
      },
      toolbarIcons: {
        ...DEFAULT_SETTINGS.toolbarIcons,
        ...(parsed.toolbarIcons ?? {}),
      },
      modules: {
        ...DEFAULT_SETTINGS.modules,
        ...(parsed.modules ?? {}),
      },
    };
  } catch {
    return DEFAULT_SETTINGS;
  }
}

export default function App() {
  const [settings, setSettings] = useState<ModuBoardSettings>(loadInitialSettings);
  const [activeCategory, setActiveCategory] = useState<CategoryId | null>(null);
  const [searchOpen, setSearchOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [testSheetOpen, setTestSheetOpen] = useState(false);
  const [toast, setToast] = useState<string | null>(null);
  const [systemPrefersDark, setSystemPrefersDark] = useState<boolean>(() => {
    if (typeof window === 'undefined') return false;
    return window.matchMedia('(prefers-color-scheme: dark)').matches;
  });

  const searchInputRef = useRef<HTMLInputElement | null>(null);
  const toastTimerRef = useRef<number | null>(null);

  // Sync system prefers-color-scheme
  useEffect(() => {
    const media = window.matchMedia('(prefers-color-scheme: dark)');
    const onChange = (e: MediaQueryListEvent) => setSystemPrefersDark(e.matches);
    media.addEventListener('change', onChange);
    return () => media.removeEventListener('change', onChange);
  }, []);

  const isDark =
    settings.theme === 'dark' ||
    (settings.theme === 'system' && systemPrefersDark);

  // Apply .dark class and Adwaita slider CSS vars to document root
  useEffect(() => {
    const root = document.documentElement;
    if (isDark) {
      root.classList.add('dark');
      root.style.setProperty('--slider-fill', '#FF6EA0');
      root.style.setProperty('--slider-track', 'rgba(255, 255, 255, 0.14)');
    } else {
      root.classList.remove('dark');
      root.style.setProperty('--slider-fill', '#FF6EA0');
      root.style.setProperty('--slider-track', 'rgba(148, 163, 184, 0.28)');
    }
  }, [isDark]);

  // Persist settings
  useEffect(() => {
    try {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(settings));
    } catch {
      // Ignore storage quota errors
    }
  }, [settings]);

  // Focus search input when opened
  useEffect(() => {
    if (searchOpen) {
      const id = window.setTimeout(() => searchInputRef.current?.focus(), 80);
      return () => window.clearTimeout(id);
    }
  }, [searchOpen]);

  const showToast = (message: string) => {
    setToast(message);
    if (toastTimerRef.current) window.clearTimeout(toastTimerRef.current);
    toastTimerRef.current = window.setTimeout(() => setToast(null), 2600);
  };

  const updateSetting = <K extends keyof ModuBoardSettings>(
    key: K,
    value: ModuBoardSettings[K],
  ) => {
    setSettings((prev) => ({ ...prev, [key]: value }));
  };

  const cycleEnabledLanguage = () => {
    const enabled = Object.values(settings.languages).filter((l) => l.enabled);
    if (enabled.length <= 1) {
      showToast(`${settings.languages[settings.primaryLanguage].name} ativo`);
      return;
    }
    const idx = enabled.findIndex((l) => l.code === settings.primaryLanguage);
    const next = enabled[(idx + 1) % enabled.length];
    updateSetting('primaryLanguage', next.code);
    showToast(`Idioma: ${next.name}`);
  };

  const toggleOneHanded = () => {
    const order: ModuBoardSettings['oneHandedSide'][] = ['none', 'right', 'left'];
    const next = order[(order.indexOf(settings.oneHandedSide) + 1) % order.length];
    updateSetting('oneHandedSide', next);
    showToast(
      next === 'none'
        ? 'Teclado largura total'
        : next === 'right'
          ? 'Modo uma mão (Direita)'
          : 'Modo uma mão (Esquerda)',
    );
  };

  const handleLearnWord = (word: string) => {
    if (!settings.learnTypedWords) return;
    const clean = word.trim();
    if (clean.length < 3) return;
    const exists = settings.personalDictionary.some(
      (d) => d.word.toLowerCase() === clean.toLowerCase(),
    );
    if (exists) return;
    updateSetting('personalDictionary', [
      {
        id: `learned-${Date.now()}`,
        word: clean,
        shortcut: '',
        addedAt: Date.now(),
      },
      ...settings.personalDictionary.slice(0, 49),
    ]);
  };

  const primaryLang = settings.languages[settings.primaryLanguage];
  const enabledLanguages = Object.values(settings.languages).filter((l) => l.enabled);
  const languagesSubtitle =
    enabledLanguages.length > 1
      ? `${primaryLang.name} (+${enabledLanguages.length - 1})`
      : primaryLang.name;

  const totalModulesCount = Object.keys(DEFAULT_SETTINGS.modules).length;
  const activeModulesCount = Object.values(settings.modules).filter(Boolean).length;
  const modulesSubtitle = `${activeModulesCount} de ${totalModulesCount} módulos ativos`;

  const activeCategoryMeta = useMemo(
    () => CATEGORY_SEARCH_INDEX.find((c) => c.id === activeCategory) ?? null,
    [activeCategory],
  );

  // Real-time search results across all 9 categories and inner keywords
  const searchResults = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return [];
    return CATEGORY_SEARCH_INDEX.filter(
      (item) =>
        item.title.toLowerCase().includes(q) ||
        item.subtitle.toLowerCase().includes(q) ||
        item.group.toLowerCase().includes(q) ||
        item.keywords.some((kw) => kw.toLowerCase().includes(q)),
    );
  }, [searchQuery]);

  const themeLabels: Record<ThemeMode, string> = {
    system: 'Sistema',
    light: 'Claro',
    dark: 'Escuro',
  };

  return (
    <div className="relative min-h-screen w-full overflow-x-hidden bg-[#FAFAFA] text-[#1E1E1E] transition-colors duration-200 dark:bg-[#1E1E1E] dark:text-[#F3F4F6]">
      {/* Subtle ModuDock Pink top atmospheric wash mirroring ModuDock */}
      <div
        aria-hidden="true"
        className="pointer-events-none fixed inset-x-0 top-0 h-64 bg-gradient-to-b from-[#FCECF2] via-[#FFF6F9]/60 to-transparent dark:from-[#36222B]/55 dark:via-[#1E1E1E]/20 to-transparent"
      />

      {/* Sticky GNOME Headerbar */}
      <header className="sticky top-0 z-30 w-full border-b border-transparent bg-[#FAFAFA]/80 pt-[env(safe-area-inset-top)] backdrop-blur-md transition-colors dark:bg-[#1E1E1E]/80">
        <div className="mx-auto flex h-16 w-full max-w-5xl items-center justify-between gap-3 px-4 sm:px-6">
          {activeCategoryMeta ? (
            <>
              <div className="flex min-w-0 items-center gap-2.5">
                <button
                  type="button"
                  onClick={() => setActiveCategory(null)}
                  aria-label="Voltar"
                  className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full border border-[#E2E8F0] bg-white/90 text-[#1E1E1E] transition-colors hover:bg-[#F1F5F9] active:scale-95 dark:border-[#3A3A3A] dark:bg-[#2A2A2A] dark:text-[#F3F4F6] dark:hover:bg-[#353535]"
                >
                  <ArrowLeft className="h-5 w-5" />
                </button>
                <div className="min-w-0">
                  <h1 className="truncate text-[18px] font-bold tracking-tight text-[#1E1E1E] dark:text-[#F3F4F6]">
                    {activeCategoryMeta.title}
                  </h1>
                  <p className="truncate text-[11.5px] font-medium text-[#64748B] dark:text-[#9CA3AF]">
                    {activeCategoryMeta.group}
                  </p>
                </div>
              </div>

              <button
                type="button"
                onClick={() => setTestSheetOpen(true)}
                aria-label="Testar Teclado"
                className="flex h-11 shrink-0 items-center gap-1.5 rounded-full border border-[#E2E8F0] bg-white/90 px-3.5 text-[12.5px] font-semibold text-[#D93870] transition-colors hover:bg-[#FF6EA0]/10 dark:border-[#3A3A3A] dark:bg-[#2A2A2A] dark:text-[#FF8BB3] dark:hover:bg-[#FF6EA0]/15"
              >
                <Keyboard className="h-4 w-4" />
                <span className="hidden sm:inline">Testar</span>
              </button>
            </>
          ) : (
            <>
              <div className="flex items-center gap-2.5">
                <ModuBoardLogo size={32} />
                <span className="text-[20px] font-bold tracking-[-0.02em] text-[#1E1E1E] dark:text-[#F3F4F6]">
                  ModuBoard
                </span>
              </div>

              <button
                type="button"
                onClick={() => {
                  setSearchOpen((prev) => !prev);
                  if (searchOpen) setSearchQuery('');
                }}
                aria-label={searchOpen ? 'Fechar busca' : 'Buscar configurações'}
                className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-full border transition-colors ${
                  searchOpen
                    ? 'border-[#FF6EA0] bg-[#FF6EA0]/12 text-[#D93870] dark:bg-[#FF6EA0]/20 dark:text-[#FF8BB3]'
                    : 'border-[#E2E8F0] bg-white/90 text-[#1E1E1E] hover:bg-[#F1F5F9] dark:border-[#3A3A3A] dark:bg-[#2A2A2A] dark:text-[#F3F4F6] dark:hover:bg-[#353535]'
                }`}
              >
                {searchOpen ? (
                  <X className="h-[19px] w-[19px]" />
                ) : (
                  <Search className="h-[19px] w-[19px]" />
                )}
              </button>
            </>
          )}
        </div>

        {/* Expandable Real-Time Search Bar */}
        <AnimatePresence>
          {!activeCategory && searchOpen && (
            <motion.div
              initial={{ opacity: 0, y: -8 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0, y: -8 }}
              transition={{ duration: 0.16, ease: [0.16, 1, 0.3, 1] }}
              className="mx-auto w-full max-w-5xl px-4 pb-3 sm:px-6"
            >
              <div className="relative flex items-center">
                <Search className="pointer-events-none absolute left-3.5 h-4 w-4 text-[#64748B] dark:text-[#9CA3AF]" />
                <input
                  ref={searchInputRef}
                  type="search"
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                  placeholder="Buscar configurações (ex: autocorreção, altura, vibração, Colemak)..."
                  className="h-11 w-full rounded-full border border-[#E2E8F0] bg-white pr-10 pl-10 text-[13.5px] text-[#1E1E1E] placeholder:text-[#94A3B8] focus:border-[#FF6EA0] focus:outline-none dark:border-[#3A3A3A] dark:bg-[#2A2A2A] dark:text-[#F3F4F6] dark:placeholder:text-[#6B7280] dark:focus:border-[#FF6EA0]"
                />
                {searchQuery && (
                  <button
                    type="button"
                    onClick={() => setSearchQuery('')}
                    aria-label="Limpar busca"
                    className="absolute right-2.5 flex h-7 w-7 items-center justify-center rounded-full text-[#64748B] hover:bg-[#F1F5F9] dark:text-[#9CA3AF] dark:hover:bg-[#383838]"
                  >
                    <X className="h-3.5 w-3.5" />
                  </button>
                )}
              </div>
            </motion.div>
          )}
        </AnimatePresence>
      </header>

      {/* Main Content Area */}
      <main className="relative z-10 mx-auto w-full max-w-5xl px-4 pt-3 pb-[calc(6rem+env(safe-area-inset-bottom))] sm:px-6">
        <AnimatePresence mode="wait" initial={false}>
          {activeCategory ? (
            <motion.div
              key={activeCategory}
              initial={{ opacity: 0, x: 18 }}
              animate={{ opacity: 1, x: 0 }}
              exit={{ opacity: 0, x: -18 }}
              transition={{ duration: 0.18, ease: [0.16, 1, 0.3, 1] }}
              className="mx-auto w-full max-w-3xl"
            >
              <SettingsSubScreen
                category={activeCategory}
                settings={settings}
                isAppDark={isDark}
                onUpdate={updateSetting}
                onReplaceSettings={(next) => setSettings(next)}
                onResetDefaults={() => {
                  setSettings(DEFAULT_SETTINGS);
                  showToast('Configurações restauradas para o padrão');
                }}
                onToast={showToast}
              />
            </motion.div>
          ) : searchOpen && searchQuery.trim().length > 0 ? (
            <motion.div
              key="search-results"
              initial={{ opacity: 0, y: 6 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0, y: -6 }}
              transition={{ duration: 0.16 }}
              className="mx-auto w-full max-w-3xl"
            >
              {searchResults.length === 0 ? (
                <div className="rounded-2xl border border-[#E2E8F0] bg-white p-8 text-center dark:border-[#3A3A3A] dark:bg-[#2A2A2A]">
                  <Search className="mx-auto h-7 w-7 text-[#94A3B8]" />
                  <p className="mt-3 text-[14.5px] font-semibold text-[#1E1E1E] dark:text-[#F3F4F6]">
                    Nenhuma configuração encontrada
                  </p>
                  <p className="mt-1 text-[12.5px] text-[#64748B] dark:text-[#9CA3AF]">
                    Tente buscar por idiomas, tema, vibração, emojis ou backup.
                  </p>
                </div>
              ) : (
                <AdwPreferencesGroup
                  title={`Resultados para "${searchQuery.trim()}" (${searchResults.length})`}
                >
                  {searchResults.map((item, idx) => (
                    <AdwActionRow
                      key={item.id}
                      icon={<CategoryIcon category={item.id} />}
                      title={item.title}
                      subtitle={`${item.group} · ${item.subtitle}`}
                      onClick={() => {
                        setActiveCategory(item.id);
                        setSearchOpen(false);
                        setSearchQuery('');
                      }}
                      showDivider={idx < searchResults.length - 1}
                    />
                  ))}
                </AdwPreferencesGroup>
              )}
            </motion.div>
          ) : (
            <motion.div
              key="home"
              initial={{ opacity: 0, x: -14 }}
              animate={{ opacity: 1, x: 0 }}
              exit={{ opacity: 0, x: 14 }}
              transition={{ duration: 0.18, ease: [0.16, 1, 0.3, 1] }}
              className="flex flex-col gap-6"
            >
              {/* Top Hero Card */}
              <section className="rounded-3xl border border-[#E2E8F0] bg-[#FFFFFF] p-5 dark:border-[#3A3A3A] dark:bg-[#2A2A2A] sm:p-6">
                <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
                  <div className="min-w-0 flex-1">
                    <div className="flex flex-wrap items-center gap-2.5">
                      <h1 className="text-[19px] font-bold tracking-tight text-[#1E1E1E] dark:text-[#F3F4F6]">
                        ModuBoard Ativo
                      </h1>
                      <span className="inline-flex items-center gap-1.5 rounded-full bg-[#26A269]/12 px-2.5 py-0.5 text-[11.5px] font-semibold text-[#1D7A4F] dark:bg-[#57E389]/16 dark:text-[#8FF0A4]">
                        <CheckCircle2 className="h-3.5 w-3.5" />
                        <span>Ativo no Sistema</span>
                      </span>
                    </div>

                    <p className="mt-1.5 text-[14px] font-semibold text-[#D93870] dark:text-[#FF8BB3]">
                      {primaryLang.name} - {LAYOUT_LABELS[primaryLang.layout]}
                    </p>
                    <p className="mt-0.5 text-[12.5px] text-[#64748B] dark:text-[#9CA3AF]">
                      {settings.multilingualTyping
                        ? 'Digitação multilíngue ativa · Sugestões e gestos prontos'
                        : 'Layout padrão ativo · Operação local com privacidade'}
                    </p>
                  </div>

                  <button
                    type="button"
                    onClick={() => setTestSheetOpen(true)}
                    className="inline-flex h-11 shrink-0 items-center justify-center gap-2 rounded-full bg-[#FF6EA0] px-5 text-[13.5px] font-semibold text-white transition-colors hover:bg-[#E85B8D] active:scale-[0.98]"
                  >
                    <Keyboard className="h-4 w-4" />
                    <span className="whitespace-nowrap">Testar Teclado</span>
                  </button>
                </div>

                {/* Bottom Hero Divider & Quick System Status / Theme Bar */}
                <div className="mt-4 flex flex-wrap items-center justify-between gap-3 border-t border-[#F1F5F9] pt-3.5 text-[12px] text-[#64748B] dark:border-[#363636] dark:text-[#9CA3AF]">
                  <div className="flex flex-wrap items-center gap-2 font-mono tabular-nums">
                    <span>Altura {settings.keyboardHeightPercent}%</span>
                    <span aria-hidden="true">·</span>
                    <span>
                      {settings.vibrateOnKeypress
                        ? `Vibração ${settings.vibrationDurationMs}ms`
                        : 'Sem vibração'}
                    </span>
                    <span aria-hidden="true">·</span>
                    <span>Tema {themeLabels[settings.theme]}</span>
                  </div>

                  {/* Quick 3-mode theme switcher */}
                  <div
                    role="group"
                    aria-label="Alternar tema do aplicativo"
                    className="flex items-center gap-1 rounded-full bg-[#F4F6F9] p-1 dark:bg-[#1E1E1E]"
                  >
                    {(
                      [
                        { id: 'system', label: 'Sistema', icon: Monitor },
                        { id: 'light', label: 'Claro', icon: Sun },
                        { id: 'dark', label: 'Escuro', icon: Moon },
                      ] as const
                    ).map((mode) => {
                      const Icon = mode.icon;
                      const active = settings.theme === mode.id;
                      return (
                        <button
                          key={mode.id}
                          type="button"
                          onClick={() => {
                            updateSetting('theme', mode.id);
                            showToast(`Tema: ${mode.label}`);
                          }}
                          className={`inline-flex h-7 items-center gap-1 rounded-full px-2.5 text-[11px] font-semibold transition-colors ${
                            active
                              ? 'bg-[#FF6EA0] text-white'
                              : 'text-[#64748B] hover:text-[#1E1E1E] dark:text-[#9CA3AF] dark:hover:text-white'
                          }`}
                        >
                          <Icon className="h-3 w-3" />
                          <span>{mode.label}</span>
                        </button>
                      );
                    })}
                  </div>
                </div>
              </section>

              {/* 3 AdwPreferencesGroup Blocks matching HeliBoard hierarchy in ModuDock styling */}
              <div className="grid grid-cols-1 gap-6 lg:grid-cols-2 lg:items-start">
                <div className="flex flex-col gap-6">
                  {/* Grupo 1: Escrita e Idiomas */}
                  <AdwPreferencesGroup title="Escrita e Idiomas">
                    <AdwActionRow
                      icon={<CategoryIcon category="languages" />}
                      title="Idiomas & Layouts"
                      subtitle={languagesSubtitle}
                      onClick={() => setActiveCategory('languages')}
                      showDivider
                    />
                    <AdwActionRow
                      icon={<CategoryIcon category="correction" />}
                      title="Correção de texto"
                      subtitle="Autocorreção, sugestões e capitalização"
                      onClick={() => setActiveCategory('correction')}
                      showDivider
                    />
                    <AdwActionRow
                      icon={<CategoryIcon category="dictionaries" />}
                      title="Dicionários"
                      subtitle="Dicionário pessoal e aprendizado"
                      onClick={() => setActiveCategory('dictionaries')}
                    />
                  </AdwPreferencesGroup>

                  {/* Grupo 2: Visual e Layout do Teclado */}
                  <AdwPreferencesGroup title="Visual e Layout do Teclado">
                    <AdwActionRow
                      icon={<CategoryIcon category="appearance" />}
                      title="Aparência"
                      subtitle="Temas do teclado, bordas e altura"
                      onClick={() => setActiveCategory('appearance')}
                      showDivider
                    />
                    <AdwActionRow
                      icon={<CategoryIcon category="toolbar" />}
                      title="Barra de Ferramentas"
                      subtitle="Atalhos rápidos acima das teclas"
                      onClick={() => setActiveCategory('toolbar')}
                      showDivider
                    />
                    <AdwActionRow
                      icon={<CategoryIcon category="secondary" />}
                      title="Layouts secundários"
                      subtitle="Teclado numérico, símbolos e emojis"
                      onClick={() => setActiveCategory('secondary')}
                      showDivider
                    />
                    <AdwActionRow
                      icon={<CategoryIcon category="modules" />}
                      title="Módulos"
                      subtitle={modulesSubtitle}
                      onClick={() => setActiveCategory('modules')}
                    />
                  </AdwPreferencesGroup>
                </div>

                <div className="flex flex-col gap-6">
                  {/* Grupo 3: Preferências e Sistema */}
                  <AdwPreferencesGroup title="Preferências e Sistema">
                    <AdwActionRow
                      icon={<CategoryIcon category="preferences" />}
                      title="Preferências"
                      subtitle="Som, vibração e gestos de deslizar"
                      onClick={() => setActiveCategory('preferences')}
                      showDivider
                    />
                    <AdwActionRow
                      icon={<CategoryIcon category="advanced" />}
                      title="Avançado"
                      subtitle="Backup, depuração e comportamento"
                      onClick={() => setActiveCategory('advanced')}
                      showDivider
                    />
                    <AdwActionRow
                      icon={<CategoryIcon category="about" />}
                      title="Sobre"
                      subtitle="Versão, licença open-source e créditos"
                      onClick={() => setActiveCategory('about')}
                    />
                  </AdwPreferencesGroup>
                </div>
              </div>
            </motion.div>
          )}
        </AnimatePresence>
      </main>

      {/* Interactive Test Keyboard Bottom Sheet */}
      <KeyboardTestSheet
        open={testSheetOpen}
        settings={settings}
        isAppDark={isDark}
        onClose={() => setTestSheetOpen(false)}
        onCycleLanguage={cycleEnabledLanguage}
        onToggleOneHanded={toggleOneHanded}
        onOpenAppearance={(cat) => setActiveCategory(cat)}
        onLearnWord={handleLearnWord}
        onToast={showToast}
      />

      <ToastBanner message={toast} />
    </div>
  );
}

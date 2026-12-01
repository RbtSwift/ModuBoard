import React from 'react';
import { Check, ChevronRight } from 'lucide-react';
import { ThemeMode } from '../types/keyboard';

export function ModuBoardLogo({ size = 34 }: { size?: number }) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 36 36"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className="shrink-0"
      aria-hidden="true"
    >
      <rect
        width="36"
        height="36"
        rx="10"
        className="fill-[#FF6EA0]"
      />
      <rect
        x="2"
        y="2"
        width="32"
        height="32"
        rx="8.5"
        stroke="white"
        strokeOpacity="0.16"
        strokeWidth="1"
      />
      {/* Top row keys */}
      <rect x="7.5" y="10" width="4.8" height="4.8" rx="1.5" fill="white" fillOpacity="0.96" />
      <rect x="13.5" y="10" width="4.8" height="4.8" rx="1.5" fill="white" fillOpacity="0.96" />
      <rect x="19.5" y="10" width="4.8" height="4.8" rx="1.5" fill="white" fillOpacity="0.96" />
      <rect x="25.5" y="10" width="3" height="4.8" rx="1.4" fill="white" fillOpacity="0.72" />
      {/* Middle row keys */}
      <rect x="7.5" y="16.2" width="4.8" height="4.8" rx="1.5" fill="white" fillOpacity="0.96" />
      <rect x="13.5" y="16.2" width="4.8" height="4.8" rx="1.5" fill="white" fillOpacity="0.96" />
      <rect x="19.5" y="16.2" width="4.8" height="4.8" rx="1.5" fill="white" fillOpacity="0.72" />
      <rect x="25.5" y="16.2" width="3" height="4.8" rx="1.4" fill="white" fillOpacity="0.96" />
      {/* Spacebar */}
      <rect x="9.5" y="22.4" width="17" height="4.2" rx="2.1" fill="white" fillOpacity="0.98" />
    </svg>
  );
}

export function AdwPreferencesGroup({
  title,
  action,
  children,
  className = '',
}: {
  title?: string;
  action?: React.ReactNode;
  children: React.ReactNode;
  className?: string;
}) {
  return (
    <section className={`flex flex-col gap-2.5 ${className}`}>
      {(title || action) && (
        <div className="flex items-center justify-between px-1.5">
          {title && (
            <h2 className="text-[12px] font-semibold tracking-tight text-[#64748B] dark:text-[#9CA3AF]">
              {title}
            </h2>
          )}
          {action}
        </div>
      )}
      <div className="overflow-hidden rounded-2xl border border-[#E2E8F0] bg-[#FFFFFF] dark:border-[#3A3A3A] dark:bg-[#2A2A2A]">
        {children}
      </div>
    </section>
  );
}

export function AdwDivider({ inset = false }: { inset?: boolean }) {
  return (
    <div
      className={`h-px bg-[#F1F5F9] dark:bg-[#363636] ${inset ? 'ml-16' : ''}`}
      aria-hidden="true"
    />
  );
}

export function AdwActionRow({
  icon,
  title,
  subtitle,
  onClick,
  trailing,
  showDivider = false,
}: {
  icon: React.ReactNode;
  title: string;
  subtitle: string;
  onClick: () => void;
  trailing?: React.ReactNode;
  showDivider?: boolean;
}) {
  return (
    <div>
      <button
        type="button"
        onClick={onClick}
        className="group flex min-h-[64px] w-full items-center gap-3.5 px-4 py-3 text-left transition-colors duration-150 hover:bg-[#F4F6F9] active:bg-[#EBF0F5] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-[#FF6EA0] dark:hover:bg-[#303030] dark:active:bg-[#353535] dark:focus-visible:ring-[#FF6EA0]"
      >
        {icon}
        <div className="min-w-0 flex-1">
          <div className="truncate text-[14.5px] font-semibold leading-snug text-[#1E1E1E] dark:text-[#F3F4F6]">
            {title}
          </div>
          <div className="mt-0.5 truncate text-[12px] font-normal text-[#64748B] dark:text-[#9CA3AF]">
            {subtitle}
          </div>
        </div>
        {trailing}
        <div className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-[#F1F5F9] text-[#64748B] transition-transform duration-150 group-hover:translate-x-0.5 dark:bg-[#383838] dark:text-[#9CA3AF]">
          <ChevronRight className="h-4 w-4" strokeWidth={2.2} />
        </div>
      </button>
      {showDivider && <AdwDivider inset />}
    </div>
  );
}

export function AdwSwitch({
  checked,
  onChange,
  disabled = false,
  ariaLabel,
}: {
  checked: boolean;
  onChange: (checked: boolean) => void;
  disabled?: boolean;
  ariaLabel?: string;
}) {
  return (
    <button
      type="button"
      role="switch"
      aria-checked={checked}
      aria-label={ariaLabel}
      disabled={disabled}
      onClick={(e) => {
        e.stopPropagation();
        if (!disabled) onChange(!checked);
      }}
      className={`relative inline-flex h-[28px] w-[50px] shrink-0 cursor-pointer items-center rounded-full p-[3px] transition-colors duration-200 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#FF6EA0] focus-visible:ring-offset-2 focus-visible:ring-offset-white dark:focus-visible:ring-[#FF6EA0] dark:focus-visible:ring-offset-[#2A2A2A] ${
        disabled ? 'cursor-not-allowed opacity-45' : ''
      } ${
        checked
          ? 'bg-[#FF6EA0]'
          : 'bg-[#D5D8DC] dark:bg-[#484848]'
      }`}
    >
      <span
        className={`pointer-events-none block h-[22px] w-[22px] rounded-full bg-white shadow-sm transition-transform duration-200 ease-[cubic-bezier(0.16,1,0.3,1)] ${
          checked ? 'translate-x-[22px]' : 'translate-x-0'
        }`}
      />
    </button>
  );
}

export function AdwSwitchRow({
  title,
  subtitle,
  checked,
  onChange,
  disabled = false,
  showDivider = false,
  icon,
}: {
  title: string;
  subtitle?: string;
  checked: boolean;
  onChange: (checked: boolean) => void;
  disabled?: boolean;
  showDivider?: boolean;
  icon?: React.ReactNode;
}) {
  return (
    <div>
      <div
        role="button"
        tabIndex={disabled ? -1 : 0}
        onClick={() => {
          if (!disabled) onChange(!checked);
        }}
        onKeyDown={(e) => {
          if (!disabled && (e.key === 'Enter' || e.key === ' ')) {
            e.preventDefault();
            onChange(!checked);
          }
        }}
        className={`flex min-h-[60px] w-full items-center justify-between gap-4 px-4 py-3.5 transition-colors duration-150 ${
          disabled
            ? 'cursor-not-allowed opacity-55'
            : 'cursor-pointer hover:bg-[#F4F6F9] dark:hover:bg-[#303030]'
        }`}
      >
        <div className="flex min-w-0 flex-1 items-center gap-3">
          {icon}
          <div className="min-w-0 flex-1">
            <div className="text-[14px] font-semibold leading-snug text-[#1E1E1E] dark:text-[#F3F4F6]">
              {title}
            </div>
            {subtitle && (
              <div className="mt-0.5 text-[12px] leading-snug text-[#64748B] dark:text-[#9CA3AF]">
                {subtitle}
              </div>
            )}
          </div>
        </div>
        <AdwSwitch
          checked={checked}
          onChange={onChange}
          disabled={disabled}
          ariaLabel={title}
        />
      </div>
      {showDivider && <AdwDivider inset={Boolean(icon)} />}
    </div>
  );
}

export function AdwSliderRow({
  title,
  subtitle,
  value,
  min,
  max,
  step = 1,
  unit,
  onChange,
  disabled = false,
  showDivider = false,
}: {
  title: string;
  subtitle?: string;
  value: number;
  min: number;
  max: number;
  step?: number;
  unit: string;
  onChange: (value: number) => void;
  disabled?: boolean;
  showDivider?: boolean;
}) {
  const percent = ((value - min) / Math.max(1, max - min)) * 100;

  return (
    <div>
      <div
        className={`flex flex-col gap-3 px-4 py-3.5 ${
          disabled ? 'pointer-events-none opacity-50' : ''
        }`}
      >
        <div className="flex items-center justify-between gap-3">
          <div className="min-w-0 flex-1">
            <div className="text-[14px] font-semibold text-[#1E1E1E] dark:text-[#F3F4F6]">
              {title}
            </div>
            {subtitle && (
              <div className="mt-0.5 text-[12px] text-[#64748B] dark:text-[#9CA3AF]">
                {subtitle}
              </div>
            )}
          </div>
          <span className="shrink-0 rounded-full bg-[#FF6EA0]/12 px-2.5 py-1 font-mono text-[12px] font-semibold tabular-nums text-[#D93870] dark:bg-[#FF6EA0]/20 dark:text-[#FF8BB3]">
            {value}
            {unit}
          </span>
        </div>
        <div className="relative flex items-center py-1">
          <input
            type="range"
            min={min}
            max={max}
            step={step}
            value={value}
            disabled={disabled}
            onChange={(e) => onChange(Number(e.target.value))}
            aria-label={title}
            className="adw-slider w-full"
            style={{
              background: `linear-gradient(to right, var(--slider-fill, #FF6EA0) ${percent}%, var(--slider-track, rgba(148,163,184,0.28)) ${percent}%)`,
            }}
          />
        </div>
        <div className="flex justify-between font-mono text-[11px] tabular-nums text-[#94A3B8] dark:text-[#6B7280]">
          <span>
            {min}
            {unit}
          </span>
          <span>
            {Math.round((min + max) / 2)}
            {unit}
          </span>
          <span>
            {max}
            {unit}
          </span>
        </div>
      </div>
      {showDivider && <AdwDivider />}
    </div>
  );
}

function ThemeMiniPreview({ light }: { light: boolean }) {
  const bg = light ? '#F5F7FA' : '#1E1E1E';
  const card = light ? '#FFFFFF' : '#2C2C2C';
  const border = light ? '#E2E8F0' : '#333333';
  const accent = light ? 'rgba(255, 110, 160, 0.25)' : 'rgba(255, 110, 160, 0.35)';

  return (
    <div
      className="flex h-full w-full flex-col justify-between p-2"
      style={{ backgroundColor: bg }}
    >
      <div
        className="h-1.5 w-3/4 rounded-sm"
        style={{ backgroundColor: card, border: `1px solid ${border}` }}
      />
      <div className="flex flex-col gap-1">
        <div
          className="h-2.5 w-full rounded-[4px]"
          style={{ backgroundColor: card, border: `1px solid ${border}` }}
        />
        <div
          className="h-2.5 w-2/3 rounded-[4px]"
          style={{ backgroundColor: accent }}
        />
      </div>
    </div>
  );
}

export function ThemeSelector({
  value,
  onChange,
}: {
  value: ThemeMode;
  onChange: (mode: ThemeMode) => void;
}) {
  const options: { id: ThemeMode; label: string }[] = [
    { id: 'system', label: 'Sistema' },
    { id: 'light', label: 'Claro' },
    { id: 'dark', label: 'Escuro' },
  ];

  return (
    <div className="grid grid-cols-3 gap-2.5">
      {options.map((option) => {
        const selected = value === option.id;
        return (
          <button
            key={option.id}
            type="button"
            onClick={() => onChange(option.id)}
            className="group flex flex-col items-center focus-visible:outline-none"
          >
            <div
              className={`relative aspect-[4/3] w-full overflow-hidden rounded-xl transition-all duration-150 ${
                selected
                  ? 'border-2 border-[#FF6EA0]'
                  : 'border border-[#E2E8F0] hover:border-[#94A3B8] dark:border-[#3A3A3A] dark:hover:border-[#6B7280]'
              }`}
            >
              {option.id === 'system' ? (
                <div className="flex h-full w-full">
                  <div className="h-full w-1/2 overflow-hidden">
                    <ThemeMiniPreview light />
                  </div>
                  <div className="h-full w-1/2 overflow-hidden">
                    <ThemeMiniPreview light={false} />
                  </div>
                </div>
              ) : (
                <ThemeMiniPreview light={option.id === 'light'} />
              )}

              {selected && (
                <span className="absolute right-1.5 bottom-1.5 flex h-4 w-4 items-center justify-center rounded-full bg-[#FF6EA0] text-white">
                  <Check className="h-2.5 w-2.5" strokeWidth={3} />
                </span>
              )}
            </div>
            <span
              className={`mt-1.5 text-[11.5px] font-medium ${
                selected
                  ? 'font-semibold text-[#D93870] dark:text-[#FF8BB3]'
                  : 'text-[#64748B] dark:text-[#9CA3AF]'
              }`}
            >
              {option.label}
            </span>
          </button>
        );
      })}
    </div>
  );
}

export function ToastBanner({ message }: { message: string | null }) {
  if (!message) return null;
  return (
    <div className="pointer-events-none fixed inset-x-0 bottom-6 z-50 flex justify-center px-4 pb-[env(safe-area-inset-bottom)]">
      <div className="rounded-full bg-[#1E1E1E]/92 px-4 py-2 text-[12px] font-medium text-white shadow-lg backdrop-blur-md dark:bg-[#F3F4F6]/95 dark:text-[#1E1E1E]">
        {message}
      </div>
    </div>
  );
}

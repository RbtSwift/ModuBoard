import React from 'react';
import {
  Blocks,
  BookOpen,
  Globe,
  Info,
  Keyboard,
  Palette,
  SlidersVertical,
  Wrench,
} from 'lucide-react';
import { CategoryId } from '../types/keyboard';

function TextCorrectionIcon({ className }: { className?: string }) {
  return (
    <svg
      viewBox="0 0 24 24"
      fill="none"
      className={className}
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <path d="M4 16L8.5 5L13 16" />
      <path d="M5.7 12.2H11.3" />
      <path d="M13 18.5L15.8 21L21 15.5" />
    </svg>
  );
}

function ToolbarAngleIcon({ className }: { className?: string }) {
  return (
    <svg
      viewBox="0 0 24 24"
      fill="none"
      className={className}
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <rect x="3" y="5" width="18" height="14" rx="3" />
      <path d="M3 10.5H21" />
      <path d="M7.5 7.8H7.51" />
      <path d="M12 7.8H12.01" />
      <path d="M16.5 7.8H16.51" />
      <path d="M8.5 14.8H15.5" />
    </svg>
  );
}

const CIRCLE_THEMES: Record<
  CategoryId,
  { bg: string; text: string }
> = {
  languages: {
    bg: 'bg-[#3584E4]/14 dark:bg-[#62A0EA]/20',
    text: 'text-[#2868B8] dark:text-[#7EB5F3]',
  },
  correction: {
    bg: 'bg-[#6366F1]/14 dark:bg-[#818CF8]/20',
    text: 'text-[#4F46E5] dark:text-[#A5B4FC]',
  },
  dictionaries: {
    bg: 'bg-[#0891B2]/14 dark:bg-[#22D3EE]/20',
    text: 'text-[#0E7490] dark:text-[#67E8F9]',
  },
  appearance: {
    bg: 'bg-[#D93870]/14 dark:bg-[#F472B6]/20',
    text: 'text-[#B82358] dark:text-[#F9A8D4]',
  },
  toolbar: {
    bg: 'bg-[#E66100]/14 dark:bg-[#FB923C]/20',
    text: 'text-[#C25100] dark:text-[#FFBE6F]',
  },
  secondary: {
    bg: 'bg-[#26A269]/14 dark:bg-[#57E389]/20',
    text: 'text-[#1D7A4F] dark:text-[#8FF0A4]',
  },
  modules: {
    bg: 'bg-[#FF6EA0]/14 dark:bg-[#FF6EA0]/20',
    text: 'text-[#D93870] dark:text-[#FF8BB3]',
  },
  preferences: {
    bg: 'bg-[#0D9488]/14 dark:bg-[#2DD4BF]/20',
    text: 'text-[#0F766E] dark:text-[#5EEAD4]',
  },
  advanced: {
    bg: 'bg-[#64748B]/14 dark:bg-[#94A3B8]/20',
    text: 'text-[#475569] dark:text-[#CBD5E1]',
  },
  about: {
    bg: 'bg-[#3584E4]/14 dark:bg-[#62A0EA]/20',
    text: 'text-[#2868B8] dark:text-[#7EB5F3]',
  },
};

export function CategoryIcon({
  category,
  size = 'md',
}: {
  category: CategoryId;
  size?: 'sm' | 'md';
}) {
  const palette = CIRCLE_THEMES[category];
  const boxClass = size === 'sm' ? 'h-8 w-8' : 'h-9 w-9';
  const iconClass = size === 'sm' ? 'h-4 w-4' : 'h-[18px] w-[18px]';

  const renderGlyph = () => {
    switch (category) {
      case 'languages':
        return <Globe className={iconClass} strokeWidth={2} />;
      case 'correction':
        return <TextCorrectionIcon className={iconClass} />;
      case 'dictionaries':
        return <BookOpen className={iconClass} strokeWidth={2} />;
      case 'appearance':
        return <Palette className={iconClass} strokeWidth={2} />;
      case 'toolbar':
        return <ToolbarAngleIcon className={iconClass} />;
      case 'secondary':
        return <Keyboard className={iconClass} strokeWidth={2} />;
      case 'modules':
        return <Blocks className={iconClass} strokeWidth={2} />;
      case 'preferences':
        return <SlidersVertical className={iconClass} strokeWidth={2} />;
      case 'advanced':
        return <Wrench className={iconClass} strokeWidth={2} />;
      case 'about':
        return <Info className={iconClass} strokeWidth={2} />;
    }
  };

  return (
    <div
      className={`flex shrink-0 items-center justify-center rounded-full ${boxClass} ${palette.bg} ${palette.text}`}
    >
      {renderGlyph()}
    </div>
  );
}

import React from 'react';
import { ActiveTab } from '../types';
import { Smile, Grid, Palette, Activity } from 'lucide-react';

interface BottomNavigationProps {
  activeTab: ActiveTab;
  onTabSelect: (tab: ActiveTab) => void;
  accentColor: string;
}

export const BottomNavigation: React.FC<BottomNavigationProps> = ({
  activeTab,
  onTabSelect,
  accentColor,
}) => {
  const tabs: { id: ActiveTab; label: string; icon: React.ReactNode }[] = [
    { id: 'emoji', label: '元素', icon: <Smile size={18} /> },
    { id: 'patterns', label: '排版', icon: <Grid size={18} /> },
    { id: 'colors', label: '配色', icon: <Palette size={18} /> },
    { id: 'motion', label: '动效', icon: <Activity size={18} /> },
  ];

  return (
    <div className="grid grid-cols-4 border-t border-black/5 dark:border-white/10 bg-white/70 dark:bg-zinc-900/70 backdrop-blur-md">
      {tabs.map((t) => {
        const active = activeTab === t.id;
        return (
          <button
            key={t.id}
            onClick={() => onTabSelect(t.id)}
            className={`flex flex-col items-center justify-center py-2.5 text-[11px] font-semibold transition-colors cursor-pointer ${
              active ? 'text-zinc-900 dark:text-white' : 'text-zinc-400 hover:text-zinc-600'
            }`}
            style={active ? { color: accentColor } : undefined}
          >
            {t.icon}
            <span className="mt-1">{t.label}</span>
          </button>
        );
      })}
    </div>
  );
};

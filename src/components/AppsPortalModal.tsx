import React, { useState } from 'react';
import { Download, ExternalLink, HelpCircle, Monitor, Smartphone, X } from 'lucide-react';
import { I18nStrings } from '../i18n';

interface AppsPortalModalProps {
  isOpen: boolean;
  onClose: () => void;
  t: I18nStrings;
  initialTab?: 'download' | 'tutorial';
}

const RELEASE_BASE = 'https://github.com/lucianross/emoji-wallpaper-studio/releases/latest/download';
const RELEASES_PAGE = 'https://github.com/lucianross/emoji-wallpaper-studio/releases';

export const AppsPortalModal: React.FC<AppsPortalModalProps> = ({
  isOpen,
  onClose,
  t,
  initialTab = 'download',
}) => {
  const [tab, setTab] = useState<'download' | 'tutorial'>(initialTab);

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 backdrop-blur-sm p-4">
      <div className="w-full max-w-lg max-h-[86vh] overflow-y-auto rounded-3xl bg-white text-zinc-900 p-5 shadow-2xl border border-black/10 space-y-4">
        <div className="flex items-center justify-between">
          <h3 className="text-base font-bold">{t.appsModalTitle}</h3>
          <button
            type="button"
            onClick={onClose}
            className="w-8 h-8 rounded-full bg-zinc-100 hover:bg-zinc-200 flex items-center justify-center cursor-pointer"
            aria-label={t.close}
          >
            <X size={16} />
          </button>
        </div>

        <div className="grid grid-cols-2 gap-1.5 bg-zinc-100 p-1 rounded-xl">
          <button
            type="button"
            onClick={() => setTab('download')}
            className={`py-2 rounded-lg text-xs font-semibold flex items-center justify-center gap-1.5 cursor-pointer transition-colors ${
              tab === 'download' ? 'bg-white text-zinc-900 shadow-xs' : 'text-zinc-600'
            }`}
          >
            <Download size={14} /> {t.appsTabDownload}
          </button>
          <button
            type="button"
            onClick={() => setTab('tutorial')}
            className={`py-2 rounded-lg text-xs font-semibold flex items-center justify-center gap-1.5 cursor-pointer transition-colors ${
              tab === 'tutorial' ? 'bg-white text-zinc-900 shadow-xs' : 'text-zinc-600'
            }`}
          >
            <HelpCircle size={14} /> {t.appsTabTutorial}
          </button>
        </div>

        {tab === 'download' ? (
          <div className="space-y-3">
            <div className="rounded-2xl border border-zinc-200 p-4 flex items-center justify-between gap-3">
              <div className="flex items-start gap-3">
                <div className="w-10 h-10 rounded-xl bg-emerald-50 text-emerald-700 flex items-center justify-center shrink-0">
                  <Smartphone size={20} />
                </div>
                <div>
                  <div className="text-sm font-bold">{t.androidTitle}</div>
                  <div className="text-xs text-zinc-500 mt-0.5">{t.androidDesc}</div>
                </div>
              </div>
              <a
                href={`${RELEASE_BASE}/EmojiWallpaper-Android-v2.5.5.apk`}
                target="_blank"
                rel="noopener noreferrer"
                className="px-3 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold shrink-0"
              >
                {t.androidBtn}
              </a>
            </div>

            <div className="rounded-2xl border border-zinc-200 p-4 flex items-center justify-between gap-3">
              <div className="flex items-start gap-3">
                <div className="w-10 h-10 rounded-xl bg-sky-50 text-sky-700 flex items-center justify-center shrink-0">
                  <Monitor size={20} />
                </div>
                <div>
                  <div className="text-sm font-bold">{t.windowsTitle}</div>
                  <div className="text-xs text-zinc-500 mt-0.5">{t.windowsDesc}</div>
                </div>
              </div>
              <a
                href={`${RELEASE_BASE}/EmojiWallpaper-Win-v2.5.6.zip`}
                target="_blank"
                rel="noopener noreferrer"
                className="px-3 py-2 rounded-xl bg-sky-600 hover:bg-sky-700 text-white text-xs font-semibold shrink-0"
              >
                {t.windowsBtn}
              </a>
            </div>

            <a
              href={RELEASES_PAGE}
              target="_blank"
              rel="noopener noreferrer"
              className="flex items-center justify-center gap-1.5 text-xs font-medium text-zinc-500 hover:text-zinc-800 pt-1"
            >
              {t.allReleases} <ExternalLink size={12} />
            </a>
          </div>
        ) : (
          <div className="space-y-3 text-xs text-zinc-700">
            <div className="rounded-2xl bg-zinc-50 p-3.5 space-y-1.5">
              <div className="font-bold text-zinc-900">{t.tutorialWebTitle}</div>
              <ul className="list-disc pl-4 space-y-1">
                {t.tutorialWebItems.map((line, i) => (
                  <li key={i}>{line}</li>
                ))}
              </ul>
            </div>
            <div className="rounded-2xl bg-zinc-50 p-3.5 space-y-1.5">
              <div className="font-bold text-zinc-900">{t.tutorialWinTitle}</div>
              <ul className="list-disc pl-4 space-y-1">
                {t.tutorialWinItems.map((line, i) => (
                  <li key={i}>{line}</li>
                ))}
              </ul>
            </div>
            <div className="rounded-2xl bg-zinc-50 p-3.5 space-y-1.5">
              <div className="font-bold text-zinc-900">{t.tutorialAndroidTitle}</div>
              <ul className="list-disc pl-4 space-y-1">
                {t.tutorialAndroidItems.map((line, i) => (
                  <li key={i}>{line}</li>
                ))}
              </ul>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

import React, { useEffect, useState } from 'react';
import { ArrowRight, ExternalLink, Eye, EyeOff, Shield, X } from 'lucide-react';
import { CookieBadge } from './VetoLogo';

const VT_API_KEY_URL = 'https://www.virustotal.com/gui/my-apikey';

interface IntroScreenProps {
  apiKeySaved: boolean;
  onSaveApiKey: (key: string) => void;
  onContinue: () => void;
}

export const IntroScreen: React.FC<IntroScreenProps> = ({
  apiKeySaved,
  onSaveApiKey,
  onContinue,
}) => {
  const [key, setKey] = useState('');
  const [keyVisible, setKeyVisible] = useState(false);

  // Regular launch when key is already saved: splash animation then auto-continue
  useEffect(() => {
    if (!apiKeySaved) return;
    const timer = window.setTimeout(() => {
      onContinue();
    }, 1100);
    return () => window.clearTimeout(timer);
  }, [apiKeySaved, onContinue]);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!key.trim()) return;
    onSaveApiKey(key.trim());
    onContinue();
  };

  return (
    <div className="min-h-screen flex flex-col items-center justify-between px-6 py-10 bg-[var(--vt-bg)] text-[var(--vt-on-bg)]">
      <div className="flex-1 flex flex-col items-center justify-center max-w-md w-full text-center">
        {/* Radar Rings + CookieShape Aurora Logo */}
        <div className="relative flex items-center justify-center w-44 h-44 mb-7">
          <span
            aria-hidden="true"
            className="animate-radar-1 absolute inset-0 rounded-full border-2 border-[var(--vt-primary)]/45"
          />
          <span
            aria-hidden="true"
            className="animate-radar-2 absolute inset-0 rounded-full border-2 border-[var(--vt-primary)]/45"
          />
          <span
            aria-hidden="true"
            className="animate-radar-3 absolute inset-0 rounded-full border-2 border-[var(--vt-primary)]/45"
          />
          <CookieBadge size={118} spin>
            <Shield className="w-14 h-14 text-white fill-white/15" strokeWidth={2} />
          </CookieBadge>
        </div>

        <h1 className="text-4xl font-extrabold tracking-tight text-[var(--vt-on-surface)]">
          Sentinel
        </h1>
        <p className="mt-2.5 text-base text-[var(--vt-on-surface-variant)] leading-relaxed">
          The open source VirusTotal client.
          <br />
          Scan files, links, and app hashes against 70+ engines.
        </p>

        {apiKeySaved && (
          <button
            type="button"
            onClick={onContinue}
            className="mt-8 inline-flex items-center gap-2 px-5 py-2.5 rounded-xl text-sm font-semibold text-[var(--vt-primary)] hover:bg-[var(--vt-primary-container)]/50 transition-colors"
          >
            <span>Open Dashboard</span>
            <ArrowRight className="w-4 h-4" />
          </button>
        )}
      </div>

      {!apiKeySaved && (
        <form
          onSubmit={handleSubmit}
          className="w-full max-w-md space-y-3 pt-4"
        >
          <p className="text-sm text-[var(--vt-on-surface-variant)] text-center leading-relaxed">
            Add your free VirusTotal API key to start scanning. Create a free account, open your
            profile menu (top-right) and choose &ldquo;API key&rdquo;, then paste it below.
          </p>

          <div className="flex justify-center">
            <a
              href={VT_API_KEY_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-2 px-3 py-1.5 rounded-lg text-sm font-bold text-[var(--vt-primary)] hover:bg-[var(--vt-primary-container)]/40 transition-colors"
            >
              <ExternalLink className="w-4 h-4" />
              <span>Get your API key</span>
            </a>
          </div>

          <div className="relative">
            <input
              type={keyVisible ? 'text' : 'password'}
              value={key}
              onChange={(e) => setKey(e.target.value)}
              placeholder="VirusTotal API key"
              autoComplete="off"
              spellCheck={false}
              aria-label="VirusTotal API key"
              className="w-full rounded-2xl border border-[var(--vt-outline-variant)] bg-[var(--vt-surface)] px-4 py-3.5 pr-20 text-sm text-[var(--vt-on-surface)] placeholder:text-[var(--vt-outline)] focus:outline-none focus:ring-2 focus:ring-[var(--vt-primary)]"
            />
            <div className="absolute right-2 top-1/2 -translate-y-1/2 flex items-center gap-1">
              <button
                type="button"
                onClick={() => setKeyVisible((v) => !v)}
                aria-label={keyVisible ? 'Hide key' : 'Show key'}
                className="p-2 rounded-xl text-[var(--vt-on-surface-variant)] hover:bg-[var(--vt-surface-high)] transition-colors"
              >
                {keyVisible ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
              </button>
              {key.length > 0 && (
                <button
                  type="button"
                  onClick={() => setKey('')}
                  aria-label="Clear key"
                  className="p-2 rounded-xl text-[var(--vt-on-surface-variant)] hover:bg-[var(--vt-surface-high)] transition-colors"
                >
                  <X className="w-4 h-4" />
                </button>
              )}
            </div>
          </div>

          <button
            type="submit"
            disabled={!key.trim()}
            className="w-full aurora-bg text-white font-bold py-3.5 px-6 rounded-2xl inline-flex items-center justify-center gap-2 shadow-sm disabled:opacity-45 disabled:cursor-not-allowed hover:opacity-95 transition-opacity"
          >
            <span>Get started</span>
            <ArrowRight className="w-4 h-4" />
          </button>

          <button
            type="button"
            onClick={onContinue}
            className="w-full py-2.5 text-sm font-semibold text-[var(--vt-on-surface-variant)] hover:text-[var(--vt-on-surface)] transition-colors"
          >
            Skip for now
          </button>
        </form>
      )}
    </div>
  );
};

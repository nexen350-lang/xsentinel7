import React from 'react';
import { Shield } from 'lucide-react';

interface CookieBadgeProps {
  size?: number;
  spin?: boolean;
  className?: string;
  children?: React.ReactNode;
}

/**
 * 12-scallop Material 3 Expressive "CookieShape" seal with Veto Aurora gradient.
 */
export const CookieBadge: React.FC<CookieBadgeProps> = ({
  size = 120,
  spin = false,
  className = '',
  children,
}) => {
  // Precompute 12-scallop polar polygon path: r(theta) = R * (1 + 0.08 * cos(12 * theta))
  const points = React.useMemo(() => {
    const cx = 50;
    const cy = 50;
    const amp = 0.08;
    const baseR = 48 / (1 + amp);
    const steps = 180;
    const coords: string[] = [];
    for (let i = 0; i <= steps; i++) {
      const t = (i / steps) * Math.PI * 2;
      const r = baseR * (1 + amp * Math.cos(12 * t));
      const x = cx + r * Math.cos(t);
      const y = cy + r * Math.sin(t);
      coords.push(`${i === 0 ? 'M' : 'L'}${x.toFixed(2)},${y.toFixed(2)}`);
    }
    return coords.join(' ') + ' Z';
  }, []);

  const gradId = React.useId();

  return (
    <div
      className={`relative inline-flex items-center justify-center shrink-0 ${className}`}
      style={{ width: size, height: size }}
    >
      <svg
        viewBox="0 0 100 100"
        className={`w-full h-full ${spin ? 'animate-spin-slow' : ''}`}
        aria-hidden="true"
      >
        <defs>
          <linearGradient id={gradId} x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#4D54D8" />
            <stop offset="55%" stopColor="#9B2F87" />
            <stop offset="100%" stopColor="#00697A" />
          </linearGradient>
        </defs>
        <path d={points} fill={`url(#${gradId})`} />
      </svg>
      <div className="absolute inset-0 flex items-center justify-center">
        {children ?? <Shield className="text-white" style={{ width: size * 0.48, height: size * 0.48 }} />}
      </div>
    </div>
  );
};

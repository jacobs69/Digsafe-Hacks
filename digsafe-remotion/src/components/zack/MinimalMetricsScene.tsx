import React from 'react';
import {interpolate, spring, useCurrentFrame, useVideoConfig} from 'remotion';

const METRICS = [
  {num: '01', label: 'DIGS PER CORRIDOR', before: '5x', after: '1x', pct: 0.2, accent: '#9BE12C'},
  {num: '02', label: 'PEAK COMMUTE TIME', before: '45m', after: '16m', pct: 0.36, accent: '#FACC15'},
  {num: '03', label: 'SHARED VISIBILITY', before: '0%', after: '100%', pct: 1.0, accent: '#38BDF8'},
  {num: '04', label: 'VERIFIED SIGN-OFF', before: 'NONE', after: '3-PHOTO QC', pct: 1.0, accent: '#10B981'},
] as const;

export const MinimalMetricsScene: React.FC = () => {
  const frame = useCurrentFrame();
  const {fps} = useVideoConfig();

  return (
    <div
      style={{
        width: '100%',
        height: '100%',
        background: '#090C12',
        padding: '100px 64px',
        display: 'flex',
        flexDirection: 'column',
        justifyContent: 'space-between',
        fontFamily: 'Inter, system-ui, sans-serif',
        boxSizing: 'border-box',
      }}
    >
      {/* Top minimal header */}
      <div style={{borderBottom: '1px solid rgba(255,255,255,0.16)', paddingBottom: 26}}>
        <div style={{color: '#FACC15', fontWeight: 800, fontSize: 22, letterSpacing: 3, marginBottom: 16}}>
          MINIMAL GRAPHICS · IMPACT
        </div>
        <div style={{color: '#FFFFFF', fontWeight: 900, fontSize: 64, lineHeight: 1.04}}>
          The Math Behind
          <br />
          <span style={{color: '#9BE12C'}}>One Shared Dig.</span>
        </div>
      </div>

      {/* Ultra-clean hairline metric rows */}
      <div style={{display: 'flex', flexDirection: 'column', gap: 44}}>
        {METRICS.map((m, idx) => {
          const delay = idx * 14;
          const enter = spring({frame: Math.max(0, frame - delay), fps, config: {damping: 16, stiffness: 100}});
          const barW = interpolate(Math.max(0, frame - delay - 8), [0, 32], [0, m.pct * 100], {
            extrapolateRight: 'clamp',
          });
          return (
            <div
              key={m.num}
              style={{
                opacity: enter,
                transform: `translateX(${(1 - enter) * -36}px)`,
                display: 'flex',
                flexDirection: 'column',
                gap: 14,
                borderBottom: '1px solid rgba(255,255,255,0.12)',
                paddingBottom: 28,
              }}
            >
              <div style={{display: 'flex', justifyContent: 'space-between', alignItems: 'baseline'}}>
                <div style={{display: 'flex', alignItems: 'baseline', gap: 22}}>
                  <span style={{color: '#475569', fontWeight: 900, fontSize: 38}}>{m.num}</span>
                  <span style={{color: '#CBD5E1', fontWeight: 700, fontSize: 26, letterSpacing: 2}}>{m.label}</span>
                </div>
                <div style={{display: 'flex', alignItems: 'center', gap: 16}}>
                  <span style={{color: '#64748B', fontWeight: 700, fontSize: 28, textDecoration: 'line-through'}}>
                    {m.before}
                  </span>
                  <span style={{color: m.accent, fontWeight: 900, fontSize: 44}}>{m.after}</span>
                </div>
              </div>
              <div style={{width: '100%', height: 10, background: 'rgba(255,255,255,0.08)', borderRadius: 999, overflow: 'hidden'}}>
                <div style={{width: `${barW}%`, height: '100%', background: m.accent, borderRadius: 999}} />
              </div>
            </div>
          );
        })}
      </div>

      {/* Bottom tagline */}
      <div style={{display: 'flex', justifyContent: 'space-between', alignItems: 'center', color: '#94A3B8', fontSize: 24, fontWeight: 700, letterSpacing: 2}}>
        <span>DIGSAFE ENGINE</span>
        <span style={{color: '#9BE12C'}}>ZERO SILOS</span>
      </div>
    </div>
  );
};

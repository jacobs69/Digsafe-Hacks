import React from 'react';
import {interpolate, useCurrentFrame} from 'remotion';

const NODES = [
  {x: 190, y: 1220, name: 'DADAR B.A. RD'},
  {x: 420, y: 940, name: 'S.V. RD BANDRA'},
  {x: 680, y: 740, name: 'LINKING RD KHAR'},
  {x: 840, y: 470, name: 'ANDHERI LINK RD'},
  {x: 780, y: 1090, name: 'KURLA LBS'},
] as const;

export const MapRouteScene: React.FC = () => {
  const frame = useCurrentFrame();

  // Animated route draw progress (0 -> 1)
  const drawA = interpolate(frame, [0, 50], [0, 1], {extrapolateRight: 'clamp'});
  const drawC = interpolate(frame, [60, 125], [0, 1], {extrapolateLeft: 'clamp', extrapolateRight: 'clamp'});
  const planSwitch = frame >= 60;
  const pulse = 0.5 + 0.5 * Math.sin(frame * 0.25);

  return (
    <div
      style={{
        width: '100%',
        height: '100%',
        position: 'relative',
        background: '#070A10',
        fontFamily: 'Inter, system-ui, sans-serif',
        overflow: 'hidden',
      }}
    >
      {/* Animated glowing Mumbai corridor SVG map */}
      <svg width="1080" height="1920" viewBox="0 0 1080 1920" style={{position: 'absolute', inset: 0}}>
        {/* Subtle map grid */}
        {Array.from({length: 14}).map((_, i) => (
          <line key={`h${i}`} x1="0" y1={i * 150} x2="1080" y2={i * 150} stroke="rgba(148,163,184,0.08)" strokeWidth="1.5" />
        ))}
        {Array.from({length: 9}).map((_, i) => (
          <line key={`v${i}`} x1={i * 135} y1="0" x2={i * 135} y2="1920" stroke="rgba(148,163,184,0.08)" strokeWidth="1.5" />
        ))}

        {/* Stylized coastline band */}
        <path d="M 0 380 Q 160 660 110 1020 T 140 1650 L 0 1920 L 0 380 Z" fill="rgba(14,165,233,0.12)" />

        {/* Base dark road network */}
        <path d="M 190 1220 L 420 940 L 680 740 L 840 470" fill="none" stroke="#1E293B" strokeWidth="16" strokeLinecap="round" />
        <path d="M 190 1220 Q 520 1240 780 1090 Q 860 880 840 470" fill="none" stroke="#1E293B" strokeWidth="14" strokeLinecap="round" />

        {/* Plan A — Blocked red direct corridor */}
        <path
          d="M 190 1220 L 420 940 L 680 740 L 840 470"
          fill="none"
          stroke="#EF4444"
          strokeWidth={planSwitch ? 8 : 14}
          strokeDasharray="1200"
          strokeDashoffset={1200 * (1 - drawA)}
          strokeLinecap="round"
          opacity={planSwitch ? 0.38 : 1}
        />

        {/* Plan C — Smooth glowing Lime/Emerald joint-dig bypass */}
        {drawC > 0 && (
          <path
            d="M 190 1220 Q 520 1240 780 1090 Q 860 880 840 470"
            fill="none"
            stroke="#9BE12C"
            strokeWidth="14"
            strokeDasharray="1400"
            strokeDashoffset={1400 * (1 - drawC)}
            strokeLinecap="round"
          />
        )}

        {/* Conflict pin at Bandra S.V. Road */}
        <circle cx="420" cy="940" r={24 + pulse * 18} fill="rgba(239,68,68,0.28)" stroke="#EF4444" strokeWidth="4" />
        <circle cx="420" cy="940" r="14" fill="#EF4444" />

        {/* Corridor nodes */}
        {NODES.map((n) => (
          <g key={n.name}>
            <circle cx={n.x} cy={n.y} r="10" fill={planSwitch && n.name === 'KURLA LBS' ? '#9BE12C' : '#FFFFFF'} />
            <text
              x={n.x + 22}
              y={n.y + 8}
              fill="#F8FAFC"
              fontSize="22"
              fontWeight="800"
              fontFamily="Inter, system-ui, sans-serif"
            >
              {n.name}
            </text>
          </g>
        ))}
      </svg>

      {/* Top Header */}
      <div style={{position: 'absolute', top: 96, left: 60, right: 60}}>
        <div style={{color: '#FACC15', fontWeight: 800, fontSize: 22, letterSpacing: 3, marginBottom: 14}}>
          MAP ROUTE · WHAT-IF SIMULATOR
        </div>
        <div style={{color: '#FFFFFF', fontWeight: 900, fontSize: 60, lineHeight: 1.05}}>
          {planSwitch ? (
            <>
              Plan C Bypass.
              <br />
              <span style={{color: '#9BE12C'}}>Lowest Disruption.</span>
            </>
          ) : (
            <>
              Plan A Blocked.
              <br />
              <span style={{color: '#EF4444'}}>Spillover Detected.</span>
            </>
          )}
        </div>
      </div>

      {/* Bottom Comparison Strip */}
      <div
        style={{
          position: 'absolute',
          bottom: 108,
          left: 58,
          right: 58,
          display: 'flex',
          gap: 18,
        }}
      >
        {[
          {plan: 'PLAN A', risk: '98 HIGH', desc: 'Original dates', col: '#EF4444', active: !planSwitch},
          {plan: 'PLAN B', risk: '98 MED', desc: 'Shifted slot', col: '#F59E0B', active: false},
          {plan: 'PLAN C', risk: '85 LOW', desc: 'Joint dig route', col: '#9BE12C', active: planSwitch},
        ].map((c) => (
          <div
            key={c.plan}
            style={{
              flex: 1,
              padding: '22px 18px',
              borderRadius: 18,
              background: 'rgba(10,14,24,0.92)',
              border: `2px solid ${c.active ? c.col : 'rgba(255,255,255,0.16)'}`,
              transform: c.active ? 'translateY(-10px)' : 'none',
              textAlign: 'center',
            }}
          >
            <div style={{color: c.col, fontWeight: 900, fontSize: 24, letterSpacing: 1.5}}>{c.plan}</div>
            <div style={{color: '#FFFFFF', fontWeight: 900, fontSize: 30, marginTop: 6}}>{c.risk}</div>
            <div style={{color: '#94A3B8', fontWeight: 600, fontSize: 20, marginTop: 6}}>{c.desc}</div>
          </div>
        ))}
      </div>
    </div>
  );
};

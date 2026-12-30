import React from 'react';
import {spring, useCurrentFrame, useVideoConfig} from 'remotion';
import {BRAND} from '../config';
import {Road3DScene} from './Road3DScene';

const ROLES = [
  {name: 'Citizen', color: BRAND.emerald},
  {name: 'Utility Co.', color: BRAND.cyan},
  {name: 'BMC Official', color: BRAND.lime},
  {name: 'Auditor', color: BRAND.coral},
  {name: 'Traffic Police', color: BRAND.amber},
];

export const FinaleScene: React.FC = () => {
  const frame = useCurrentFrame();
  const {fps} = useVideoConfig();

  const pop = spring({frame, fps, config: {damping: 14, stiffness: 85}});

  return (
    <div
      style={{
        width: '100%',
        height: '100%',
        position: 'relative',
        overflow: 'hidden',
        fontFamily: 'Inter, system-ui, sans-serif',
      }}
    >
      {/* Animated 3D smart-trench backdrop */}
      <Road3DScene mode="backdrop" />

      {/* Glass dark scrim for razor-sharp end card */}
      <div
        style={{
          position: 'absolute',
          inset: 0,
          background:
            'radial-gradient(circle at 50% 45%, rgba(10,16,38,0.62) 0%, rgba(6,10,24,0.9) 100%)',
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          justifyContent: 'center',
          padding: '0 64px',
          textAlign: 'center',
          gap: 32,
        }}
      >
        <div
          style={{
            padding: '12px 28px',
            borderRadius: 999,
            border: `2px solid ${BRAND.lime}`,
            background: 'rgba(155,225,44,0.16)',
            color: BRAND.lime,
            fontWeight: 800,
            fontSize: 24,
            letterSpacing: 3,
            transform: `scale(${0.85 + pop * 0.15})`,
          }}
        >
          OPENVERSE &apos;26 · ROUND 2
        </div>

        <div
          style={{
            color: BRAND.white,
            fontWeight: 900,
            fontSize: 126,
            letterSpacing: -3,
            lineHeight: 0.95,
            textShadow: `0 0 60px ${BRAND.lime}44`,
            transform: `scale(${0.82 + pop * 0.18})`,
          }}
        >
          DIG<span style={{color: BRAND.lime}}>SAFE</span>
        </div>

        <div
          style={{
            color: '#E2E8F0',
            fontWeight: 800,
            fontSize: 34,
            letterSpacing: 5,
          }}
        >
          ONE ROAD · ONE PLAN · ONE DIG
        </div>

        <div
          style={{
            display: 'flex',
            flexWrap: 'wrap',
            justifyContent: 'center',
            gap: 14,
            marginTop: 12,
          }}
        >
          {ROLES.map((r) => (
            <div
              key={r.name}
              style={{
                padding: '12px 22px',
                borderRadius: 999,
                background: 'rgba(17,26,58,0.9)',
                border: `2px solid ${r.color}`,
                color: BRAND.white,
                fontWeight: 700,
                fontSize: 24,
              }}
            >
              {r.name}
            </div>
          ))}
        </div>

        <div
          style={{
            marginTop: 32,
            width: '100%',
            padding: '34px 40px',
            borderRadius: 28,
            background: 'rgba(10,16,38,0.92)',
            borderTop: `6px solid ${BRAND.lime}`,
            boxShadow: '0 24px 64px rgba(0,0,0,0.6)',
            display: 'flex',
            flexDirection: 'column',
            gap: 12,
          }}
        >
          <div style={{color: BRAND.lime, fontWeight: 800, fontSize: 24, letterSpacing: 2.5}}>
            TEAM BUG SMASHERS
          </div>
          <div style={{color: BRAND.white, fontWeight: 700, fontSize: 32}}>
            Guru Nanak Institute of Management Studies
          </div>
          <div style={{color: '#CBD5E1', fontWeight: 600, fontSize: 28}}>
            &amp; Bhartiya Vidyapeeth · Mumbai
          </div>
          <div style={{color: BRAND.slate, fontWeight: 500, fontSize: 23, marginTop: 8}}>
            Kotlin · Jetpack Compose · Firebase · OpenStreetMap · Gemini AI
          </div>
        </div>
      </div>
    </div>
  );
};

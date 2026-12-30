import React from 'react';
import {spring, useCurrentFrame, useVideoConfig} from 'remotion';

const LAYERS = [
  {id: 'L5', title: 'SURFACE & TRAFFIC', desc: 'Plan A / B / C diversions · ambulance priority', color: '#F59E0B'},
  {id: 'L4', title: 'CITIZEN LIVE GIS', desc: 'OpenStreetMap · photo reports · 5 languages', color: '#10B981'},
  {id: 'L3', title: 'OVERLAP + AI ENGINE', desc: 'Date clash detection · Gemini tender estimates', color: '#9BE12C'},
  {id: 'L2', title: 'SHARED UTILITY TRENCH', desc: 'Water · Power · Gas · Fibre · Sewer aligned', color: '#38BDF8'},
  {id: 'L1', title: 'AUDIT & 3-PHOTO QC', desc: 'Firestore sync · immutable logs · verified score', color: '#EF4444'},
] as const;

export const BreakdownStackScene: React.FC = () => {
  const frame = useCurrentFrame();
  const {fps} = useVideoConfig();

  const explode = spring({frame: Math.max(0, frame - 8), fps, config: {damping: 16, stiffness: 65}});

  return (
    <div
      style={{
        width: '100%',
        height: '100%',
        background: 'radial-gradient(circle at 50% 45%, #121829 0%, #090C12 72%)',
        padding: '96px 58px',
        display: 'flex',
        flexDirection: 'column',
        justifyContent: 'space-between',
        fontFamily: 'Inter, system-ui, sans-serif',
        boxSizing: 'border-box',
      }}
    >
      <div>
        <div style={{color: '#FACC15', fontWeight: 800, fontSize: 22, letterSpacing: 3, marginBottom: 14}}>
          SYSTEM BREAKDOWN · EXPLODED VIEW
        </div>
        <div style={{color: '#FFFFFF', fontWeight: 900, fontSize: 60, lineHeight: 1.05}}>
          5 Layers That Stop
          <br />
          <span style={{color: '#9BE12C'}}>Repeat Digging.</span>
        </div>
      </div>

      {/* Exploded isometric stacked layers */}
      <div
        style={{
          display: 'flex',
          flexDirection: 'column',
          gap: 18 + explode * 22,
          marginTop: 20,
          marginBottom: 20,
        }}
      >
        {LAYERS.map((layer, idx) => {
          const itemSpring = spring({
            frame: Math.max(0, frame - idx * 10),
            fps,
            config: {damping: 15, stiffness: 95},
          });
          return (
            <div
              key={layer.id}
              style={{
                display: 'flex',
                alignItems: 'center',
                gap: 24,
                padding: '28px 30px',
                background: 'rgba(17,24,39,0.92)',
                border: `2px solid ${layer.color}`,
                borderLeft: `10px solid ${layer.color}`,
                borderRadius: 18,
                transform: `perspective(900px) rotateX(${explode * 10}deg) translateY(${(1 - itemSpring) * 60}px)`,
                opacity: itemSpring,
                boxShadow: `0 18px 38px rgba(0,0,0,0.5), 0 0 24px ${layer.color}22`,
              }}
            >
              <div
                style={{
                  minWidth: 74,
                  height: 74,
                  borderRadius: 14,
                  background: `${layer.color}22`,
                  border: `2px solid ${layer.color}`,
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  color: layer.color,
                  fontWeight: 900,
                  fontSize: 30,
                }}
              >
                {layer.id}
              </div>
              <div style={{display: 'flex', flexDirection: 'column', gap: 6}}>
                <div style={{color: '#FFFFFF', fontWeight: 900, fontSize: 28, letterSpacing: 1.2}}>
                  {layer.title}
                </div>
                <div style={{color: '#CBD5E1', fontWeight: 500, fontSize: 24}}>
                  {layer.desc}
                </div>
              </div>
            </div>
          );
        })}
      </div>

      {/* Horizontal role flow pill */}
      <div
        style={{
          padding: '20px 24px',
          borderRadius: 16,
          background: 'rgba(255,255,255,0.05)',
          border: '1px solid rgba(255,255,255,0.16)',
          color: '#E2E8F0',
          fontWeight: 800,
          fontSize: 22,
          textAlign: 'center',
          letterSpacing: 1.2,
        }}
      >
        CITIZEN → UTILITY → BMC → AUDITOR → TRAFFIC
      </div>
    </div>
  );
};

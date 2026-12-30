import React from 'react';
import {ThreeCanvas} from '@remotion/three';
import {interpolate, spring, useCurrentFrame, useVideoConfig} from 'remotion';
import {VIDEO_HEIGHT, VIDEO_WIDTH} from '../../config';

const PIPES = [
  {name: 'WATER 600mm', color: '#38BDF8', cy: -0.95, cz: 0.25, ca: 0.34, ty: -0.92, tz: 1.55},
  {name: 'POWER 33kV', color: '#FACC15', cy: -1.35, cz: 1.1, ca: -0.4, ty: -1.26, tz: 1.38},
  {name: 'GAS MAIN', color: '#FB923C', cy: -1.68, cz: 1.75, ca: 0.26, ty: -1.6, tz: 1.2},
  {name: 'FIBRE OPTIC', color: '#C084FC', cy: -2.02, cz: 0.5, ca: -0.29, ty: -1.94, tz: 1.04},
  {name: 'SEWER LINE', color: '#34D399', cy: -2.35, cz: 1.55, ca: 0.16, ty: -2.28, tz: 0.88},
] as const;

const XRayBlock: React.FC<{mode: 'xray-chaos' | 'xray-lock'}> = ({mode}) => {
  const frame = useCurrentFrame();
  const {fps} = useVideoConfig();

  const lockProgress =
    mode === 'xray-chaos'
      ? 0
      : spring({frame: Math.max(0, frame - 16), fps, config: {damping: 14, stiffness: 80}});

  const yaw =
    mode === 'xray-chaos'
      ? interpolate(frame, [0, 210], [-0.4, 0.35])
      : interpolate(frame, [0, 240], [0.42, -0.22]);

  const pulse = 0.5 + 0.5 * Math.sin(frame * 0.22);
  const accent = mode === 'xray-chaos' ? '#EF4444' : '#FACC15';

  return (
    <group rotation={[0.08, yaw * 0.45, 0]} position={[0, -0.1, 0]}>
      <ambientLight intensity={0.7} color="#E2E8F0" />
      <directionalLight position={[5, 8, 6]} intensity={1.5} color="#FFFFFF" />
      <pointLight position={[0, -1.5, 4.5]} intensity={2.4 + pulse} color={accent} distance={14} />

      {/* Translucent X-Ray Earth Cutaway */}
      <mesh position={[0, -1.75, 0]}>
        <boxGeometry args={[8.8, 2.75, 4.2]} />
        <meshStandardMaterial
          color="#0F172A"
          transparent
          opacity={mode === 'xray-chaos' ? 0.58 : 0.72}
          roughness={0.35}
          metalness={0.3}
        />
      </mesh>

      {/* Wireframe X-Ray outer cage */}
      <mesh position={[0, -1.75, 0]}>
        <boxGeometry args={[8.85, 2.8, 4.25]} />
        <meshBasicMaterial color={accent} wireframe transparent opacity={0.28} />
      </mesh>

      {/* Smart Locked Steel-Glass Sleeve (appears in lock mode) */}
      {lockProgress > 0.04 && (
        <group scale={[0.35 + lockProgress * 0.65, 1, 1]}>
          <mesh position={[0, -1.62, 0.5]}>
            <boxGeometry args={[8.9, 1.92, 2.2]} />
            <meshStandardMaterial
              color="#0D2818"
              transparent
              opacity={0.42 * lockProgress}
              roughness={0.12}
              metalness={0.6}
            />
          </mesh>
          <mesh position={[0, -0.66, 2.13]}>
            <boxGeometry args={[8.9, 0.09, 0.09]} />
            <meshStandardMaterial color="#9BE12C" emissive="#9BE12C" emissiveIntensity={1.6} />
          </mesh>
          <mesh position={[0, -2.58, 2.13]}>
            <boxGeometry args={[8.9, 0.09, 0.09]} />
            <meshStandardMaterial color="#9BE12C" emissive="#9BE12C" emissiveIntensity={1.2} />
          </mesh>
        </group>
      )}

      {/* Underground Pipes */}
      {PIPES.map((p, i) => {
        const y = interpolate(lockProgress, [0, 1], [p.cy, p.ty]);
        const z = interpolate(lockProgress, [0, 1], [p.cz, p.tz]);
        const rz = interpolate(lockProgress, [0, 1], [p.ca, 0]);
        return (
          <group key={p.name} position={[0, y, z]} rotation={[0, rz * 0.5, rz]}>
            <mesh rotation={[0, 0, Math.PI / 2]}>
              <cylinderGeometry args={[0.15, 0.15, 9.2, 20]} />
              <meshStandardMaterial
                color={p.color}
                emissive={p.color}
                emissiveIntensity={0.45 + (mode === 'xray-lock' ? 0.3 : 0.1)}
                metalness={0.4}
                roughness={0.22}
              />
            </mesh>
            {/* Glowing conflict spark sphere on chaos mode */}
            {mode === 'xray-chaos' && i < 3 && (
              <mesh position={[i * 1.4 - 1.4, 0, 0.25]}>
                <sphereGeometry args={[0.24 + pulse * 0.09, 16, 16]} />
                <meshBasicMaterial color="#EF4444" transparent opacity={0.45 + pulse * 0.35} />
              </mesh>
            )}
          </group>
        );
      })}

      {/* Asphalt road top slab */}
      <mesh position={[0, -0.26, 0]}>
        <boxGeometry args={[8.8, 0.24, 4.2]} />
        <meshStandardMaterial color="#1E293B" roughness={0.82} />
      </mesh>
      {[-3, -1.5, 0, 1.5, 3].map((x) => (
        <mesh key={x} position={[x, -0.13, 0]}>
          <boxGeometry args={[0.78, 0.02, 0.12]} />
          <meshStandardMaterial color="#FACC15" emissive="#FACC15" emissiveIntensity={0.45} />
        </mesh>
      ))}
    </group>
  );
};

interface ZackCutawaySceneProps {
  mode: 'xray-chaos' | 'xray-lock';
}

export const ZackCutawayScene: React.FC<ZackCutawaySceneProps> = ({mode}) => {
  const frame = useCurrentFrame();
  const {fps} = useVideoConfig();
  const isChaos = mode === 'xray-chaos';

  const pop = spring({frame, fps, config: {damping: 12, stiffness: 130}});
  const words = isChaos
    ? ['WHY', 'DO', 'ROADS', 'GET', 'DUG', '5', 'TIMES?']
    : ['ONE', 'SHARED', 'TRENCH.', 'ZERO', 'RE-DIGS.'];

  const activeWordIdx = Math.min(words.length - 1, Math.floor(frame / 14));

  const callouts = isChaos
    ? [
        {label: 'WATER 600mm', top: 820, left: 80, color: '#38BDF8', delay: 18},
        {label: 'CLASH! NO MAP', top: 960, right: 80, color: '#EF4444', delay: 40},
        {label: 'POWER + GAS', top: 1120, left: 100, color: '#FACC15', delay: 62},
      ]
    : [
        {label: 'LOCKED DEPTH SLOT', top: 810, left: 80, color: '#9BE12C', delay: 24},
        {label: '5 PIPES ALIGNED', top: 970, right: 80, color: '#38BDF8', delay: 46},
        {label: '1 CLOSURE WINDOW', top: 1135, left: 95, color: '#FACC15', delay: 68},
      ];

  return (
    <div
      style={{
        width: VIDEO_WIDTH,
        height: VIDEO_HEIGHT,
        position: 'relative',
        overflow: 'hidden',
        background: '#090C12',
        fontFamily: 'Inter, system-ui, sans-serif',
      }}
    >
      <ThreeCanvas
        width={VIDEO_WIDTH}
        height={VIDEO_HEIGHT}
        camera={{position: [0, 3.1, 10.4], fov: 36}}
        style={{position: 'absolute', inset: 0}}
      >
        <XRayBlock mode={mode} />
      </ThreeCanvas>

      {/* Top minimal hairline label */}
      <div
        style={{
          position: 'absolute',
          top: 90,
          left: 60,
          right: 60,
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          borderBottom: '1px solid rgba(255,255,255,0.2)',
          paddingBottom: 18,
        }}
      >
        <span style={{color: '#FACC15', fontWeight: 800, fontSize: 22, letterSpacing: 3}}>
          {isChaos ? 'X-RAY CUTAWAY · 01' : 'SMART TRENCH LOCK · 02'}
        </span>
        <span style={{color: '#94A3B8', fontWeight: 700, fontSize: 22, letterSpacing: 2}}>
          MUMBAI UNDERGROUND
        </span>
      </div>

      {/* Punchy Zack-D-style word pop headline */}
      <div
        style={{
          position: 'absolute',
          top: 170,
          left: 60,
          right: 60,
          display: 'flex',
          flexWrap: 'wrap',
          gap: 14,
          transform: `scale(${0.92 + pop * 0.08})`,
        }}
      >
        {words.map((w, i) => (
          <span
            key={i}
            style={{
              fontWeight: 900,
              fontSize: 66,
              lineHeight: 1.0,
              color: i === activeWordIdx ? '#FACC15' : i < activeWordIdx ? '#FFFFFF' : 'rgba(255,255,255,0.32)',
              textShadow: '0 8px 32px rgba(0,0,0,0.8)',
            }}
          >
            {w}
          </span>
        ))}
      </div>

      {/* Animated Anatomy Callout Reticles */}
      {callouts.map((c) => {
        const show = spring({frame: Math.max(0, frame - c.delay), fps, config: {damping: 14, stiffness: 150}});
        if (frame < c.delay) return null;
        return (
          <div
            key={c.label}
            style={{
              position: 'absolute',
              top: c.top,
              left: c.left,
              right: c.right,
              display: 'flex',
              alignItems: 'center',
              gap: 12,
              padding: '12px 22px',
              background: 'rgba(9,12,18,0.9)',
              border: `2px solid ${c.color}`,
              borderRadius: 10,
              transform: `scale(${show})`,
              boxShadow: `0 0 28px ${c.color}44`,
            }}
          >
            <span
              style={{
                width: 14,
                height: 14,
                borderRadius: '50%',
                background: c.color,
                boxShadow: `0 0 12px ${c.color}`,
              }}
            />
            <span style={{color: '#FFFFFF', fontWeight: 800, fontSize: 23, letterSpacing: 1.6}}>
              {c.label}
            </span>
          </div>
        );
      })}

      {/* Bottom crisp explainer caption */}
      <div
        style={{
          position: 'absolute',
          bottom: 120,
          left: 60,
          right: 60,
          padding: '24px 30px',
          background: 'rgba(9,12,18,0.92)',
          borderLeft: `6px solid ${isChaos ? '#EF4444' : '#9BE12C'}`,
          color: '#F1F5F9',
          fontSize: 30,
          fontWeight: 700,
          lineHeight: 1.32,
        }}
      >
        {isChaos
          ? '5 utilities approve paperwork in silos — every trench cuts fresh asphalt.'
          : 'DigSafe locks all 5 agencies inside ONE coordinated trench & date window.'}
      </div>
    </div>
  );
};

import React, {useMemo} from 'react';
import {ThreeCanvas} from '@remotion/three';
import {interpolate, spring, useCurrentFrame, useVideoConfig} from 'remotion';
import {BRAND, VIDEO_HEIGHT, VIDEO_WIDTH} from '../config';
import {PIPE_UTILITIES} from '../data/scenes';

interface Road3DSceneProps {
  mode: 'chaos' | 'solution' | 'backdrop';
  height?: number;
  width?: number;
}

/**
 * Deterministic 3D Mumbai Road Cutaway rendered via @remotion/three.
 * Every transform is driven strictly by `useCurrentFrame()` so frame-by-frame
 * rendering is 100% deterministic (no R3F useFrame clock drift).
 */
const MumbaiRoadCutaway: React.FC<{mode: 'chaos' | 'solution' | 'backdrop'}> = ({
  mode,
}) => {
  const frame = useCurrentFrame();
  const {fps} = useVideoConfig();

  // Morph factor: 0 = chaotic uncoordinated Mumbai digging, 1 = unified DigSafe smart trench
  const morphProgress = useMemo(() => {
    if (mode === 'chaos') return 0;
    if (mode === 'backdrop') return 1;
    return spring({
      frame: Math.max(0, frame - 18),
      fps,
      config: {damping: 18, stiffness: 65, mass: 1.1},
    });
  }, [frame, fps, mode]);

  // Smooth orbital camera angle
  const yaw =
    mode === 'backdrop'
      ? interpolate(frame, [0, 210], [-0.48, 0.25])
      : mode === 'chaos'
      ? interpolate(frame, [0, 210], [-0.62, 0.42])
      : interpolate(frame, [0, 240], [0.55, -0.35]);

  const pulse = 0.5 + 0.5 * Math.sin(frame * 0.14);

  // Moving Mumbai traffic positions (Kaali-Peeli taxis + red BEST bus)
  const speed = mode === 'chaos' ? 0.018 : 0.068;
  const taxi1X = ((frame * speed + 1.5) % 10.5) - 5.25;
  const taxi2X = ((frame * speed * 0.85 + 6.4) % 10.5) - 5.25;
  const busX = -(((frame * speed * 0.62 + 3.2) % 11.5) - 5.75);

  // Trench glow color transitions Coral (conflict) -> Electric Lime (unified)
  const accentHex = morphProgress < 0.5 ? '#EF4444' : '#9BE12C';

  // Camera position gently circling the cutaway block
  const camRadius = mode === 'backdrop' ? 11.5 : 10.2;
  const camX = Math.sin(yaw) * camRadius * 0.62;
  const camZ = Math.cos(yaw) * camRadius * 0.88 + 1.2;
  const camY = mode === 'backdrop' ? 4.4 : interpolate(morphProgress, [0, 1], [5.1, 4.15]);

  return (
    <group rotation={[0, yaw * 0.22, 0]} position={[0, -0.25, 0]}>
      {/* Deep lighting rig */}
      <ambientLight intensity={0.62} color="#CBD5E1" />
      <directionalLight position={[6, 10, 7]} intensity={1.35} color="#FFFFFF" />
      <pointLight position={[-4, 4, 4]} intensity={2.2} color={BRAND.indigo} distance={18} />
      <pointLight
        position={[3, -1.2, 4.5]}
        intensity={mode === 'chaos' ? 1.8 + pulse * 0.8 : 2.5}
        color={accentHex}
        distance={14}
      />

      {/* Camera helper group simulated by rotating world; actual camera prop sits on ThreeCanvas */}
      <group position={[camX * -0.02, camY * -0.01, (camZ - 9) * -0.02]}>
        {/* Sub-surface earth cutaway block */}
        <mesh position={[0, -1.85, 0]}>
          <boxGeometry args={[9.4, 2.7, 4.6]} />
          <meshStandardMaterial color="#141B34" roughness={0.85} metalness={0.12} />
        </mesh>

        {/* Soil strata bands along front cutaway */}
        <mesh position={[0, -0.82, 2.31]}>
          <boxGeometry args={[9.4, 0.42, 0.04]} />
          <meshStandardMaterial color="#3B2F2F" roughness={0.9} />
        </mesh>
        <mesh position={[0, -1.55, 2.31]}>
          <boxGeometry args={[9.4, 0.72, 0.04]} />
          <meshStandardMaterial color="#252940" roughness={0.92} />
        </mesh>
        <mesh position={[0, -2.52, 2.31]}>
          <boxGeometry args={[9.4, 0.92, 0.04]} />
          <meshStandardMaterial color="#101528" roughness={0.95} />
        </mesh>

        {/* Smart unified glass trench casing (fades/expands in as DigSafe activates) */}
        {morphProgress > 0.04 && (
          <group scale={[0.3 + morphProgress * 0.7, 1, 1]}>
            <mesh position={[0, -1.58, 0.08]}>
              <boxGeometry args={[9.52, 1.88, 2.72]} />
              <meshStandardMaterial
                color="#0F2A22"
                transparent
                opacity={0.38 * morphProgress}
                roughness={0.15}
                metalness={0.45}
              />
            </mesh>
            {/* Glowing Electric Lime perimeter rails */}
            <mesh position={[0, -0.64, 2.35]}>
              <boxGeometry args={[9.46, 0.09, 0.08]} />
              <meshStandardMaterial
                color={BRAND.lime}
                emissive={BRAND.lime}
                emissiveIntensity={1.4 * morphProgress}
              />
            </mesh>
            <mesh position={[0, -2.52, 2.35]}>
              <boxGeometry args={[9.46, 0.09, 0.08]} />
              <meshStandardMaterial
                color={BRAND.lime}
                emissive={BRAND.lime}
                emissiveIntensity={1.1 * morphProgress}
              />
            </mesh>
            {/* Vertical glass trench divider ribs */}
            {[-3.2, -1.6, 0, 1.6, 3.2].map((rx) => (
              <mesh key={rx} position={[rx, -1.58, 2.34]}>
                <boxGeometry args={[0.06, 1.86, 0.06]} />
                <meshStandardMaterial
                  color={BRAND.lime}
                  emissive={BRAND.lime}
                  emissiveIntensity={0.65 * morphProgress}
                  transparent
                  opacity={0.75 * morphProgress}
                />
              </mesh>
            ))}
          </group>
        )}

        {/* 5 Underground Utility Pipes — Tangled Chaos <-> Aligned Parallel Smart Trench */}
        {PIPE_UTILITIES.map((pipe, idx) => {
          const targetY = -1.05 - idx * 0.34;
          const targetZ = 1.62 - idx * 0.16;

          const y = interpolate(morphProgress, [0, 1], [pipe.chaosY, targetY]);
          const z = interpolate(morphProgress, [0, 1], [pipe.chaosZ + 1.0, targetZ]);
          const rotZ = interpolate(morphProgress, [0, 1], [pipe.chaosAngle, 0]);
          const rotY = interpolate(morphProgress, [0, 1], [pipe.chaosAngle * 0.7, 0]);

          return (
            <group key={pipe.name} position={[0, y, z]} rotation={[0, rotY, rotZ]}>
              <mesh rotation={[0, 0, Math.PI / 2]}>
                <cylinderGeometry args={[0.145, 0.145, 9.7, 20]} />
                <meshStandardMaterial
                  color={pipe.color}
                  emissive={pipe.color}
                  emissiveIntensity={0.28 + morphProgress * 0.45}
                  metalness={0.35}
                  roughness={0.25}
                />
              </mesh>
              {/* Glowing end-cap collar at front cutaway */}
              {[-3.4, 0, 3.4].map((cx) => (
                <mesh key={cx} position={[cx, 0, 0]} rotation={[0, 0, Math.PI / 2]}>
                  <cylinderGeometry args={[0.19, 0.19, 0.18, 20]} />
                  <meshStandardMaterial
                    color={BRAND.white}
                    emissive={pipe.color}
                    emissiveIntensity={0.6}
                  />
                </mesh>
              ))}
            </group>
          );
        })}

        {/* Asphalt Mumbai Road Surface */}
        <mesh position={[0, -0.42, 0]}>
          <boxGeometry args={[9.4, 0.22, 4.6]} />
          <meshStandardMaterial color="#1F2937" roughness={0.78} metalness={0.08} />
        </mesh>

        {/* Sidewalks / Curbs */}
        <mesh position={[0, -0.26, -2.02]}>
          <boxGeometry args={[9.4, 0.28, 0.56]} />
          <meshStandardMaterial color="#334155" roughness={0.8} />
        </mesh>
        <mesh position={[0, -0.26, 2.02]}>
          <boxGeometry args={[9.4, 0.28, 0.56]} />
          <meshStandardMaterial color="#334155" roughness={0.8} />
        </mesh>

        {/* Road dashed white lane dividers */}
        {[-3.6, -1.8, 0, 1.8, 3.6].map((dx) => (
          <mesh key={dx} position={[dx, -0.305, 0]}>
            <boxGeometry args={[0.92, 0.02, 0.12]} />
            <meshStandardMaterial color="#F8FAFC" emissive="#94A3B8" emissiveIntensity={0.2} />
          </mesh>
        ))}

        {/* Chaos-only: 3 Staggered Open Trenches + Orange Barricades */}
        {morphProgress < 0.96 && (
          <group
            scale={[1, 1 - morphProgress, 1 - morphProgress * 0.8]}
            position={[0, -morphProgress * 0.35, 0]}
          >
            {[
              {x: -2.4, z: 0.55, w: 1.8},
              {x: 0.2, z: -0.55, w: 2.0},
              {x: 2.75, z: 0.45, w: 1.6},
            ].map((t, ti) => (
              <group key={ti} position={[t.x, -0.29, t.z]}>
                {/* Dark open pit */}
                <mesh>
                  <boxGeometry args={[t.w, 0.06, 0.92]} />
                  <meshStandardMaterial
                    color="#090D16"
                    emissive="#EF4444"
                    emissiveIntensity={0.25 + pulse * 0.45}
                  />
                </mesh>
                {/* Glowing coral/orange barricade rails */}
                <mesh position={[0, 0.32, 0.52]}>
                  <boxGeometry args={[t.w + 0.15, 0.14, 0.08]} />
                  <meshStandardMaterial
                    color="#F97316"
                    emissive="#EF4444"
                    emissiveIntensity={0.45 + pulse * 0.45}
                  />
                </mesh>
                <mesh position={[0, 0.32, -0.52]}>
                  <boxGeometry args={[t.w + 0.15, 0.14, 0.08]} />
                  <meshStandardMaterial
                    color="#F97316"
                    emissive="#EF4444"
                    emissiveIntensity={0.45 + pulse * 0.45}
                  />
                </mesh>
              </group>
            ))}
          </group>
        )}

        {/* Mumbai Kaali-Peeli Taxi #1 */}
        <group position={[taxi1X, -0.02, 0.88]}>
          <mesh>
            <boxGeometry args={[1.08, 0.32, 0.54]} />
            <meshStandardMaterial color="#111827" roughness={0.3} metalness={0.5} />
          </mesh>
          <mesh position={[0, 0.24, 0]}>
            <boxGeometry args={[0.66, 0.22, 0.48]} />
            <meshStandardMaterial color="#FACC15" emissive="#CA8A04" emissiveIntensity={0.2} />
          </mesh>
          <mesh position={[0.53, 0.02, 0]}>
            <boxGeometry args={[0.04, 0.1, 0.42]} />
            <meshStandardMaterial color="#FEF08A" emissive="#FEF08A" emissiveIntensity={1.5} />
          </mesh>
        </group>

        {/* Mumbai Kaali-Peeli Taxi #2 */}
        <group position={[taxi2X, -0.02, 0.92]}>
          <mesh>
            <boxGeometry args={[1.04, 0.3, 0.52]} />
            <meshStandardMaterial color="#111827" roughness={0.3} metalness={0.5} />
          </mesh>
          <mesh position={[0, 0.22, 0]}>
            <boxGeometry args={[0.64, 0.2, 0.46]} />
            <meshStandardMaterial color="#FACC15" emissive="#CA8A04" emissiveIntensity={0.2} />
          </mesh>
        </group>

        {/* Mumbai Red BEST Bus */}
        <group position={[busX, 0.22, -0.9]}>
          <mesh>
            <boxGeometry args={[2.35, 0.88, 0.78]} />
            <meshStandardMaterial
              color="#DC2626"
              emissive="#991B1B"
              emissiveIntensity={0.18}
              roughness={0.35}
            />
          </mesh>
          {/* Bus windshield strip */}
          <mesh position={[0, 0.14, 0.4]}>
            <boxGeometry args={[1.95, 0.28, 0.02]} />
            <meshStandardMaterial color="#93C5FD" emissive="#38BDF8" emissiveIntensity={0.35} />
          </mesh>
          <mesh position={[-1.18, -0.18, 0]}>
            <boxGeometry args={[0.04, 0.16, 0.54]} />
            <meshStandardMaterial color="#FEF08A" emissive="#FEF08A" emissiveIntensity={1.4} />
          </mesh>
        </group>

        {/* Minimalist Mumbai skyline silhouettes along far side */}
        {[-3.6, -2.1, -0.8, 0.9, 2.5, 3.8].map((bx, bi) => {
          const bh = 1.1 + ((bi * 37) % 16) * 0.13;
          return (
            <group key={bx} position={[bx, -0.12 + bh / 2, -2.65]}>
              <mesh>
                <boxGeometry args={[0.92, bh, 0.45]} />
                <meshStandardMaterial
                  color="#162044"
                  emissive="#1E2B5C"
                  emissiveIntensity={0.25}
                  roughness={0.6}
                />
              </mesh>
              <mesh position={[0, bh / 2 + 0.02, 0]}>
                <boxGeometry args={[0.94, 0.04, 0.46]} />
                <meshStandardMaterial
                  color={morphProgress > 0.5 ? BRAND.lime : BRAND.indigo}
                  emissive={morphProgress > 0.5 ? BRAND.lime : BRAND.indigo}
                  emissiveIntensity={0.9}
                />
              </mesh>
            </group>
          );
        })}

        {/* Floating ground grid halo */}
        <mesh position={[0, -3.26, 0]} rotation={[-Math.PI / 2, 0, 0]}>
          <planeGeometry args={[14, 9]} />
          <meshStandardMaterial
            color="#0B132E"
            emissive={accentHex}
            emissiveIntensity={0.07}
            transparent
            opacity={0.85}
          />
        </mesh>
      </group>
    </group>
  );
};

export const Road3DScene: React.FC<Road3DSceneProps> = ({
  mode,
  width = VIDEO_WIDTH,
  height = VIDEO_HEIGHT,
}) => {
  const frame = useCurrentFrame();
  const isChaos = mode === 'chaos';

  const titleOpacity = interpolate(frame, [0, 18], [0, 1], {extrapolateRight: 'clamp'});
  const titleY = interpolate(frame, [0, 18], [28, 0], {extrapolateRight: 'clamp'});

  return (
    <div
      style={{
        width,
        height,
        position: 'relative',
        background: `radial-gradient(circle at 50% 35%, #16224B 0%, ${BRAND.navy} 55%, ${BRAND.navyDeep} 100%)`,
        overflow: 'hidden',
      }}
    >
      {/* True WebGL 3D Scene */}
      <ThreeCanvas
        width={width}
        height={height}
        camera={{position: [0, 3.6, 10.6], fov: 38}}
        style={{position: 'absolute', inset: 0}}
      >
        <MumbaiRoadCutaway mode={mode} />
      </ThreeCanvas>

      {/* Top/bottom subtle vignette so typography stays ultra-readable */}
      <div
        style={{
          position: 'absolute',
          inset: 0,
          background:
            'linear-gradient(180deg, rgba(6,10,24,0.82) 0%, rgba(6,10,24,0.08) 28%, rgba(6,10,24,0.08) 68%, rgba(6,10,24,0.9) 100%)',
          pointerEvents: 'none',
        }}
      />

      {mode !== 'backdrop' && (
        <>
          {/* Header Block */}
          <div
            style={{
              position: 'absolute',
              top: 108,
              left: 64,
              right: 64,
              opacity: titleOpacity,
              transform: `translateY(${titleY}px)`,
              display: 'flex',
              flexDirection: 'column',
              gap: 20,
            }}
          >
            <div
              style={{
                alignSelf: 'flex-start',
                padding: '10px 24px',
                borderRadius: 999,
                backgroundColor: isChaos ? 'rgba(239,68,68,0.2)' : 'rgba(155,225,44,0.2)',
                border: `2px solid ${isChaos ? BRAND.coral : BRAND.lime}`,
                color: isChaos ? '#FCA5A5' : BRAND.lime,
                fontFamily: 'Inter, system-ui, sans-serif',
                fontWeight: 800,
                fontSize: 24,
                letterSpacing: 3,
              }}
            >
              {isChaos ? 'THE PROBLEM · SILOED DIGGING' : 'THE SOLUTION · DIGSAFE 3D'}
            </div>

            <div
              style={{
                fontFamily: 'Inter, system-ui, sans-serif',
                fontWeight: 900,
                fontSize: 68,
                lineHeight: 1.06,
                color: BRAND.white,
                textShadow: '0 8px 32px rgba(0,0,0,0.65)',
              }}
            >
              {isChaos ? (
                <>
                  5 Agencies.
                  <br />
                  <span style={{color: BRAND.coral}}>5 Separate Trenches.</span>
                </>
              ) : (
                <>
                  One Smart Trench.
                  <br />
                  <span style={{color: BRAND.lime}}>Zero Repeat Digs.</span>
                </>
              )}
            </div>
          </div>

          {/* Color-coded Pipe Legend Strip */}
          <div
            style={{
              position: 'absolute',
              bottom: 148,
              left: 56,
              right: 56,
              display: 'flex',
              flexDirection: 'column',
              gap: 24,
              opacity: titleOpacity,
            }}
          >
            <div
              style={{
                display: 'flex',
                flexWrap: 'wrap',
                justifyContent: 'center',
                gap: 14,
              }}
            >
              {PIPE_UTILITIES.map((p) => (
                <div
                  key={p.name}
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    gap: 10,
                    padding: '10px 18px',
                    borderRadius: 999,
                    background: 'rgba(17,26,58,0.88)',
                    border: `1.5px solid ${p.color}`,
                  }}
                >
                  <span
                    style={{
                      width: 14,
                      height: 14,
                      borderRadius: '50%',
                      background: p.color,
                      boxShadow: `0 0 12px ${p.color}`,
                    }}
                  />
                  <span
                    style={{
                      color: BRAND.white,
                      fontFamily: 'Inter, system-ui, sans-serif',
                      fontWeight: 700,
                      fontSize: 21,
                      letterSpacing: 1.4,
                    }}
                  >
                    {p.name}
                  </span>
                </div>
              ))}
            </div>

            <div
              style={{
                textAlign: 'center',
                fontFamily: 'Inter, system-ui, sans-serif',
                fontWeight: 600,
                fontSize: 30,
                color: '#E2E8F0',
                background: 'rgba(6,10,24,0.72)',
                padding: '18px 28px',
                borderRadius: 20,
                border: `1px solid ${isChaos ? 'rgba(239,68,68,0.45)' : 'rgba(155,225,44,0.45)'}`,
              }}
            >
              {isChaos
                ? 'Water → Patch → Power → Patch → Fibre → Traffic Jam!'
                : 'Shared Plan → Traffic Check → ONE Joint Dig → Smooth Road'}
            </div>
          </div>
        </>
      )}
    </div>
  );
};

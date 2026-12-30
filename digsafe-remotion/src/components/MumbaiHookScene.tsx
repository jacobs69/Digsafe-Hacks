import React from 'react';
import {
  Img,
  interpolate,
  spring,
  staticFile,
  useCurrentFrame,
  useVideoConfig,
} from 'remotion';
import {BRAND} from '../config';

const MUMBAI_SHOTS = [
  {
    src: 'mumbai/mumbai_highway_jam.png',
    tag: 'WESTERN EXPRESS HIGHWAY',
    headline: 'Fresh Tar. Dug Again.',
    sub: 'Uncoordinated trenches choke peak-hour lanes daily.',
  },
  {
    src: 'mumbai/mumbai_dug_up.png',
    tag: 'MUMBAI ARTERIAL ROADS',
    headline: '15 Min → 45 Min Crawl',
    sub: 'Water, power, gas & fibre dig without talking to each other.',
  },
  {
    src: 'mumbai/mumbai_traffic_police.png',
    tag: 'NO ADVANCE COORDINATION',
    headline: 'Zero Shared Plan',
    sub: 'Citizens & Traffic Police react after barricades go up.',
  },
] as const;

export const MumbaiHookScene: React.FC = () => {
  const frame = useCurrentFrame();
  const {fps, durationInFrames} = useVideoConfig();

  const perShot = durationInFrames / MUMBAI_SHOTS.length;
  const idx = Math.min(MUMBAI_SHOTS.length - 1, Math.floor(frame / perShot));
  const localFrame = frame - idx * perShot;
  const shot = MUMBAI_SHOTS[idx];

  const zoom = interpolate(localFrame, [0, perShot], [1.02, 1.14], {
    extrapolateRight: 'clamp',
  });
  const panY = interpolate(localFrame, [0, perShot], [0, -28], {
    extrapolateRight: 'clamp',
  });
  const punch = spring({
    frame: localFrame,
    fps,
    config: {damping: 14, stiffness: 120},
  });

  return (
    <div
      style={{
        width: '100%',
        height: '100%',
        position: 'relative',
        overflow: 'hidden',
        background: BRAND.navyDeep,
        fontFamily: 'Inter, system-ui, sans-serif',
      }}
    >
      {/* Full-bleed blurred atmospheric backdrop */}
      <Img
        src={staticFile(shot.src)}
        style={{
          position: 'absolute',
          inset: -40,
          width: '112%',
          height: '112%',
          objectFit: 'cover',
          filter: 'blur(26px) brightness(0.32)',
          transform: `scale(${zoom})`,
        }}
      />

      {/* Sharp hero photo card in center */}
      <div
        style={{
          position: 'absolute',
          top: 430,
          left: 52,
          right: 52,
          height: 820,
          borderRadius: 34,
          overflow: 'hidden',
          border: `3px solid ${BRAND.coral}AA`,
          boxShadow: '0 32px 80px rgba(0,0,0,0.75)',
        }}
      >
        <Img
          src={staticFile(shot.src)}
          style={{
            width: '100%',
            height: '100%',
            objectFit: 'cover',
            transform: `scale(${zoom}) translateY(${panY}px)`,
          }}
        />
        <div
          style={{
            position: 'absolute',
            inset: 0,
            background:
              'linear-gradient(180deg, rgba(6,10,24,0.18) 0%, rgba(6,10,24,0.05) 55%, rgba(6,10,24,0.82) 100%)',
          }}
        />
        <div
          style={{
            position: 'absolute',
            top: 28,
            left: 28,
            padding: '10px 20px',
            borderRadius: 999,
            background: BRAND.coral,
            color: BRAND.white,
            fontWeight: 800,
            fontSize: 20,
            letterSpacing: 2,
          }}
        >
          ● LIVE REALITY · {shot.tag}
        </div>
      </div>

      {/* Top Bold Hook Typography */}
      <div
        style={{
          position: 'absolute',
          top: 120,
          left: 60,
          right: 60,
          display: 'flex',
          flexDirection: 'column',
          gap: 18,
          transform: `scale(${0.92 + punch * 0.08})`,
        }}
      >
        <div
          style={{
            alignSelf: 'flex-start',
            color: BRAND.lime,
            fontWeight: 800,
            fontSize: 24,
            letterSpacing: 3,
          }}
        >
          MUMBAI · DIG → PATCH → REPEAT
        </div>
        <div
          style={{
            color: BRAND.white,
            fontWeight: 900,
            fontSize: 72,
            lineHeight: 1.05,
            textShadow: '0 8px 30px rgba(0,0,0,0.75)',
          }}
        >
          {shot.headline}
        </div>
      </div>

      {/* Bottom Explanation Strip */}
      <div
        style={{
          position: 'absolute',
          bottom: 140,
          left: 60,
          right: 60,
          padding: '28px 34px',
          borderRadius: 24,
          background: 'rgba(10,16,38,0.9)',
          borderLeft: `8px solid ${BRAND.coral}`,
          boxShadow: '0 18px 44px rgba(0,0,0,0.55)',
        }}
      >
        <div
          style={{
            color: '#F1F5F9',
            fontWeight: 600,
            fontSize: 32,
            lineHeight: 1.32,
          }}
        >
          {shot.sub}
        </div>
      </div>

      {/* 3-segment top progress bar */}
      <div
        style={{
          position: 'absolute',
          top: 56,
          left: 60,
          right: 60,
          display: 'flex',
          gap: 10,
        }}
      >
        {MUMBAI_SHOTS.map((_, i) => (
          <div
            key={i}
            style={{
              flex: 1,
              height: 6,
              borderRadius: 999,
              background:
                i < idx
                  ? BRAND.coral
                  : i === idx
                  ? 'rgba(239,68,68,0.35)'
                  : 'rgba(255,255,255,0.2)',
              overflow: 'hidden',
            }}
          >
            {i === idx && (
              <div
                style={{
                  width: `${Math.min(100, (localFrame / perShot) * 100)}%`,
                  height: '100%',
                  background: BRAND.coral,
                }}
              />
            )}
          </div>
        ))}
      </div>
    </div>
  );
};

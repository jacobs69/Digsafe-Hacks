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
import type {RoleChapter} from '../data/scenes';

interface PhoneShowcase3DProps {
  chapter: RoleChapter;
}

/**
 * Floating 3D-perspective smartphone showcase that cycles smoothly through
 * every crisp app screenshot for a stakeholder role.
 */
export const PhoneShowcase3D: React.FC<PhoneShowcase3DProps> = ({chapter}) => {
  const frame = useCurrentFrame();
  const {fps, durationInFrames} = useVideoConfig();

  const slideCount = chapter.slides.length;
  const framesPerSlide = durationInFrames / slideCount;
  const activeIdx = Math.min(slideCount - 1, Math.floor(frame / framesPerSlide));
  const localFrame = frame - activeIdx * framesPerSlide;
  const slide = chapter.slides[activeIdx];

  // Spring entry for whole chapter
  const enter = spring({
    frame,
    fps,
    config: {damping: 16, stiffness: 80, mass: 0.9},
  });

  // Subtle 3D tilt & gentle floating motion across the chapter
  const rotateY = interpolate(frame, [0, durationInFrames], [-12, 12]);
  const rotateX = Math.sin(frame * 0.04) * 3.5;
  const floatY = Math.sin(frame * 0.06) * 10;

  // Slide-level punch fade + micro zoom
  const slideFade = interpolate(
    localFrame,
    [0, 7, Math.max(8, framesPerSlide - 6), framesPerSlide],
    [0, 1, 1, 0.85],
    {extrapolateRight: 'clamp'}
  );
  const slideScale = interpolate(localFrame, [0, framesPerSlide], [0.97, 1.03], {
    extrapolateRight: 'clamp',
  });

  return (
    <div
      style={{
        width: '100%',
        height: '100%',
        position: 'relative',
        overflow: 'hidden',
        background: `radial-gradient(circle at 50% 42%, ${chapter.accent}24 0%, ${BRAND.navy} 52%, ${BRAND.navyDeep} 100%)`,
        fontFamily: 'Inter, system-ui, sans-serif',
      }}
    >
      {/* Subtle animated architectural grid backdrop */}
      <div
        style={{
          position: 'absolute',
          inset: -80,
          backgroundImage: `linear-gradient(${chapter.accent}12 1px, transparent 1px), linear-gradient(90deg, ${chapter.accent}12 1px, transparent 1px)`,
          backgroundSize: '72px 72px',
          transform: `perspective(900px) rotateX(55deg) translateY(${(frame * 1.4) % 72}px)`,
          transformOrigin: '50% 70%',
          opacity: 0.65,
        }}
      />

      {/* Glowing halo behind the phone */}
      <div
        style={{
          position: 'absolute',
          top: '50%',
          left: '50%',
          width: 720,
          height: 720,
          marginLeft: -360,
          marginTop: -360,
          borderRadius: '50%',
          background: `radial-gradient(circle, ${chapter.accent}42 0%, transparent 70%)`,
          filter: 'blur(40px)',
        }}
      />

      {/* Top Role Header */}
      <div
        style={{
          position: 'absolute',
          top: 84,
          left: 60,
          right: 60,
          display: 'flex',
          flexDirection: 'column',
          gap: 16,
          transform: `translateY(${(1 - enter) * -36}px)`,
          opacity: enter,
        }}
      >
        <div style={{display: 'flex', alignItems: 'center', justifyContent: 'space-between'}}>
          <div
            style={{
              padding: '10px 24px',
              borderRadius: 999,
              backgroundColor: `${chapter.accent}28`,
              border: `2px solid ${chapter.accent}`,
              color: chapter.accent,
              fontWeight: 800,
              fontSize: 22,
              letterSpacing: 2.5,
            }}
          >
            {chapter.roleBadge}
          </div>
          {slideCount > 1 && (
            <div
              style={{
                color: BRAND.slate,
                fontWeight: 700,
                fontSize: 24,
              }}
            >
              {activeIdx + 1} / {slideCount}
            </div>
          )}
        </div>

        <div
          style={{
            color: BRAND.white,
            fontWeight: 900,
            fontSize: 58,
            lineHeight: 1.08,
            letterSpacing: -0.5,
          }}
        >
          {chapter.title}
        </div>
        <div
          style={{
            color: '#CBD5E1',
            fontWeight: 500,
            fontSize: 28,
            lineHeight: 1.3,
          }}
        >
          {chapter.subtitle}
        </div>
      </div>

      {/* 3D Perspective Floating Smartphone */}
      <div
        style={{
          position: 'absolute',
          top: 390,
          left: 0,
          right: 0,
          display: 'flex',
          justifyContent: 'center',
          alignItems: 'center',
          perspective: 1500,
        }}
      >
        <div
          style={{
            width: 590,
            height: 1185,
            borderRadius: 56,
            padding: 16,
            background: 'linear-gradient(145deg, #273252 0%, #0D1326 60%, #1B2542 100%)',
            boxShadow: `0 42px 95px rgba(0,0,0,0.75), 0 0 0 2px ${chapter.accent}55, 0 0 60px ${chapter.accent}35`,
            transform: `translateY(${floatY + (1 - enter) * 90}px) rotateY(${rotateY}deg) rotateX(${rotateX}deg) scale(${0.92 + enter * 0.08})`,
            transformStyle: 'preserve-3d',
            position: 'relative',
          }}
        >
          {/* Phone Screen Glass */}
          <div
            style={{
              width: '100%',
              height: '100%',
              borderRadius: 42,
              overflow: 'hidden',
              background: '#050814',
              position: 'relative',
            }}
          >
            <Img
              src={staticFile(slide.file)}
              style={{
                width: '100%',
                height: '100%',
                objectFit: 'cover',
                objectPosition: 'top center',
                opacity: slideFade,
                transform: `scale(${slideScale})`,
              }}
            />

            {/* Screen glossy reflection */}
            <div
              style={{
                position: 'absolute',
                inset: 0,
                background:
                  'linear-gradient(125deg, rgba(255,255,255,0.12) 0%, rgba(255,255,255,0) 38%, rgba(255,255,255,0.04) 100%)',
                pointerEvents: 'none',
              }}
            />
          </div>
        </div>
      </div>

      {/* Bottom Synced Feature Pill + Caption + Progress Dots */}
      <div
        style={{
          position: 'absolute',
          bottom: 78,
          left: 58,
          right: 58,
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          gap: 18,
        }}
      >
        <div
          style={{
            width: '100%',
            padding: '22px 30px',
            borderRadius: 24,
            background: 'rgba(10,16,38,0.9)',
            border: `2px solid ${chapter.accent}88`,
            boxShadow: '0 16px 40px rgba(0,0,0,0.45)',
            display: 'flex',
            flexDirection: 'column',
            gap: 8,
            textAlign: 'center',
          }}
        >
          <div
            style={{
              color: chapter.accent,
              fontWeight: 800,
              fontSize: 27,
              letterSpacing: 0.6,
            }}
          >
            {slide.label}
          </div>
          <div
            style={{
              color: '#E2E8F0',
              fontWeight: 500,
              fontSize: 25,
              lineHeight: 1.28,
            }}
          >
            {slide.caption}
          </div>
        </div>

        {/* Slide Progress Dots */}
        {slideCount > 1 && (
          <div style={{display: 'flex', gap: 10, alignItems: 'center'}}>
            {chapter.slides.map((_, i) => (
              <div
                key={i}
                style={{
                  width: i === activeIdx ? 40 : 12,
                  height: 10,
                  borderRadius: 999,
                  background: i === activeIdx ? chapter.accent : 'rgba(148,163,184,0.45)',
                }}
              />
            ))}
          </div>
        )}
      </div>
    </div>
  );
};

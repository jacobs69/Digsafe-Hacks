import React from 'react';
import {Img, interpolate, spring, staticFile, useCurrentFrame, useVideoConfig} from 'remotion';
import type {RoleChapter} from '../../data/scenes';

interface ZackRoleShowcaseProps {
  chapter: RoleChapter;
  indexNum: string;
}

export const ZackRoleShowcase: React.FC<ZackRoleShowcaseProps> = ({chapter, indexNum}) => {
  const frame = useCurrentFrame();
  const {fps, durationInFrames} = useVideoConfig();

  const perSlide = durationInFrames / chapter.slides.length;
  const activeIdx = Math.min(chapter.slides.length - 1, Math.floor(frame / perSlide));
  const localFrame = frame - activeIdx * perSlide;
  const slide = chapter.slides[activeIdx];

  const enter = spring({frame, fps, config: {damping: 16, stiffness: 100}});
  const scale = interpolate(localFrame, [0, perSlide], [0.98, 1.03], {extrapolateRight: 'clamp'});

  return (
    <div
      style={{
        width: '100%',
        height: '100%',
        background: '#090C12',
        position: 'relative',
        padding: '84px 56px',
        boxSizing: 'border-box',
        fontFamily: 'Inter, system-ui, sans-serif',
        display: 'flex',
        flexDirection: 'column',
        justifyContent: 'space-between',
      }}
    >
      {/* Top Minimal Hairline Header */}
      <div style={{borderBottom: '1px solid rgba(255,255,255,0.16)', paddingBottom: 24}}>
        <div style={{display: 'flex', justifyContent: 'space-between', alignItems: 'center'}}>
          <span style={{color: chapter.accent, fontWeight: 800, fontSize: 22, letterSpacing: 3}}>
            {chapter.roleBadge}
          </span>
          <span style={{color: '#475569', fontWeight: 900, fontSize: 38}}>{indexNum}</span>
        </div>
        <div style={{color: '#FFFFFF', fontWeight: 900, fontSize: 52, marginTop: 12, lineHeight: 1.06}}>
          {chapter.title}
        </div>
      </div>

      {/* Sharp Minimal Single Device Frame */}
      <div
        style={{
          alignSelf: 'center',
          width: 570,
          height: 1140,
          borderRadius: 42,
          padding: 12,
          background: '#111827',
          border: `2px solid ${chapter.accent}`,
          boxShadow: `0 28px 70px rgba(0,0,0,0.7), 0 0 40px ${chapter.accent}28`,
          transform: `translateY(${(1 - enter) * 44}px)`,
          overflow: 'hidden',
        }}
      >
        <div style={{width: '100%', height: '100%', borderRadius: 32, overflow: 'hidden', background: '#050814'}}>
          <Img
            src={staticFile(slide.file)}
            style={{
              width: '100%',
              height: '100%',
              objectFit: 'cover',
              objectPosition: 'top center',
              transform: `scale(${scale})`,
            }}
          />
        </div>
      </div>

      {/* Bottom Caption + Slim Progress Bar */}
      <div style={{display: 'flex', flexDirection: 'column', gap: 16}}>
        <div
          style={{
            padding: '22px 26px',
            borderLeft: `6px solid ${chapter.accent}`,
            background: 'rgba(255,255,255,0.04)',
            borderRadius: '0 14px 14px 0',
          }}
        >
          <div style={{color: chapter.accent, fontWeight: 800, fontSize: 25, marginBottom: 6}}>
            {slide.label}
          </div>
          <div style={{color: '#E2E8F0', fontWeight: 500, fontSize: 24, lineHeight: 1.3}}>
            {slide.caption}
          </div>
        </div>

        {/* Thin progress rail */}
        <div style={{width: '100%', height: 6, background: 'rgba(255,255,255,0.12)', borderRadius: 999, overflow: 'hidden'}}>
          <div
            style={{
              width: `${(frame / durationInFrames) * 100}%`,
              height: '100%',
              background: chapter.accent,
            }}
          />
        </div>
      </div>
    </div>
  );
};

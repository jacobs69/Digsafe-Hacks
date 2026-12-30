import React from 'react';
import {AbsoluteFill, Audio, Sequence, staticFile} from 'remotion';
import {
  BGM_FILE,
  BGM_VOLUME,
  ENABLE_BGM,
  ENABLE_VOICEOVER,
  VIDEO_FPS,
  VOICEOVER_FILE,
  VOICEOVER_VOLUME,
} from './config';
import {ROLE_CHAPTERS} from './data/scenes';
import {FinaleScene} from './components/FinaleScene';
import {BreakdownStackScene} from './components/zack/BreakdownStackScene';
import {MapRouteScene} from './components/zack/MapRouteScene';
import {MinimalMetricsScene} from './components/zack/MinimalMetricsScene';
import {ZackCutawayScene} from './components/zack/ZackCutawayScene';
import {ZackRoleShowcase} from './components/zack/ZackRoleShowcase';

/**
 * 82-second hybrid reel combining:
 * - /zack-d-films   : X-ray 3D cutaway + word-pop yellow captions + target callouts
 * - /minimal-graphics: matte obsidian canvas + hairline rules + oversized numerals
 * - /breakdown      : exploded 5-layer system stack + flow rail
 * - /maproute       : animated glowing Mumbai corridor map (Plan A vs Plan C bypass)
 */
export const DigSafeZackReel: React.FC = () => {
  const f = (sec: number) => sec * VIDEO_FPS;

  return (
    <AbsoluteFill style={{backgroundColor: '#090C12'}}>
      {ENABLE_VOICEOVER && (
        <Audio src={staticFile(VOICEOVER_FILE)} volume={VOICEOVER_VOLUME} />
      )}
      {ENABLE_BGM && (
        <Audio src={staticFile(BGM_FILE)} volume={BGM_VOLUME} loop />
      )}

      {/* 0–8s: Zack-D-style X-Ray Cutaway Hook */}
      <Sequence name="X-Ray Chaos Hook" from={f(0)} durationInFrames={f(8)}>
        <ZackCutawayScene mode="xray-chaos" />
      </Sequence>

      {/* 8–16s: Zack-D-style 3D Smart Trench Lock */}
      <Sequence name="X-Ray Smart Trench Lock" from={f(8)} durationInFrames={f(8)}>
        <ZackCutawayScene mode="xray-lock" />
      </Sequence>

      {/* 16–23s: Exploded 5-Layer System Breakdown */}
      <Sequence name="5-Layer Breakdown" from={f(16)} durationInFrames={f(7)}>
        <BreakdownStackScene />
      </Sequence>

      {/* 23–30s: Minimal-Graphics Impact Metrics */}
      <Sequence name="Minimal Metrics" from={f(23)} durationInFrames={f(7)}>
        <MinimalMetricsScene />
      </Sequence>

      {/* 30–39s: MapRoute Animated Mumbai Corridor Simulator */}
      <Sequence name="Mumbai MapRoute Simulator" from={f(30)} durationInFrames={f(9)}>
        <MapRouteScene />
      </Sequence>

      {/* 39–48s: Role 01 Citizen */}
      <Sequence name="01 Citizen" from={f(39)} durationInFrames={f(9)}>
        <ZackRoleShowcase chapter={ROLE_CHAPTERS.citizen} indexNum="01" />
      </Sequence>

      {/* 48–55s: Role 02 Utility */}
      <Sequence name="02 Utility" from={f(48)} durationInFrames={f(7)}>
        <ZackRoleShowcase chapter={ROLE_CHAPTERS.utility} indexNum="02" />
      </Sequence>

      {/* 55–62s: Role 03 BMC Official */}
      <Sequence name="03 BMC Official" from={f(55)} durationInFrames={f(7)}>
        <ZackRoleShowcase chapter={ROLE_CHAPTERS.bmc} indexNum="03" />
      </Sequence>

      {/* 62–68s: Role 04 Auditor */}
      <Sequence name="04 Auditor" from={f(62)} durationInFrames={f(6)}>
        <ZackRoleShowcase chapter={ROLE_CHAPTERS.auditor} indexNum="04" />
      </Sequence>

      {/* 68–75s: Role 05 Traffic Police */}
      <Sequence name="05 Traffic Police" from={f(68)} durationInFrames={f(7)}>
        <ZackRoleShowcase chapter={ROLE_CHAPTERS.traffic} indexNum="05" />
      </Sequence>

      {/* 75–82s: Finale */}
      <Sequence name="Finale" from={f(75)} durationInFrames={f(7)}>
        <FinaleScene />
      </Sequence>
    </AbsoluteFill>
  );
};

import React from 'react';
import {AbsoluteFill, Audio, Sequence, staticFile} from 'remotion';
import {
  BGM_FILE,
  BGM_VOLUME,
  BRAND,
  ENABLE_BGM,
  ENABLE_VOICEOVER,
  VOICEOVER_FILE,
  VOICEOVER_VOLUME,
} from './config';
import {CHAPTER_FRAMES, ROLE_CHAPTERS} from './data/scenes';
import {FinaleScene} from './components/FinaleScene';
import {MumbaiHookScene} from './components/MumbaiHookScene';
import {PhoneShowcase3D} from './components/PhoneShowcase3D';
import {Road3DScene} from './components/Road3DScene';

export const DigSafeReel: React.FC = () => {
  return (
    <AbsoluteFill style={{backgroundColor: BRAND.navyDeep}}>
      {/* Optional Voiceover generated from Google AI Studio Speech (see VOICEOVER_SCRIPT.txt) */}
      {ENABLE_VOICEOVER && (
        <Audio src={staticFile(VOICEOVER_FILE)} volume={VOICEOVER_VOLUME} />
      )}

      {/* Optional Background Music track */}
      {ENABLE_BGM && (
        <Audio src={staticFile(BGM_FILE)} volume={BGM_VOLUME} loop />
      )}

      {/* 0–6s: Real Mumbai road-digging chaos hook */}
      <Sequence
        name="Mumbai Chaos Hook"
        from={CHAPTER_FRAMES.mumbaiHook.start}
        durationInFrames={CHAPTER_FRAMES.mumbaiHook.duration}
      >
        <MumbaiHookScene />
      </Sequence>

      {/* 6–13s: True 3D Three.js road cutaway — tangled siloed trenches */}
      <Sequence
        name="3D Chaos Cutaway"
        from={CHAPTER_FRAMES.chaos3d.start}
        durationInFrames={CHAPTER_FRAMES.chaos3d.duration}
      >
        <Road3DScene mode="chaos" />
      </Sequence>

      {/* 13–21s: True 3D Three.js morph into ONE shared smart trench */}
      <Sequence
        name="3D DigSafe Solution"
        from={CHAPTER_FRAMES.solution3d.start}
        durationInFrames={CHAPTER_FRAMES.solution3d.duration}
      >
        <Road3DScene mode="solution" />
      </Sequence>

      {/* 21–26s: Role Select */}
      <Sequence
        name="Role Select"
        from={CHAPTER_FRAMES.roleSelect.start}
        durationInFrames={CHAPTER_FRAMES.roleSelect.duration}
      >
        <PhoneShowcase3D chapter={ROLE_CHAPTERS.roleSelect} />
      </Sequence>

      {/* 26–39s: Citizen Flow (9 screens) */}
      <Sequence
        name="Citizen Flow"
        from={CHAPTER_FRAMES.citizen.start}
        durationInFrames={CHAPTER_FRAMES.citizen.duration}
      >
        <PhoneShowcase3D chapter={ROLE_CHAPTERS.citizen} />
      </Sequence>

      {/* 39–49s: Utility Company Flow (5 screens) */}
      <Sequence
        name="Utility Flow"
        from={CHAPTER_FRAMES.utility.start}
        durationInFrames={CHAPTER_FRAMES.utility.duration}
      >
        <PhoneShowcase3D chapter={ROLE_CHAPTERS.utility} />
      </Sequence>

      {/* 49–59s: BMC Official Flow (5 screens) */}
      <Sequence
        name="BMC Official Flow"
        from={CHAPTER_FRAMES.bmc.start}
        durationInFrames={CHAPTER_FRAMES.bmc.duration}
      >
        <PhoneShowcase3D chapter={ROLE_CHAPTERS.bmc} />
      </Sequence>

      {/* 59–66s: Auditor Flow (3 screens) */}
      <Sequence
        name="Auditor Flow"
        from={CHAPTER_FRAMES.auditor.start}
        durationInFrames={CHAPTER_FRAMES.auditor.duration}
      >
        <PhoneShowcase3D chapter={ROLE_CHAPTERS.auditor} />
      </Sequence>

      {/* 66–75s: Traffic Police Flow (3 screens) */}
      <Sequence
        name="Traffic Police Flow"
        from={CHAPTER_FRAMES.traffic.start}
        durationInFrames={CHAPTER_FRAMES.traffic.duration}
      >
        <PhoneShowcase3D chapter={ROLE_CHAPTERS.traffic} />
      </Sequence>

      {/* 75–82s: Winning Finale Card */}
      <Sequence
        name="Finale"
        from={CHAPTER_FRAMES.finale.start}
        durationInFrames={CHAPTER_FRAMES.finale.duration}
      >
        <FinaleScene />
      </Sequence>
    </AbsoluteFill>
  );
};

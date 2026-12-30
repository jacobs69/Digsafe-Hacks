import React from 'react';
import {Composition} from 'remotion';
import {VIDEO_FPS, VIDEO_HEIGHT, VIDEO_WIDTH} from './config';
import {TOTAL_DURATION_FRAMES} from './data/scenes';
import {DigSafeReel} from './DigSafeReel';
import {DigSafeZackReel} from './DigSafeZackReel';

export const RemotionRoot: React.FC = () => {
  return (
    <>
      <Composition
        id="DigSafeReel"
        component={DigSafeReel}
        durationInFrames={TOTAL_DURATION_FRAMES}
        fps={VIDEO_FPS}
        width={VIDEO_WIDTH}
        height={VIDEO_HEIGHT}
      />
      <Composition
        id="DigSafeZackReel"
        component={DigSafeZackReel}
        durationInFrames={TOTAL_DURATION_FRAMES}
        fps={VIDEO_FPS}
        width={VIDEO_WIDTH}
        height={VIDEO_HEIGHT}
      />
    </>
  );
};

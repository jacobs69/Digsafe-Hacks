/**
 * Audio Configuration
 * -------------------
 * After generating your Hinglish voiceover from Google AI Studio Speech
 * (https://aistudio.google.com/generate-speech — voice: "Puck" male or "Fola" female,
 * style: "Energetic Indian tech Youtuber speaking natural Hinglish"):
 *
 * 1. Save the downloaded file as: public/voiceover.wav
 * 2. Optionally place a royalty-free beat at: public/bgm.wav
 * 3. Flip the corresponding flag(s) below to `true` and re-run `npm run render`.
 */
export const ENABLE_VOICEOVER = false;
export const VOICEOVER_FILE = 'voiceover.wav';
export const VOICEOVER_VOLUME = 1.0;

export const ENABLE_BGM = false;
export const BGM_FILE = 'bgm.wav';
export const BGM_VOLUME = 0.22;

export const VIDEO_FPS = 30;
export const VIDEO_WIDTH = 1080;
export const VIDEO_HEIGHT = 1920;

export const BRAND = {
  navy: '#0A1026',
  navyDeep: '#060A18',
  navyCard: '#111A3A',
  lime: '#9BE12C',
  indigo: '#5652E5',
  coral: '#EF4444',
  emerald: '#10B981',
  amber: '#F59E0B',
  cyan: '#06B6D4',
  white: '#FFFFFF',
  slate: '#94A3B8',
} as const;

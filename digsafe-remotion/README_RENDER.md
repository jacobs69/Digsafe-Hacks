# DigSafe 3D Demo Reel — Remotion + Three.js

A complete **82-second, 1080×1920, 30 fps** vertical demo reel featuring:
- Real **Mumbai road-digging evidence** hook
- Live **WebGL 3D road cutaway** (`@remotion/three` + `three`) morphing 5 chaotic tangled trenches into **ONE unified smart trench**
- **3D floating phone showcases** walking through **26 crisp app screens** across all 5 roles (`Citizen → Utility Co. → BMC Official → Auditor → Traffic Police`)
- Ready for your **Google AI Studio Hinglish voiceover** (`.wav`) + background music!

## 4-Step Render Guide

1. **Generate the voiceover** (matches your `REMOTION_SETUP.pdf` guide):
   - Open <https://aistudio.google.com/generate-speech>
   - Speaker: **`Puck`** (male, upbeat) or **`Fola`** (female)
   - Style: `Energetic Indian tech Youtuber speaking natural Hinglish`
   - Paste the script from **`VOICEOVER_SCRIPT.txt`** and download the `.wav` file
   - Save it as `public/voiceover.wav` (and optionally add royalty-free music as `public/bgm.wav`)
   - In `src/config.ts`, set `ENABLE_VOICEOVER = true` (and `ENABLE_BGM = true` if you added music)

2. **Install dependencies** (requires Node.js 18+):
   ```bash
   cd digsafe-remotion
   npm install
   ```

3. **Preview live in Remotion Studio**:
   ```bash
   npm run dev
   ```

4. **Render the final MP4**:
   ```bash
   npm run render
   ```
   Output file: `out/digsafe-reel.mp4`

> **Privacy note:** Personal Google account picker screenshot was intentionally excluded from `public/screens/`.

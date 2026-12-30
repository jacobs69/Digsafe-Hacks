import {Config} from '@remotion/cli/config';

// Enable ANGLE WebGL backend so @remotion/three renders smoothly on Windows/macOS/Linux
Config.setVideoImageFormat('jpeg');
Config.setJpegQuality(92);
Config.setOverwriteOutput(true);
Config.setChromiumOpenGlRenderer('angle');

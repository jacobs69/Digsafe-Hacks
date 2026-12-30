import {BRAND, VIDEO_FPS} from '../config';

export interface ScreenSlide {
  file: string;
  label: string;
  caption: string;
}

export interface RoleChapter {
  id: string;
  roleBadge: string;
  accent: string;
  secondaryAccent: string;
  title: string;
  subtitle: string;
  startSec: number;
  durationSec: number;
  slides: ScreenSlide[];
  narrationCue: string;
}

export const CHAPTER_FRAMES = {
  mumbaiHook: {start: 0, duration: 6 * VIDEO_FPS},       // 0–6s   (180f)
  chaos3d: {start: 6 * VIDEO_FPS, duration: 7 * VIDEO_FPS},  // 6–13s  (210f)
  solution3d: {start: 13 * VIDEO_FPS, duration: 8 * VIDEO_FPS}, // 13–21s (240f)
  roleSelect: {start: 21 * VIDEO_FPS, duration: 5 * VIDEO_FPS}, // 21–26s (150f)
  citizen: {start: 26 * VIDEO_FPS, duration: 13 * VIDEO_FPS},   // 26–39s (390f)
  utility: {start: 39 * VIDEO_FPS, duration: 10 * VIDEO_FPS},   // 39–49s (300f)
  bmc: {start: 49 * VIDEO_FPS, duration: 10 * VIDEO_FPS},       // 49–59s (300f)
  auditor: {start: 59 * VIDEO_FPS, duration: 7 * VIDEO_FPS},    // 59–66s (210f)
  traffic: {start: 66 * VIDEO_FPS, duration: 9 * VIDEO_FPS},    // 66–75s (270f)
  finale: {start: 75 * VIDEO_FPS, duration: 7 * VIDEO_FPS},     // 75–82s (210f)
} as const;

export const TOTAL_DURATION_FRAMES = 82 * VIDEO_FPS; // 2460 frames (82s @ 30fps)

export const ROLE_CHAPTERS: Record<
  'roleSelect' | 'citizen' | 'utility' | 'bmc' | 'auditor' | 'traffic',
  RoleChapter
> = {
  roleSelect: {
    id: 'role-select',
    roleBadge: 'FIVE DEDICATED ROLES',
    accent: BRAND.lime,
    secondaryAccent: BRAND.indigo,
    title: 'One Platform. Five Workspaces.',
    subtitle: 'Citizen · Utility Co. · BMC Official · Auditor · Traffic Police',
    startSec: 21,
    durationSec: 5,
    narrationCue: 'Ek hi app — paanch dedicated workspaces, har stakeholder ke liye zero clutter.',
    slides: [
      {
        file: 'screens/00_role_select.png',
        label: 'Google Sign-In + Role Gate',
        caption: 'Secure role selection backed by Firebase Auth & Guest Map mode',
      },
    ],
  },
  citizen: {
    id: 'citizen',
    roleBadge: '01 · CITIZEN POV',
    accent: BRAND.emerald,
    secondaryAccent: BRAND.lime,
    title: 'Zero Surprise Roadblocks',
    subtitle: 'Live GIS map, instant photo reports, quality ratings & 5 languages.',
    startSec: 26,
    durationSec: 13,
    narrationCue: 'Citizens dekh sakte hain live road overlaps, report kar sakte hain issues, aur 5 languages mein rate kar sakte hain.',
    slides: [
      {file: 'screens/01_citizen_map_conflict.png', label: 'Live Corridor Map', caption: 'Spot active digs & overlap alerts across Mumbai corridors'},
      {file: 'screens/02_citizen_diversion.png', label: 'Smart Diversions', caption: 'Clear alternate routes before leaving home'},
      {file: 'screens/03_citizen_schedule.png', label: 'Work Schedule', caption: 'Real start & end dates for every road closure'},
      {file: 'screens/04_citizen_alerts.png', label: 'Live Alerts', caption: 'Instant overlap and delay notifications'},
      {file: 'screens/05_citizen_report_modal.png', label: 'Photo Report', caption: 'Snap delayed digs or debris — synced live to Firestore'},
      {file: 'screens/06_citizen_quality.png', label: 'Quality Tracker', caption: 'Check verified inspections & contractor scores'},
      {file: 'screens/07_citizen_rate.png', label: 'Rate Restoration', caption: 'Citizens rate finished stretches out of 5 stars'},
      {file: 'screens/08_citizen_languages.png', label: '5 Indian Languages', caption: 'English, Hindi, Marathi, Gujarati & Tamil built-in'},
      {file: 'screens/09_citizen_updates.png', label: 'Corridor Updates', caption: 'Full transparency from dig start to smooth asphalt'},
    ],
  },
  utility: {
    id: 'utility',
    roleBadge: '02 · UTILITY COMPANY',
    accent: BRAND.cyan,
    secondaryAccent: BRAND.indigo,
    title: 'Plan Together, Dig Once',
    subtitle: 'Submit proposals, auto-detect overlaps & share one trench.',
    startSec: 39,
    durationSec: 10,
    narrationCue: 'Utility agencies plan daalti hain — system automatically overlap catch karta hai aur joint trench propose karta hai.',
    slides: [
      {file: 'screens/10_utility_ops.png', label: 'Utility Ops Hub', caption: 'Track proposals, live sites, conflicts & handovers'},
      {file: 'screens/11_utility_new_plan.png', label: 'New Dig Proposal', caption: 'Pick road corridor, dates, depth & upload permits'},
      {file: 'screens/12_utility_combine_overlaps.png', label: 'Combine Overlaps', caption: 'Merge competing trenches into one shared window'},
      {file: 'screens/13_utility_pipe_map.png', label: 'Underground Pipe Map', caption: 'Water, Power, Gas, Fibre & Sewer overlays on GIS'},
      {file: 'screens/14_utility_handover_qc.png', label: 'Handover & QC', caption: 'Log daily progress photos before surface handover'},
    ],
  },
  bmc: {
    id: 'bmc',
    roleBadge: '03 · BMC OFFICIAL',
    accent: BRAND.lime,
    secondaryAccent: BRAND.amber,
    title: 'Command & Quality Control',
    subtitle: 'One approval gate with AI hints & human-verified sign-off.',
    startSec: 49,
    durationSec: 10,
    narrationCue: 'BMC officials approve karte hain joint plans, check karte hain AI estimates, aur verify karte hain final road quality.',
    slides: [
      {file: 'screens/15_bmc_control.png', label: 'BMC Control Center', caption: 'Corridor health, live overlaps, budget & field QC'},
      {file: 'screens/16_bmc_approvals.png', label: 'Approvals Flow', caption: 'Docs → BMC Review → Joint Plan → Live Execution'},
      {file: 'screens/17_bmc_ai_estimate.png', label: 'AI Cost & Hint Check', caption: 'Gemini AI flags tender estimates & surface hints'},
      {file: 'screens/18_bmc_verify_checklist.png', label: '3-Photo QC Checklist', caption: 'Before, During & Final human-verified sign-off'},
      {file: 'screens/19_bmc_contractors.png', label: 'Contractor Track Record', caption: 'Fair ratings using verified inspections only'},
    ],
  },
  auditor: {
    id: 'auditor',
    roleBadge: '04 · AUDITOR',
    accent: BRAND.coral,
    secondaryAccent: BRAND.indigo,
    title: 'Every Rupee Accountable',
    subtitle: 'Catch cost overruns, unverified claims & immutable logs.',
    startSec: 59,
    durationSec: 7,
    narrationCue: 'Auditors track karte hain billed vs budget, high-risk anomalies, aur tamper-evident audit logs.',
    slides: [
      {file: 'screens/20_audit_hub.png', label: 'Audit Hub', caption: 'Billed vs budget, active contracts & flagged items'},
      {file: 'screens/21_audit_anomalies.png', label: 'Anomaly Alerts', caption: 'Spot billing gaps & repeated revision spikes fast'},
      {file: 'screens/22_audit_logs.png', label: 'Immutable Logs', caption: 'Timestamped trail for every approval & amendment'},
    ],
  },
  traffic: {
    id: 'traffic',
    roleBadge: '05 · TRAFFIC POLICE',
    accent: BRAND.amber,
    secondaryAccent: BRAND.emerald,
    title: 'Simulate Before Barricades',
    subtitle: 'Compare Plan A, Plan B & Plan C — protect ambulance lanes.',
    startSec: 66,
    durationSec: 9,
    narrationCue: 'Traffic Police pehle hi Plan A, B, aur C simulate karke lowest-impact diversion lock karte hain.',
    slides: [
      {file: 'screens/23_traffic_command.png', label: 'Traffic Command', caption: 'Live road closures, spillovers & advisory status'},
      {file: 'screens/24_traffic_simulator.png', label: 'What-If Simulator', caption: 'Test closure duration & alternate corridors side by side'},
      {file: 'screens/25_traffic_plan_c.png', label: 'Plan C · Joint Dig', caption: 'Lowest disruption — coordinated window protects traffic'},
    ],
  },
};

export const PIPE_UTILITIES = [
  {name: 'WATER', color: '#38BDF8', chaosAngle: 0.36, chaosZ: -1.15, chaosY: -0.95},
  {name: 'POWER', color: '#FACC15', chaosAngle: -0.44, chaosZ: 0.25, chaosY: -1.35},
  {name: 'GAS', color: '#FB923C', chaosAngle: 0.28, chaosZ: 1.05, chaosY: -1.65},
  {name: 'FIBRE', color: '#C084FC', chaosAngle: -0.31, chaosZ: -0.4, chaosY: -2.0},
  {name: 'SEWER', color: '#34D399', chaosAngle: 0.18, chaosZ: 0.72, chaosY: -2.35},
] as const;

/**
 * AK Custom Architectural Monogram Logo Factory
 * Sharp angular "AK" typography fused seamlessly with a ragged-winged stealth bat silhouette.
 * Zero plain text "AK" — pure geometric SVG vector.
 */
window.AKLogo = (function () {
  let uid = 0;

  function createSvg(options = {}) {
    const id = 'ak-logo-' + (++uid);
    const width = options.width || '100%';
    const showScan = options.showScan !== false;
    const className = options.className || '';

    return `
      <svg class="${className}" viewBox="0 0 240 112" width="${width}" fill="none" xmlns="http://www.w3.org/2000/svg" role="img" aria-label="AK Emblem">
        <defs>
          <linearGradient id="${id}-body" x1="18" y1="18" x2="222" y2="96" gradientUnits="userSpaceOnUse">
            <stop offset="0" stop-color="#1B212A"/>
            <stop offset="0.5" stop-color="#0A0D12"/>
            <stop offset="1" stop-color="#181C24"/>
          </linearGradient>
          <linearGradient id="${id}-rim" x1="10" y1="24" x2="230" y2="86" gradientUnits="userSpaceOnUse">
            <stop offset="0" stop-color="var(--accent-secondary, #8FB2D1)" stop-opacity="0.88"/>
            <stop offset="0.5" stop-color="var(--accent, #C49E63)" stop-opacity="0.98"/>
            <stop offset="1" stop-color="var(--accent-secondary, #8FB2D1)" stop-opacity="0.85"/>
          </linearGradient>
          <linearGradient id="${id}-core" x1="90" y1="28" x2="150" y2="84" gradientUnits="userSpaceOnUse">
            <stop offset="0" stop-color="#EEF3F8" stop-opacity="0.95"/>
            <stop offset="1" stop-color="var(--accent, #C49E63)" stop-opacity="0.92"/>
          </linearGradient>
        </defs>

        <!-- Primary ragged-winged stealth bat silhouette -->
        <path d="M120 17
                 L112 31 L106 23 L100 39
                 C76 36 45 27 12 16
                 C26 36 33 50 18 67
                 C37 61 52 65 59 80
                 C69 68 83 68 92 84
                 C101 72 111 79 120 97
                 C129 79 139 72 148 84
                 C157 68 171 68 181 80
                 C188 65 203 61 222 67
                 C207 50 214 36 228 16
                 C195 27 164 36 140 39
                 L134 23 L128 31 Z"
              fill="url(#${id}-body)"
              stroke="url(#${id}-rim)"
              stroke-width="1.5"
              stroke-linejoin="miter"/>

        <!-- Internal faceted stealth wing ribs -->
        <path d="M40 31 L67 53 L59 80 M200 31 L173 53 L181 80 M82 40 L92 84 M158 40 L148 84"
              stroke="var(--accent-secondary, #8FB2D1)"
              stroke-opacity="0.22"
              stroke-width="0.9"/>

        <!-- Fused geometric A glyph (left half of central spine) -->
        <path d="M84 71 L108 33 L116 33 L116 71 L107.5 71 L107.5 47 L93.5 71 Z"
              fill="#E6EDF4" fill-opacity="0.94"/>
        <polygon points="99,57 109,57 109,62.5 96,62.5" fill="#07090D"/>

        <!-- Fused geometric K glyph (right half of central spine) -->
        <path d="M123.5 33 L131.5 33 L131.5 50.5 L149 33 L158.5 33 L139.5 52 L160 71 L148.5 71 L131.5 54.5 L131.5 71 L123.5 71 Z"
              fill="var(--accent, #C49E63)" fill-opacity="0.96"/>

        <!-- Minimal precision apex & nadir hairlines -->
        ${showScan ? `
        <path d="M120 7 L120 17 M120 97 L120 107" stroke="var(--accent, #C49E63)" stroke-opacity="0.58" stroke-width="1.2"/>
        <line x1="118.5" y1="33" x2="118.5" y2="71" stroke="#E6EDF4" stroke-opacity="0.18" stroke-width="0.8"/>
        <circle cx="119.5" cy="24" r="1.4" fill="var(--accent, #C49E63)"/>
        ` : ''}
      </svg>
    `;
  }

  return { createSvg };
})();

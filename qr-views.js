(() => {
  "use strict";
  const J = (window.JoQR = window.JoQR || {});
  const {
    QR, STRINGS, CONTENT_TYPES, MODULE_SHAPES, EYE_STYLES, GRADIENT_TYPES,
    DUOTONE_PALETTES, FRAME_STYLES, FRAME_EXAMPLES, LOGO_PRESETS, LOGO_SVG_MARK,
    escHtml, argbToCss, gradientIconSvg, moduleIconSvg, eyeIconSvg, frameIconSvg
  } = J;

  function navIconSvg(id) {
    const common = 'width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"';
    switch (id) {
      case "create":
        return `<svg ${common}><rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><path d="M14 14h3v3h-3zM18 18h3v3h-3zM18 14h3M14 18v3"/></svg>`;
      case "library":
        return `<svg ${common}><rect x="3" y="3" width="8" height="8" rx="2"/><rect x="13" y="3" width="8" height="8" rx="2"/><rect x="3" y="13" width="8" height="8" rx="2"/><rect x="13" y="13" width="8" height="8" rx="2"/></svg>`;
      case "scan":
        return `<svg ${common}><path d="M4 8V6a2 2 0 0 1 2-2h2M16 4h2a2 2 0 0 1 2 2v2M20 16v2a2 2 0 0 1-2 2h-2M8 20H6a2 2 0 0 1-2-2v-2"/><path d="M7 12h10"/></svg>`;
      case "settings":
        return `<svg ${common}><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09a1.65 1.65 0 0 0-1-1.51 1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09a1.65 1.65 0 0 0 1.51-1 1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33h.08a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51h.08a1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82v.08a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg>`;
      case "cam":
        return `<svg ${common}><path d="M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z"/><circle cx="12" cy="13" r="4"/></svg>`;
      case "photo":
        return `<svg ${common}><rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/><path d="M21 15l-5-5L5 21"/></svg>`;
      case "stop":
        return `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><rect x="6" y="6" width="12" height="12" rx="2.5"/></svg>`;
      case "system":
        return `<svg ${common}><circle cx="12" cy="12" r="9"/><path d="M12 3a9 9 0 0 1 0 18z" fill="currentColor"/></svg>`;
      case "light":
        return `<svg ${common}><circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M4.93 19.07l1.41-1.41M17.66 6.34l1.41-1.41"/></svg>`;
      case "dark":
        return `<svg ${common}><path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/></svg>`;
      case "amoled":
        return `<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><circle cx="12" cy="12" r="8"/></svg>`;
      case "heart":
        return `<svg ${common} width="16" height="16"><path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78L12 21.23l8.84-8.84a5.5 5.5 0 0 0 0-7.78z"/></svg>`;
      case "heart-fill":
        return `<svg width="16" height="16" viewBox="0 0 24 24" fill="#DC2626" stroke="#DC2626" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78L12 21.23l8.84-8.84a5.5 5.5 0 0 0 0-7.78z"/></svg>`;
      case "trash":
        return `<svg ${common} width="16" height="16"><path d="M3 6h18M8 6V4h8v2M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"/></svg>`;
      default:
        return "";
    }
  }

  function renderPortal() {
    J.applyThemeAndDir();
    const root = document.getElementById("portalRoot");
    if (!root) return;
    root.innerHTML = `
      <main class="dl-stage">
        <section class="dl-card" aria-label="Download JoQR">
          <div class="dl-brand">
            ${LOGO_SVG_MARK}
            <h1 class="dl-title">JoQR</h1>
            <p class="dl-subtitle">Created by Djamel Labidine</p>
          </div>
          <div class="dl-actions">
            <a class="dl-btn dl-btn-android" href="https://tkzpiuzof3hlltk9.public.blob.vercel-storage.com/downloads/JoQR-Android-v1.0.0.apk?download=1">
              <span class="dl-meta"><strong>Download for Android</strong><small>JoQR-Android-v1.0.0.apk · 12.4 MB</small></span>
            </a>
            <a class="dl-btn dl-btn-iphone" href="/iphone/">
              <span class="dl-meta"><strong>Open for iPhone</strong><small>HTTPS Safari · Add to Home Screen (no profile warning)</small></span>
            </a>
          </div>
        </section>
      </main>
    `;
  }

  function renderContentFields(t) {
    const f = J.state.fields;
    switch (J.state.contentType) {
      case "TEXT":
        return `<div><label class="field-label">Message</label><textarea id="inText" rows="4" class="input-box">${escHtml(f.text)}</textarea></div>`;
      case "WIFI":
        return `
          <div><label class="field-label">Network Name (SSID)</label><input id="inWifiSsid" value="${escHtml(f.wifiSsid)}" class="input-box"/></div>
          <div><label class="field-label">Password</label><input id="inWifiPass" value="${escHtml(f.wifiPass)}" class="input-box"/></div>
          <div class="chip-row" style="justify-content:center;">
            ${["WPA", "WEP", "nopass"].map(e => `<button data-wenc="${e}" class="chip ${f.wifiEnc === e ? "active" : ""}">${e === "nopass" ? "Open" : e}</button>`).join("")}
          </div>`;
      case "VCARD":
        return `
          <div><label class="field-label">Full Name</label><input id="inVName" value="${escHtml(f.vcardName)}" class="input-box"/></div>
          <div><label class="field-label">Phone</label><input id="inVPhone" value="${escHtml(f.vcardPhone)}" class="input-box"/></div>
          <div><label class="field-label">Email</label><input id="inVEmail" value="${escHtml(f.vcardEmail)}" class="input-box"/></div>`;
      case "EMAIL":
        return `
          <div><label class="field-label">Recipient</label><input id="inEmailTo" value="${escHtml(f.emailTo)}" class="input-box"/></div>
          <div><label class="field-label">Subject</label><input id="inEmailSubj" value="${escHtml(f.emailSubj)}" class="input-box"/></div>
          <div><label class="field-label">Message</label><textarea id="inEmailBody" rows="2" class="input-box">${escHtml(f.emailBody)}</textarea></div>`;
      case "PHONE":
        return `<div><label class="field-label">Phone Number</label><input id="inPhone" value="${escHtml(f.phone)}" class="input-box"/></div>`;
      case "SMS":
        return `
          <div><label class="field-label">Phone Number</label><input id="inSmsNum" value="${escHtml(f.smsNum)}" class="input-box"/></div>
          <div><label class="field-label">SMS Message</label><textarea id="inSmsMsg" rows="3" class="input-box">${escHtml(f.smsMsg)}</textarea></div>`;
      case "GEO":
        return `
          <div><label class="field-label">Latitude</label><input id="inGeoLat" value="${escHtml(f.geoLat)}" class="input-box"/></div>
          <div><label class="field-label">Longitude</label><input id="inGeoLon" value="${escHtml(f.geoLon)}" class="input-box"/></div>`;
      case "EVENT":
        return `
          <div><label class="field-label">Event Title</label><input id="inEvTitle" value="${escHtml(f.eventTitle)}" class="input-box"/></div>
          <div><label class="field-label">Start (UTC)</label><input id="inEvStart" value="${escHtml(f.eventStart)}" class="input-box"/></div>
          <div><label class="field-label">End (UTC)</label><input id="inEvEnd" value="${escHtml(f.eventEnd)}" class="input-box"/></div>`;
      default:
        return `<div><label class="field-label">Website URL</label><input id="inUrl" value="${escHtml(f.url)}" placeholder="https://example.com" class="input-box"/></div>`;
    }
  }

  function renderStudioTab(t) {
    if (J.state.tab === 0) {
      const curMod = MODULE_SHAPES.find(x => x.id === J.state.style.moduleShape) || MODULE_SHAPES[0];
      const curEye = EYE_STYLES.find(x => x.id === J.state.style.eyeStyle) || EYE_STYLES[0];
      return `
        <div style="font-size:13px;font-weight:700;">${escHtml(t.modTitle)}</div>
        <div class="explainer"><span class="icon-tile">${moduleIconSvg(curMod.id, "#10B981")}</span><div style="font-size:12px;"><strong>${escHtml(curMod.label)}</strong><div class="subcopy">${escHtml(t.modDesc)}</div></div></div>
        <div class="options-grid">${MODULE_SHAPES.map(m => {
          const act = J.state.style.moduleShape === m.id;
          return `<button data-mod="${m.id}" class="option-card ${act ? "active" : ""}"><span class="icon-tile">${moduleIconSvg(m.id, act ? "#10B981" : "#334155")}</span><div><div style="font-size:12px;font-weight:700;">${escHtml(m.label)}</div><div class="subcopy line-clamp-2">${escHtml(m.desc)}</div></div></button>`;
        }).join("")}</div>
        <div style="font-size:13px;font-weight:700;padding-top:6px;">${escHtml(t.eyeTitle)}</div>
        <div class="explainer"><span class="icon-tile">${eyeIconSvg(curEye.id, "#10B981")}</span><div style="font-size:12px;"><strong>${escHtml(curEye.label)}</strong><div class="subcopy">${escHtml(t.eyeDesc)}</div></div></div>
        <div class="options-grid">${EYE_STYLES.map(e => {
          const act = J.state.style.eyeStyle === e.id;
          return `<button data-eye="${e.id}" class="option-card ${act ? "active" : ""}"><span class="icon-tile">${eyeIconSvg(e.id, act ? "#10B981" : "#334155")}</span><div><div style="font-size:12px;font-weight:700;">${escHtml(e.label)}</div><div class="subcopy line-clamp-2">${escHtml(e.desc)}</div></div></button>`;
        }).join("")}</div>
        <div class="range-field" style="padding-top:6px;">
          <div class="range-header"><span>QR code size</span><span id="lblQrScale">${Math.round((J.state.style.qrScale || 1) * 100)}%</span></div>
          <input id="rngQrScale" type="range" min="50" max="100" value="${Math.round((J.state.style.qrScale || 1) * 100)}" style="width:100%;accent-color:var(--primary);"/>
        </div>
        <div class="range-field">
          <div class="range-header"><span>Margin (quiet zone)</span><span id="lblQz">${J.state.style.quietZone} modules</span></div>
          <input id="rngQz" type="range" min="1" max="8" step="1" value="${J.state.style.quietZone}" style="width:100%;accent-color:var(--primary);"/>
        </div>
        <div style="font-size:12px;font-weight:700;padding-top:2px;">Error correction</div>
        <div class="chip-row">${["L", "M", "Q", "H"].map(lvl => `<button data-ec="${lvl}" class="chip ${J.state.style.ec === lvl ? "active" : ""}">${lvl}</button>`).join("")}</div>`;
    }
    if (J.state.tab === 1) {
      const st = J.state.style;
      const curGrad = GRADIENT_TYPES.find(g => g.id === st.gradType) || GRADIENT_TYPES[0];
      const colorBtn = (id, label, argb) => `<button id="${id}" class="color-field-btn"><span class="color-field-left"><span class="color-swatch-box checkerboard"><span class="color-swatch-fill" style="background:${argbToCss(argb)}"></span></span><span class="color-field-meta"><span class="color-field-title">${escHtml(label)}</span><span class="color-field-hex">${escHtml(argb)}</span></span></span></button>`;
      return `
        <div style="font-size:13px;font-weight:700;">Modules &amp; background</div>
        <div class="color-grid">${colorBtn("btnFg", "Modules", st.fg)}${colorBtn("btnBg", "Background", st.bg)}</div>
        <label style="display:flex;align-items:center;justify-content:space-between;font-size:13px;padding:4px 2px;">
          <span>Transparent background</span>
          <input id="chkTrans" type="checkbox" ${st.transparentBg ? "checked" : ""}/>
        </label>
        <div style="display:flex;align-items:center;justify-content:space-between;padding-top:4px;">
          <span style="font-size:13px;font-weight:700;">${escHtml(t.eyeTitle)}</span>
          ${(st.eyeOuter || st.eyeInner) ? `<button id="btnResetEyes" class="link-btn">Reset</button>` : ""}
        </div>
        <div class="color-grid">${colorBtn("btnEyeOuter", "Outer eye", st.eyeOuter || st.fg)}${colorBtn("btnEyeInner", "Inner eye", st.eyeInner || st.fg)}</div>
        <div style="font-size:13px;font-weight:700;padding-top:4px;">${escHtml(t.gradTitle)}</div>
        <div class="explainer"><span class="icon-tile">${gradientIconSvg(curGrad.id, st.fg, st.gradStart, st.gradMid, st.gradEnd, st.gradAngle)}</span><div style="font-size:12px;"><strong>${escHtml(curGrad.label)}</strong><div class="subcopy">${escHtml(t.gradDesc)}</div></div></div>
        <div class="options-grid">${GRADIENT_TYPES.map(g => {
          const act = st.gradType === g.id;
          return `<button data-grad="${g.id}" class="option-card ${act ? "active" : ""}"><span class="icon-tile">${gradientIconSvg(g.id, st.fg, st.gradStart, st.gradMid, st.gradEnd, st.gradAngle)}</span><div><div style="font-size:12px;font-weight:700;">${escHtml(g.label)}</div><div class="subcopy line-clamp-2">${escHtml(g.desc)}</div></div></button>`;
        }).join("")}</div>
        ${st.gradType !== "NONE" ? `
          <div class="color-grid">${colorBtn("btnGradStart", "Start color", st.gradStart)}${colorBtn("btnGradEnd", "End color", st.gradEnd)}</div>
          <label style="display:flex;align-items:center;justify-content:space-between;font-size:13px;padding:2px;">
            <span>3-stop middle color</span>
            <input id="chkGradMid" type="checkbox" ${st.gradMid ? "checked" : ""}/>
          </label>
          ${st.gradMid ? colorBtn("btnGradMid", "Middle color", st.gradMid) : ""}
          ${st.gradType === "LINEAR" ? `<div class="range-field"><div class="range-header"><span>Gradient angle</span><span id="lblGradAngle">${Math.round(st.gradAngle)}°</span></div><input id="rngGradAngle" type="range" min="0" max="360" value="${Math.round(st.gradAngle)}" style="width:100%;accent-color:var(--primary);"/></div>` : ""}
        ` : ""}
        <div style="font-size:13px;font-weight:700;padding-top:4px;">Duotone palettes</div>
        <div class="chip-row">${DUOTONE_PALETTES.map(dp => {
          const act = st.gradType === "NONE" && st.fg === dp.fg && st.bg === dp.bg && !st.transparentBg;
          return `<button data-duotone="${escHtml(dp.name)}" class="palette-chip ${act ? "active" : ""}"><span class="palette-swatch" style="background:${argbToCss(dp.fg)};border-color:${argbToCss(dp.bg)}"></span>${escHtml(dp.name)}</button>`;
        }).join("")}</div>`;
    }
    if (J.state.tab === 2) {
      return `
        <label style="display:flex;align-items:center;justify-content:space-between;font-size:13px;padding:4px 2px;">
          <span>Show center logo (Auto EC H)</span>
          <input id="chkLogo" type="checkbox" ${J.state.style.logoEnabled ? "checked" : ""}/>
        </label>
        ${J.state.style.logoEnabled ? `
          <div class="studio-card" style="padding:12px;border-radius:18px;box-shadow:none;">
            <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;">
              <strong style="font-size:12px;">${escHtml(t.extLogo)}</strong>
              <label for="inLogoFile" id="btnPickLogoFile" class="chip active" style="position:relative;overflow:hidden;display:inline-flex;align-items:center;cursor:pointer;">
                <span>${escHtml(t.uploadLogo)}</span>
                <input id="inLogoFile" type="file" accept="image/*,.png,.jpg,.jpeg,.webp,.gif,.svg,.heic" style="position:absolute;inset:0;width:100%;height:100%;opacity:0;cursor:pointer;"/>
              </label>
            </div>
            ${J.state.externalLogoDataUrl ? `
              <div style="display:flex;align-items:center;gap:8px;padding:6px;border-radius:12px;background:var(--surface);">
                <img src="${J.state.externalLogoDataUrl}" alt="Logo" style="width:34px;height:34px;border-radius:8px;object-fit:contain;background:#fff;"/>
                <span style="font-size:12px;flex:1;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${escHtml(J.state.externalLogoName)}</span>
                <button id="btnClearLogoFile" style="font-size:12px;font-weight:700;color:#DC2626;">${escHtml(t.removeLogo)}</button>
              </div>` : `<div class="subcopy">PNG, JPG, SVG, or WebP from phone gallery/files</div>`}
          </div>
          <div style="display:grid;grid-template-columns:repeat(3,1fr);gap:8px;">
            ${LOGO_PRESETS.map(p => {
              const sel = !J.state.externalLogoDataUrl && J.state.style.logoPreset === p.id;
              return `<button data-lpreset="${p.id}" class="option-card ${sel ? "active" : ""}" style="flex-direction:column;justify-content:center;padding:8px;"><span style="width:28px;height:28px;border-radius:9px;background:${p.tint};display:grid;place-items:center;"><svg viewBox="0 0 24 24" width="16" height="16" fill="#FFF"><path d="${p.path}"/></svg></span><span style="font-size:11px;font-weight:600;">${escHtml(p.label)}</span></button>`;
            }).join("")}
          </div>
          <div class="chip-row">${["SQUARE", "ROUNDED", "SQUIRCLE", "CIRCLE"].map(sh => `<button data-lshape="${sh}" class="chip ${J.state.style.logoShape === sh ? "active" : ""}">${sh[0] + sh.slice(1).toLowerCase()}</button>`).join("")}</div>
          <label style="display:flex;align-items:center;justify-content:space-between;gap:10px;font-size:12px;">
            <span id="lblLogoSize">Size (${Math.round(J.state.style.logoSize * 100)}%)</span>
            <input id="rngLogoSize" type="range" min="10" max="34" value="${Math.round(J.state.style.logoSize * 100)}" style="flex:1;accent-color:var(--primary);"/>
          </label>` : ""}`;
    }
    if (J.state.tab === 3) {
      const curFrame = FRAME_STYLES.find(f => f.id === J.state.style.frameStyle) || FRAME_STYLES[0];
      return `
        <div style="font-size:13px;font-weight:700;">${escHtml(t.frameTitle)}</div>
        <div class="explainer"><span class="icon-tile">${frameIconSvg(curFrame.id, "#10B981", "#4F46E5")}</span><div style="font-size:12px;"><strong>${escHtml(curFrame.label)}</strong><div class="subcopy">${escHtml(t.frameDesc)}</div></div></div>
        <div class="options-grid">${FRAME_STYLES.map(f => {
          const act = J.state.style.frameStyle === f.id;
          return `<button data-frame="${f.id}" class="option-card ${act ? "active" : ""}"><span class="icon-tile">${frameIconSvg(f.id, act ? "#10B981" : "#334155", "#22D3EE")}</span><div><div style="font-size:12px;font-weight:700;">${escHtml(f.label)}</div><div class="subcopy line-clamp-2">${escHtml(f.desc)}</div></div></button>`;
        }).join("")}</div>
        ${J.state.style.frameStyle !== "NONE" ? `
          <div><label class="field-label">${escHtml(t.frameTextLbl)}</label><input id="inFrameText" value="${escHtml(J.state.style.frameText)}" class="input-box"/></div>
          <div class="range-field">
            <div class="range-header"><span>${escHtml(t.frameQrSizeLbl)}</span><span id="lblFrameQrScale">${Math.round((J.state.style.frameQrScale || 1) * 100)}%</span></div>
            <input id="rngFrameQrScale" type="range" min="68" max="100" value="${Math.round((J.state.style.frameQrScale || 1) * 100)}" style="width:100%;accent-color:var(--primary);"/>
          </div>
          <div style="display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:6px;">
            <button id="btnFrameBg" class="color-field-btn" style="padding:7px 8px;"><span class="color-field-left"><span class="color-swatch-box checkerboard"><span class="color-swatch-fill" style="background:${argbToCss(J.state.style.frameBg)}"></span></span><span class="color-field-title">Frame</span></span></button>
            <button id="btnFrameAcc" class="color-field-btn" style="padding:7px 8px;"><span class="color-field-left"><span class="color-swatch-box checkerboard"><span class="color-swatch-fill" style="background:${argbToCss(J.state.style.frameAcc)}"></span></span><span class="color-field-title">Accent</span></span></button>
            <button id="btnFrameFg" class="color-field-btn" style="padding:7px 8px;"><span class="color-field-left"><span class="color-swatch-box checkerboard"><span class="color-swatch-fill" style="background:${argbToCss(J.state.style.frameFg)}"></span></span><span class="color-field-title">Text</span></span></button>
          </div>
          <div style="font-size:13px;font-weight:700;padding-top:10px;">Quick frames</div>
          <div class="h-scroll">
            ${FRAME_EXAMPLES.map(ex => `
              <button data-fexample="${ex.id}" class="example-card ${J.state.style.frameStyle === ex.style && J.state.style.frameText === ex.text ? "active" : ""}">
                <div style="background:${ex.bg};border-radius:10px;padding:8px;display:flex;align-items:center;justify-content:center;min-height:56px;">
                  <span style="font-size:11px;font-weight:800;letter-spacing:0.5px;color:${ex.fg};">${escHtml(ex.text)}</span>
                </div>
                <div style="font-size:11px;font-weight:700;margin-top:4px;color:var(--text);">${escHtml(ex.title)}</div>
                <div style="font-size:10px;color:var(--muted);">${escHtml(ex.subtitle)}</div>
              </button>`).join("")}
          </div>` : ""}`;
    }
    return `
      <div style="display:grid;gap:10px;">
        <button id="btnSaveLib" class="btn btn-primary">${escHtml(t.saveDesign)}</button>
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
          <button id="btnPhonePng" class="btn btn-outline">Save PNG (1024px)</button>
          <button id="btnPhoneSvg" class="btn btn-outline">Save SVG</button>
        </div>
        <button id="btnShareQr" class="btn btn-outline">Share QR Image</button>
      </div>`;
  }

  function renderApp() {
    J.applyThemeAndDir();
    const t = STRINGS[J.state.lang] || STRINGS.en;
    const main = document.getElementById("appMain");
    const nav = document.getElementById("bottomNav");
    if (!main || !nav) return;

    if (J.state.screen !== "scan") J.stopCamera();

    if (J.state.screen === "create") {
      const stepsHtml = [t.type, t.content, t.design].map((lbl, i) => {
        const locked = i === 2 && !J.hasValidContent();
        return `<button data-step="${i}" class="step-pill ${J.state.step === i ? "active" : ""}" style="${locked ? "opacity:0.5;" : ""}">${i + 1}. ${escHtml(lbl)}</button>`;
      }).join("");

      let body = "";
      if (J.state.step === 0) {
        body = `
          <div class="centered-stage">
            <div style="text-align:center;display:flex;flex-direction:column;align-items:center;gap:6px;">
              <div class="hero-emblem"><svg viewBox="0 0 24 24" width="26" height="26" fill="currentColor"><path d="M3 11h8V3H3v8zm2-6h4v4H5V5zm-2 16h8v-8H3v8zm2-6h4v4H5v-4zm8-12v8h8V3h-8zm6 6h-4V5h4v4z"/></svg></div>
              <div style="font-size:20px;font-weight:800;letter-spacing:-0.01em;">${escHtml(t.chooseTitle)}</div>
              <div class="subcopy" style="max-width:290px;">${escHtml(t.chooseSub)}</div>
            </div>
            <div class="type-grid">
              ${CONTENT_TYPES.map(ct => {
                const act = J.state.contentType === ct.id;
                return `<button data-ctype="${ct.id}" class="type-card ${act ? "active" : ""}">
                  <span class="type-medallion" style="background:${act ? ct.accent : ct.accent + "22"}">
                    <svg viewBox="0 0 24 24" width="21" height="21" fill="${act ? "#FFFFFF" : ct.accent}"><path d="${ct.path}"/></svg>
                  </span>
                  <span class="type-name">${escHtml(ct.label)}</span>
                  <span class="type-hint">${escHtml(ct.hint)}</span>
                </button>`;
              }).join("")}
            </div>
            <button data-step="1" class="btn btn-primary" style="width:100%;">Continue</button>
          </div>`;
      } else if (J.state.step === 1) {
        const curType = CONTENT_TYPES.find(ct => ct.id === J.state.contentType) || CONTENT_TYPES[0];
        body = `
          <div class="centered-stage">
            <div class="studio-card">
              <div style="display:flex;flex-direction:column;align-items:center;text-align:center;gap:6px;">
                <span class="type-medallion" style="background:${curType.accent}22;width:48px;height:48px;border-radius:16px;">
                  <svg viewBox="0 0 24 24" width="23" height="23" fill="${curType.accent}"><path d="${curType.path}"/></svg>
                </span>
                <div style="font-size:18px;font-weight:800;">${escHtml(curType.label)} QR</div>
                <div class="subcopy" style="max-width:270px;">${escHtml(t.contentSub)}</div>
              </div>
              <div class="divider"></div>
              ${renderContentFields(t)}
              <div class="btn-row">
                <button data-step="0" class="btn btn-outline">Back</button>
                <button data-step="2" class="btn btn-primary" style="${J.hasValidContent() ? "" : "opacity:0.55;"}">${escHtml(t.design)}</button>
              </div>
            </div>
          </div>`;
      } else {
        const tabs = ["Shape", "Color", "Logo", "Frame", "Export"].map((tb, i) =>
          `<button data-tab="${i}" class="tab-btn ${J.state.tab === i ? "active" : ""}">${tb}</button>`
        ).join("");
        body = `
          <div class="pinned-qr">
            <div class="checkerboard" style="padding:8px;border-radius:14px;">
              <canvas id="studioQrCanvas" width="320" height="320"></canvas>
            </div>
          </div>
          <div class="tabs-strip">${tabs}</div>
          <div style="display:grid;gap:10px;">${renderStudioTab(t)}</div>`;
      }
      main.innerHTML = `<div class="step-row">${stepsHtml}</div>${body}`;
    } else if (J.state.screen === "library") {
      main.innerHTML = `
        <div style="display:flex;align-items:center;justify-content:space-between;">
          <h2 style="margin:0;font-size:18px;">${escHtml(t.library)}</h2>
          ${J.state.saved.length ? `<button id="btnClearLib" class="chip" style="color:#DC2626;">${escHtml(t.clearAll)}</button>` : ""}
        </div>
        ${J.state.saved.length === 0
          ? `<div class="centered-stage">
              <div style="font-size:44px;line-height:1;">📭</div>
              <div class="subcopy" style="margin-top:10px;">No saved QR codes yet</div>
              <div class="subcopy" style="margin-top:4px;max-width:240px;margin-left:auto;margin-right:auto;">Design a QR code and tap “Save design” to add it here.</div>
            </div>`
          : `<div class="options-grid">
              ${J.state.saved.map(d => `
                <div class="studio-card" style="padding:10px;border-radius:20px;gap:8px;">
                  <div style="background:var(--bg);padding:8px;border-radius:14px;display:flex;justify-content:center;">
                    <canvas data-libqr="${d.id}" width="160" height="160" style="width:110px;height:110px;border-radius:8px;"></canvas>
                  </div>
                  <div style="display:flex;align-items:center;justify-content:space-between;gap:4px;">
                    <strong style="font-size:12px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${escHtml(d.name)}</strong>
                    <div style="display:flex;gap:6px;">
                      <button data-fav="${d.id}" aria-label="Favorite">${d.fav ? navIconSvg("heart-fill") : navIconSvg("heart")}</button>
                      <button data-del-lib="${d.id}" style="color:#DC2626;" aria-label="Delete">${navIconSvg("trash")}</button>
                    </div>
                  </div>
                  <button data-edit="${d.id}" class="btn btn-primary" style="min-height:36px;padding:6px 10px;border-radius:12px;font-size:12px;">Edit</button>
                </div>`).join("")}
            </div>`}`;
    } else if (J.state.screen === "scan") {
      main.innerHTML = `
        <h2 style="margin:0;font-size:18px;">${escHtml(t.scan)}</h2>
        <div class="scanner-box">
          <video id="scannerVideo" class="scanner-video ${J.state.cameraActive ? "" : "hidden"}" playsinline muted></video>
          <div class="scanner-scrim"></div>
          <div class="scanner-actions-top">
            <button id="btnToggleCam" class="pill-icon-btn" title="${escHtml(J.state.cameraActive ? t.stopCam : t.startCam)}">${J.state.cameraActive ? navIconSvg("stop") : navIconSvg("cam")}</button>
            <input id="inScanFile" type="file" accept="image/*" capture="environment" class="hidden"/>
            <button id="btnScanPhoto" class="pill-icon-btn" title="${escHtml(t.scanPhoto)}">${navIconSvg("photo")}</button>
          </div>
          <div class="reticle">
            <span class="corner c-tl"></span><span class="corner c-tr"></span>
            <span class="corner c-bl"></span><span class="corner c-br"></span>
            <div class="beam-line"></div>
          </div>
          <div class="scanner-bottom-pill">${escHtml(t.scanPrompt)}</div>
        </div>
        <div class="btn-row">
          <button id="btnCamMain" class="btn btn-primary">${escHtml(J.state.cameraActive ? t.stopCam : t.startCam)}</button>
          <button id="btnScanPhotoMain" class="btn btn-outline">${escHtml(t.scanPhoto)}</button>
        </div>
        <div style="display:flex;align-items:center;justify-content:space-between;padding-top:4px;">
          <strong style="font-size:14px;">Scan history</strong>
          ${J.state.scans.length ? `<button id="btnClearScan" style="font-size:12px;font-weight:700;color:var(--primary);">${escHtml(t.clearAll)}</button>` : ""}
        </div>
        ${J.state.scans.length === 0
          ? `<div class="centered-stage" style="min-height:220px;">
              <div style="font-size:44px;line-height:1;">🔍</div>
              <div class="subcopy" style="margin-top:10px;">No scan history yet</div>
              <div class="subcopy" style="margin-top:4px;max-width:240px;margin-left:auto;margin-right:auto;">Scan a QR code with the camera or a photo to see it here.</div>
            </div>`
          : `<div style="display:grid;gap:8px;">
            ${J.state.scans.map(s => `
            <div class="studio-card" style="padding:12px;border-radius:18px;flex-direction:row;align-items:center;justify-content:space-between;gap:8px;">
              <div style="min-width:0;flex:1;">
                <div style="font-size:12px;font-weight:600;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${escHtml(s.value)}</div>
                <div style="font-size:11px;color:var(--primary);font-weight:600;">${escHtml(s.format)} · ${escHtml(s.time)}</div>
              </div>
              <div style="display:flex;gap:6px;flex-shrink:0;">
                <button data-use-scan="${encodeURIComponent(s.value)}" class="chip active">Create</button>
                <button data-del-scan="${s.id}" style="padding:4px 8px;opacity:0.75;">✕</button>
              </div>
            </div>`).join("")}
          </div>`};
    } else {
      const themes = [
        ["system", "System", "Matches device appearance", navIconSvg("system")],
        ["light", "Light", "Clean bright surfaces", navIconSvg("light")],
        ["dark", "Dark", "Low-glare night theme", navIconSvg("dark")],
        ["amoled", "AMOLED Black", "Pure black OLED contrast", navIconSvg("amoled")]
      ];
      const langs = [
        ["en", "English", "English (LTR)"],
        ["ar", "العربية", "Arabic · RTL layout"],
        ["es", "Español", "Spanish"],
        ["fr", "Français", "French"],
        ["de", "Deutsch", "German"]
      ];
      const installBlock = J.IS_IPHONE
        ? `<div class="studio-card" style="gap:8px;">
            <strong style="font-size:14px;">Install on Home Screen</strong>
            <div class="subcopy">In Safari, tap the <strong>Share</strong> icon at the bottom and choose <strong>Add to Home Screen</strong> to launch JoQR full screen with its app icon.</div>
          </div>`
        : `<div class="studio-card" style="gap:10px;">
            <strong style="font-size:14px;">Install App</strong>
            <div class="subcopy">Install JoQR directly from your browser or tap below to add it to your Home Screen.</div>
            <div class="btn-row">
              <button id="btnInstallPwa" class="btn btn-primary">Install App</button>
            </div>
          </div>`;
      main.innerHTML = `
        <h2 style="margin:0;font-size:18px;">${escHtml(t.settings)}</h2>
        ${installBlock}
        <strong style="font-size:13px;">${escHtml(t.appearance)}</strong>
        <div class="list-group">
          ${themes.map(([k, title, sub, ico]) => `
            <button data-th="${k}" class="list-row">
              <span class="icon-tile" style="border-radius:999px;background:${J.state.theme === k ? "var(--primary-soft)" : "var(--surface-var)"}">${ico}</span>
              <div style="flex:1;min-width:0;"><div style="font-size:13px;font-weight:700;">${escHtml(title)}</div><div class="subcopy">${escHtml(sub)}</div></div>
              <span style="font-weight:700;color:${J.state.theme === k ? "var(--primary)" : "var(--muted)"}">${J.state.theme === k ? "✓" : "○"}</span>
            </button>`).join("")}
        </div>
        <strong style="font-size:13px;">${escHtml(t.language)}</strong>
        <div class="list-group">
          ${langs.map(([k, native, sub]) => `
            <button data-lg="${k}" class="list-row">
              <span class="icon-tile" style="border-radius:999px;font-size:11px;font-weight:800;background:${J.state.lang === k ? "var(--primary-soft)" : "var(--surface-var)"}">${k.toUpperCase()}</span>
              <div style="flex:1;min-width:0;"><div style="font-size:13px;font-weight:700;">${escHtml(native)}</div><div class="subcopy">${escHtml(sub)}</div></div>
              <span style="font-weight:700;color:${J.state.lang === k ? "var(--primary)" : "var(--muted)"}">${J.state.lang === k ? "✓" : "○"}</span>
            </button>`).join("")}
        </div>
        <strong style="font-size:13px;">${escHtml(t.aboutTitle)}</strong>
        <div class="studio-card">
          <div class="brand-row">
            ${LOGO_SVG_MARK}
            <div>
              <div style="font-size:15px;font-weight:800;">JoQR 1.0.0</div>
              <div style="font-size:12px;font-weight:600;color:var(--primary);">${escHtml(t.createdBy)}</div>
            </div>
          </div>
          <div class="subcopy">${escHtml(t.copyNotice)}</div>
        </div>`;
    }

    const navItems = [
      ["create", t.create, navIconSvg("create")],
      ["library", t.library, navIconSvg("library")],
      ["scan", t.scan, navIconSvg("scan")],
      ["settings", t.settings, navIconSvg("settings")]
    ];
    nav.innerHTML = navItems.map(([id, lbl, ico]) =>
      `<button data-nav="${id}" class="nav-item ${J.state.screen === id ? "active" : ""}"><span class="nav-ico">${ico}</span><span>${escHtml(lbl)}</span></button>`
    ).join("");

    J.bindAppEvents();
    J.drawAppCanvases();
  }


  Object.assign(J, { renderPortal, renderContentFields, renderStudioTab, renderApp });
})();

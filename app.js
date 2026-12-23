(() => {
  "use strict";
  const J = (window.JoQR = window.JoQR || {});
  const {
    QR, STRINGS, CONTENT_TYPES, MODULE_SHAPES, EYE_STYLES, GRADIENT_TYPES,
    DUOTONE_PALETTES, FRAME_STYLES, FRAME_EXAMPLES, LOGO_PRESETS, LOGO_SVG_MARK,
    escHtml, argbToCss
  } = J;

  const PAGE = document.body.dataset.page || "portal";
  const IS_IPHONE = PAGE === "iphone";
  const STORAGE_KEY = "joqr_web_state_v2";


  function loadPersisted() {
    try {
      return JSON.parse(localStorage.getItem(STORAGE_KEY) || "null");
    } catch {
      return null;
    }
  }

  const savedStore = loadPersisted() || {};
  const state = {
    screen: "create",
    theme: savedStore.theme || "system",
    lang: savedStore.lang || "en",
    step: 0,
    tab: 0,
    contentType: "URL",
    fields: {
      url: "",
      text: "",
      wifiSsid: "",
      wifiPass: "",
      wifiEnc: "WPA",
      vcardName: "",
      vcardPhone: "",
      vcardEmail: "",
      emailTo: "",
      emailSubj: "",
      emailBody: "",
      phone: "",
      smsNum: "",
      smsMsg: "",
      geoLat: "",
      geoLon: "",
      eventTitle: "",
      eventStart: "",
      eventEnd: ""
    },
    externalLogoDataUrl: null,
    externalLogoName: "",
    externalLogoImg: null,
    cameraActive: false,
    stream: null,
    scanTimer: null,
    deferredInstallPrompt: null,
    style: {
      moduleShape: "SQUARE", eyeStyle: "SQUARE", fg: "#FF000000", bg: "#FFFFFFFF", transparentBg: false,
      gradType: "NONE", gradStart: "#FF10B981", gradMid: "#FF0891B2", gradEnd: "#FF0EA5E9", gradAngle: 45,
      eyeOuter: null, eyeInner: null, quietZone: 4, ec: "M",
      logoEnabled: false, logoPreset: "link", logoSize: 0.20, logoShape: "SQUIRCLE", logoPadding: 8, autoH: true,
      frameStyle: "NONE", frameText: "SCAN ME", frameBg: "#FF000000", frameAcc: "#FF10B981", frameFg: "#FFFFFFFF",
      frameQrScale: 1.0,
      qrScale: 1.0
    },
    saved: Array.isArray(savedStore.saved) ? savedStore.saved : [],
    scans: Array.isArray(savedStore.scans) ? savedStore.scans : []
  };

  function persistState() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify({
        theme: state.theme,
        lang: state.lang,
        saved: state.saved.slice(0, 40),
        scans: state.scans.slice(0, 40)
      }));
    } catch {}
  }


  function showToast(msg) {
    let el = document.getElementById("toast");
    if (!el) return;
    el.textContent = msg;
    el.classList.remove("hidden");
    clearTimeout(el._t);
    el._t = setTimeout(() => el.classList.add("hidden"), 2200);
  }

  function hasValidContent() {
    const f = state.fields;
    switch (state.contentType) {
      case "TEXT": return f.text.trim().length > 0;
      case "WIFI": return f.wifiSsid.trim().length > 0;
      case "VCARD": return f.vcardName.trim().length > 0;
      case "EMAIL": return f.emailTo.trim().length > 0;
      case "PHONE": return f.phone.trim().length > 0;
      case "SMS": return f.smsNum.trim().length > 0;
      case "GEO": return f.geoLat.trim().length > 0 && f.geoLon.trim().length > 0;
      case "EVENT": return f.eventTitle.trim().length > 0;
      default: return f.url.trim().length > 0;
    }
  }

  function currentPayload() {
    const f = state.fields;
    switch (state.contentType) {
      case "TEXT": return f.text || "JoQR";
      case "WIFI": return `WIFI:T:${f.wifiEnc};S:${f.wifiSsid};P:${f.wifiPass};;`;
      case "VCARD": return `BEGIN:VCARD\nVERSION:3.0\nFN:${f.vcardName}\nTEL:${f.vcardPhone}\nEMAIL:${f.vcardEmail}\nEND:VCARD`;
      case "EMAIL": return `mailto:${f.emailTo}?subject=${encodeURIComponent(f.emailSubj)}&body=${encodeURIComponent(f.emailBody)}`;
      case "PHONE": return `tel:${f.phone.trim() || "+1234567890"}`;
      case "SMS": return `smsto:${f.smsNum}:${f.smsMsg}`;
      case "GEO": return `geo:${f.geoLat},${f.geoLon}`;
      case "EVENT": return `BEGIN:VEVENT\nSUMMARY:${f.eventTitle}\nDTSTART:${f.eventStart}\nDTEND:${f.eventEnd}\nEND:VEVENT`;
      default: return f.url.trim() || "https://joqr.app";
    }
  }

  function effectiveEc() { return (state.style.logoEnabled && state.style.autoH) ? "H" : state.style.ec; }


  function applyThemeAndDir() {
    const t = STRINGS[state.lang] || STRINGS.en;
    document.documentElement.dir = t.dir;
    document.documentElement.lang = state.lang;
    const prefersDark = window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches;
    const effective = state.theme === "system" ? (prefersDark ? "dark" : "light") : state.theme;
    document.body.classList.remove("theme-light", "theme-dark", "theme-amoled");
    document.body.classList.add(`theme-${effective}`);
  }

  function openColorPicker(title, currentArgb, onApply) {
    const modal = document.getElementById("colorModal");
    if (!modal) return;
    document.getElementById("colorModalTitle").textContent = title;
    let hex = String(currentArgb || "#FF000000").replace("#", "").padStart(8, "F").toUpperCase();
    const cA = document.getElementById("cA"), cR = document.getElementById("cR"), cG = document.getElementById("cG"), cB = document.getElementById("cB");
    const vA = document.getElementById("vA"), vR = document.getElementById("vR"), vG = document.getElementById("vG"), vB = document.getElementById("vB");
    const hexInput = document.getElementById("colorModalHex"), preview = document.getElementById("colorModalPreview");
    function setFromHex(h, keepInput = false) {
      hex = h.replace("#", "").padStart(8, "F").toUpperCase();
      cA.value = parseInt(hex.slice(0, 2), 16); cR.value = parseInt(hex.slice(2, 4), 16);
      cG.value = parseInt(hex.slice(4, 6), 16); cB.value = parseInt(hex.slice(6, 8), 16);
      syncUi(keepInput);
    }
    function syncUi(keepInput = false) {
      vA.textContent = cA.value; vR.textContent = cR.value; vG.textContent = cG.value; vB.textContent = cB.value;
      const to2 = n => Number(n).toString(16).padStart(2, "0").toUpperCase();
      hex = to2(cA.value) + to2(cR.value) + to2(cG.value) + to2(cB.value);
      if (!keepInput) hexInput.value = "#" + hex;
      hexInput.style.borderColor = "";
      preview.style.background = argbToCss("#" + hex);
    }
    [cA, cR, cG, cB].forEach(el => el.oninput = () => syncUi(false));
    hexInput.oninput = () => {
      const clean = hexInput.value.trim().replace("#", "");
      if (/^[0-9a-fA-F]{6}$/.test(clean)) setFromHex("FF" + clean, true);
      else if (/^[0-9a-fA-F]{8}$/.test(clean)) setFromHex(clean, true);
      else hexInput.style.borderColor = "#DC2626";
    };
    const sw = document.getElementById("colorModalSwatches");
    const PAL = ["#FF0F172A", "#FF041110", "#FFFFFFFF", "#FF10B981", "#FF34D399", "#FFF59E0B", "#FFFB7185", "#FF4F46E5", "#FF007AFF", "#FF0891B2", "#FFA855F7", "#FFDC2626"];
    sw.innerHTML = PAL.map(c => `<button data-c="${c}" style="width:28px;height:28px;border-radius:999px;border:1px solid rgba(0,0,0,0.2);background:${argbToCss(c)}"></button>`).join("");
    sw.querySelectorAll("button").forEach(b => b.onclick = () => setFromHex(b.dataset.c));
    setFromHex(hex);
    modal.classList.remove("hidden");
    document.getElementById("colorModalClose").onclick = () => modal.classList.add("hidden");
    document.getElementById("colorModalApply").onclick = () => { onApply("#" + hex); modal.classList.add("hidden"); J.renderApp(); };
  }


  function drawAppCanvases() {
    const studioCanvas = document.getElementById("studioQrCanvas");
    if (studioCanvas) J.renderQrCanvas(studioCanvas);
    document.querySelectorAll("[data-libqr]").forEach(c => {
      const d = state.saved.find(x => x.id === Number(c.dataset.libqr));
      if (d) J.renderQrCanvas(c, { ...state.style, logoEnabled: false }, d.payload);
    });
  }

  function refreshLiveStudioCanvas() {
    const c = document.getElementById("studioQrCanvas");
    if (c) J.renderQrCanvas(c);
  }

  async function startCamera() {
    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
      showToast("Camera requires HTTPS on mobile");
      return;
    }
    try {
      state.stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: "environment" } });
      state.cameraActive = true;
      J.renderApp();
      const video = document.getElementById("scannerVideo");
      if (video && state.stream) {
        video.srcObject = state.stream;
        await video.play();
        if ("BarcodeDetector" in window) {
          const detector = new window.BarcodeDetector({ formats: ["qr_code", "ean_13", "code_128"] });
          state.scanTimer = setInterval(async () => {
            if (!state.cameraActive || video.readyState < 2) return;
            try {
              const codes = await detector.detect(video);
              if (codes.length && codes[0].rawValue) {
                addScanResult(codes[0].rawValue, codes[0].format || "QR_CODE");
                stopCamera();
              }
            } catch {}
          }, 400);
        } else {
          showToast("Live camera on · tap Photo Scan if auto-detect is unsupported");
        }
      }
    } catch {
      showToast("Camera permission denied or unavailable");
    }
  }

  function stopCamera() {
    clearInterval(state.scanTimer);
    state.scanTimer = null;
    if (state.stream) {
      state.stream.getTracks().forEach(tr => tr.stop());
      state.stream = null;
    }
    state.cameraActive = false;
  }

  function addScanResult(value, format) {
    const now = new Date();
    const hhmm = now.toTimeString().slice(0, 5);
    state.scans.unshift({ id: Date.now(), value, format: String(format).toUpperCase(), time: hhmm });
    persistState();
    showToast(`Scanned: ${value.slice(0, 28)}`);
    J.renderApp();
  }

  function bindAppEvents() {
    document.querySelectorAll("[data-nav]").forEach(b => b.onclick = () => { state.screen = b.dataset.nav; J.renderApp(); });
    document.querySelectorAll("[data-step]").forEach(b => b.onclick = () => {
      const target = Number(b.dataset.step);
      if (target === 2 && !hasValidContent()) {
        showToast("Please enter your content first");
        return;
      }
      state.step = target;
      J.renderApp();
    });
    document.querySelectorAll("[data-tab]").forEach(b => b.onclick = () => { state.tab = Number(b.dataset.tab); J.renderApp(); });
    document.querySelectorAll("[data-ctype]").forEach(b => b.onclick = () => { state.contentType = b.dataset.ctype; J.renderApp(); });
    document.querySelectorAll("[data-mod]").forEach(b => b.onclick = () => { state.style.moduleShape = b.dataset.mod; J.renderApp(); });
    document.querySelectorAll("[data-eye]").forEach(b => b.onclick = () => { state.style.eyeStyle = b.dataset.eye; J.renderApp(); });
    document.querySelectorAll("[data-grad]").forEach(b => b.onclick = () => { state.style.gradType = b.dataset.grad; J.renderApp(); });
    document.querySelectorAll("[data-frame]").forEach(b => b.onclick = () => { state.style.frameStyle = b.dataset.frame; J.renderApp(); });
    document.querySelectorAll("[data-fexample]").forEach(b => b.onclick = () => {
      const ex = FRAME_EXAMPLES.find(x => x.id === b.dataset.fexample);
      if (ex) {
        state.style.frameStyle = ex.style; state.style.frameText = ex.text;
        state.style.frameFg = ex.fg; state.style.frameBg = ex.bg; state.style.frameAcc = ex.acc;
        showToast(`Applied ${ex.title}`);
        J.renderApp();
      }
    });
    document.querySelectorAll("[data-lpreset]").forEach(b => b.onclick = () => {
      state.externalLogoDataUrl = null; state.externalLogoImg = null; state.externalLogoName = "";
      state.style.logoPreset = b.dataset.lpreset; J.renderApp();
    });
    document.querySelectorAll("[data-ec]").forEach(b => b.onclick = () => { state.style.ec = b.dataset.ec; J.renderApp(); });
    document.querySelectorAll("[data-lshape]").forEach(b => b.onclick = () => { state.style.logoShape = b.dataset.lshape; J.renderApp(); });
    document.querySelectorAll("[data-wenc]").forEach(b => b.onclick = () => { state.fields.wifiEnc = b.dataset.wenc; J.renderApp(); });
    document.querySelectorAll("[data-th]").forEach(b => b.onclick = () => { state.theme = b.dataset.th; persistState(); J.renderApp(); });
    document.querySelectorAll("[data-lg]").forEach(b => b.onclick = () => { state.lang = b.dataset.lg; persistState(); J.renderApp(); });

    const bindVal = (id, fn) => { const el = document.getElementById(id); if (el) el.oninput = (e) => { fn(e.target.value); refreshLiveStudioCanvas(); }; };
    bindVal("inUrl", v => state.fields.url = v);
    bindVal("inText", v => state.fields.text = v);
    bindVal("inWifiSsid", v => state.fields.wifiSsid = v);
    bindVal("inWifiPass", v => state.fields.wifiPass = v);
    bindVal("inVName", v => state.fields.vcardName = v);
    bindVal("inVPhone", v => state.fields.vcardPhone = v);
    bindVal("inVEmail", v => state.fields.vcardEmail = v);
    bindVal("inEmailTo", v => state.fields.emailTo = v);
    bindVal("inEmailSubj", v => state.fields.emailSubj = v);
    bindVal("inEmailBody", v => state.fields.emailBody = v);
    bindVal("inPhone", v => state.fields.phone = v);
    bindVal("inSmsNum", v => state.fields.smsNum = v);
    bindVal("inSmsMsg", v => state.fields.smsMsg = v);
    bindVal("inGeoLat", v => state.fields.geoLat = v);
    bindVal("inGeoLon", v => state.fields.geoLon = v);
    bindVal("inEvTitle", v => state.fields.eventTitle = v);
    bindVal("inEvStart", v => state.fields.eventStart = v);
    bindVal("inEvEnd", v => state.fields.eventEnd = v);
    bindVal("inFrameText", v => state.style.frameText = v);

    const chkTrans = document.getElementById("chkTrans");
    if (chkTrans) chkTrans.onchange = e => { state.style.transparentBg = e.target.checked; J.renderApp(); };
    const chkGradMid = document.getElementById("chkGradMid");
    if (chkGradMid) chkGradMid.onchange = e => { state.style.gradMid = e.target.checked ? "#FF6366F1" : null; J.renderApp(); };
    const btnResetEyes = document.getElementById("btnResetEyes");
    if (btnResetEyes) btnResetEyes.onclick = () => { state.style.eyeOuter = null; state.style.eyeInner = null; J.renderApp(); };
    document.querySelectorAll("[data-duotone]").forEach(b => b.onclick = () => {
      const dp = DUOTONE_PALETTES.find(x => x.name === b.dataset.duotone);
      if (dp) {
        state.style.fg = dp.fg; state.style.bg = dp.bg; state.style.eyeOuter = dp.eye; state.style.eyeInner = null;
        state.style.transparentBg = false; state.style.gradType = "NONE";
        J.renderApp();
      }
    });
    const rngGradAngle = document.getElementById("rngGradAngle");
    if (rngGradAngle) rngGradAngle.oninput = e => {
      state.style.gradAngle = Number(e.target.value);
      const lbl = document.getElementById("lblGradAngle");
      if (lbl) lbl.textContent = `${e.target.value}°`;
      refreshLiveStudioCanvas();
    };
    const rngQrScale = document.getElementById("rngQrScale");
    if (rngQrScale) rngQrScale.oninput = e => {
      state.style.qrScale = Number(e.target.value) / 100;
      const lbl = document.getElementById("lblQrScale");
      if (lbl) lbl.textContent = `${e.target.value}%`;
      refreshLiveStudioCanvas();
    };
    const rngQz = document.getElementById("rngQz");
    if (rngQz) rngQz.oninput = e => {
      state.style.quietZone = Number(e.target.value);
      const lbl = document.getElementById("lblQz");
      if (lbl) lbl.textContent = `${e.target.value} modules`;
      refreshLiveStudioCanvas();
    };
    const rngFrameQrScale = document.getElementById("rngFrameQrScale");
    if (rngFrameQrScale) rngFrameQrScale.oninput = e => {
      state.style.frameQrScale = Number(e.target.value) / 100;
      const lbl = document.getElementById("lblFrameQrScale");
      if (lbl) lbl.textContent = `${e.target.value}%`;
      refreshLiveStudioCanvas();
    };
    const chkLogo = document.getElementById("chkLogo");
    if (chkLogo) chkLogo.onchange = e => { state.style.logoEnabled = e.target.checked; J.renderApp(); };

    const inLogoFile = document.getElementById("inLogoFile");
    if (inLogoFile) {
      inLogoFile.onchange = e => {
        const file = e.target.files && e.target.files[0];
        if (!file) return;
        const applyLoadedImg = (img, previewUrl, isObjectUrl) => {
          state.externalLogoDataUrl = previewUrl;
          state.externalLogoName = file.name || "Logo";
          state.externalLogoImg = img;
          state.style.logoEnabled = true;
          showToast(`Loaded ${state.externalLogoName}`);
          J.renderApp();
        };
        const tryObjectUrl = () => {
          if (!URL || !URL.createObjectURL) {
            showToast("Could not load this image file");
            return;
          }
          const objUrl = URL.createObjectURL(file);
          const img = new Image();
          img.onload = () => applyLoadedImg(img, objUrl, true);
          img.onerror = () => {
            try { URL.revokeObjectURL(objUrl); } catch {}
            showToast("Could not load this image file");
          };
          img.src = objUrl;
        };
        const r = new FileReader();
        r.onerror = () => tryObjectUrl();
        r.onload = ev => {
          const dataUrl = ev.target && ev.target.result;
          if (!dataUrl) { tryObjectUrl(); return; }
          const img = new Image();
          img.onload = () => applyLoadedImg(img, dataUrl, false);
          img.onerror = () => tryObjectUrl();
          img.src = dataUrl;
        };
        r.readAsDataURL(file);
      };
    }
    const btnClearLogo = document.getElementById("btnClearLogoFile");
    if (btnClearLogo) btnClearLogo.onclick = () => { state.externalLogoDataUrl = null; state.externalLogoImg = null; state.externalLogoName = ""; J.renderApp(); };

    const rngLogoSize = document.getElementById("rngLogoSize");
    if (rngLogoSize) rngLogoSize.oninput = e => {
      state.style.logoSize = Number(e.target.value) / 100;
      const lbl = document.getElementById("lblLogoSize");
      if (lbl) lbl.textContent = `Size (${e.target.value}%)`;
      refreshLiveStudioCanvas();
    };

    const btnFg = document.getElementById("btnFg");
    if (btnFg) btnFg.onclick = () => openColorPicker("Module color", state.style.fg, v => state.style.fg = v);
    const btnBg = document.getElementById("btnBg");
    if (btnBg) btnBg.onclick = () => openColorPicker("Background color", state.style.bg, v => state.style.bg = v);
    const btnEyeOuter = document.getElementById("btnEyeOuter");
    if (btnEyeOuter) btnEyeOuter.onclick = () => openColorPicker("Outer eye color", state.style.eyeOuter || state.style.fg, v => state.style.eyeOuter = v);
    const btnEyeInner = document.getElementById("btnEyeInner");
    if (btnEyeInner) btnEyeInner.onclick = () => openColorPicker("Inner eye color", state.style.eyeInner || state.style.fg, v => state.style.eyeInner = v);
    const btnGradStart = document.getElementById("btnGradStart");
    if (btnGradStart) btnGradStart.onclick = () => openColorPicker("Gradient start", state.style.gradStart, v => state.style.gradStart = v);
    const btnGradMid = document.getElementById("btnGradMid");
    if (btnGradMid) btnGradMid.onclick = () => openColorPicker("Gradient middle", state.style.gradMid || "#FF6366F1", v => state.style.gradMid = v);
    const btnGradEnd = document.getElementById("btnGradEnd");
    if (btnGradEnd) btnGradEnd.onclick = () => openColorPicker("Gradient end", state.style.gradEnd, v => state.style.gradEnd = v);
    const btnFrameBg = document.getElementById("btnFrameBg");
    if (btnFrameBg) btnFrameBg.onclick = () => openColorPicker("Frame primary", state.style.frameBg, v => state.style.frameBg = v);
    const btnFrameAcc = document.getElementById("btnFrameAcc");
    if (btnFrameAcc) btnFrameAcc.onclick = () => openColorPicker("Frame accent", state.style.frameAcc, v => state.style.frameAcc = v);
    const btnFrameFg = document.getElementById("btnFrameFg");
    if (btnFrameFg) btnFrameFg.onclick = () => openColorPicker("Frame text", state.style.frameFg, v => state.style.frameFg = v);

    const btnSaveLib = document.getElementById("btnSaveLib");
    if (btnSaveLib) btnSaveLib.onclick = () => {
      state.saved.unshift({ id: Date.now(), name: `${state.contentType} QR`, type: state.contentType, payload: currentPayload(), fav: false });
      persistState();
      showToast("Saved to library");
    };
    const btnPng = document.getElementById("btnPhonePng"); if (btnPng) btnPng.onclick = () => J.exportPng();
    const btnSvg = document.getElementById("btnPhoneSvg"); if (btnSvg) btnSvg.onclick = () => J.exportSvg();
    const btnShare = document.getElementById("btnShareQr"); if (btnShare) btnShare.onclick = () => J.shareQrImage();

    document.querySelectorAll("[data-del-lib]").forEach(b => b.onclick = () => { state.saved = state.saved.filter(x => x.id !== Number(b.dataset.delLib)); persistState(); J.renderApp(); });
    document.querySelectorAll("[data-fav]").forEach(b => b.onclick = () => { const d = state.saved.find(x => x.id === Number(b.dataset.fav)); if (d) d.fav = !d.fav; persistState(); J.renderApp(); });
    const btnClearLib = document.getElementById("btnClearLib");
    if (btnClearLib) btnClearLib.onclick = () => { state.saved = []; persistState(); J.renderApp(); };
    document.querySelectorAll("[data-edit]").forEach(b => b.onclick = () => {
      const d = state.saved.find(x => x.id === Number(b.dataset.edit));
      if (d) { state.contentType = "URL"; state.fields.url = d.payload; state.screen = "create"; state.step = 2; J.renderApp(); }
    });

    document.querySelectorAll("[data-del-scan]").forEach(b => b.onclick = () => { state.scans = state.scans.filter(x => x.id !== Number(b.dataset.delScan)); persistState(); J.renderApp(); });
    const btnClearScan = document.getElementById("btnClearScan");
    if (btnClearScan) btnClearScan.onclick = () => { state.scans = []; persistState(); J.renderApp(); };
    document.querySelectorAll("[data-use-scan]").forEach(b => b.onclick = () => {
      state.fields.url = decodeURIComponent(b.dataset.useScan);
      state.contentType = "URL"; state.screen = "create"; state.step = 2; J.renderApp();
    });

    const toggleCam = () => state.cameraActive ? (stopCamera(), J.renderApp()) : startCamera();
    const btnToggleCam = document.getElementById("btnToggleCam"); if (btnToggleCam) btnToggleCam.onclick = toggleCam;
    const btnCamMain = document.getElementById("btnCamMain"); if (btnCamMain) btnCamMain.onclick = toggleCam;

    const inScanFile = document.getElementById("inScanFile");
    const openScanPhoto = () => { if (inScanFile) inScanFile.click(); };
    const btnScanPhoto = document.getElementById("btnScanPhoto"); if (btnScanPhoto) btnScanPhoto.onclick = openScanPhoto;
    const btnScanPhotoMain = document.getElementById("btnScanPhotoMain"); if (btnScanPhotoMain) btnScanPhotoMain.onclick = openScanPhoto;
    if (inScanFile) {
      inScanFile.onchange = async (e) => {
        const file = e.target.files && e.target.files[0];
        if (!file) return;
        if ("BarcodeDetector" in window) {
          try {
            const bmp = await createImageBitmap(file);
            const det = new window.BarcodeDetector({ formats: ["qr_code", "ean_13", "code_128"] });
            const res = await det.detect(bmp);
            if (res.length && res[0].rawValue) addScanResult(res[0].rawValue, res[0].format || "QR_CODE");
            else showToast("No QR code detected in image");
          } catch {
            showToast("Could not decode image");
          }
        } else {
          showToast("Photo QR decode needs Chrome/Edge BarcodeDetector");
        }
      };
    }

    const btnInstall = document.getElementById("btnInstallPwa");
    if (btnInstall) {
      btnInstall.onclick = async () => {
        if (state.deferredInstallPrompt) {
          state.deferredInstallPrompt.prompt();
          await state.deferredInstallPrompt.userChoice;
          state.deferredInstallPrompt = null;
        } else {
          showToast("In browser menu ⋮ tap Add to Home screen / Install app");
        }
      };
    }
  }

  window.addEventListener("beforeinstallprompt", (e) => {
    e.preventDefault();
    state.deferredInstallPrompt = e;
  });

  if ("serviceWorker" in navigator) {
    window.addEventListener("load", () => {
      navigator.serviceWorker.register("/sw.js").catch(() => {});
    });
  }

  Object.assign(J, {
    PAGE, IS_IPHONE, state, persistState, showToast, hasValidContent, currentPayload, effectiveEc,
    applyThemeAndDir, openColorPicker, drawAppCanvases, refreshLiveStudioCanvas,
    startCamera, stopCamera, addScanResult, bindAppEvents
  });

  if (PAGE === "portal") J.renderPortal();
  else J.renderApp();
})();

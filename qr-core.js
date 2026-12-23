(() => {
  "use strict";
  const J = (window.JoQR = window.JoQR || {});

  const QR = (() => {
    const EXP = new Uint8Array(512), LOG = new Uint8Array(256);
    let x = 1;
    for (let i = 0; i < 255; i++) { EXP[i] = x; LOG[x] = i; x <<= 1; if (x & 0x100) x ^= 0x11d; }
    for (let i = 255; i < 512; i++) EXP[i] = EXP[i - 255];
    const gfMul = (a, b) => (a === 0 || b === 0) ? 0 : EXP[LOG[a] + LOG[b]];
    function rsGenPoly(deg) {
      let p = [1];
      for (let i = 0; i < deg; i++) {
        const next = new Array(p.length + 1).fill(0);
        for (let j = 0; j < p.length; j++) { next[j] ^= p[j]; next[j + 1] ^= gfMul(p[j], EXP[i]); }
        p = next;
      }
      return p;
    }
    function rsEncode(data, ecCount) {
      const gen = rsGenPoly(ecCount), res = new Uint8Array(data.length + ecCount);
      res.set(data, 0);
      for (let i = 0; i < data.length; i++) {
        const coef = res[i];
        if (coef !== 0) for (let j = 0; j < gen.length; j++) res[i + j] ^= gfMul(gen[j], coef);
      }
      return res.slice(data.length);
    }
    const SPECS = {
      1: { L: [19, 7, 1, 19, 0, 0], M: [16, 10, 1, 16, 0, 0], Q: [13, 13, 1, 13, 0, 0], H: [9, 17, 1, 9, 0, 0] },
      2: { L: [34, 10, 1, 34, 0, 0], M: [28, 16, 1, 28, 0, 0], Q: [22, 22, 1, 22, 0, 0], H: [16, 28, 1, 16, 0, 0] },
      3: { L: [55, 15, 1, 55, 0, 0], M: [44, 26, 1, 44, 0, 0], Q: [34, 18, 2, 17, 0, 0], H: [26, 22, 2, 13, 0, 0] },
      4: { L: [80, 20, 1, 80, 0, 0], M: [64, 18, 2, 32, 0, 0], Q: [48, 26, 2, 24, 0, 0], H: [36, 16, 4, 9, 0, 0] },
      5: { L: [108, 26, 1, 108, 0, 0], M: [86, 24, 2, 43, 0, 0], Q: [62, 18, 2, 15, 2, 16], H: [46, 22, 2, 11, 2, 12] },
      6: { L: [136, 18, 2, 68, 0, 0], M: [108, 16, 4, 27, 0, 0], Q: [76, 24, 4, 19, 0, 0], H: [60, 28, 4, 15, 0, 0] }
    };
    const ALIGN = { 1: [], 2: [6, 18], 3: [6, 22], 4: [6, 26], 5: [6, 30], 6: [6, 34] };
    const EC_BITS = { L: 1, M: 0, Q: 3, H: 2 };
    function formatBits(ecLevel, mask) {
      const d = (EC_BITS[ecLevel] << 3) | mask;
      let v = d << 10;
      for (let i = 14; i >= 10; i--) if ((v >> i) & 1) v ^= 0x537 << (i - 10);
      return ((d << 10) | v) ^ 0x5412;
    }
    function encode(text, ecLevel) {
      const bytes = new TextEncoder().encode(text || "https://joqr.app");
      let version = 6;
      for (let v = 1; v <= 6; v++) {
        if (bytes.length + 2 <= SPECS[v][ecLevel][0]) { version = v; break; }
      }
      const [totalData, ecPerBlock, g1C, g1D, g2C, g2D] = SPECS[version][ecLevel];
      const payload = bytes.slice(0, totalData - 2);
      const bits = [];
      const pushBits = (val, n) => { for (let i = n - 1; i >= 0; i--) bits.push((val >> i) & 1); };
      pushBits(0b0100, 4);
      pushBits(payload.length, 8);
      for (const b of payload) pushBits(b, 8);
      const totalBits = totalData * 8;
      pushBits(0, Math.min(4, totalBits - bits.length));
      while (bits.length % 8 !== 0) bits.push(0);
      for (let p = 0; bits.length < totalBits; p++) pushBits(p % 2 === 0 ? 0xEC : 0x11, 8);
      const dataCw = new Uint8Array(totalData);
      for (let i = 0; i < totalData; i++) {
        let v = 0;
        for (let b = 0; b < 8; b++) v = (v << 1) | bits[i * 8 + b];
        dataCw[i] = v;
      }
      const dataBlocks = [], ecBlocks = [];
      let offset = 0;
      for (let i = 0; i < g1C; i++) { const blk = dataCw.slice(offset, offset + g1D); dataBlocks.push(blk); ecBlocks.push(rsEncode(blk, ecPerBlock)); offset += g1D; }
      for (let i = 0; i < g2C; i++) { const blk = dataCw.slice(offset, offset + g2D); dataBlocks.push(blk); ecBlocks.push(rsEncode(blk, ecPerBlock)); offset += g2D; }
      const finalCw = [];
      for (let i = 0; i < Math.max(g1D, g2D); i++) for (const b of dataBlocks) if (i < b.length) finalCw.push(b[i]);
      for (let i = 0; i < ecPerBlock; i++) for (const b of ecBlocks) finalCw.push(b[i]);
      const n = 17 + 4 * version;
      const grid = Array.from({ length: n }, () => Array(n).fill(null));
      const fixed = Array.from({ length: n }, () => Array(n).fill(false));
      const setMod = (r, c, val) => { if (r >= 0 && r < n && c >= 0 && c < n) { grid[r][c] = val; fixed[r][c] = true; } };
      const placeFinder = (r0, c0) => {
        for (let dr = -1; dr <= 7; dr++) for (let dc = -1; dc <= 7; dc++) {
          const r = r0 + dr, c = c0 + dc;
          if (r < 0 || r >= n || c < 0 || c >= n) continue;
          const inO = dr >= 0 && dr <= 6 && dc >= 0 && dc <= 6;
          setMod(r, c, inO && (dr === 0 || dr === 6 || dc === 0 || dc === 6 || (dr >= 2 && dr <= 4 && dc >= 2 && dc <= 4)));
        }
      };
      placeFinder(0, 0); placeFinder(0, n - 7); placeFinder(n - 7, 0);
      for (const r of ALIGN[version]) for (const c of ALIGN[version]) {
        if (fixed[r][c]) continue;
        for (let dr = -2; dr <= 2; dr++) for (let dc = -2; dc <= 2; dc++) setMod(r + dr, c + dc, Math.max(Math.abs(dr), Math.abs(dc)) !== 1);
      }
      for (let i = 8; i < n - 8; i++) { if (!fixed[6][i]) setMod(6, i, i % 2 === 0); if (!fixed[i][6]) setMod(i, 6, i % 2 === 0); }
      setMod(n - 8, 8, true);
      for (let i = 0; i < 9; i++) { if (!fixed[8][i]) setMod(8, i, false); if (!fixed[i][8]) setMod(i, 8, false); }
      for (let i = 0; i < 8; i++) { if (!fixed[8][n - 1 - i]) setMod(8, n - 1 - i, false); if (!fixed[n - 1 - i][8]) setMod(n - 1 - i, 8, false); }
      const allBits = [];
      for (const cw of finalCw) for (let b = 7; b >= 0; b--) allBits.push((cw >> b) & 1);
      let bitIdx = 0, up = true;
      for (let col = n - 1; col > 0; col -= 2) {
        if (col === 6) col--;
        for (let step = 0; step < n; step++) {
          const row = up ? (n - 1 - step) : step;
          for (const dc of [0, -1]) {
            const c = col + dc;
            if (!fixed[row][c]) grid[row][c] = bitIdx < allBits.length ? allBits[bitIdx++] === 1 : false;
          }
        }
        up = !up;
      }
      const maskFns = [
        (r, c) => (r + c) % 2 === 0, (r, c) => r % 2 === 0, (r, c) => c % 3 === 0, (r, c) => (r + c) % 3 === 0,
        (r, c) => (Math.floor(r / 2) + Math.floor(c / 3)) % 2 === 0, (r, c) => ((r * c) % 2 + (r * c) % 3) === 0,
        (r, c) => (((r * c) % 2 + (r * c) % 3) % 2) === 0, (r, c) => (((r + c) % 2 + (r * c) % 3) % 2) === 0
      ];
      let bestGrid = null, bestScore = Infinity;
      for (let m = 0; m < 8; m++) {
        const g = grid.map(row => row.slice()), fn = maskFns[m];
        for (let r = 0; r < n; r++) for (let c = 0; c < n; c++) if (!fixed[r][c] && fn(r, c)) g[r][c] = !g[r][c];
        const fmt = formatBits(ecLevel, m);
        for (let i = 0; i < 15; i++) {
          const bit = ((fmt >> i) & 1) === 1;
          if (i < 6) g[i][8] = bit; else if (i < 8) g[i + 1][8] = bit; else g[8][14 - i + (i === 8 ? 1 : 0)] = bit;
          if (i < 8) g[8][n - 1 - i] = bit; else g[n - 15 + i][8] = bit;
        }
        let darkCount = 0, score = 0;
        for (let r = 0; r < n; r++) {
          let run = 1;
          for (let c = 0; c < n; c++) {
            if (g[r][c]) darkCount++;
            if (c > 0 && g[r][c] === g[r][c - 1]) { run++; if (run === 5) score += 3; else if (run > 5) score += 1; } else run = 1;
          }
        }
        score += Math.floor(Math.abs((darkCount * 100) / (n * n) - 50) / 5) * 10;
        if (score < bestScore) { bestScore = score; bestGrid = g; }
      }
      const flat = new Array(n * n);
      for (let r = 0; r < n; r++) for (let c = 0; c < n; c++) flat[r * n + c] = bestGrid[r][c];
      return { dimension: n, modules: flat };
    }
    return { encode };
  })();

  const STRINGS = {
    en: {
      dir: "ltr", create: "Create", library: "Library", scan: "Scan", settings: "Settings",
      type: "Type", content: "Content", design: "Design", scannable: "Scannable", risky: "Risky",
      saveDesign: "Save design", aboutTitle: "About JoQR", createdBy: "Created by Djamel Labidine",
      copyNotice: "Copyright © 2026 Djamel Labidine. All rights reserved.",
      scanPrompt: "Point your camera at a QR code", appearance: "Appearance", language: "Language",
      clearAll: "Clear all", modTitle: "Module shape",
      modDesc: "Data modules are the tiny patterns inside your QR code that store your content. Pick a shape while keeping strong contrast.",
      eyeTitle: "Finder eyes",
      eyeDesc: "Finder eyes are the three corner markers scanners detect first to align and read the code.",
      frameTitle: "Frames & CTA badges",
      frameDesc: "Frames wrap your centered QR code with a clear scan prompt so people immediately know what action awaits.",
      extLogo: "External logo file", uploadLogo: "Upload file", removeLogo: "Remove",
      frameTextLbl: "Call-to-action label", frameExamplesLbl: "Frame examples",
      chooseTitle: "What do you want to encode?", chooseSub: "Pick a format below to start creating your QR code",
      contentSub: "Fill in your details below — everything stays private on your device",
      portalHero: "One QR Studio — Two Native Phone Editions",
      portalSub: "Open the Android Material 3 edition or the iPhone iOS edition directly in your phone browser, install on your Home Screen, or download the Android project.",
      openAndroid: "Open Android Version", openIphone: "Open iPhone Version",
      dlAndroidZip: "Copy Android Link", detectedAndroid: "Recommended for this Android device",
      detectedIphone: "Recommended for this iPhone / iPad", startCam: "Start Camera", stopCam: "Stop Camera", scanPhoto: "Scan Photo",
      gradTitle: "Color gradient", gradDesc: "Blend module colors seamlessly with linear, radial, or sweep gradients while keeping high scanner contrast.",
      frameQrSizeLbl: "QR size in frame"
    },
    ar: {
      dir: "rtl", create: "إنشاء", library: "المكتبة", scan: "مسح", settings: "الإعدادات",
      type: "النوع", content: "المحتوى", design: "التصميم", scannable: "قابل للمسح", risky: "صعب المسح",
      saveDesign: "حفظ التصميم", aboutTitle: "حول JoQR", createdBy: "تطوير جمال لابدين (Djamel Labidine)",
      copyNotice: "جميع الحقوق محفوظة © 2026 جمال لابدين (Djamel Labidine).",
      scanPrompt: "وجّه الكاميرا نحو رمز QR", appearance: "المظهر", language: "اللغة",
      clearAll: "حذف الكل", modTitle: "شكل الوحدات",
      modDesc: "الوحدات هي النقاط الصغيرة داخل رمز QR التي تخزّن الرابط أو النص. اختر الشكل مع الحفاظ على التباين.",
      eyeTitle: "عيون التحديد",
      eyeDesc: "عيون التحديد هي المربعات الثلاثة في الزوايا التي يلتقطها الماسح أولاً لتوجيه الرمز وقراءته.",
      frameTitle: "الإطارات وشارات المسح",
      frameDesc: "تُحيط الإطارات برمز QR المتوسّط برسالة واضحة تشجّع المستخدمين على المسح الفوري.",
      extLogo: "ملف شعار خارجي", uploadLogo: "رفع ملف", removeLogo: "إزالة",
      frameTextLbl: "نص الدعوة للمسح", frameExamplesLbl: "أمثلة إطارات جاهزة",
      chooseTitle: "ماذا تريد أن ترمّز؟", chooseSub: "اختر نوع المحتوى للبدء في تصميم رمز QR الخاص بك",
      contentSub: "أدخل التفاصيل أدناه — تبقى بياناتك خاصة بالكامل على جهازك",
      portalHero: "استوديو QR واحد — نسختان للأندرويد والآيفون",
      portalSub: "افتح نسخة أندرويد (Material 3) أو نسخة آيفون (iOS) مباشرة على هاتفك وثبّتها على الشاشة الرئيسية، أو حمّل مشروع أندرويد.",
      openAndroid: "فتح نسخة أندرويد", openIphone: "فتح نسخة آيفون",
      dlAndroidZip: "نسخ رابط أندرويد", detectedAndroid: "موصى به لجهاز الأندرويد هذا",
      detectedIphone: "موصى به لجهاز الآيفون / الآيباد", startCam: "تشغيل الكاميرا", stopCam: "إيقاف الكاميرا", scanPhoto: "مسح صورة",
      gradTitle: "التدرج اللوني", gradDesc: "امزج ألوان الوحدات بتدرج خطي أو دائري أو طيفي مع الحفاظ على تباين المسح.",
      frameQrSizeLbl: "حجم رمز QR داخل الإطار"
    },
    es: {
      dir: "ltr", create: "Crear", library: "Biblioteca", scan: "Escanear", settings: "Ajustes",
      type: "Tipo", content: "Contenido", design: "Diseño", scannable: "Escaneable", risky: "Riesgoso",
      saveDesign: "Guardar diseño", aboutTitle: "Acerca de JoQR", createdBy: "Creado por Djamel Labidine",
      copyNotice: "Copyright © 2026 Djamel Labidine. Todos los derechos reservados.",
      scanPrompt: "Apunta la cámara a un código QR", appearance: "Apariencia", language: "Idioma",
      clearAll: "Borrar todo", modTitle: "Forma de módulos",
      modDesc: "Los módulos almacenan tu contenido. Elige una forma manteniendo un alto contraste.",
      eyeTitle: "Ojos buscadores",
      eyeDesc: "Son los tres marcadores de esquina que el escáner detecta primero para alinear el código.",
      frameTitle: "Marcos y avisos CTA",
      frameDesc: "Los marcos rodean tu QR centrado con un mensaje claro para invitar al escaneo.",
      extLogo: "Archivo de logo externo", uploadLogo: "Subir archivo", removeLogo: "Quitar",
      frameTextLbl: "Texto del marco", frameExamplesLbl: "Ejemplos de marcos",
      chooseTitle: "¿Qué deseas codificar?", chooseSub: "Elige un formato QR para comenzar",
      contentSub: "Completa los datos abajo — todo permanece privado en tu dispositivo",
      portalHero: "Un estudio QR — Ediciones Android y iPhone",
      portalSub: "Abre la versión Material 3 para Android o iOS para iPhone en tu teléfono e instálala como app web.",
      openAndroid: "Abrir versión Android", openIphone: "Abrir versión iPhone",
      dlAndroidZip: "Copiar enlace Android", detectedAndroid: "Recomendado para este Android",
      detectedIphone: "Recomendado para este iPhone / iPad", startCam: "Abrir cámara", stopCam: "Detener", scanPhoto: "Escanear foto",
      gradTitle: "Degradado de color", gradDesc: "Combina los colores con degradados lineales, radiales o cónicos manteniendo el contraste.",
      frameQrSizeLbl: "Tamaño del QR en marco"
    },
    fr: {
      dir: "ltr", create: "Créer", library: "Bibliothèque", scan: "Scanner", settings: "Paramètres",
      type: "Type", content: "Contenu", design: "Design", scannable: "Scannable", risky: "Risqué",
      saveDesign: "Enregistrer", aboutTitle: "À propos de JoQR", createdBy: "Créé par Djamel Labidine",
      copyNotice: "Copyright © 2026 Djamel Labidine. Tous droits réservés.",
      scanPrompt: "Pointez votre caméra vers un code QR", appearance: "Apparence", language: "Langue",
      clearAll: "Tout supprimer", modTitle: "Forme des modules",
      modDesc: "Les modules stockent vos données. Choisissez une géométrie avec un bon contraste.",
      eyeTitle: "Yeux de repérage",
      eyeDesc: "Les trois repères d'angle détectés en premier pour aligner et lire le QR code.",
      frameTitle: "Cadres & badges",
      frameDesc: "Les cadres entourent votre QR centré avec une invite claire au scan.",
      extLogo: "Fichier logo externe", uploadLogo: "Importer", removeLogo: "Retirer",
      frameTextLbl: "Libellé d'action", frameExamplesLbl: "Exemples de cadres",
      chooseTitle: "Que souhaitez-vous encoder ?", chooseSub: "Choisissez un format QR pour commencer",
      contentSub: "Renseignez les champs ci-dessous — tout reste local sur votre appareil",
      portalHero: "Un studio QR — Éditions Android et iPhone",
      portalSub: "Ouvrez l'édition Android Material 3 ou iPhone iOS sur votre mobile et installez-la sur l'écran d'accueil.",
      openAndroid: "Ouvrir version Android", openIphone: "Ouvrir version iPhone",
      dlAndroidZip: "Copier lien Android", detectedAndroid: "Recommandé pour cet Android",
      detectedIphone: "Recommandé pour cet iPhone / iPad", startCam: "Activer caméra", stopCam: "Arrêter", scanPhoto: "Scanner image",
      gradTitle: "Dégradé de couleur", gradDesc: "Fusionnez les couleurs en dégradé linéaire, radial ou conique tout en gardant un bon contraste.",
      frameQrSizeLbl: "Taille du QR dans le cadre"
    },
    de: {
      dir: "ltr", create: "Erstellen", library: "Bibliothek", scan: "Scannen", settings: "Einstellungen",
      type: "Typ", content: "Inhalt", design: "Design", scannable: "Scannbar", risky: "Riskant",
      saveDesign: "Speichern", aboutTitle: "Über JoQR", createdBy: "Erstellt von Djamel Labidine",
      copyNotice: "Copyright © 2026 Djamel Labidine. Alle Rechte vorbehalten.",
      scanPrompt: "Kamera auf einen QR-Code richten", appearance: "Erscheinungsbild", language: "Sprache",
      clearAll: "Alle löschen", modTitle: "Modulform",
      modDesc: "Module speichern Ihre Daten. Wählen Sie eine Form mit starkem Kontrast.",
      eyeTitle: "Suchmuster-Augen",
      eyeDesc: "Die drei Eckmarkierungen richten den QR-Code beim Scannen blitzschnell aus.",
      frameTitle: "Rahmen & Badges",
      frameDesc: "Rahmen umschließen Ihren zentrierten QR-Code mit einer klaren Scan-Aufforderung.",
      extLogo: "Externe Logodatei", uploadLogo: "Datei wählen", removeLogo: "Entfernen",
      frameTextLbl: "CTA-Text", frameExamplesLbl: "Rahmen-Beispiele",
      chooseTitle: "Was möchten Sie kodieren?", chooseSub: "Wählen Sie ein QR-Format für den Start",
      contentSub: "Details unten eingeben — alles bleibt privat auf Ihrem Gerät",
      portalHero: "Ein QR-Studio — Android & iPhone Editionen",
      portalSub: "Öffnen Sie die Android- oder iPhone-Version direkt im Mobilbrowser und installieren Sie sie auf dem Startbildschirm.",
      openAndroid: "Android-Version öffnen", openIphone: "iPhone-Version öffnen",
      dlAndroidZip: "Android-Link kopieren", detectedAndroid: "Empfohlen für dieses Android-Gerät",
      detectedIphone: "Empfohlen für dieses iPhone / iPad", startCam: "Kamera starten", stopCam: "Stopp", scanPhoto: "Foto scannen",
      gradTitle: "Farbverlauf", gradDesc: "Mischen Sie Modulfarben linear, radial oder als Sweep-Verlauf bei klarem Scan-Kontrast.",
      frameQrSizeLbl: "QR-Größe im Rahmen"
    }
  };

  const CONTENT_TYPES = [
    { id: "URL", label: "URL", hint: "Web link", accent: "#4F46E5", path: "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-1 17.93c-3.95-.49-7-3.85-7-7.93 0-.62.08-1.21.21-1.79L9 15v1c0 1.1.9 2 2 2v1.93zm6.9-2.54c-.26-.81-1-1.39-1.9-1.39h-1v-3c0-.55-.45-1-1-1H8v-2h2c.55 0 1-.45 1-1V7h2c1.1 0 2-.9 2-2v-.41c2.93 1.19 5 4.06 5 7.41 0 2.08-.8 3.97-2.1 5.39z" },
    { id: "TEXT", label: "Text", hint: "Plain note", accent: "#0284C7", path: "M2.5 4v3h5v12h3V7h5V4h-13zm19 5h-9v3h3v7h3v-7h3V9z" },
    { id: "WIFI", label: "Wi-Fi", hint: "Quick join", accent: "#0891B2", path: "M1 9l2 2c4.97-4.97 13.03-4.97 18 0l2-2C16.93 2.93 7.08 2.93 1 9zm8 8l3 3 3-3c-1.65-1.66-4.34-1.66-6 0zm-4-4l2 2c2.76-2.76 7.24-2.76 10 0l2-2C15.14 9.14 8.87 9.14 5 13z" },
    { id: "VCARD", label: "Contact", hint: "Contact card", accent: "#059669", path: "M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z" },
    { id: "EMAIL", label: "Email", hint: "Mail draft", accent: "#E11D48", path: "M20 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2zm0 4l-8 5-8-5V6l8 5 8-5v2z" },
    { id: "PHONE", label: "Phone", hint: "Direct call", accent: "#0D9488", path: "M6.62 10.79a15.05 15.05 0 006.59 6.59l2.2-2.2c.27-.27.67-.36 1.02-.24 1.12.37 2.33.57 3.57.57.55 0 1 .45 1 1V20c0 .55-.45 1-1 1-9.39 0-17-7.61-17-17 0-.55.45-1 1-1h3.5c.55 0 1 .45 1 1 0 1.25.2 2.45.57 3.57.11.35.03.74-.25 1.02l-2.2 2.2z" },
    { id: "SMS", label: "SMS", hint: "Text SMS", accent: "#7C3AED", path: "M20 2H4c-1.1 0-2 .9-2 2v18l4-4h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2zm-3 9H7V9h10v2zm-4 3H7v-2h6v2zm4-6H7V6h10v2z" },
    { id: "GEO", label: "Location", hint: "Map pin", accent: "#D97706", path: "M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7zm0 9.5a2.5 2.5 0 110-5 2.5 2.5 0 010 5z" },
    { id: "EVENT", label: "Event", hint: "Calendar", accent: "#DB2777", path: "M19 4h-1V2h-2v2H8V2H6v2H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2zm0 16H5V10h14v10zm0-12H5V6h14v2z" }
  ];

  const MODULE_SHAPES = [
    { id: "SQUARE", label: "Square", desc: "Crisp classic blocks" },
    { id: "ROUNDED", label: "Rounded", desc: "Soft modern corners" },
    { id: "DOTS", label: "Dots", desc: "Circular airy cells" },
    { id: "LIQUID", label: "Liquid", desc: "Connected fluid blobs" },
    { id: "DIAMOND", label: "Diamond", desc: "45° rotated gems" },
    { id: "CLASSY", label: "Classy", desc: "Sleek compact tiles" },
    { id: "MICRO_DOTS", label: "Micro Dots", desc: "Minimalist pinpoints" }
  ];

  const EYE_STYLES = [
    { id: "SQUARE", label: "Square", desc: "Classic 90° corners" },
    { id: "ROUNDED", label: "Rounded", desc: "Soft corners" },
    { id: "SQUIRCLE", label: "Squircle", desc: "Smooth superellipse" },
    { id: "CIRCLE", label: "Circle", desc: "Concentric ring" },
    { id: "LEAF", label: "Leaf", desc: "Diagonal leaf curve" },
    { id: "DOT_RING", label: "Dot Ring", desc: "Rounded ring + dot" }
  ];

  const GRADIENT_TYPES = [
    { id: "NONE", label: "Solid", desc: "Single crisp color" },
    { id: "LINEAR", label: "Linear", desc: "Angled directional blend" },
    { id: "RADIAL", label: "Radial", desc: "Center-out glow" },
    { id: "SWEEP", label: "Sweep", desc: "Circular spectrum sweep" }
  ];

  const DUOTONE_PALETTES = [
    { name: "Obsidian", fg: "#FF0F172A", bg: "#FFFFFFFF", eye: "#FF4F46E5" },
    { name: "Emerald Mint", fg: "#FF065F46", bg: "#FFECFDF5", eye: "#FF059669" },
    { name: "Indigo Cyan", fg: "#FF1E1B4B", bg: "#FFF0F9FF", eye: "#FF0284C7" },
    { name: "Rose Velvet", fg: "#FF9F1239", bg: "#FFFFF1F2", eye: "#FFE11D48" },
    { name: "Midnight Gold", fg: "#FF090D1A", bg: "#FFFFFBEB", eye: "#FFD97706" }
  ];


  const FRAME_STYLES = [
    { id: "NONE", label: "None", desc: "No frame" },
    { id: "SIMPLE", label: "Solid Bar", desc: "Bordered box + bottom bar" },
    { id: "TOP_BUBBLE", label: "Top Bubble", desc: "Pointer bubble above QR" },
    { id: "BOTTOM_BUBBLE", label: "Bottom Bubble", desc: "Pointer bubble below QR" },
    { id: "PILL_BADGE", label: "Badge Pill", desc: "Icon capsule under QR" },
    { id: "ENVELOPE", label: "Envelope", desc: "Open mail envelope" },
    { id: "SCRIPT_TEXT", label: "Script", desc: "Brush script + underline" },
    { id: "CURVED_ARROW", label: "Curved Arrow", desc: "Curved arrow + script" },
    { id: "PLAIN_BOTTOM", label: "Minimal", desc: "Clean box + bold text" },
    { id: "SHOPPING_BAG", label: "Shopping Bag", desc: "Tote bag with handles" },
    { id: "SPEED_LINES", label: "Action Lines", desc: "Dynamic speed rays" },
    { id: "TAKEAWAY_BAG", label: "Takeaway", desc: "Cup & paper food bag" },
    { id: "GIFT_BOX", label: "Gift Box", desc: "Ribbon bow gift box" },
    { id: "COFFEE_CUP", label: "Coffee Cup", desc: "Steaming mug & saucer" },
    { id: "DELIVERY_SCOOTER", label: "Delivery", desc: "Scooter delivery box" },
    { id: "CHEF_HAT", label: "Chef Hat", desc: "Toque chef hat frame" },
    { id: "NOTCH_BAR", label: "Notch Bar", desc: "Dark footer with notch" }
  ];

  const FRAME_EXAMPLES = [
    { id: "solid_bar", title: "Solid Bar", subtitle: "Obsidian · Classic", style: "SIMPLE", text: "SCAN ME", fg: "#FFFFFFFF", bg: "#FF0F172A", acc: "#FF10B981" },
    { id: "top_bubble", title: "Top Bubble", subtitle: "Indigo · Speech", style: "TOP_BUBBLE", text: "SCAN ME", fg: "#FFFFFFFF", bg: "#FF0F172A", acc: "#FF4F46E5" },
    { id: "envelope", title: "Envelope", subtitle: "Slate · Mail", style: "ENVELOPE", text: "SCAN ME", fg: "#FFFFFFFF", bg: "#FF0F172A", acc: "#FF0284C7" },
    { id: "script", title: "Script", subtitle: "Ink · Handwritten", style: "SCRIPT_TEXT", text: "Scan me", fg: "#FF0F172A", bg: "#FF0F172A", acc: "#FF10B981" },
    { id: "shopping_bag", title: "Shopping", subtitle: "Emerald · Tote", style: "SHOPPING_BAG", text: "SCAN ME", fg: "#FFFFFFFF", bg: "#FF065F46", acc: "#FF10B981" },
    { id: "gift_box", title: "Gift Box", subtitle: "Rose · Ribbon", style: "GIFT_BOX", text: "SCAN ME", fg: "#FFFFFFFF", bg: "#FF9F1239", acc: "#FFE11D48" },
    { id: "coffee_cup", title: "Coffee", subtitle: "Espresso · Mug", style: "COFFEE_CUP", text: "SCAN ME", fg: "#FF0F172A", bg: "#FF451A03", acc: "#FFD97706" },
    { id: "chef_hat", title: "Menu", subtitle: "Charcoal · Chef", style: "CHEF_HAT", text: "SCAN ME", fg: "#FFFFFFFF", bg: "#FF0F172A", acc: "#FF10B981" }
  ];

  const LOGO_PRESETS = [
    { id: "link", label: "Link", tint: "#2563EB", path: "M3.9 12c0-1.71 1.39-3.1 3.1-3.1h4V7H7c-2.76 0-5 2.24-5 5s2.24 5 5 5h4v-1.9H7c-1.71 0-3.1-1.39-3.1-3.1zM8 13h8v-2H8v2zm9-6h-4v1.9h4c1.71 0 3.1 1.39 3.1 3.1s-1.39 3.1-3.1 3.1h-4V17h4c2.76 0 5-2.24 5-5s-2.24-5-5-5z" },
    { id: "wifi", label: "Wi-Fi", tint: "#0891B2", path: "M1 9l2 2c4.97-4.97 13.03-4.97 18 0l2-2C16.93 2.93 7.08 2.93 1 9zm8 8l3 3 3-3c-1.65-1.66-4.34-1.66-6 0zm-4-4l2 2c2.76-2.76 7.24-2.76 10 0l2-2C15.14 9.14 8.87 9.14 5 13z" },
    { id: "mail", label: "Mail", tint: "#DC2626", path: "M20 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2zm0 4l-8 5-8-5V6l8 5 8-5v2z" },
    { id: "person", label: "Contact", tint: "#059669", path: "M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z" },
    { id: "star", label: "Favorite", tint: "#DB2777", path: "M12 17.27L18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z" },
    { id: "qr", label: "Brand", tint: "#0E3A33", path: "M3 11h8V3H3v8zm2-6h4v4H5V5zm-2 16h8v-8H3v8zm2-6h4v4H5v-4zm8-12v8h8V3h-8zm6 6h-4V5h4v4z" }
  ];

  const LOGO_SVG_MARK = `<svg viewBox="0 0 108 108" class="brand-logo"><defs><radialGradient id="joBgM" cx="32%" cy="28%" r="85%"><stop offset="0%" stop-color="#0E3A33"/><stop offset="55%" stop-color="#08211E"/><stop offset="100%" stop-color="#041110"/></radialGradient><linearGradient id="joAccM" x1="8%" y1="8%" x2="92%" y2="92%"><stop offset="0%" stop-color="#6EE7B7"/><stop offset="55%" stop-color="#10B981"/><stop offset="100%" stop-color="#F59E0B"/></linearGradient></defs><rect width="108" height="108" rx="22" fill="url(#joBgM)"/><g transform="translate(17.28 17.28) scale(0.68)"><path fill="url(#joAccM)" fill-rule="evenodd" d="M14,8h22a6,6 0 0,1 6,6v22a6,6 0 0,1 -6,6H14a6,6 0 0,1 -6,-6V14a6,6 0 0,1 6,-6z M16.5,14.5a2,2 0 0,0 -2,2v17a2,2 0 0,0 2,2h17a2,2 0 0,0 2,-2v-17a2,2 0 0,0 -2,-2h-17z"/><rect x="19" y="19" width="12" height="12" rx="2" fill="#FFF"/><path fill="url(#joAccM)" fill-rule="evenodd" d="M72,8h22a6,6 0 0,1 6,6v22a6,6 0 0,1 -6,6H72a6,6 0 0,1 -6,-6V14a6,6 0 0,1 6,-6z M74.5,14.5a2,2 0 0,0 -2,2v17a2,2 0 0,0 2,2h17a2,2 0 0,0 2,-2v-17a2,2 0 0,0 -2,-2h-17z"/><rect x="77" y="19" width="12" height="12" rx="2" fill="#6EE7B7"/><path fill="url(#joAccM)" fill-rule="evenodd" d="M14,66h22a6,6 0 0,1 6,6v22a6,6 0 0,1 -6,6H14a6,6 0 0,1 -6,-6V72a6,6 0 0,1 6,-6z M16.5,72.5a2,2 0 0,0 -2,2v17a2,2 0 0,0 2,2h17a2,2 0 0,0 2,-2v-17a2,2 0 0,0 -2,-2h-17z"/><rect x="19" y="77" width="12" height="12" rx="2" fill="#FBBF24"/><rect x="44" y="48" width="20" height="20" rx="4" fill="#FFF"/><circle cx="53" cy="24" r="4.5" fill="#34D399"/><circle cx="25" cy="54" r="4.5" fill="#FCD34D"/><path fill="#F59E0B" fill-rule="evenodd" d="M78,60c9.94,0 18,8.06 18,18s-8.06,18 -18,18s-18,-8.06 -18,-18S68.06,60 78,60z M78,67.5a10.5,10.5 0 1,0 0,21a10.5,10.5 0 1,0 0,-21z"/><circle cx="78" cy="78" r="5" fill="#FB7185"/><rect x="63.5" y="48" width="19" height="7" rx="3.5" fill="#FFF"/><rect x="44.5" y="70" width="7" height="19" rx="3.5" fill="#FB7185"/></g></svg>`;


  function escHtml(str) {
    return String(str ?? "")
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");
  }


  function argbToCss(argb) {
    const clean = String(argb || "#FF000000").replace("#", "").padStart(8, "F");
    const a = parseInt(clean.slice(0, 2), 16) / 255;
    const r = parseInt(clean.slice(2, 4), 16);
    const g = parseInt(clean.slice(4, 6), 16);
    const b = parseInt(clean.slice(6, 8), 16);
    return `rgba(${r},${g},${b},${a.toFixed(2)})`;
  }

  function isFinderCell(c, r, n) {
    const b = (col, row, l, t) => col >= l - 1 && col <= l + 7 && row >= t - 1 && row <= t + 7;
    return b(c, r, 0, 0) || b(c, r, n - 7, 0) || b(c, r, 0, n - 7);
  }

  function drawRoundRectRadii(ctx, x, y, w, h, tl, tr, br, bl) {
    ctx.beginPath(); ctx.moveTo(x + tl, y); ctx.lineTo(x + w - tr, y); ctx.quadraticCurveTo(x + w, y, x + w, y + tr);
    ctx.lineTo(x + w, y + h - br); ctx.quadraticCurveTo(x + w, y + h, x + w - br, y + h); ctx.lineTo(x + bl, y + h);
    ctx.quadraticCurveTo(x, y + h, x, y + h - bl); ctx.lineTo(x, y + tl); ctx.quadraticCurveTo(x, y, x + tl, y); ctx.closePath();
  }

  function addHoleSubpath(ctx, x, y, w, h, tl, tr, br, bl) {
    ctx.moveTo(x + tl, y); ctx.lineTo(x + w - tr, y); ctx.quadraticCurveTo(x + w, y, x + w, y + tr);
    ctx.lineTo(x + w, y + h - br); ctx.quadraticCurveTo(x + w, y + h, x + w - br, y + h); ctx.lineTo(x + bl, y + h);
    ctx.quadraticCurveTo(x, y + h, x, y + h - bl); ctx.lineTo(x, y + tl); ctx.quadraticCurveTo(x, y, x + tl, y); ctx.closePath();
  }


  Object.assign(J, {
    QR, STRINGS, CONTENT_TYPES, MODULE_SHAPES, EYE_STYLES, GRADIENT_TYPES,
    DUOTONE_PALETTES, FRAME_STYLES, FRAME_EXAMPLES, LOGO_PRESETS, LOGO_SVG_MARK,
    escHtml, argbToCss, isFinderCell, drawRoundRectRadii, addHoleSubpath
  });
})();

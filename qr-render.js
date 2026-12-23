(() => {
  "use strict";
  const J = (window.JoQR = window.JoQR || {});
  const { QR, LOGO_PRESETS, argbToCss, isFinderCell, drawRoundRectRadii, addHoleSubpath } = J;
  let gradSvgCounter = 0;

  function gradientIconSvg(type, solidColor, startColor, midColor, endColor, angleDeg) {
    const uid = `wg-${++gradSvgCounter}`;
    const cSolid = argbToCss(solidColor);
    const c0 = argbToCss(startColor);
    const c1 = midColor ? argbToCss(midColor) : null;
    const c2 = argbToCss(endColor);
    if (type === "NONE") {
      return `<svg viewBox="0 0 28 28" width="26" height="26"><rect x="2" y="2" width="24" height="24" rx="7" fill="${cSolid}"/><circle cx="14" cy="14" r="3.4" fill="#FFFFFF" opacity="0.88"/></svg>`;
    }
    if (type === "LINEAR") {
      const rad = ((angleDeg || 45) * Math.PI) / 180;
      const dx = Math.cos(rad) * 0.5, dy = Math.sin(rad) * 0.5;
      const ax = Math.cos(rad) * 6.5, ay = Math.sin(rad) * 6.5;
      return `<svg viewBox="0 0 28 28" width="26" height="26"><defs><linearGradient id="${uid}" x1="${(0.5 - dx).toFixed(2)}" y1="${(0.5 - dy).toFixed(2)}" x2="${(0.5 + dx).toFixed(2)}" y2="${(0.5 + dy).toFixed(2)}"><stop offset="0%" stop-color="${c0}"/>${c1 ? `<stop offset="50%" stop-color="${c1}"/>` : ""}<stop offset="100%" stop-color="${c2}"/></linearGradient></defs><rect x="2" y="2" width="24" height="24" rx="7" fill="url(#${uid})"/><line x1="${(14 - ax).toFixed(1)}" y1="${(14 - ay).toFixed(1)}" x2="${(14 + ax).toFixed(1)}" y2="${(14 + ay).toFixed(1)}" stroke="#FFFFFF" stroke-opacity="0.92" stroke-width="2" stroke-linecap="round"/><circle cx="${(14 + ax).toFixed(1)}" cy="${(14 + ay).toFixed(1)}" r="1.8" fill="#FFFFFF"/></svg>`;
    }
    if (type === "RADIAL") {
      return `<svg viewBox="0 0 28 28" width="26" height="26"><defs><radialGradient id="${uid}" cx="50%" cy="50%" r="55%"><stop offset="0%" stop-color="${c0}"/>${c1 ? `<stop offset="50%" stop-color="${c1}"/>` : ""}<stop offset="100%" stop-color="${c2}"/></radialGradient></defs><rect x="2" y="2" width="24" height="24" rx="7" fill="url(#${uid})"/><circle cx="14" cy="14" r="5" fill="none" stroke="#FFFFFF" stroke-opacity="0.84" stroke-width="1.6"/></svg>`;
    }
    return `<svg viewBox="0 0 28 28" width="26" height="26"><defs><linearGradient id="${uid}a" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="${c0}"/><stop offset="100%" stop-color="${c1 || c2}"/></linearGradient><linearGradient id="${uid}b" x1="1" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="${c2}"/><stop offset="100%" stop-color="${c0}"/></linearGradient></defs><rect x="2" y="2" width="24" height="24" rx="7" fill="url(#${uid}a)"/><path d="M14,2 h5 a7,7 0 0,1 7,7 v5 h-12 Z" fill="url(#${uid}b)" opacity="0.92"/><path d="M19,14 a5,5 0 1,1 -5,-5" fill="none" stroke="#FFFFFF" stroke-opacity="0.9" stroke-width="1.8" stroke-linecap="round"/></svg>`;
  }


  function renderQrCanvas(canvas, customStyle, customPayload) {
    if (customStyle === undefined) customStyle = J.state.style;
    if (customPayload === undefined) customPayload = J.currentPayload();
    const ctx = canvas.getContext("2d"), size = canvas.width;
    ctx.clearRect(0, 0, size, size);
    const st = customStyle, ec = (st.logoEnabled && st.autoH) ? "H" : st.ec;
    const qr = QR.encode(customPayload, ec), n = qr.dimension;
    const hasFrame = st.frameStyle !== "NONE";
    const baseScale = Math.min(1, Math.max(0.50, st.qrScale || 1));
    const userQrScale = (hasFrame ? Math.min(1, Math.max(0.65, st.frameQrScale || 1)) : 1) * baseScale;
    let frameH = hasFrame ? size * 0.17 : 0;
    let topMargin = hasFrame ? size * 0.03 : 0;
    let qrSize, qrLeft, qrTop;

    if (!hasFrame) {
      qrSize = size * baseScale;
      qrLeft = (size - qrSize) / 2;
      qrTop = (size - qrSize) / 2;
    } else if (st.frameStyle === "TOP_BUBBLE") {
      qrSize = size * 0.62 * userQrScale;
      qrLeft = (size - qrSize) / 2;
      qrTop = size * 0.25 + (size * 0.68 - qrSize) / 2;
    } else if (st.frameStyle === "SHOPPING_BAG") {
      qrSize = size * 0.54 * userQrScale;
      qrLeft = (size - qrSize) / 2;
      qrTop = size * 0.20 + (size * 0.59 - qrSize) / 2;
    } else if (st.frameStyle === "TAKEAWAY_BAG") {
      qrSize = size * 0.46 * userQrScale;
      qrLeft = (size - qrSize) / 2;
      qrTop = size * 0.27 + (size * 0.49 - qrSize) / 2;
    } else if (st.frameStyle === "GIFT_BOX") {
      qrSize = size * 0.50 * userQrScale;
      qrLeft = (size - qrSize) / 2;
      qrTop = size * 0.35 + (size * 0.56 - qrSize) / 2;
    } else if (st.frameStyle === "COFFEE_CUP") {
      qrSize = size * 0.44 * userQrScale;
      qrLeft = (size - qrSize) / 2;
      qrTop = size * 0.26 + (size * 0.50 - qrSize) / 2;
    } else if (st.frameStyle === "DELIVERY_SCOOTER") {
      qrSize = size * 0.42 * userQrScale;
      qrLeft = (size - qrSize) / 2;
      qrTop = size * 0.14 + (size * 0.45 - qrSize) / 2;
    } else if (st.frameStyle === "CHEF_HAT") {
      qrSize = size * 0.48 * userQrScale;
      qrLeft = (size - qrSize) / 2;
      qrTop = size * 0.32 + (size * 0.485 - qrSize) / 2;
    } else if (st.frameStyle === "ENVELOPE") {
      qrSize = size * 0.50 * userQrScale;
      qrLeft = (size - qrSize) / 2;
      qrTop = size * 0.08 + (size * 0.50 - qrSize) / 2;
    } else if (st.frameStyle === "CURVED_ARROW") {
      qrSize = size * 0.58 * userQrScale;
      qrLeft = (size - qrSize) / 2;
      qrTop = size * 0.08 + (size * 0.64 - qrSize) / 2;
    } else {
      const availQr = size - frameH - topMargin;
      qrSize = availQr * 0.88 * userQrScale;
      qrLeft = (size - qrSize) / 2;
      qrTop = topMargin + (availQr - qrSize) / 2;
    }
    const frameTop = size - frameH;
    const s = qrSize / (n + st.quietZone * 2);
    if (!st.transparentBg) { ctx.fillStyle = argbToCss(st.bg); ctx.fillRect(0, 0, size, size); }
    const cx = qrLeft + qrSize / 2, cy = qrTop + qrSize / 2;
    let moduleFill = argbToCss(st.fg);
    if (st.gradType === "LINEAR") {
      const a = (st.gradAngle * Math.PI) / 180, dx = Math.cos(a) * qrSize / 2, dy = Math.sin(a) * qrSize / 2;
      const g = ctx.createLinearGradient(cx - dx, cy - dy, cx + dx, cy + dy);
      g.addColorStop(0, argbToCss(st.gradStart)); if (st.gradMid) g.addColorStop(0.5, argbToCss(st.gradMid)); g.addColorStop(1, argbToCss(st.gradEnd)); moduleFill = g;
    } else if (st.gradType === "RADIAL") {
      const g = ctx.createRadialGradient(cx, cy, 0, cx, cy, qrSize * 0.72);
      g.addColorStop(0, argbToCss(st.gradStart)); if (st.gradMid) g.addColorStop(0.5, argbToCss(st.gradMid)); g.addColorStop(1, argbToCss(st.gradEnd)); moduleFill = g;
    } else if (st.gradType === "SWEEP") {
      const g = ctx.createConicGradient ? ctx.createConicGradient(0, cx, cy) : ctx.createLinearGradient(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize);
      g.addColorStop(0, argbToCss(st.gradStart)); if (st.gradMid) g.addColorStop(0.33, argbToCss(st.gradMid)); g.addColorStop(st.gradMid ? 0.66 : 0.5, argbToCss(st.gradEnd)); g.addColorStop(1, argbToCss(st.gradStart)); moduleFill = g;
    }
    const logoSize = st.logoEnabled ? Math.min(qrSize * st.logoSize, qrSize * 0.42) : 0;
    const logoLeft = qrLeft + (qrSize - logoSize) / 2, logoTop = qrTop + (qrSize - logoSize) / 2;
    const scaledPad = st.logoEnabled ? st.logoPadding * (qrSize / 360) : 0, padMod = s > 0 ? scaledPad / s : 0;
    const isActive = (c, r) => {
      if (c < 0 || c >= n || r < 0 || r >= n || isFinderCell(c, r, n) || !qr.modules[r * n + c]) return false;
      if (!st.logoEnabled) return true;
      const left = qrLeft + (c + st.quietZone) * s, top = qrTop + (r + st.quietZone) * s;
      return !(left + s * (1 + padMod) > logoLeft && left - padMod * s < logoLeft + logoSize && top + s * (1 + padMod) > logoTop && top - padMod * s < logoTop + logoSize);
    };
    ctx.fillStyle = moduleFill;
    for (let r = 0; r < n; r++) for (let c = 0; c < n; c++) {
      if (!isActive(c, r)) continue;
      const left = qrLeft + (c + st.quietZone) * s, top = qrTop + (r + st.quietZone) * s;
      if (st.moduleShape === "DOTS" || st.moduleShape === "MICRO_DOTS") {
        ctx.beginPath(); ctx.arc(left + s / 2, top + s / 2, s * (st.moduleShape === "MICRO_DOTS" ? 0.34 : 0.46), 0, Math.PI * 2); ctx.fill();
      } else if (st.moduleShape === "DIAMOND") {
        ctx.beginPath(); ctx.moveTo(left + s / 2, top + s * 0.04); ctx.lineTo(left + s * 0.96, top + s / 2); ctx.lineTo(left + s / 2, top + s * 0.96); ctx.lineTo(left + s * 0.04, top + s / 2); ctx.closePath(); ctx.fill();
      } else if (st.moduleShape === "LIQUID") {
        const up = isActive(c, r - 1), dn = isActive(c, r + 1), lf = isActive(c - 1, r), rg = isActive(c + 1, r), rad = s * 0.45, bl = s * 0.015;
        drawRoundRectRadii(ctx, left - (lf ? bl : 0), top - (up ? bl : 0), s + (lf ? bl : 0) + (rg ? bl : 0), s + (up ? bl : 0) + (dn ? bl : 0), (up || lf) ? 0 : rad, (up || rg) ? 0 : rad, (dn || rg) ? 0 : rad, (dn || lf) ? 0 : rad); ctx.fill();
      } else {
        const inset = st.moduleShape === "CLASSY" ? 0.08 : (st.moduleShape === "ROUNDED" ? 0.03 : 0.04);
        const sz = st.moduleShape === "CLASSY" ? 0.84 : (st.moduleShape === "ROUNDED" ? 0.94 : 0.92);
        const rx = st.moduleShape === "ROUNDED" ? s * 0.32 : (st.moduleShape === "CLASSY" ? s * 0.22 : 0);
        drawRoundRectRadii(ctx, left + s * inset, top + s * inset, s * sz, s * sz, rx, rx, rx, rx); ctx.fill();
      }
    }
    const outerFill = st.eyeOuter ? argbToCss(st.eyeOuter) : moduleFill;
    const innerFill = st.eyeInner ? argbToCss(st.eyeInner) : moduleFill;
    [[0, 0], [n - 7, 0], [0, n - 7]].forEach(([col, row]) => {
      const lx = qrLeft + (col + st.quietZone) * s, ty = qrTop + (row + st.quietZone) * s;
      ctx.fillStyle = outerFill; ctx.beginPath();
      if (st.eyeStyle === "SQUARE") { ctx.rect(lx, ty, 7 * s, 7 * s); ctx.rect(lx + s, ty + s, 5 * s, 5 * s); }
      else if (st.eyeStyle === "CIRCLE") { ctx.arc(lx + 3.5 * s, ty + 3.5 * s, 3.5 * s, 0, Math.PI * 2); ctx.moveTo(lx + 6 * s, ty + 3.5 * s); ctx.arc(lx + 3.5 * s, ty + 3.5 * s, 2.5 * s, 0, Math.PI * 2); }
      else if (st.eyeStyle === "LEAF") { drawRoundRectRadii(ctx, lx, ty, 7 * s, 7 * s, 2.8 * s, 0.4 * s, 2.8 * s, 0.4 * s); addHoleSubpath(ctx, lx + s, ty + s, 5 * s, 5 * s, 1.9 * s, 0.25 * s, 1.9 * s, 0.25 * s); }
      else if (st.eyeStyle === "SQUIRCLE") { drawRoundRectRadii(ctx, lx, ty, 7 * s, 7 * s, 2.55 * s, 2.55 * s, 2.55 * s, 2.55 * s); addHoleSubpath(ctx, lx + s, ty + s, 5 * s, 5 * s, 1.7 * s, 1.7 * s, 1.7 * s, 1.7 * s); }
      else if (st.eyeStyle === "DOT_RING") { drawRoundRectRadii(ctx, lx, ty, 7 * s, 7 * s, 2.1 * s, 2.1 * s, 2.1 * s, 2.1 * s); addHoleSubpath(ctx, lx + s, ty + s, 5 * s, 5 * s, 1.4 * s, 1.4 * s, 1.4 * s, 1.4 * s); }
      else { drawRoundRectRadii(ctx, lx, ty, 7 * s, 7 * s, 1.8 * s, 1.8 * s, 1.8 * s, 1.8 * s); addHoleSubpath(ctx, lx + s, ty + s, 5 * s, 5 * s, 1.1 * s, 1.1 * s, 1.1 * s, 1.1 * s); }
      ctx.fill("evenodd");
      ctx.fillStyle = innerFill; ctx.beginPath();
      if (st.eyeStyle === "SQUARE") ctx.rect(lx + 2 * s, ty + 2 * s, 3 * s, 3 * s);
      else if (st.eyeStyle === "CIRCLE" || st.eyeStyle === "DOT_RING") ctx.arc(lx + 3.5 * s, ty + 3.5 * s, 1.48 * s, 0, Math.PI * 2);
      else if (st.eyeStyle === "LEAF") drawRoundRectRadii(ctx, lx + 2 * s, ty + 2 * s, 3 * s, 3 * s, 1.2 * s, 0.2 * s, 1.2 * s, 0.2 * s);
      else if (st.eyeStyle === "SQUIRCLE") drawRoundRectRadii(ctx, lx + 2 * s, ty + 2 * s, 3 * s, 3 * s, 1.05 * s, 1.05 * s, 1.05 * s, 1.05 * s);
      else drawRoundRectRadii(ctx, lx + 2 * s, ty + 2 * s, 3 * s, 3 * s, 0.8 * s, 0.8 * s, 0.8 * s, 0.8 * s);
      ctx.fill();
    });
    if (st.logoEnabled) {
      const corner = st.logoShape === "SQUARE" ? 0 : (st.logoShape === "ROUNDED" ? logoSize * 0.18 : (st.logoShape === "SQUIRCLE" ? logoSize * 0.30 : logoSize / 2));
      if (scaledPad > 0 && !st.transparentBg) {
        ctx.fillStyle = argbToCss(st.bg);
        const pR = corner + scaledPad * 0.5;
        drawRoundRectRadii(ctx, logoLeft - scaledPad, logoTop - scaledPad, logoSize + scaledPad * 2, logoSize + scaledPad * 2, pR, pR, pR, pR); ctx.fill();
      }
      ctx.save(); drawRoundRectRadii(ctx, logoLeft, logoTop, logoSize, logoSize, corner, corner, corner, corner); ctx.clip();
      if (J.state.externalLogoImg) {
        if (!st.transparentBg) { ctx.fillStyle = "#FFFFFF"; ctx.fillRect(logoLeft, logoTop, logoSize, logoSize); }
        const img = J.state.externalLogoImg;
        const iw = img.naturalWidth || img.width || 1;
        const ih = img.naturalHeight || img.height || 1;
        const sc = Math.min(logoSize / iw, logoSize / ih);
        const dw = iw * sc, dh = ih * sc;
        ctx.drawImage(img, logoLeft + (logoSize - dw) / 2, logoTop + (logoSize - dh) / 2, dw, dh);
      } else {
        const preset = LOGO_PRESETS.find(p => p.id === st.logoPreset) || LOGO_PRESETS[0];
        ctx.fillStyle = preset.tint; ctx.fillRect(logoLeft, logoTop, logoSize, logoSize);
        ctx.translate(logoLeft + logoSize * 0.2, logoTop + logoSize * 0.2); ctx.scale((logoSize * 0.6) / 24, (logoSize * 0.6) / 24);
        ctx.fillStyle = "#FFFFFF"; ctx.fill(new Path2D(preset.path));
      }
      ctx.restore();
    }
    if (hasFrame) {
      const fBg = argbToCss(st.frameBg || "#FF0F172A");
      const fFg = argbToCss(st.frameFg || "#FFFFFFFF");
      const fAcc = argbToCss(st.frameAcc || "#FF10B981");
      const txt = (st.frameText || "").trim() || (st.frameStyle === "SCRIPT_TEXT" || st.frameStyle === "CURVED_ARROW" ? "Scan me" : "SCAN ME");
      const drawLabel = (label, cx, cy, fontSize, color, maxW, italicSerif = false) => {
        ctx.save();
        ctx.fillStyle = color;
        ctx.font = italicSerif
          ? `italic 700 ${Math.round(fontSize)}px Georgia, "Times New Roman", serif`
          : `800 ${Math.round(fontSize)}px "Plus Jakarta Sans", "Noto Sans Arabic", -apple-system, sans-serif`;
        ctx.textAlign = "center";
        ctx.textBaseline = "middle";
        ctx.fillText(label, cx, cy, maxW);
        ctx.restore();
      };

      const style = st.frameStyle;
      if (style === "SIMPLE") {
        const bx = size * 0.11, by = size * 0.06, bw = size * 0.78, bh = size * 0.88, r = size * 0.045;
        ctx.strokeStyle = fBg; ctx.lineWidth = size * 0.022;
        drawRoundRectRadii(ctx, bx, by, bw, bh, r, r, r, r); ctx.stroke();
        const barH = size * 0.16;
        ctx.fillStyle = fBg;
        drawRoundRectRadii(ctx, bx, by + bh - barH, bw, barH, 0, 0, r, r); ctx.fill();
        drawLabel(txt, size / 2, by + bh - barH / 2, size * 0.068, fFg, bw * 0.84);
      } else if (style === "TOP_BUBBLE") {
        const bw = size * 0.56, bh = size * 0.13, bx = (size - bw) / 2, by = size * 0.055, r = bh * 0.28;
        ctx.fillStyle = fBg;
        drawRoundRectRadii(ctx, bx, by, bw, bh, r, r, r, r); ctx.fill();
        ctx.beginPath();
        ctx.moveTo(size / 2, by + bh + size * 0.052);
        ctx.lineTo(size / 2 - size * 0.042, by + bh - 2);
        ctx.lineTo(size / 2 + size * 0.042, by + bh - 2);
        ctx.closePath(); ctx.fill();
        drawLabel(txt, size / 2, by + bh / 2, size * 0.064, fFg, bw * 0.86);
        ctx.strokeStyle = fBg; ctx.lineWidth = size * 0.02;
        drawRoundRectRadii(ctx, size * 0.14, size * 0.25, size * 0.72, size * 0.68, size * 0.04, size * 0.04, size * 0.04, size * 0.04); ctx.stroke();
      } else if (style === "BOTTOM_BUBBLE") {
        const bx = size * 0.13, by = size * 0.055, bw = size * 0.74, bh = size * 0.68, r = size * 0.04;
        ctx.strokeStyle = fBg; ctx.lineWidth = size * 0.02;
        drawRoundRectRadii(ctx, bx, by, bw, bh, r, r, r, r); ctx.stroke();
        const pw = size * 0.60, ph = size * 0.14, px = (size - pw) / 2, py = size * 0.805, pr = ph * 0.25;
        ctx.fillStyle = fBg;
        drawRoundRectRadii(ctx, px, py, pw, ph, pr, pr, pr, pr); ctx.fill();
        ctx.beginPath();
        ctx.moveTo(size / 2, py - size * 0.05);
        ctx.lineTo(size / 2 - size * 0.045, py + 2);
        ctx.lineTo(size / 2 + size * 0.045, py + 2);
        ctx.closePath(); ctx.fill();
        drawLabel(txt, size / 2, py + ph / 2, size * 0.064, fFg, pw * 0.86);
      } else if (style === "PILL_BADGE") {
        const bx = size * 0.13, by = size * 0.055, bw = size * 0.74, bh = size * 0.68, r = size * 0.04;
        ctx.strokeStyle = fBg; ctx.lineWidth = size * 0.02;
        drawRoundRectRadii(ctx, bx, by, bw, bh, r, r, r, r); ctx.stroke();
        const pw = size * 0.66, ph = size * 0.14, px = (size - pw) / 2, py = size * 0.79, pr = ph / 2;
        ctx.fillStyle = fBg;
        drawRoundRectRadii(ctx, px, py, pw, ph, pr, pr, pr, pr); ctx.fill();
        // Phone-like white circle badge on left
        const icX = px + ph * 0.52, icY = py + ph / 2, icR = ph * 0.34;
        ctx.fillStyle = fFg;
        ctx.beginPath(); ctx.arc(icX, icY, icR, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = fBg;
        drawRoundRectRadii(ctx, icX - icR * 0.38, icY - icR * 0.52, icR * 0.76, icR * 1.04, icR * 0.14, icR * 0.14, icR * 0.14, icR * 0.14); ctx.fill();
        ctx.fillStyle = fFg;
        ctx.beginPath(); ctx.arc(icX, icY + icR * 0.30, icR * 0.11, 0, Math.PI * 2); ctx.fill();
        drawLabel(txt, px + ph * 0.88 + (pw - ph * 0.88) / 2, py + ph / 2, size * 0.058, fFg, pw - ph * 1.05);
      } else if (style === "ENVELOPE") {
        // Envelope back/body
        const ex = size * 0.12, ey = size * 0.44, ew = size * 0.76, eh = size * 0.46;
        ctx.fillStyle = fBg;
        ctx.beginPath();
        ctx.moveTo(ex, ey);
        ctx.lineTo(size / 2, ey + eh * 0.38);
        ctx.lineTo(ex + ew, ey);
        ctx.lineTo(ex + ew, ey + eh - size * 0.04);
        ctx.quadraticCurveTo(ex + ew, ey + eh, ex + ew - size * 0.04, ey + eh);
        ctx.lineTo(ex + size * 0.04, ey + eh);
        ctx.quadraticCurveTo(ex, ey + eh, ex, ey + eh - size * 0.04);
        ctx.closePath(); ctx.fill();
        drawLabel(txt, size / 2, ey + eh * 0.70, size * 0.068, fFg, ew * 0.8);
      } else if (style === "SCRIPT_TEXT") {
        drawLabel(txt, size / 2, size * 0.81, size * 0.108, fBg, size * 0.82, true);
        ctx.strokeStyle = fBg; ctx.lineWidth = size * 0.018; ctx.lineCap = "round";
        ctx.beginPath();
        ctx.moveTo(size * 0.19, size * 0.905);
        ctx.quadraticCurveTo(size * 0.5, size * 0.865, size * 0.81, size * 0.905);
        ctx.stroke();
      } else if (style === "CURVED_ARROW") {
        drawLabel(txt, size / 2, size * 0.835, size * 0.098, fBg, size * 0.82, true);
        ctx.strokeStyle = fBg; ctx.lineWidth = size * 0.022; ctx.lineCap = "round"; ctx.lineJoin = "round";
        ctx.beginPath();
        ctx.moveTo(size * 0.22, size * 0.78);
        ctx.quadraticCurveTo(size * 0.06, size * 0.56, size * 0.16, size * 0.34);
        ctx.stroke();
        // Arrowhead
        ctx.beginPath();
        ctx.moveTo(size * 0.10, size * 0.38);
        ctx.lineTo(size * 0.16, size * 0.33);
        ctx.lineTo(size * 0.20, size * 0.41);
        ctx.stroke();
      } else if (style === "PLAIN_BOTTOM") {
        const bx = size * 0.13, by = size * 0.055, bw = size * 0.74, bh = size * 0.72, r = size * 0.04;
        ctx.strokeStyle = fBg; ctx.lineWidth = size * 0.022;
        drawRoundRectRadii(ctx, bx, by, bw, bh, r, r, r, r); ctx.stroke();
        drawLabel(txt, size / 2, size * 0.875, size * 0.078, fBg, bw * 0.94);
      } else if (style === "SHOPPING_BAG") {
        // Curved handles
        ctx.strokeStyle = fBg; ctx.lineWidth = size * 0.032; ctx.lineCap = "round";
        ctx.beginPath();
        ctx.moveTo(size * 0.34, size * 0.22);
        ctx.bezierCurveTo(size * 0.34, size * 0.05, size * 0.66, size * 0.05, size * 0.66, size * 0.22);
        ctx.stroke();
        const bx = size * 0.18, by = size * 0.20, bw = size * 0.64, bh = size * 0.74, r = size * 0.045;
        ctx.strokeStyle = fBg; ctx.lineWidth = size * 0.022;
        drawRoundRectRadii(ctx, bx, by, bw, bh, r, r, r, r); ctx.stroke();
        const barH = size * 0.15;
        ctx.fillStyle = fBg;
        drawRoundRectRadii(ctx, bx, by + bh - barH, bw, barH, 0, 0, r, r); ctx.fill();
        drawLabel(txt, size / 2, by + bh - barH / 2, size * 0.062, fFg, bw * 0.82);
      } else if (style === "SPEED_LINES") {
        const bx = size * 0.17, by = size * 0.08, bw = size * 0.66, bh = size * 0.82, r = size * 0.04;
        ctx.strokeStyle = fBg; ctx.lineWidth = size * 0.022;
        drawRoundRectRadii(ctx, bx, by, bw, bh, r, r, r, r); ctx.stroke();
        const barH = size * 0.15;
        ctx.fillStyle = fBg;
        drawRoundRectRadii(ctx, bx, by + bh - barH, bw, barH, 0, 0, r, r); ctx.fill();
        drawLabel(txt, size / 2, by + bh - barH / 2, size * 0.06, fFg, bw * 0.84);
        // Diagonal action lines
        ctx.strokeStyle = fBg; ctx.lineWidth = size * 0.018; ctx.lineCap = "round";
        const rays = [
          [0.05, 0.24, 0.13, 0.16], [0.04, 0.48, 0.12, 0.40], [0.06, 0.72, 0.13, 0.64],
          [0.87, 0.22, 0.95, 0.14], [0.88, 0.48, 0.96, 0.40], [0.87, 0.74, 0.94, 0.66]
        ];
        rays.forEach(([x1, y1, x2, y2]) => {
          ctx.beginPath(); ctx.moveTo(size * x1, size * y1); ctx.lineTo(size * x2, size * y2); ctx.stroke();
        });
      } else if (style === "TAKEAWAY_BAG") {
        // Side coffee cup tucked neatly outside centered bag
        ctx.strokeStyle = fBg; ctx.lineWidth = size * 0.018; ctx.lineJoin = "round";
        ctx.beginPath();
        ctx.moveTo(size * 0.06, size * 0.50);
        ctx.lineTo(size * 0.20, size * 0.50);
        ctx.lineTo(size * 0.18, size * 0.86);
        ctx.lineTo(size * 0.08, size * 0.86);
        ctx.closePath(); ctx.stroke();
        // Lid
        ctx.fillStyle = fBg;
        drawRoundRectRadii(ctx, size * 0.045, size * 0.45, size * 0.17, size * 0.05, size * 0.016, size * 0.016, size * 0.016, size * 0.016); ctx.fill();
        drawRoundRectRadii(ctx, size * 0.075, size * 0.405, size * 0.11, size * 0.045, size * 0.012, size * 0.012, 0, 0); ctx.fill();
        // Sleeve line
        ctx.beginPath(); ctx.moveTo(size * 0.07, size * 0.64); ctx.lineTo(size * 0.19, size * 0.64); ctx.stroke();
        // Centered paper bag around x=0.50
        const bx = size * 0.23, by = size * 0.18, bw = size * 0.54, bh = size * 0.72, r = size * 0.03;
        // Zigzag top cuff
        ctx.fillStyle = fBg;
        ctx.beginPath();
        const teeth = 6, tw = bw / teeth;
        ctx.moveTo(bx, by + size * 0.06);
        for (let i = 0; i < teeth; i++) {
          ctx.lineTo(bx + i * tw + tw * 0.5, by);
          ctx.lineTo(bx + (i + 1) * tw, by + size * 0.06);
        }
        ctx.lineTo(bx + bw, by + size * 0.11);
        ctx.lineTo(bx, by + size * 0.11);
        ctx.closePath(); ctx.fill();
        ctx.strokeStyle = fBg; ctx.lineWidth = size * 0.02;
        drawRoundRectRadii(ctx, bx, by + size * 0.09, bw, bh - size * 0.09, 0, 0, r, r); ctx.stroke();
        const barH = size * 0.14;
        ctx.fillStyle = fBg;
        drawRoundRectRadii(ctx, bx, by + bh - barH, bw, barH, 0, 0, r, r); ctx.fill();
        drawLabel(txt, size / 2, by + bh - barH / 2, size * 0.056, fFg, bw * 0.84);
      } else if (style === "GIFT_BOX") {
        // Bow loops
        ctx.fillStyle = fBg;
        ctx.beginPath();
        ctx.ellipse(size * 0.38, size * 0.145, size * 0.13, size * 0.072, -0.35, 0, Math.PI * 2); ctx.fill();
        ctx.beginPath();
        ctx.ellipse(size * 0.62, size * 0.145, size * 0.13, size * 0.072, 0.35, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = fAcc;
        ctx.beginPath(); ctx.arc(size * 0.5, size * 0.175, size * 0.042, 0, Math.PI * 2); ctx.fill();
        // Ribbon lid band
        const rx = size * 0.14, ry = size * 0.21, rw = size * 0.72, rh = size * 0.14, rr = size * 0.03;
        ctx.fillStyle = fBg;
        drawRoundRectRadii(ctx, rx, ry, rw, rh, rr, rr, rr, rr); ctx.fill();
        drawLabel(txt, size / 2, ry + rh / 2, size * 0.064, fFg, rw * 0.84);
        // Box outline
        ctx.strokeStyle = fBg; ctx.lineWidth = size * 0.022;
        drawRoundRectRadii(ctx, size * 0.19, size * 0.35, size * 0.62, size * 0.56, 0, 0, size * 0.04, size * 0.04); ctx.stroke();
      } else if (style === "COFFEE_CUP") {
        // Centered steam waves
        ctx.strokeStyle = fBg; ctx.lineWidth = size * 0.02; ctx.lineCap = "round";
        [0.405, 0.50, 0.595].forEach(xp => {
          const x = size * xp;
          ctx.beginPath();
          ctx.moveTo(x, size * 0.21);
          ctx.bezierCurveTo(x - size * 0.025, size * 0.16, x + size * 0.025, size * 0.12, x, size * 0.075);
          ctx.stroke();
        });
        // Cup handle attached to right side of centered mug
        ctx.lineWidth = size * 0.03;
        ctx.beginPath();
        ctx.arc(size * 0.775, size * 0.50, size * 0.10, -Math.PI * 0.48, Math.PI * 0.48);
        ctx.stroke();
        // Centered cup body around x=0.50
        ctx.lineWidth = size * 0.022;
        drawRoundRectRadii(ctx, size * 0.225, size * 0.26, size * 0.55, size * 0.50, size * 0.02, size * 0.02, size * 0.14, size * 0.14); ctx.stroke();
        // Centered saucer
        ctx.fillStyle = fBg;
        drawRoundRectRadii(ctx, size * 0.155, size * 0.76, size * 0.69, size * 0.055, size * 0.03, size * 0.03, size * 0.03, size * 0.03); ctx.fill();
        drawLabel(txt, size / 2, size * 0.90, size * 0.074, fBg, size * 0.72);
      } else if (style === "DELIVERY_SCOOTER") {
        // Centered cargo box frame around x=0.50
        const bx = size * 0.24, by = size * 0.12, bw = size * 0.52, bh = size * 0.57, r = size * 0.03;
        ctx.strokeStyle = fBg; ctx.lineWidth = size * 0.02;
        drawRoundRectRadii(ctx, bx, by, bw, bh, r, r, r, r); ctx.stroke();
        const barH = size * 0.12;
        ctx.fillStyle = fBg;
        drawRoundRectRadii(ctx, bx, by + bh - barH, bw, barH, 0, 0, r, r); ctx.fill();
        drawLabel(txt, size / 2, by + bh - barH / 2, size * 0.052, fFg, bw * 0.84);
        // Compact centered scooter base underneath
        ctx.fillStyle = fBg;
        ctx.beginPath(); ctx.arc(size * 0.30, size * 0.81, size * 0.085, 0, Math.PI * 2); ctx.fill();
        ctx.beginPath(); ctx.arc(size * 0.72, size * 0.81, size * 0.085, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = fFg;
        ctx.beginPath(); ctx.arc(size * 0.30, size * 0.81, size * 0.035, 0, Math.PI * 2); ctx.fill();
        ctx.beginPath(); ctx.arc(size * 0.72, size * 0.81, size * 0.035, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = fBg;
        drawRoundRectRadii(ctx, size * 0.24, size * 0.725, size * 0.54, size * 0.05, size * 0.025, size * 0.025, size * 0.025, size * 0.025); ctx.fill();
        ctx.strokeStyle = fBg; ctx.lineWidth = size * 0.026; ctx.lineCap = "round";
        ctx.beginPath();
        ctx.moveTo(size * 0.74, size * 0.74);
        ctx.lineTo(size * 0.84, size * 0.44);
        ctx.lineTo(size * 0.77, size * 0.44);
        ctx.stroke();
      } else if (style === "CHEF_HAT") {
        // Fluffy toque hat above QR
        ctx.strokeStyle = fBg; ctx.lineWidth = size * 0.022; ctx.lineJoin = "round";
        ctx.beginPath();
        ctx.arc(size * 0.35, size * 0.19, size * 0.11, Math.PI * 0.5, Math.PI * 1.85);
        ctx.arc(size * 0.50, size * 0.125, size * 0.115, Math.PI * 0.9, Math.PI * 2.1);
        ctx.arc(size * 0.65, size * 0.19, size * 0.11, Math.PI * 1.15, Math.PI * 0.5);
        ctx.closePath(); ctx.stroke();
        // Hat band
        ctx.fillStyle = fFg;
        ctx.fillRect(size * 0.27, size * 0.26, size * 0.46, size * 0.06);
        ctx.strokeStyle = fBg;
        ctx.strokeRect(size * 0.27, size * 0.26, size * 0.46, size * 0.06);
        // QR frame below
        const bx = size * 0.20, by = size * 0.32, bw = size * 0.60, bh = size * 0.61, r = size * 0.035;
        ctx.strokeStyle = fBg; ctx.lineWidth = size * 0.022;
        drawRoundRectRadii(ctx, bx, by, bw, bh, 0, 0, r, r); ctx.stroke();
        const barH = size * 0.125;
        ctx.fillStyle = fBg;
        drawRoundRectRadii(ctx, bx, by + bh - barH, bw, barH, 0, 0, r, r); ctx.fill();
        drawLabel(txt, size / 2, by + bh - barH / 2, size * 0.056, fFg, bw * 0.84);
      } else if (style === "NOTCH_BAR") {
        const bx = size * 0.13, by = size * 0.77, bw = size * 0.74, bh = size * 0.16, r = size * 0.03;
        ctx.fillStyle = fBg;
        drawRoundRectRadii(ctx, bx, by, bw, bh, r, r, r, r); ctx.fill();
        // Center upward notch triangle
        ctx.beginPath();
        ctx.moveTo(size / 2, by - size * 0.05);
        ctx.lineTo(size / 2 - size * 0.055, by + 2);
        ctx.lineTo(size / 2 + size * 0.055, by + 2);
        ctx.closePath(); ctx.fill();
        drawLabel(txt, size / 2, by + bh / 2, size * 0.068, fFg, bw * 0.86);
      }
    }
    return qr;
  }

  function moduleIconSvg(shapeId, color) {
    const pat = [1, 1, 0, 1, 0, 1, 0, 1, 1];
    const act = (c, r) => c >= 0 && c < 3 && r >= 0 && r < 3 && pat[r * 3 + c] === 1;
    let body = "";
    for (let r = 0; r < 3; r++) for (let c = 0; c < 3; c++) {
      if (!act(c, r)) continue;
      const x = c * 10, y = r * 10, s = 10;
      if (shapeId === "SQUARE") body += `<rect x="${x + 0.7}" y="${y + 0.7}" width="8.6" height="8.6" fill="${color}"/>`;
      else if (shapeId === "ROUNDED") body += `<rect x="${x + 0.6}" y="${y + 0.6}" width="8.8" height="8.8" rx="3" fill="${color}"/>`;
      else if (shapeId === "DOTS") body += `<circle cx="${x + 5}" cy="${y + 5}" r="4.4" fill="${color}"/>`;
      else if (shapeId === "MICRO_DOTS") body += `<circle cx="${x + 5}" cy="${y + 5}" r="3.2" fill="${color}"/>`;
      else if (shapeId === "DIAMOND") body += `<polygon points="${x + 5},${y + 0.5} ${x + 9.5},${y + 5} ${x + 5},${y + 9.5} ${x + 0.5},${y + 5}" fill="${color}"/>`;
      else if (shapeId === "CLASSY") body += `<rect x="${x + 1}" y="${y + 1}" width="8" height="8" rx="2.2" fill="${color}"/>`;
      else {
        const up = act(c, r - 1), dn = act(c, r + 1), lf = act(c - 1, r), rg = act(c + 1, r);
        const tl = (up || lf) ? 0 : 4.5, tr = (up || rg) ? 0 : 4.5, br = (dn || rg) ? 0 : 4.5, bl = (dn || lf) ? 0 : 4.5;
        const rx = x - (lf ? 0.2 : 0), ry = y - (up ? 0.2 : 0), rw = s + (lf ? 0.2 : 0) + (rg ? 0.2 : 0), rh = s + (up ? 0.2 : 0) + (dn ? 0.2 : 0);
        body += `<path d="M${rx + tl},${ry} L${rx + rw - tr},${ry} ${tr ? `A${tr},${tr} 0 0 1 ${rx + rw},${ry + tr}` : ""} L${rx + rw},${ry + rh - br} ${br ? `A${br},${br} 0 0 1 ${rx + rw - br},${ry + rh}` : ""} L${rx + bl},${ry + rh} ${bl ? `A${bl},${bl} 0 0 1 ${rx},${ry + rh - bl}` : ""} L${rx},${ry + tl} ${tl ? `A${tl},${tl} 0 0 1 ${rx + tl},${ry}` : ""} Z" fill="${color}"/>`;
      }
    }
    return `<svg viewBox="0 0 30 30" width="26" height="26">${body}</svg>`;
  }

  function eyeIconSvg(eyeId, color) {
    const rr = (x, y, w, h, tl, tr, br, bl) => `M${x + tl},${y} L${x + w - tr},${y} ${tr ? `A${tr},${tr} 0 0 1 ${x + w},${y + tr}` : ""} L${x + w},${y + h - br} ${br ? `A${br},${br} 0 0 1 ${x + w - br},${y + h}` : ""} L${x + bl},${y + h} ${bl ? `A${bl},${bl} 0 0 1 ${x},${y + h - bl}` : ""} L${x},${y + tl} ${tl ? `A${tl},${tl} 0 0 1 ${x + tl},${y}` : ""} Z`;
    let ring = "", dot = "";
    if (eyeId === "SQUARE") { ring = `<path d="M0,0 h28 v28 h-28 Z M4,4 h20 v20 h-20 Z" fill-rule="evenodd" fill="${color}"/>`; dot = `<rect x="8" y="8" width="12" height="12" fill="${color}"/>`; }
    else if (eyeId === "ROUNDED") { ring = `<path d="${rr(0, 0, 28, 28, 7.2, 7.2, 7.2, 7.2)} ${rr(4, 4, 20, 20, 4.4, 4.4, 4.4, 4.4)}" fill-rule="evenodd" fill="${color}"/>`; dot = `<rect x="8" y="8" width="12" height="12" rx="3.2" fill="${color}"/>`; }
    else if (eyeId === "SQUIRCLE") { ring = `<path d="${rr(0, 0, 28, 28, 10.2, 10.2, 10.2, 10.2)} ${rr(4, 4, 20, 20, 6.8, 6.8, 6.8, 6.8)}" fill-rule="evenodd" fill="${color}"/>`; dot = `<rect x="8" y="8" width="12" height="12" rx="4.2" fill="${color}"/>`; }
    else if (eyeId === "CIRCLE") { ring = `<path d="M0,14 a14,14 0 1,0 28,0 a14,14 0 1,0 -28,0 Z M4,14 a10,10 0 1,0 20,0 a10,10 0 1,0 -20,0 Z" fill-rule="evenodd" fill="${color}"/>`; dot = `<circle cx="14" cy="14" r="6" fill="${color}"/>`; }
    else if (eyeId === "LEAF") { ring = `<path d="${rr(0, 0, 28, 28, 11.2, 1.6, 11.2, 1.6)} ${rr(4, 4, 20, 20, 7.6, 1, 7.6, 1)}" fill-rule="evenodd" fill="${color}"/>`; dot = `<path d="${rr(8, 8, 12, 12, 4.8, 0.8, 4.8, 0.8)}" fill="${color}"/>`; }
    else { ring = `<path d="${rr(0, 0, 28, 28, 8.4, 8.4, 8.4, 8.4)} ${rr(4, 4, 20, 20, 5.6, 5.6, 5.6, 5.6)}" fill-rule="evenodd" fill="${color}"/>`; dot = `<circle cx="14" cy="14" r="5.8" fill="${color}"/>`; }
    return `<svg viewBox="0 0 28 28" width="26" height="26">${ring}${dot}</svg>`;
  }

  function frameIconSvg(frameId, color, accent = "#10B981") {
    const miniQr = (x = 9, y = 6, s = 10) => {
      const u = s / 4;
      return `<g fill="${color}" opacity="0.22"><rect x="${x}" y="${y}" width="${u * 1.4}" height="${u * 1.4}" rx="0.4"/><rect x="${x + u * 2.6}" y="${y}" width="${u * 1.4}" height="${u * 1.4}" rx="0.4"/><rect x="${x}" y="${y + u * 2.6}" width="${u * 1.4}" height="${u * 1.4}" rx="0.4"/><rect x="${x + u * 1.5}" y="${y + u * 1.5}" width="${u}" height="${u}" rx="0.3"/><rect x="${x + u * 2.6}" y="${y + u * 2.6}" width="${u * 1.4}" height="${u * 1.4}" rx="0.4"/></g>`;
    };
    const bar = (x, y, w, h, rx = 1) => `<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="${rx}" fill="${color}"/><line x1="${x + w * 0.22}" y1="${y + h * 0.5}" x2="${x + w * 0.78}" y2="${y + h * 0.5}" stroke="#FFF" stroke-width="1.2" stroke-linecap="round"/>`;
    if (frameId === "NONE") {
      return `<svg viewBox="0 0 28 28" width="26" height="26"><circle cx="14" cy="14" r="9" fill="none" stroke="${color}" stroke-width="2"/><line x1="7.8" y1="7.8" x2="20.2" y2="20.2" stroke="${color}" stroke-width="2" stroke-linecap="round"/></svg>`;
    }
    if (frameId === "SIMPLE") {
      return `<svg viewBox="0 0 28 28" width="26" height="26"><rect x="4" y="2.5" width="20" height="23" rx="2.2" fill="none" stroke="${color}" stroke-width="1.6"/>${miniQr(8.5, 5.5, 11)}${bar(4, 19.5, 20, 6, 1.5)}</svg>`;
    }
    if (frameId === "TOP_BUBBLE") {
      return `<svg viewBox="0 0 28 28" width="26" height="26">${bar(5.5, 2.2, 17, 5.2, 1.4)}<polygon points="14,9.8 11.8,7.2 16.2,7.2" fill="${color}"/><rect x="5" y="10.2" width="18" height="15.4" rx="2" fill="none" stroke="${color}" stroke-width="1.6"/>${miniQr(9, 13, 10)}</svg>`;
    }
    if (frameId === "BOTTOM_BUBBLE") {
      return `<svg viewBox="0 0 28 28" width="26" height="26"><rect x="5" y="2.5" width="18" height="15.4" rx="2" fill="none" stroke="${color}" stroke-width="1.6"/>${miniQr(9, 5.2, 10)}<polygon points="14,18.2 11.8,20.8 16.2,20.8" fill="${color}"/>${bar(5.5, 20.6, 17, 5.2, 1.4)}</svg>`;
    }
    if (frameId === "PILL_BADGE") {
      return `<svg viewBox="0 0 28 28" width="26" height="26"><rect x="5" y="2.5" width="18" height="15.4" rx="2" fill="none" stroke="${color}" stroke-width="1.6"/>${miniQr(9, 5.2, 10)}<rect x="3.5" y="20" width="21" height="5.8" rx="2.9" fill="${color}"/><circle cx="6.8" cy="22.9" r="1.9" fill="#FFF"/><rect x="6" y="21.8" width="1.6" height="2.2" rx="0.3" fill="${color}"/><line x1="10.4" y1="22.9" x2="21.2" y2="22.9" stroke="#FFF" stroke-width="1.3" stroke-linecap="round"/></svg>`;
    }
    if (frameId === "ENVELOPE") {
      return `<svg viewBox="0 0 28 28" width="26" height="26">${miniQr(8, 3.8, 12)}<path d="M4,12.5 L14,18.2 L24,12.5 L24,23.5 Q24,25 22.5,25 L5.5,25 Q4,25 4,23.5 Z" fill="${color}"/><line x1="9" y1="21.8" x2="19" y2="21.8" stroke="#FFF" stroke-width="1.3" stroke-linecap="round"/></svg>`;
    }
    if (frameId === "SCRIPT_TEXT") {
      return `<svg viewBox="0 0 28 28" width="26" height="26">${miniQr(8.5, 2.5, 11)}<text x="14" y="21" text-anchor="middle" font-family="Georgia, serif" font-style="italic" font-weight="700" font-size="6.4" fill="${color}">Scan me</text><path d="M6.5,24.2 Q14,22.2 21.5,24.2" fill="none" stroke="${color}" stroke-width="1.3" stroke-linecap="round"/></svg>`;
    }
    if (frameId === "CURVED_ARROW") {
      return `<svg viewBox="0 0 28 28" width="26" height="26">${miniQr(10, 3, 11)}<path d="M7.5,20 Q2.8,14 6.5,8.5" fill="none" stroke="${color}" stroke-width="1.4" stroke-linecap="round"/><path d="M4.5,9.5 L6.7,8 L7.8,10.5" fill="none" stroke="${color}" stroke-width="1.3" stroke-linecap="round" stroke-linejoin="round"/><text x="14.5" y="24.2" text-anchor="middle" font-family="Georgia, serif" font-style="italic" font-weight="700" font-size="6.2" fill="${color}">Scan me</text></svg>`;
    }
    if (frameId === "PLAIN_BOTTOM") {
      return `<svg viewBox="0 0 28 28" width="26" height="26"><rect x="4.8" y="2.5" width="18.4" height="17" rx="2" fill="none" stroke="${color}" stroke-width="1.6"/>${miniQr(9, 6, 10)}<line x1="6.8" y1="23.2" x2="21.2" y2="23.2" stroke="${color}" stroke-width="2" stroke-linecap="round"/></svg>`;
    }
    if (frameId === "SHOPPING_BAG") {
      return `<svg viewBox="0 0 28 28" width="26" height="26"><path d="M10.2,8.2 C10.2,2.8 17.8,2.8 17.8,8.2" fill="none" stroke="${color}" stroke-width="1.7" stroke-linecap="round"/><rect x="5.5" y="7.5" width="17" height="18" rx="2" fill="none" stroke="${color}" stroke-width="1.6"/>${miniQr(9.5, 10.2, 9)}${bar(5.5, 20.2, 17, 5.3, 1.3)}</svg>`;
    }
    if (frameId === "SPEED_LINES") {
      return `<svg viewBox="0 0 28 28" width="26" height="26"><line x1="1.8" y1="8.5" x2="4.2" y2="6.2" stroke="${color}" stroke-width="1.2" stroke-linecap="round"/><line x1="1.5" y1="14" x2="4" y2="11.5" stroke="${color}" stroke-width="1.2" stroke-linecap="round"/><line x1="2.2" y1="19.5" x2="4.4" y2="17.2" stroke="${color}" stroke-width="1.2" stroke-linecap="round"/><line x1="23.6" y1="8.2" x2="26.2" y2="5.8" stroke="${color}" stroke-width="1.2" stroke-linecap="round"/><line x1="23.8" y1="14" x2="26.4" y2="11.5" stroke="${color}" stroke-width="1.2" stroke-linecap="round"/><line x1="23.6" y1="19.5" x2="26" y2="17.2" stroke="${color}" stroke-width="1.2" stroke-linecap="round"/><rect x="5.6" y="3.2" width="16.8" height="21.6" rx="1.8" fill="none" stroke="${color}" stroke-width="1.6"/>${miniQr(9.5, 6.2, 9)}${bar(5.6, 19.6, 16.8, 5.2, 1.3)}</svg>`;
    }
    if (frameId === "TAKEAWAY_BAG") {
      return `<svg viewBox="0 0 28 28" width="26" height="26"><path d="M3.2,12.5 L8.6,12.5 L7.8,23.5 L4,23.5 Z" fill="none" stroke="${color}" stroke-width="1.3" stroke-linejoin="round"/><rect x="2.6" y="10.4" width="6.6" height="2" rx="0.6" fill="${color}"/><path d="M9.5,7.2 L11.5,5.2 L13.5,7.2 L15.5,5.2 L17.5,7.2 L19.5,5.2 L21.5,7.2 L23.5,5.2 L24.5,7.2 L24.5,9.2 L9.5,9.2 Z" fill="${color}"/><rect x="9.5" y="8.6" width="15" height="16.6" rx="1.4" fill="none" stroke="${color}" stroke-width="1.5"/>${miniQr(12.2, 10.6, 9.5)}${bar(9.5, 20.4, 15, 4.8, 1)}</svg>`;
    }
    if (frameId === "GIFT_BOX") {
      return `<svg viewBox="0 0 28 28" width="26" height="26"><ellipse cx="10.6" cy="4.8" rx="3.4" ry="1.9" transform="rotate(-18 10.6 4.8)" fill="${color}"/><ellipse cx="17.4" cy="4.8" rx="3.4" ry="1.9" transform="rotate(18 17.4 4.8)" fill="${color}"/><circle cx="14" cy="5.5" r="1.2" fill="${accent}"/>${bar(4.5, 6.6, 19, 4.8, 1.2)}<rect x="6" y="11.4" width="16" height="13.8" rx="1.5" fill="none" stroke="${color}" stroke-width="1.6"/>${miniQr(9.5, 13.8, 9)}</svg>`;
    }
    if (frameId === "COFFEE_CUP") {
      return `<svg viewBox="0 0 28 28" width="26" height="26"><path d="M10.2,6.4 Q9.4,4.8 10.2,3.4 M13.2,6.4 Q12.4,4.8 13.2,3.4 M16.2,6.4 Q15.4,4.8 16.2,3.4" fill="none" stroke="${color}" stroke-width="1.2" stroke-linecap="round"/><path d="M20.2,10.5 A3,3.2 0 0,1 20.2,17" fill="none" stroke="${color}" stroke-width="1.6" stroke-linecap="round"/><path d="M5.8,8.4 L20.2,8.4 L20.2,16.8 A4.2,4.2 0 0,1 16,21 L10,21 A4.2,4.2 0 0,1 5.8,16.8 Z" fill="none" stroke="${color}" stroke-width="1.5"/>${miniQr(8.8, 10.4, 8.4)}<rect x="3.8" y="21.2" width="18.4" height="2" rx="1" fill="${color}"/><line x1="7.5" y1="25.2" x2="18.5" y2="25.2" stroke="${color}" stroke-width="1.6" stroke-linecap="round"/></svg>`;
    }
    if (frameId === "DELIVERY_SCOOTER") {
      return `<svg viewBox="0 0 28 28" width="26" height="26"><rect x="2.6" y="4.8" width="12.5" height="12.5" rx="1.4" fill="none" stroke="${color}" stroke-width="1.4"/>${miniQr(5, 6.8, 7.6)}${bar(2.6, 13.8, 12.5, 3.6, 0.8)}<circle cx="7.4" cy="21.5" r="2.7" fill="${color}"/><circle cx="21.4" cy="21.5" r="2.7" fill="${color}"/><path d="M5.5,19.8 L16.2,19.8 L18.4,13.6 L21.6,13.6 L23,19.8" fill="none" stroke="${color}" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/><path d="M18.4,13.6 L17.2,9.8 L15.4,9.8" fill="none" stroke="${color}" stroke-width="1.5" stroke-linecap="round"/></svg>`;
    }
    if (frameId === "CHEF_HAT") {
      return `<svg viewBox="0 0 28 28" width="26" height="26"><path d="M8.5,8.2 A2.8,2.8 0 0,1 11.4,4 A3.2,3.2 0 0,1 16.6,4 A2.8,2.8 0 0,1 19.5,8.2 Z" fill="none" stroke="${color}" stroke-width="1.4" stroke-linejoin="round"/><rect x="8.2" y="8" width="11.6" height="2.4" fill="none" stroke="${color}" stroke-width="1.3"/><rect x="6.5" y="10.4" width="15" height="15" rx="1.5" fill="none" stroke="${color}" stroke-width="1.5"/>${miniQr(9.8, 12.2, 8.4)}${bar(6.5, 20.6, 15, 4.8, 1.2)}</svg>`;
    }
    // NOTCH_BAR
    return `<svg viewBox="0 0 28 28" width="26" height="26">${miniQr(8.5, 4.2, 11)}<polygon points="14,17.2 11.5,20 16.5,20" fill="${color}"/>${bar(4.5, 19.8, 19, 5.8, 1.4)}</svg>`;
  }


  function exportPng(downloadName = "joqr-code.png") {
    const c = document.createElement("canvas");
    c.width = 1024; c.height = 1024;
    renderQrCanvas(c);
    const a = document.createElement("a");
    a.download = downloadName;
    a.href = c.toDataURL("image/png");
    a.click();
    J.showToast("Saved PNG");
  }

  function exportSvg(downloadName = "joqr-code.svg") {
    const c = document.createElement("canvas");
    c.width = 1024; c.height = 1024;
    renderQrCanvas(c);
    const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="1024" height="1024" viewBox="0 0 1024 1024"><image href="${c.toDataURL("image/png")}" width="1024" height="1024"/></svg>`;
    const a = document.createElement("a");
    a.download = downloadName;
    a.href = URL.createObjectURL(new Blob([svg], { type: "image/svg+xml" }));
    a.click();
    J.showToast("Saved SVG");
  }

  async function shareQrImage() {
    const c = document.createElement("canvas");
    c.width = 1024; c.height = 1024;
    renderQrCanvas(c);
    c.toBlob(async (blob) => {
      if (!blob) return;
      const file = new File([blob], "joqr-code.png", { type: "image/png" });
      if (navigator.share && (!navigator.canShare || navigator.canShare({ files: [file] }))) {
        try {
          await navigator.share({ title: "JoQR Code", text: J.currentPayload(), files: [file] });
          return;
        } catch {}
      }
      J.exportPng();
    }, "image/png");
  }


  Object.assign(J, {
    gradientIconSvg, moduleIconSvg, eyeIconSvg, frameIconSvg,
    renderQrCanvas, exportPng, exportSvg, shareQrImage
  });
})();

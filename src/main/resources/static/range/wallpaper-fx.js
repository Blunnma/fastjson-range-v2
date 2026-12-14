/**
 * 壁纸动态层（克制版）：轻微视差 + 极小范围微光
 * ------------------------------------------------------------------
 * 设计取向：安静、克制，不抢内容焦点。
 *  - 鼠标移动只做「整体壁纸轻微视差」，最大位移 MAX_SHIFT px（默认 5px）
 *  - 不再有涟漪扩散，节点微光半径与亮度都压到很低（可选关闭）
 *  - 静止后视差缓慢回中，随后完全停帧
 *
 * 调参集中在 WP_FX，控制台可直接改（如 WP_FX.MAX_SHIFT = 8）。
 */
(function () {
  var WP_FX = {
    MAX_SHIFT: 5,        // 壁纸整体视差最大位移（px）—— 2~8 之间最克制
    EASE: 0.06,          // 视差插值系数（0.03 更慢更稳，0.12 更跟手）
    IDLE_FADE: 700,      // 鼠标静止多久开始回中（ms）

    GLOW: false,         // 纯视差模式：不绘制任何光效
    GLOW_RADIUS: 64,     // 微光影响半径（px）—— 只做"近处一点点提亮"
    GLOW_ALPHA: 0.10,    // 微光峰值亮度 —— 0.06~0.14，几乎不可察觉
    GLOW_NODE_R: 1.05,   // 节点基础半径（px）
    MAX_DPR: 1.5
  };

  var cv = document.getElementById('wpFx');
  var ctx = cv ? cv.getContext('2d', { alpha: true }) : null;
  var reduced = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  var coarse = window.matchMedia && window.matchMedia('(pointer: coarse)').matches;
  if (reduced || coarse) {
    if (cv) cv.style.display = 'none';
    return;
  }

  if (!WP_FX.GLOW && cv) cv.style.display = 'none';
  var dpr = Math.min(window.devicePixelRatio || 1, WP_FX.MAX_DPR);
  var W = 0, H = 0;
  var mx = -99999, my = -99999;
  var inside = false, lastMoveAt = 0;
  var curX = 0, curY = 0;      // 当前视差偏移
  var tgtX = 0, tgtY = 0;
  var running = false, prevDirty = null, glow = 0;

  function resize() {
    W = window.innerWidth; H = window.innerHeight;
    if (cv && ctx) {
      cv.width = Math.round(W * dpr); cv.height = Math.round(H * dpr);
      cv.style.width = W + 'px'; cv.style.height = H + 'px';
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    }
    prevDirty = null;
  }

  function applyParallax() {
    document.body.style.setProperty('--wp-px', curX.toFixed(2) + 'px');
    document.body.style.setProperty('--wp-py', curY.toFixed(2) + 'px');
  }

  function colorRgb() {
    return document.body.classList.contains('dark') ? '127,233,255' : '0,124,145';
  }

  function paintGlow() {
    if (!ctx) return;
    var R = WP_FX.GLOW_RADIUS;
    var cur = {
      x: Math.max(0, Math.floor(mx - R - 6)), y: Math.max(0, Math.floor(my - R - 6)),
      w: 0, h: 0
    };
    cur.w = Math.min(W, Math.ceil(mx + R + 6)) - cur.x;
    cur.h = Math.min(H, Math.ceil(my + R + 6)) - cur.y;
    var clear = cur;
    if (prevDirty) {
      var x0 = Math.min(prevDirty.x, cur.x), y0 = Math.min(prevDirty.y, cur.y);
      var x1 = Math.max(prevDirty.x + prevDirty.w, cur.x + cur.w);
      var y1 = Math.max(prevDirty.y + prevDirty.h, cur.y + cur.h);
      clear = { x: x0, y: y0, w: x1 - x0, h: y1 - y0 };
    }
    if (clear.w > 0 && clear.h > 0) ctx.clearRect(clear.x, clear.y, clear.w, clear.h);
    if (glow <= 0.01) { prevDirty = null; return; }

    var rgb = colorRgb();
    var dark = document.body.classList.contains('dark');
    ctx.globalCompositeOperation = dark ? 'lighter' : 'source-over';
    var gx0 = Math.max(0, Math.floor(clear.x / 40) * 40);
    var gy0 = Math.max(0, Math.floor(clear.y / 40) * 40);
    for (var gx = gx0; gx <= Math.min(W, clear.x + clear.w); gx += 40) {
      for (var gy = gy0; gy <= Math.min(H, clear.y + clear.h); gy += 40) {
        var dx = gx - mx, dy = gy - my;
        var d = Math.sqrt(dx * dx + dy * dy);
        if (d > R) continue;
        var t = 1 - d / R;
        var a = WP_FX.GLOW_ALPHA * glow * t * t;
        if (a <= 0.008) continue;
        ctx.beginPath();
        ctx.fillStyle = 'rgba(' + rgb + ',' + a.toFixed(3) + ')';
        ctx.arc(gx, gy, WP_FX.GLOW_NODE_R + 0.4 * t, 0, 6.283185);
        ctx.fill();
      }
    }
    prevDirty = cur;
  }

  function tick() {
    var now = performance.now();
    // 目标视差：以视口中心为原点，映射到 ±MAX_SHIFT
    var idle = now - lastMoveAt;
    if (inside && idle < WP_FX.IDLE_FADE) {
      var nx = (mx / W - 0.5) * 2;   // -1..1
      var ny = (my / H - 0.5) * 2;
      tgtX = -nx * WP_FX.MAX_SHIFT;
      tgtY = -ny * WP_FX.MAX_SHIFT;
      glow += (1 - glow) * 0.08;
    } else {
      tgtX = 0; tgtY = 0;
      glow += (0 - glow) * 0.08;
      if (glow < 0.01) glow = 0;
    }

    curX += (tgtX - curX) * WP_FX.EASE;
    curY += (tgtY - curY) * WP_FX.EASE;
    if (Math.abs(tgtX - curX) < 0.05) curX = tgtX;
    if (Math.abs(tgtY - curY) < 0.05) curY = tgtY;
    applyParallax();

    if (WP_FX.GLOW && ctx && glow > 0) paintGlow();
    else if (prevDirty && ctx) { ctx.clearRect(prevDirty.x, prevDirty.y, prevDirty.w, prevDirty.h); prevDirty = null; }

    var settled = curX === tgtX && curY === tgtY && glow === 0;
    if (settled) { running = false; return; }
    requestAnimationFrame(tick);
  }

  function wake() {
    if (running) return;
    running = true;
    requestAnimationFrame(tick);
  }

  function onMove(e) {
    mx = e.clientX; my = e.clientY;
    inside = true;
    lastMoveAt = performance.now();
    wake();
  }
  function onLeave() { inside = false; wake(); }

  // 初始位置
  resize();
  curX = curY = 0; applyParallax();

  window.addEventListener('resize', function () { resize(); wake(); }, { passive: true });
  window.addEventListener('pointermove', onMove, { passive: true });
  document.addEventListener('pointerleave', onLeave);
  window.addEventListener('blur', onLeave);
  document.addEventListener('visibilitychange', function () {
    if (document.hidden) { inside = false; } else { wake(); }
  });
  var themeBtn = document.getElementById('themeToggleBtn');
  if (themeBtn) themeBtn.addEventListener('click', function () { prevDirty = null; wake(); });

  window.WP_FX = WP_FX;
})();

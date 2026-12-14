/**
 * 业务站点主题跟随：读取靶场主题（localStorage.fastjsonUiTheme），
 * 并监听父页面 postMessage / storage 事件实时切换。
 * 挂在 <html> 与 <body> 上的 dark 类由本文件维护。
 */
(function () {
  function apply(theme) {
    var dark = theme === 'dark';
    document.documentElement.classList.toggle('dark', dark);
    if (document.body) document.body.classList.toggle('dark', dark);
  }
  function readTheme() {
    try { return localStorage.getItem('fastjsonUiTheme') || 'light'; } catch (e) { return 'light'; }
  }
  function boot() {
    apply(readTheme());
  }
  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', boot);
  } else {
    boot();
  }
  // 同源 iframe：父页面切换主题会触发 storage（其他文档）
  window.addEventListener('storage', function (e) {
    if (e.key === 'fastjsonUiTheme') apply(e.newValue || 'light');
  });
  // 父页面直接 postMessage 通知（更即时，不依赖 storage 时机）
  window.addEventListener('message', function (e) {
    var d = e && e.data;
    if (d && d.type === 'fj-theme') apply(d.theme);
  });
  // 暴露给页面内脚本手动调用
  window.fjApplyTheme = apply;
})();

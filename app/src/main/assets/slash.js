/* NoteFlow — أوامر الشرطة المائلة (Slash Commands) في المحرر.
   الملف ده مستقل عن cm6.bundle.js عن قصد: الباندل بيتعامل مع CodeMirror،
   وهنا بنقرا السطر الحالي من الـ DOM ونستبدل "/الأمر" بنص Markdown جاهز. */
(function () {
  'use strict';

  var TABLE = [
    '| العمود ١ | العمود ٢ | العمود ٣ |',
    '| --- | --- | --- |',
    '|  |  |  |',
    '|  |  |  |'
  ].join('\n');

  var ITEMS = [
    { id: 'h1', label: 'عنوان ١', aliases: ['h1', 'عنوان'], insert: '# ' },
    { id: 'h2', label: 'عنوان ٢', aliases: ['h2'], insert: '## ' },
    { id: 'h3', label: 'عنوان ٣', aliases: ['h3'], insert: '### ' },
    { id: 'task', label: 'مهمة', aliases: ['task', 'todo', 'مهمة'], insert: '- [ ] ' },
    { id: 'bullet', label: 'قائمة نقط', aliases: ['bullet', 'ul', 'نقط'], insert: '- ' },
    { id: 'numbered', label: 'قائمة مرقمة', aliases: ['ol', 'numbered', 'مرقمة'], insert: '1. ' },
    { id: 'quote', label: 'اقتباس', aliases: ['quote', 'اقتباس'], insert: '> ' },
    { id: 'callout', label: 'مربع تنبيه', aliases: ['callout', 'تنبيه'], insert: '> [!note] ' },
    { id: 'code', label: 'كود', aliases: ['code', 'كود'], insert: '```\n\n```' },
    { id: 'table', label: 'جدول', aliases: ['table', 'جدول'], insert: TABLE },
    { id: 'hr', label: 'خط فاصل', aliases: ['hr', 'divider', 'خط'], insert: '\n---\n' },
    { id: 'bold', label: 'عريض', aliases: ['bold', 'عريض'], insert: '****' },
    { id: 'italic', label: 'مائل', aliases: ['italic', 'مائل'], insert: '**' },
    { id: 'link', label: 'رابط', aliases: ['link', 'رابط'], insert: '[نص](https://)' }
  ];

  function isSlashQuery(lineText) {
    return /^\/[^\s/]*$/.test(lineText);
  }

  function queryOf(lineText) {
    return isSlashQuery(lineText) ? lineText.slice(1).toLowerCase() : null;
  }

  function matchItems(query) {
    if (query === null || query === undefined) return [];
    var q = String(query).toLowerCase();
    if (q === '') return ITEMS.slice();
    var starts = [], contains = [];
    for (var i = 0; i < ITEMS.length; i++) {
      var it = ITEMS[i], hit = false;
      if (it.id.indexOf(q) === 0) hit = true;
      if (!hit) {
        for (var a = 0; a < it.aliases.length; a++) {
          if (it.aliases[a].toLowerCase().indexOf(q) === 0) { hit = true; break; }
        }
      }
      if (hit) { starts.push(it); continue; }
      if (it.label.indexOf(q) >= 0) contains.push(it);
    }
    return starts.concat(contains);
  }

  if (typeof module !== 'undefined' && module.exports) {
    module.exports = { ITEMS: ITEMS, isSlashQuery: isSlashQuery, queryOf: queryOf, matchItems: matchItems };
    return;
  }

  var panel = null, active = 0, currentQuery = null, currentLine = null;

  function ensurePanel() {
    if (panel) return panel;
    panel = document.createElement('div');
    panel.id = 'nf-slash-panel';
    panel.setAttribute('dir', 'rtl');
    panel.style.cssText = [
      'position:fixed', 'z-index:9999', 'min-width:180px', 'max-height:45vh', 'overflow:auto',
      'background:#2A2A2A', 'border:1px solid #3A3A3A', 'border-radius:14px',
      'box-shadow:0 8px 24px rgba(0,0,0,0.45)', 'padding:6px', 'display:none',
      'font-family:system-ui,-apple-system,"Segoe UI",sans-serif'
    ].join(';');
    document.body.appendChild(panel);
    return panel;
  }

  function hidePanel() {
    if (panel) panel.style.display = 'none';
    currentQuery = null;
    currentLine = null;
    active = 0;
  }

  function place(p) {
    var sel = window.getSelection();
    var rect = null;
    if (sel && sel.rangeCount) rect = sel.getRangeAt(0).getBoundingClientRect();
    var top = rect ? rect.bottom + 6 : 80;
    var left = rect ? rect.left : 20;
    if (top + 220 > window.innerHeight) top = Math.max(10, window.innerHeight - 240);
    p.style.top = top + 'px';
    p.style.left = Math.max(8, Math.min(left, window.innerWidth - 200)) + 'px';
  }

  function render(items) {
    var p = ensurePanel();
    p.innerHTML = '';
    for (var i = 0; i < items.length; i++) {
      (function (idx) {
        var row = document.createElement('div');
        row.textContent = items[idx].label;
        row.style.cssText = 'padding:9px 12px;border-radius:10px;font-size:15px;' +
          (idx === active ? 'background:#3A3350;color:#CABEFF;' : 'color:#E6E1E5;');
        row.addEventListener('mousedown', function (e) { e.preventDefault(); apply(items[idx]); });
        p.appendChild(row);
      })(i);
    }
    p.style.display = items.length ? 'block' : 'none';
    place(p);
  }

  function currentLineEl() {
    var sel = window.getSelection();
    if (!sel || !sel.rangeCount) return null;
    var node = sel.getRangeAt(0).startContainer;
    var el = node.nodeType === 3 ? node.parentElement : node;
    while (el && String(el.className || '').indexOf('cm-line') < 0) el = el.parentElement;
    return el;
  }

  function refresh() {
    var line = currentLineEl();
    if (!line) { hidePanel(); return; }
    var text = line.textContent || '';
    if (!isSlashQuery(text)) { hidePanel(); return; }
    var q = queryOf(text);
    var items = matchItems(q);
    if (!items.length) { hidePanel(); return; }
    if (q !== currentQuery) active = 0;
    currentQuery = q;
    currentLine = line;
    render(items);
  }

  function apply(item) {
    var line = currentLine;
    if (!line) { hidePanel(); return; }
    var sel = window.getSelection();
    var range = document.createRange();
    range.setStart(line, 0);
    range.setEnd(line, line.childNodes.length);
    sel.removeAllRanges();
    sel.addRange(range);
    document.execCommand('insertText', false, item.insert);
    hidePanel();
  }


  /** بيلفّ التحديد (أو السطر الحالي) بوسم، وبيرجع false لو مفيش نص. */
  function nfWrap(prefix, suffix) {
    var sel = window.getSelection();
    if (!sel || !sel.rangeCount) return false;
    var text = sel.toString();
    if (!text) {
      var line = currentLineEl();
      if (!line) return false;
      text = line.textContent || '';
      if (!text) return false;
      var r = document.createRange();
      r.selectNodeContents(line);
      sel.removeAllRanges();
      sel.addRange(r);
    }
    document.execCommand('insertText', false, prefix + text + suffix);
    return true;
  }

  /** حجم الخط: <span style="font-size:Npx">…</span> (المعاينة بتحوّله لـ class). */
  window.nfSetFontSize = function (px) {
    var n = parseInt(px, 10);
    if (!(n >= 10 && n <= 48)) return false;
    return nfWrap('<span style="font-size:' + n + 'px">', '</span>');
  };

  /** المحاذاة: كل سطر في التحديد بيتلف في <div style="text-align:X">…</div>. */
  window.nfSetAlign = function (dir) {
    if (['left', 'center', 'right', 'justify'].indexOf(dir) < 0) return false;
    var sel = window.getSelection();
    if (!sel || !sel.rangeCount) return false;
    var text = sel.toString();
    if (!text) {
      var line = currentLineEl();
      if (!line) return false;
      text = line.textContent || '';
      if (!text) return false;
      var r = document.createRange();
      r.selectNodeContents(line);
      sel.removeAllRanges();
      sel.addRange(r);
    }
    var wrapped = text.split('\n').map(function (l) {
      return '<div style="text-align:' + dir + '">' + l + '</div>';
    }).join('\n');
    document.execCommand('insertText', false, wrapped);
    return true;
  };

  document.addEventListener('keydown', function (e) {
    if (!panel || panel.style.display === 'none') return;
    var items = matchItems(currentQuery);
    if (!items.length) return;
    if (e.key === 'ArrowDown') { e.preventDefault(); active = (active + 1) % items.length; render(items); }
    else if (e.key === 'ArrowUp') { e.preventDefault(); active = (active - 1 + items.length) % items.length; render(items); }
    else if (e.key === 'Enter') { e.preventDefault(); apply(items[active]); }
    else if (e.key === 'Escape') { e.preventDefault(); hidePanel(); }
  }, true);

  document.addEventListener('input', function (e) {
    var t = e.target;
    if (t && t.closest && t.closest('.cm-content')) refresh();
  }, true);

  document.addEventListener('selectionchange', function () {
    if (panel && panel.style.display !== 'none') refresh();
  });
})();


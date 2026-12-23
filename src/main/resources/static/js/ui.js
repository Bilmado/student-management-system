// Shared helpers used by every page: calling the API, tables, forms, pop-ups and messages.

const $ = (id) => document.getElementById(id);
const esc = (s) => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const css = (name) => getComputedStyle(document.documentElement).getPropertyValue(name).trim();
const money = (v) => Number(v).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 });
const amount = (v) => ({ amount: money(v) }); // a right-aligned table cell
const nice = (s) => { const t = String(s ?? '').replace(/_/g, ' ').toLowerCase(); return t.charAt(0).toUpperCase() + t.slice(1); };
const day = (s) => `<span class="nowrap">${esc(s)}</span>`; // a date that never wraps
const dateTime = (s) => String(s ?? '').replace('T', ' ').slice(0, 16);
const today = () => { const d = new Date(); return new Date(d - d.getTimezoneOffset() * 60000).toISOString().slice(0, 10); };

// ---------- calling the REST API

async function api(path, opts = {}) {
  const token = sessionStorage.getItem('token');
  const headers = token ? { Authorization: 'Bearer ' + token } : {};
  // For file uploads (FormData) the browser sets the content type itself.
  if (!(opts.body instanceof FormData)) headers['Content-Type'] = 'application/json';
  let res;
  try {
    res = await fetch(path, { ...opts, headers });
  } catch (e) {
    throw new Error('Cannot reach the server. Check that the application is running.');
  }
  if (res.status === 401 && path !== '/api/auth/login') { logout(); throw new Error('Session expired'); }
  if (!res.ok) {
    const body = await res.json().catch(() => ({}));
    const err = new Error(body.message || ('HTTP ' + res.status));
    err.fields = body.fieldErrors || {};
    throw err;
  }
  return res;
}
const getJson = async (path) => (await api(path)).json();
const send = (method, path, data) => api(path, { method, body: data === undefined ? undefined : JSON.stringify(data) });

// The id at the end keeps the order fixed when names or dates are equal, so no row is skipped between pages.
const SORT = { '/api/students': 'lastName,firstName,id', '/api/teachers': 'lastName,firstName,id', '/api/courses': 'code,id',
  '/api/classes': 'name,id', '/api/fees': 'dueDate,id' };

/** Reads every page of a paged list, for drop-down menus. */
async function getAll(path) {
  const rows = [], sort = SORT[path.split('?')[0]];
  for (let page = 0; ; page++) {
    const p = await getJson(`${path}${path.includes('?') ? '&' : '?'}size=100&page=${page}&sort=${sort}`);
    rows.push(...p.content);
    if (p.last) return rows;
  }
}

async function download(path, fallbackName) {
  try {
    const blob = await (await api(path)).blob();
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = fallbackName;
    a.click();
    setTimeout(() => URL.revokeObjectURL(a.href), 1000);
  } catch (e) { toast(e.message, true); }
}

function logout() { unsaved = false; sessionStorage.clear(); location.reload(); }

// ---------- messages and tables

let toastTimer;
function toast(message, isError = false) {
  const t = $('toast');
  t.textContent = message;
  t.className = isError ? 'toast bad' : 'toast';
  if (t.showPopover) { if (t.matches(':popover-open')) t.hidePopover(); t.showPopover(); } // stays above open pop-ups
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { if (t.hidePopover && t.matches(':popover-open')) t.hidePopover(); }, isError ? 8000 : 4000);
}

/** Text cells must already be escaped with esc(). Numbers and amount() cells are right-aligned. */
function table(headers, rows, empty = 'Nothing to show.') {
  if (!rows.length) return `<p class="sub">${esc(empty)}</p>`;
  const isNum = (c) => typeof c === 'number' || c?.amount !== undefined;
  const num = (i) => isNum(rows[0][i]) ? ' class="num"' : '';
  return '<div class="scroll"><table><thead><tr>' + headers.map((h, i) => `<th${num(i)}>${esc(h)}</th>`).join('') + '</tr></thead><tbody>' +
    rows.map(r => '<tr>' + r.map(c => isNum(c) ? `<td class="num">${c.amount ?? c}</td>` : `<td>${c ?? ''}</td>`).join('') + '</tr>').join('') +
    '</tbody></table></div>';
}

/** Runs the function and shows the error in place if it fails. */
async function fill(box, fn) {
  try { await fn(); } catch (e) { box.innerHTML = `<p class="error" role="alert">${esc(e.message)}</p>`; }
}

// ---------- unsaved changes

let unsaved = false; // set by the grades and attendance pages
/** Runs go() straight away, or asks first when there are changes that would be lost. */
function leavePage(go) {
  if (!unsaved) return go();
  confirmDialog({ title: 'Leave without saving?', text: 'You have changes that are not saved yet.', button: 'Leave without saving',
    run: async () => { unsaved = false; go(); } });
}
window.addEventListener('beforeunload', (e) => { if (unsaved) e.preventDefault(); });

// ---------- pop-ups

/** Opens a pop-up window and returns it. It is removed from the page when it closes. */
function openDialog(title, html, wide = false) {
  const d = document.createElement('dialog');
  if (wide) d.className = 'wide';
  d.innerHTML = `<div class="dialog-head"><h2>${esc(title)}</h2><button type="button" class="plain" data-close aria-label="Close">&times;</button></div>${html}`;
  d.addEventListener('close', () => d.remove());
  d.addEventListener('click', (e) => { if (e.target.closest('[data-close]')) d.close(); });
  document.body.append(d);
  d.showModal();
  return d;
}

/** Asks "are you sure?" before something that cannot be undone. */
function confirmDialog({ title, text, button, run }) {
  const d = openDialog(title, `<p>${esc(text)}</p><p class="error" role="alert"></p>
    <div class="buttons end"><button type="button" class="plain" data-close>Cancel</button>
    <button type="button" class="danger" data-ok>${esc(button)}</button></div>`);
  const ok = d.querySelector('[data-ok]');
  ok.onclick = async () => {
    ok.disabled = true;
    try { await run(); d.close(); }
    catch (e) { d.querySelector('.error').textContent = e.message; ok.disabled = false; }
  };
}

/**
 * Opens a form in a pop-up. Each field is
 * { name, label, type, value, required, options: [[value, text], ...], hint, ...other input attributes }.
 * onSave receives the values ('' becomes null). Errors from the server are shown next to their field.
 */
function formDialog({ title, note, fields, button = 'Save', onSave }) {
  const known = ['name', 'label', 'type', 'value', 'required', 'options', 'hint'];
  const control = (f) => {
    const extra = Object.entries(f).filter(([k]) => !known.includes(k)).map(([k, v]) => ` ${k}="${esc(v)}"`).join('');
    const common = `name="${f.name}"${f.required ? ' required' : ''}${extra}`;
    if (f.options) {
      return `<select ${common}>` + f.options.map(([v, text]) =>
        `<option value="${esc(v)}"${String(v ?? '') === String(f.value ?? '') ? ' selected' : ''}>${esc(text)}</option>`).join('') + '</select>';
    }
    if (f.type === 'textarea') return `<textarea rows="3" ${common}>${esc(f.value)}</textarea>`;
    return `<input type="${f.type || 'text'}" value="${esc(f.value)}" ${common}>`;
  };
  const d = openDialog(title, `${note ? `<p class="sub">${esc(note)}</p>` : ''}<form novalidate><div class="fields">` +
    fields.map(f => `<label class="${f.type === 'textarea' ? 'full' : ''}">${esc(f.label)}${f.required ? ' <span class="req">*</span>' : ''}
      ${control(f)}${f.hint ? `<small>${esc(f.hint)}</small>` : ''}<small class="error" data-error="${f.name}"></small></label>`).join('') +
    `</div><p class="error" role="alert" data-error-all></p>
     <div class="buttons end"><button type="button" class="plain" data-close>Cancel</button><button type="submit">${esc(button)}</button></div></form>`);
  const form = d.querySelector('form');
  form.onsubmit = async (e) => {
    e.preventDefault();
    form.querySelectorAll('.error').forEach(x => { x.textContent = ''; });
    // The browser's own checks (required, number, e-mail ...) first, then the server's.
    const bad = [...form.elements].filter(x => x.name && !x.checkValidity());
    if (bad.length) {
      bad.forEach(x => { form.querySelector(`[data-error="${x.name}"]`).textContent = x.validationMessage; });
      bad[0].focus();
      return;
    }
    const values = {};
    fields.forEach(f => {
      const v = form.elements[f.name].value;
      values[f.name] = (f.type === 'password' ? v : v.trim()) === '' ? null : f.type === 'number' ? Number(v) : f.type === 'password' ? v : v.trim();
    });
    const submit = form.querySelector('[type=submit]');
    submit.disabled = true;
    try { await onSave(values); d.close(); }
    catch (err) {
      submit.disabled = false;
      const names = Object.keys(err.fields || {}).filter(n => form.querySelector(`[data-error="${n}"]`));
      names.forEach(n => { form.querySelector(`[data-error="${n}"]`).textContent = err.fields[n]; });
      if (names.length) form.elements[names[0]].focus();
      form.querySelector('[data-error-all]').textContent = err.message;
    }
  };
  return d;
}

// ---------- list page: search box, filters, table, paging and buttons per row

/**
 * Fills "view" with a list. Returns a function that reloads it.
 * load(params) must return { content, page, totalPages, totalElements }.
 */
function listPage(view, { title, note, add, search, filters = [], load, columns, actions = [], empty }) {
  view.innerHTML = `<div class="card"><div class="list-head"><h2>${esc(title)}</h2>
      ${add ? `<button type="button" data-add>${esc(add.label)}</button>` : ''}</div>
    ${note ? `<p class="sub">${esc(note)}</p>` : ''}
    <div class="toolbar">${search ? `<input type="search" data-q placeholder="${esc(search)}" aria-label="${esc(search)}">` : ''}
      ${filters.map(f => `<select data-filter="${f.name}" aria-label="${esc(f.label)}"><option value="">${esc(f.label)}</option>${
        f.options.map(([v, t]) => `<option value="${esc(v)}">${esc(t)}</option>`).join('')}</select>`).join('')}</div>
    <div data-rows><p class="sub">Loading...</p></div><div class="pager" data-pager></div></div>`;
  const box = view.querySelector('[data-rows]'), pager = view.querySelector('[data-pager]');
  let page = 0, rows = [], request = 0;

  async function reload() {
    const mine = ++request; // ignore an old answer that arrives after a newer one
    const params = new URLSearchParams({ page, size: 10 });
    const q = view.querySelector('[data-q]');
    if (q && q.value.trim()) params.set('q', q.value.trim());
    view.querySelectorAll('[data-filter]').forEach(s => { if (s.value) params.set(s.dataset.filter, s.value); });
    try {
      const res = await load(params);
      if (mine !== request) return;
      if (!res.content.length && page > 0) { page = Math.max(0, res.totalPages - 1); return reload(); }
      rows = res.content;
      box.innerHTML = table([...columns.map(c => c[0]), ...(actions.length ? [''] : [])], rows.map((r, i) => [
        ...columns.map(c => c[1](r)),
        ...(actions.length ? ['<div class="row-actions">' + actions.map((a, n) => a.show && !a.show(r) ? '' :
          `<button type="button" class="small ${a.style || 'plain'}" data-row="${i}" data-action="${n}">${esc(typeof a.label === 'function' ? a.label(r) : a.label)}</button>`).join('') + '</div>'] : [])
      ]), empty);
      pager.innerHTML = res.totalPages > 1 ? `<button type="button" class="small plain" data-page="-1" ${page === 0 ? 'disabled' : ''}>Previous</button>
        <span>Page ${page + 1} of ${res.totalPages} (${res.totalElements} in total)</span>
        <button type="button" class="small plain" data-page="1" ${page + 1 >= res.totalPages ? 'disabled' : ''}>Next</button>` : '';
    } catch (e) {
      if (mine === request) { box.innerHTML = `<p class="error" role="alert">${esc(e.message)}</p>`; pager.innerHTML = ''; }
    }
  }

  let typing;
  view.oninput = (e) => {
    if (!e.target.matches('[data-q]')) return;
    clearTimeout(typing);
    typing = setTimeout(() => { page = 0; reload(); }, 250);
  };
  view.onchange = (e) => { if (e.target.matches('[data-filter]')) { page = 0; reload(); } };
  view.onclick = async (e) => {
    const b = e.target.closest('button');
    if (!b) return;
    try {
      if ('add' in b.dataset) await add.run();
      else if (b.dataset.page) { page += Number(b.dataset.page); await reload(); }
      else if (b.dataset.action) await actions[b.dataset.action].run(rows[b.dataset.row]);
    } catch (err) { toast(err.message, true); }
  };
  reload();
  return reload;
}

(() => {
  const $ = (sel) => document.querySelector(sel);

  const createForm = $('#create-form');
  const createStatus = $('#create-status');
  const searchForm = $('#search-form');
  const searchStatus = $('#search-status');
  const resultsEl = $('#results');
  const bulkForm = document.querySelector('#bulk-form');
  const bulkStatus = document.querySelector('#bulk-status');

  function setStatus(el, text, ok = true) {
    el.textContent = text;
    el.classList.remove('ok', 'err');
    el.classList.add(ok ? 'ok' : 'err');
  }

  createForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    setStatus(createStatus, 'Сохранение...', true);
    const title = $('#title').value.trim();
    const content = $('#content').value.trim();
    if (!title || !content) {
      setStatus(createStatus, 'Заполните все поля', false);
      return;
    }
    try {
      const res = await fetch('/api/items', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ title, content })
      });
      if (!res.ok) {
        const text = await res.text();
        throw new Error(text || `HTTP ${res.status}`);
      }
      const data = await res.json();
      setStatus(createStatus, `Создан документ id=${data.id}`, true);
      createForm.reset();
    } catch (err) {
      setStatus(createStatus, `Ошибка: ${err.message}`, false);
    }
  });

  searchForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    resultsEl.innerHTML = '';
    setStatus(searchStatus, 'Поиск...', true);
    const q = $('#query').value.trim();
    if (!q) {
      setStatus(searchStatus, 'Введите запрос', false);
      return;
    }
    try {
      const res = await fetch(`/api/items/search?q=${encodeURIComponent(q)}`);
      if (!res.ok) {
        const text = await res.text();
        throw new Error(text || `HTTP ${res.status}`);
      }
      const items = await res.json();
      renderResults(items);
      setStatus(searchStatus, `Найдено: ${items.length}`, true);
    } catch (err) {
      setStatus(searchStatus, `Ошибка: ${err.message}`, false);
    }
  });

  function renderResults(items) {
    if (!items || !items.length) {
      resultsEl.innerHTML = '<div class="muted">Нет результатов</div>';
      return;
    }
    const list = document.createElement('div');
    list.className = 'list';
    for (const it of items) {
      const row = document.createElement('div');
      row.className = 'row';
      row.innerHTML = `
        <div class="row-main">
          <div class="row-title">${escapeHtml(it.title || '')}</div>
          <div class="row-content">${escapeHtml((it.content || '').slice(0, 200))}</div>
        </div>
        <div class="row-meta">
          <code>${escapeHtml(it.id || '')}</code>
          <button class="btn btn-small" data-id="${escapeAttr(it.id)}">Открыть</button>
        </div>
      `;
      list.appendChild(row);
    }
    resultsEl.replaceChildren(list);
    list.addEventListener('click', async (e) => {
      const btn = e.target.closest('button[data-id]');
      if (!btn) return;
      const id = btn.getAttribute('data-id');
      btn.disabled = true;
      btn.textContent = 'Загрузка...';
      try {
        const res = await fetch(`/api/items/${encodeURIComponent(id)}`);
        const data = await res.json();
        alert(`Документ ${data.id}\n\nЗаголовок: ${data.title}\n\nСодержимое:\n${data.content}`);
      } catch (err) {
        alert(`Ошибка: ${err.message}`);
      } finally {
        btn.disabled = false;
        btn.textContent = 'Открыть';
      }
    });
  }

  function escapeHtml(s) {
    return String(s).replace(/[&<>"']/g, (ch) => ({
      '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#039;'
    }[ch]));
  }
  function escapeAttr(s) {
    return String(s).replace(/"/g, '&quot;');
  }

  if (bulkForm) {
    bulkForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      const countStr = document.querySelector('#bulk-count').value.trim();
      const count = Number.parseInt(countStr, 10);
      if (!Number.isFinite(count) || count <= 0) {
        setStatus(bulkStatus, 'Введите положительное число', false);
        return;
      }
      setStatus(bulkStatus, 'Загрузка...', true);
      try {
        const res = await fetch(`/api/items/bulk?count=${encodeURIComponent(count)}`, { method: 'POST' });
        if (!res.ok) {
          const text = await res.text();
          throw new Error(text || `HTTP ${res.status}`);
        }
        const data = await res.json();
        setStatus(bulkStatus, `Добавлено: ${data.indexed} / ${data.requested}`, true);
      } catch (err) {
        setStatus(bulkStatus, `Ошибка: ${err.message}`, false);
      }
    });
  }
})(); 



(function () {
  const API_BASE =
    window.CADENCE_API_BASE ||
    localStorage.getItem('cadence_api_base') ||
    'https://cadence-j28c.onrender.com/api';

  const MONTH_NAMES = [
    'January', 'February', 'March', 'April', 'May', 'June',
    'July', 'August', 'September', 'October', 'November', 'December'
  ];
  const MONTH_SHORT = [
    'Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun',
    'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'
  ];

  // --- Date utilities (local calendar dates, no UTC drift) ---
  function toIsoDate(date) {
    const y = date.getFullYear();
    const m = String(date.getMonth() + 1).padStart(2, '0');
    const d = String(date.getDate()).padStart(2, '0');
    return `${y}-${m}-${d}`;
  }

  function parseIsoDate(iso) {
    const [y, m, d] = iso.split('-').map(Number);
    return new Date(y, m - 1, d);
  }

  function addDays(date, days) {
    const copy = new Date(date.getFullYear(), date.getMonth(), date.getDate());
    copy.setDate(copy.getDate() + days);
    return copy;
  }

  function getMondayOfWeek(date) {
    const copy = new Date(date.getFullYear(), date.getMonth(), date.getDate());
    const day = copy.getDay(); // 0=Sun, 1=Mon, ...
    const diff = day === 0 ? -6 : 1 - day;
    copy.setDate(copy.getDate() + diff);
    return copy;
  }

  function getIsoWeekNumber(date) {
    const d = new Date(Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()));
    const dayNum = d.getUTCDay() || 7;
    d.setUTCDate(d.getUTCDate() + 4 - dayNum);
    const yearStart = new Date(Date.UTC(d.getUTCFullYear(), 0, 1));
    return Math.ceil((((d - yearStart) / 86400000) + 1) / 7);
  }

  function formatWeekPill(monday) {
    const sunday = addDays(monday, 6);
    const w = getIsoWeekNumber(monday);
    const startStr = `${MONTH_SHORT[monday.getMonth()]} ${monday.getDate()}`;
    const endStr = monday.getMonth() === sunday.getMonth()
      ? `${sunday.getDate()}`
      : `${MONTH_SHORT[sunday.getMonth()]} ${sunday.getDate()}`;
    return `W${w} · ${startStr}–${endStr}`;
  }

  function formatWeekKicker(monday) {
    const sunday = addDays(monday, 6);
    const w = getIsoWeekNumber(monday);
    return `WEEK ${w} · ${MONTH_SHORT[monday.getMonth()].toUpperCase()} ${monday.getDate()} – ${MONTH_SHORT[sunday.getMonth()].toUpperCase()} ${sunday.getDate()}, ${sunday.getFullYear()}`;
  }

  // --- App State ---
  const today = new Date();
  const state = {
    view: 'workspace',
    selectedWeekStart: getMondayOfWeek(today),
    selectedYear: today.getFullYear(),
    selectedMonth: today.getMonth() + 1,
    heatmapYear: today.getFullYear(),
    goals: [],
    statusFilter: 'all',
    searchQuery: '',
    editingGoalId: null
  };

  // --- DOM Elements ---
  const els = {
    sidebar: document.getElementById('sidebar'),
    mobileMenuBtn: document.getElementById('mobile-menu-btn'),
    topBreadcrumb: document.getElementById('top-breadcrumb'),
    weekSwitcher: document.getElementById('week-switcher'),
    monthSwitcher: document.getElementById('month-switcher'),
    prevWeekBtn: document.getElementById('prev-week-btn'),
    nextWeekBtn: document.getElementById('next-week-btn'),
    currentWeekPill: document.getElementById('current-week-pill'),
    prevMonthBtn: document.getElementById('prev-month-btn'),
    nextMonthBtn: document.getElementById('next-month-btn'),
    currentMonthPill: document.getElementById('current-month-pill'),
    openNewGoalBtn: document.getElementById('open-new-goal-btn'),
    cancelNewGoalBtn: document.getElementById('cancel-new-goal-btn'),
    newGoalPanel: document.getElementById('new-goal-panel'),
    newGoalForm: document.getElementById('new-goal-form'),
    newGoalTitle: document.getElementById('new-goal-title'),
    newGoalDescription: document.getElementById('new-goal-description'),
    workspaceView: document.getElementById('workspace-view'),
    dashboardView: document.getElementById('dashboard-view'),
    weekKicker: document.getElementById('week-kicker'),
    weekHeading: document.getElementById('week-heading'),
    overallProgressText: document.getElementById('overall-progress-text'),
    overallProgressBar: document.getElementById('overall-progress-bar'),
    goalsList: document.getElementById('goals-list'),
    goalSearchInput: document.getElementById('goal-search-input'),
    recentWeeksList: document.getElementById('recent-weeks-list'),
    apiStatusDot: document.getElementById('api-status-dot'),
    apiStatusText: document.getElementById('api-status-text'),
    errorBanner: document.getElementById('error-banner'),
    errorBannerText: document.getElementById('error-banner-text'),
    retryBtn: document.getElementById('retry-btn'),
    dashboardKicker: document.getElementById('dashboard-kicker'),
    metricRate: document.getElementById('metric-rate'),
    metricRatio: document.getElementById('metric-ratio'),
    metricAchieved: document.getElementById('metric-achieved'),
    metricActiveDays: document.getElementById('metric-active-days'),
    metricBestCount: document.getElementById('metric-best-count'),
    metricBestDate: document.getElementById('metric-best-date'),
    heatmapYearSelect: document.getElementById('heatmap-year-select'),
    heatmapTotalBadge: document.getElementById('heatmap-total-badge'),
    heatmapGrid: document.getElementById('heatmap-grid'),
    heatmapHoverInfo: document.getElementById('heatmap-hover-info'),
    weeklyBreakdownList: document.getElementById('weekly-breakdown-list')
  };

  // --- API Client ---
  function setConnectionStatus(online, message) {
    if (online) {
      els.apiStatusDot.className = 'inline-block w-2 h-2 rounded-full bg-success shrink-0';
      els.apiStatusText.textContent = 'PostgreSQL synced';
      els.errorBanner.hidden = true;
    } else {
      els.apiStatusDot.className = 'inline-block w-2 h-2 rounded-full bg-light-error shrink-0';
      els.apiStatusText.textContent = 'Backend offline';
      els.errorBannerText.textContent = message || 'Could not connect to the backend at https://cadence-j28c.onrender.com/api.';
      els.errorBanner.hidden = false;
    }
  }

  async function apiFetch(path, options = {}) {
    const res = await fetch(`${API_BASE}${path}`, {
      headers: {
        'Content-Type': 'application/json',
        ...(options.headers || {})
      },
      ...options
    });

    if (!res.ok) {
      let msg = `Request failed (${res.status})`;
      try {
        const err = await res.json();
        if (err && err.detail) msg = err.detail;
      } catch (_) {}
      throw new Error(msg);
    }

    setConnectionStatus(true);
    if (res.status === 204) return null;
    return res.json();
  }

  // --- Workspace Rendering & Actions ---
  async function loadGoalsForWeek() {
    const iso = toIsoDate(state.selectedWeekStart);
    els.currentWeekPill.textContent = formatWeekPill(state.selectedWeekStart);
    els.weekKicker.textContent = formatWeekKicker(state.selectedWeekStart);

    const currentMondayIso = toIsoDate(getMondayOfWeek(new Date()));
    els.weekHeading.textContent = iso === currentMondayIso
      ? 'This Week’s Goals'
      : `Week ${getIsoWeekNumber(state.selectedWeekStart)} Goals`;

    renderRecentWeeks();

    try {
      state.goals = await apiFetch(`/goals?weekStart=${iso}`);
      renderGoals();
    } catch (err) {
      setConnectionStatus(false, `Unable to load goals: ${err.message}`);
    }
  }

  function renderRecentWeeks() {
    const baseMonday = getMondayOfWeek(new Date());
    const selectedIso = toIsoDate(state.selectedWeekStart);
    els.recentWeeksList.innerHTML = '';

    for (let i = 0; i < 4; i++) {
      const m = addDays(baseMonday, -7 * i);
      const iso = toIsoDate(m);
      const isSelected = iso === selectedIso;

      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = isSelected
        ? 'flex items-center justify-between px-2.5 py-1.5 rounded text-body-sm text-light-on-surface bg-light-surface-container-lowest border border-light-outline-variant text-left'
        : 'flex items-center justify-between px-2.5 py-1.5 rounded text-body-sm text-light-on-surface-variant hover:bg-light-surface-container transition-colors duration-state-change text-left';

      const label = document.createElement('span');
      label.className = 'font-mono text-label-sm tabular-nums';
      label.textContent = formatWeekPill(m);
      btn.appendChild(label);

      if (i === 0) {
        const dot = document.createElement('span');
        dot.className = 'inline-block w-2 h-2 rounded-full bg-light-primary';
        dot.title = 'Current week';
        btn.appendChild(dot);
      }

      btn.addEventListener('click', () => {
        state.selectedWeekStart = m;
        switchView('workspace');
        loadGoalsForWeek();
      });

      els.recentWeeksList.appendChild(btn);
    }
  }

  function renderGoals() {
    const total = state.goals.length;
    const done = state.goals.filter((g) => g.completed).length;
    const pct = total > 0 ? Math.round((done / total) * 100) : 0;

    els.overallProgressText.textContent = `${done}/${total} done (${pct}%)`;
    els.overallProgressBar.style.width = `${pct}%`;

    const filtered = state.goals.filter((g) => {
      if (state.statusFilter === 'completed' && !g.completed) return false;
      if (state.statusFilter === 'pending' && g.completed) return false;
      if (state.searchQuery) {
        const hay = `${g.title} ${g.description || ''}`.toLowerCase();
        if (!hay.includes(state.searchQuery)) return false;
      }
      return true;
    });

    els.goalsList.innerHTML = '';

    if (filtered.length === 0) {
      const empty = document.createElement('div');
      empty.className = 'p-8 rounded bg-light-surface-container-lowest border border-light-outline-variant text-center flex flex-col items-center gap-2';
      empty.innerHTML = `
        <span class="material-symbols-outlined text-headline-md text-light-on-surface-variant">edit_note</span>
        <p class="font-title text-title-sm text-light-on-surface">${total === 0 ? 'No goals noted for this week yet' : 'No matching goals'}</p>
        <p class="font-body text-body-sm text-light-on-surface-variant">${total === 0 ? 'Click “Add weekly goal” to note down your first intention for this week.' : 'Try clearing your filter or search query.'}</p>
      `;
      els.goalsList.appendChild(empty);
      return;
    }

    filtered.forEach((goal) => {
      const card = document.createElement('article');
      card.className = 'p-4 rounded bg-light-surface-container-lowest border border-light-outline-variant flex items-start justify-between gap-4 transition-colors duration-state-change hover:bg-light-surface-container-low/40';

      if (state.editingGoalId === goal.id) {
        card.appendChild(createEditForm(goal));
      } else {
        card.appendChild(createGoalRow(goal));
      }

      els.goalsList.appendChild(card);
    });
  }

  function createGoalRow(goal) {
    const wrapper = document.createElement('div');
    wrapper.className = 'flex items-start justify-between gap-4 w-full';

    const left = document.createElement('label');
    left.className = 'flex items-start gap-3 cursor-pointer flex-1 min-w-0';

    const checkbox = document.createElement('input');
    checkbox.type = 'checkbox';
    checkbox.checked = goal.completed;
    checkbox.className = 'mt-1 w-4 h-4 rounded-sm border-light-outline text-success focus:ring-success bg-light-surface-container-lowest cursor-pointer transition-colors duration-state-change';
    checkbox.addEventListener('change', () => toggleGoal(goal.id));

    const textCol = document.createElement('div');
    textCol.className = 'flex flex-col gap-1 min-w-0';

    const title = document.createElement('span');
    title.className = goal.completed
      ? 'font-body text-body-md line-through text-light-on-surface-variant break-words'
      : 'font-body text-body-md text-light-on-surface font-medium break-words';
    title.textContent = goal.title;
    textCol.appendChild(title);

    if (goal.description) {
      const desc = document.createElement('span');
      desc.className = 'font-body text-body-sm text-light-on-surface-variant break-words';
      desc.textContent = goal.description;
      textCol.appendChild(desc);
    }

    left.appendChild(checkbox);
    left.appendChild(textCol);

    const right = document.createElement('div');
    right.className = 'flex items-center gap-2 shrink-0';

    if (goal.completed && goal.completedDate) {
      const badge = document.createElement('span');
      badge.className = 'hidden sm:inline-flex items-center px-2 py-0.5 rounded-full bg-success-container text-on-success-container font-mono text-label-sm tabular-nums';
      badge.textContent = `Done ${goal.completedDate}`;
      right.appendChild(badge);
    }

    const editBtn = document.createElement('button');
    editBtn.type = 'button';
    editBtn.title = 'Edit goal';
    editBtn.ariaLabel = 'Edit goal';
    editBtn.className = 'w-7 h-7 rounded inline-flex items-center justify-center text-light-on-surface-variant hover:text-light-on-surface hover:bg-light-surface-container transition-colors duration-state-change';
    editBtn.innerHTML = '<span class="material-symbols-outlined text-title-sm">edit</span>';
    editBtn.addEventListener('click', () => {
      state.editingGoalId = goal.id;
      renderGoals();
    });

    const delBtn = document.createElement('button');
    delBtn.type = 'button';
    delBtn.title = 'Delete goal';
    delBtn.ariaLabel = 'Delete goal';
    delBtn.className = 'w-7 h-7 rounded inline-flex items-center justify-center text-light-on-surface-variant hover:text-light-error hover:bg-light-error-container transition-colors duration-state-change';
    delBtn.innerHTML = '<span class="material-symbols-outlined text-title-sm">delete</span>';
    delBtn.addEventListener('click', () => deleteGoal(goal.id));

    right.appendChild(editBtn);
    right.appendChild(delBtn);

    wrapper.appendChild(left);
    wrapper.appendChild(right);
    return wrapper;
  }

  function createEditForm(goal) {
    const form = document.createElement('form');
    form.className = 'flex flex-col gap-3 w-full';

    const titleInput = document.createElement('input');
    titleInput.type = 'text';
    titleInput.required = true;
    titleInput.maxLength = 255;
    titleInput.value = goal.title;
    titleInput.className = 'w-full px-3 py-1.5 rounded bg-light-surface border border-light-outline-variant text-body-md text-light-on-surface focus:border-light-primary focus:ring-1 focus:ring-light-primary';

    const descInput = document.createElement('input');
    descInput.type = 'text';
    descInput.maxLength = 1000;
    descInput.placeholder = 'Notes (optional)';
    descInput.value = goal.description || '';
    descInput.className = 'w-full px-3 py-1.5 rounded bg-light-surface border border-light-outline-variant text-body-sm text-light-on-surface focus:border-light-primary focus:ring-1 focus:ring-light-primary';

    const actions = document.createElement('div');
    actions.className = 'flex items-center justify-end gap-2';

    const cancelBtn = document.createElement('button');
    cancelBtn.type = 'button';
    cancelBtn.textContent = 'Cancel';
    cancelBtn.className = 'px-3 py-1.5 rounded font-label text-label-lg text-light-on-surface-variant hover:text-light-on-surface';
    cancelBtn.addEventListener('click', () => {
      state.editingGoalId = null;
      renderGoals();
    });

    const saveBtn = document.createElement('button');
    saveBtn.type = 'submit';
    saveBtn.textContent = 'Save';
    saveBtn.className = 'px-3.5 py-1.5 rounded bg-light-primary text-light-on-primary hover:bg-light-primary-container font-label text-label-lg transition-colors duration-state-change';

    actions.appendChild(cancelBtn);
    actions.appendChild(saveBtn);

    form.appendChild(titleInput);
    form.appendChild(descInput);
    form.appendChild(actions);

    form.addEventListener('submit', async (e) => {
      e.preventDefault();
      const title = titleInput.value.trim();
      if (!title) return;
      try {
        const updated = await apiFetch(`/goals/${goal.id}`, {
          method: 'PATCH',
          body: JSON.stringify({
            title,
            description: descInput.value.trim()
          })
        });
        state.goals = state.goals.map((g) => (g.id === goal.id ? updated : g));
        state.editingGoalId = null;
        renderGoals();
      } catch (err) {
        setConnectionStatus(false, err.message);
      }
    });

    return form;
  }

  async function toggleGoal(id) {
    try {
      const updated = await apiFetch(`/goals/${id}/toggle`, { method: 'PATCH' });
      state.goals = state.goals.map((g) => (g.id === id ? updated : g));
      renderGoals();
    } catch (err) {
      setConnectionStatus(false, err.message);
      renderGoals();
    }
  }

  async function deleteGoal(id) {
    try {
      await apiFetch(`/goals/${id}`, { method: 'DELETE' });
      state.goals = state.goals.filter((g) => g.id !== id);
      renderGoals();
    } catch (err) {
      setConnectionStatus(false, err.message);
    }
  }

  // --- Dashboard (Heatmap + Monthly Analytics) ---
  function initHeatmapYearSelect() {
    const currentYear = new Date().getFullYear();
    els.heatmapYearSelect.innerHTML = '';
    for (let y = currentYear; y >= currentYear - 2; y--) {
      const opt = document.createElement('option');
      opt.value = String(y);
      opt.textContent = String(y);
      if (y === state.heatmapYear) opt.selected = true;
      els.heatmapYearSelect.appendChild(opt);
    }
  }

  async function loadDashboard() {
    els.currentMonthPill.textContent = `${MONTH_SHORT[state.selectedMonth - 1]} ${state.selectedYear}`;
    els.dashboardKicker.textContent = `${MONTH_NAMES[state.selectedMonth - 1].toUpperCase()} ${state.selectedYear} · ANALYTICS`;

    try {
      const [monthly, heatmap] = await Promise.all([
        apiFetch(`/analytics/monthly?year=${state.selectedYear}&month=${state.selectedMonth}`),
        apiFetch(`/analytics/heatmap?year=${state.heatmapYear}`)
      ]);

      renderMonthlyAnalytics(monthly);
      renderHeatmap(heatmap);
    } catch (err) {
      setConnectionStatus(false, `Unable to load analytics: ${err.message}`);
    }
  }

  function renderMonthlyAnalytics(data) {
    els.metricRate.textContent = `${data.completionRate}%`;
    els.metricRatio.textContent = `${data.completedGoals} / ${data.totalGoals}`;
    els.metricAchieved.textContent = String(data.totalAchievedInMonth);
    els.metricActiveDays.textContent = `${data.activeDays} active ${data.activeDays === 1 ? 'day' : 'days'}`;

    if (data.bestDay) {
      els.metricBestCount.textContent = `${data.bestDay.count} ${data.bestDay.count === 1 ? 'goal' : 'goals'}`;
      els.metricBestDate.textContent = data.bestDay.date;
    } else {
      els.metricBestCount.textContent = '—';
      els.metricBestDate.textContent = 'No data';
    }

    els.weeklyBreakdownList.innerHTML = '';
    if (!data.weeklyBreakdown || data.weeklyBreakdown.length === 0) {
      const empty = document.createElement('p');
      empty.className = 'py-4 font-body text-body-sm text-light-on-surface-variant';
      empty.textContent = 'No goals recorded for weeks starting in this month.';
      els.weeklyBreakdownList.appendChild(empty);
      return;
    }

    data.weeklyBreakdown.forEach((w) => {
      const monday = parseIsoDate(w.weekStartDate);
      const row = document.createElement('div');
      row.className = 'py-3 first:pt-0 last:pb-0 flex flex-col gap-2';

      const top = document.createElement('div');
      top.className = 'flex items-center justify-between gap-2';

      const label = document.createElement('span');
      label.className = 'font-mono text-label-sm text-light-on-surface tabular-nums';
      label.textContent = formatWeekPill(monday);

      const stats = document.createElement('span');
      stats.className = 'font-mono text-label-sm text-light-on-surface-variant tabular-nums';
      stats.textContent = `${w.completionRate}% · ${w.completedGoals}/${w.totalGoals}`;

      top.appendChild(label);
      top.appendChild(stats);

      const track = document.createElement('div');
      track.className = 'w-full h-2 rounded-full bg-light-surface-container overflow-hidden';

      const fill = document.createElement('div');
      fill.className = w.completionRate >= 100
        ? 'h-full bg-success rounded-full'
        : 'h-full bg-light-tertiary rounded-full';
      fill.style.width = `${Math.min(100, w.completionRate)}%`;

      track.appendChild(fill);
      row.appendChild(top);
      row.appendChild(track);
      els.weeklyBreakdownList.appendChild(row);
    });
  }

  function renderHeatmap(data) {
    els.heatmapTotalBadge.textContent = `${data.totalAchieved} total in ${state.heatmapYear}`;
    els.heatmapGrid.innerHTML = '';

    const countsByDate = new Map();
    (data.days || []).forEach((d) => countsByDate.set(d.date, d.count));

    const jan1 = new Date(state.heatmapYear, 0, 1);
    const dec31 = new Date(state.heatmapYear, 11, 31);
    const gridStart = getMondayOfWeek(jan1);

    let cursor = new Date(gridStart);
    while (cursor <= dec31) {
      const weekCol = document.createElement('div');
      weekCol.className = 'flex flex-col gap-1';

      for (let row = 0; row < 7; row++) {
        const cellDate = addDays(cursor, row);
        const cell = document.createElement('div');
        const inYear = cellDate.getFullYear() === state.heatmapYear;

        if (!inYear) {
          cell.className = 'w-3 h-3 rounded-sm opacity-0';
        } else {
          const iso = toIsoDate(cellDate);
          const count = countsByDate.get(iso) || 0;

          cell.className = 'w-3 h-3 rounded-sm border transition-transform duration-state-change hover:scale-125 cursor-default';
          if (count === 0) {
            cell.classList.add('bg-light-surface-container', 'border-light-outline-variant');
          } else if (count === 1) {
            cell.classList.add('bg-success-container', 'border-light-outline-variant');
          } else if (count === 2) {
            cell.style.backgroundColor = '#74B48C';
            cell.style.borderColor = '#2E6B47';
          } else {
            cell.classList.add('bg-success');
            cell.style.borderColor = '#163D26';
          }

          const label = `${iso}: ${count} ${count === 1 ? 'goal' : 'goals'} achieved`;
          cell.title = label;
          cell.addEventListener('mouseenter', () => {
            els.heatmapHoverInfo.textContent = label;
          });
        }

        weekCol.appendChild(cell);
      }

      els.heatmapGrid.appendChild(weekCol);
      cursor = addDays(cursor, 7);
    }
  }

  // --- Navigation & Event Wiring ---
  function switchView(view) {
    state.view = view;
    const isWorkspace = view === 'workspace';

    els.workspaceView.hidden = !isWorkspace;
    els.dashboardView.hidden = isWorkspace;
    els.weekSwitcher.hidden = !isWorkspace;
    els.monthSwitcher.hidden = isWorkspace;
    els.openNewGoalBtn.hidden = !isWorkspace;
    els.topBreadcrumb.textContent = isWorkspace ? 'Weekly Workspace' : 'Progress & Heatmap';

    document.querySelectorAll('.nav-tab-btn').forEach((btn) => {
      const active = btn.dataset.viewTab === view;
      btn.className = active
        ? 'nav-tab-btn flex items-center gap-2.5 px-2.5 py-2 rounded bg-light-surface-container-highest text-light-on-surface font-label text-label-lg border border-light-outline-variant text-left transition-colors duration-state-change'
        : 'nav-tab-btn flex items-center gap-2.5 px-2.5 py-2 rounded text-light-on-surface-variant hover:bg-light-surface-container hover:text-light-on-surface font-label text-label-lg border border-transparent text-left transition-colors duration-state-change';
    });

    if (isWorkspace) {
      loadGoalsForWeek();
    } else {
      loadDashboard();
    }
  }

  document.querySelectorAll('.nav-tab-btn').forEach((btn) => {
    btn.addEventListener('click', () => switchView(btn.dataset.viewTab));
  });

  els.mobileMenuBtn.addEventListener('click', () => {
    els.sidebar.classList.toggle('hidden');
    els.sidebar.classList.toggle('flex');
  });

  els.prevWeekBtn.addEventListener('click', () => {
    state.selectedWeekStart = addDays(state.selectedWeekStart, -7);
    loadGoalsForWeek();
  });

  els.nextWeekBtn.addEventListener('click', () => {
    state.selectedWeekStart = addDays(state.selectedWeekStart, 7);
    loadGoalsForWeek();
  });

  els.currentWeekPill.addEventListener('click', () => {
    state.selectedWeekStart = getMondayOfWeek(new Date());
    loadGoalsForWeek();
  });

  els.prevMonthBtn.addEventListener('click', () => {
    if (state.selectedMonth === 1) {
      state.selectedMonth = 12;
      state.selectedYear -= 1;
    } else {
      state.selectedMonth -= 1;
    }
    loadDashboard();
  });

  els.nextMonthBtn.addEventListener('click', () => {
    if (state.selectedMonth === 12) {
      state.selectedMonth = 1;
      state.selectedYear += 1;
    } else {
      state.selectedMonth += 1;
    }
    loadDashboard();
  });

  els.heatmapYearSelect.addEventListener('change', (e) => {
    state.heatmapYear = Number(e.target.value);
    loadDashboard();
  });

  els.openNewGoalBtn.addEventListener('click', () => {
    els.newGoalPanel.hidden = false;
    els.newGoalTitle.focus();
  });

  els.cancelNewGoalBtn.addEventListener('click', () => {
    els.newGoalPanel.hidden = true;
  });

  els.newGoalForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const title = els.newGoalTitle.value.trim();
    const description = els.newGoalDescription.value.trim();
    if (!title) return;

    try {
      const created = await apiFetch('/goals', {
        method: 'POST',
        body: JSON.stringify({
          title,
          description: description || null,
          weekStartDate: toIsoDate(state.selectedWeekStart)
        })
      });
      state.goals.push(created);
      els.newGoalTitle.value = '';
      els.newGoalDescription.value = '';
      els.newGoalPanel.hidden = true;
      renderGoals();
    } catch (err) {
      setConnectionStatus(false, err.message);
    }
  });

  document.querySelectorAll('.status-filter-btn').forEach((btn) => {
    btn.addEventListener('click', () => {
      state.statusFilter = btn.dataset.statusFilter;
      document.querySelectorAll('.status-filter-btn').forEach((b) => {
        b.className = 'status-filter-btn px-3 py-1.5 rounded bg-light-surface-container-lowest border border-light-outline-variant text-light-on-surface-variant hover:bg-light-surface-container-low font-label text-label-lg transition-colors duration-state-change';
      });
      btn.className = 'status-filter-btn px-3 py-1.5 rounded bg-light-primary text-light-on-primary font-label text-label-lg';
      renderGoals();
    });
  });

  els.goalSearchInput.addEventListener('input', (e) => {
    state.searchQuery = e.target.value.trim().toLowerCase();
    renderGoals();
  });

  els.retryBtn.addEventListener('click', () => {
    if (state.view === 'workspace') {
      loadGoalsForWeek();
    } else {
      loadDashboard();
    }
  });

  // --- Init ---
  initHeatmapYearSelect();
  loadGoalsForWeek();
})();

/* ========== 管理后台 ========== */

const adminState = {
  users: { page: 1, total: 0 },
  readings: { page: 1, total: 0 },
  dreams: { page: 1, total: 0 },
  logs: { page: 1, total: 0 },
  userReadings: { page: 1, total: 0, userId: null },
  ai: { page: 1, total: 0 },
  conversations: { page: 1, total: 0 },
  login: { page: 1, total: 0 },
  dreamCache: {},
  charts: {},
  resetUserId: null,
  currentReadingId: null
};

let _confirmResolver = null;

/* ---------- 通用：toast / 确认弹窗 / 加载态 ---------- */
function showToast(message, type = 'success') {
  const box = document.getElementById('toast-container');
  if (!box) return alert(message);
  const el = document.createElement('div');
  el.className = `toast ${type}`;
  el.textContent = message;
  box.appendChild(el);
  setTimeout(() => {
    el.style.opacity = '0';
    el.style.transition = 'opacity .3s';
    setTimeout(() => el.remove(), 300);
  }, 2200);
}

function confirmDialog(message, title = '确认操作') {
  document.getElementById('confirm-title').textContent = title;
  document.getElementById('confirm-message').textContent = message;
  document.getElementById('confirm-modal').classList.add('show');
  return new Promise((resolve) => { _confirmResolver = resolve; });
}

function resolveConfirm(ok) {
  document.getElementById('confirm-modal').classList.remove('show');
  if (_confirmResolver) {
    _confirmResolver(ok);
    _confirmResolver = null;
  }
}

async function withLoading(btn, fn) {
  if (!btn) return await fn();
  const old = btn.textContent;
  btn.disabled = true;
  btn.textContent = '处理中…';
  try {
    return await fn();
  } finally {
    btn.disabled = false;
    btn.textContent = old;
  }
}

/* ---------- 初始化 ---------- */
async function initAdmin() {
  createStars('stars-admin');

  document.getElementById('admin-tabs').addEventListener('click', (e) => {
    const tab = e.target.closest('.admin-tab');
    if (!tab) return;
    document.querySelectorAll('.admin-tab').forEach(t => t.classList.remove('active'));
    tab.classList.add('active');
    document.querySelectorAll('.admin-panel').forEach(p => p.classList.remove('active'));
    document.getElementById('panel-' + tab.dataset.panel).classList.add('active');

    const panel = tab.dataset.panel;
    if (panel === 'dashboard') loadDashboard();
    if (panel === 'users') loadUsers(1);
    if (panel === 'readings') loadReadings(1);
    if (panel === 'ai') loadAiUsage(1);
    if (panel === 'conversations') loadConversations(1);
    if (panel === 'dreams') loadDreams(1);
    if (panel === 'security') loadLoginAttempts(1);
    if (panel === 'cleanup') resetCleanupUI();
    if (panel === 'logs') loadLogs(1);
  });

  try {
    const res = await apiRequest('/user');
    const data = await res.json();
    if (!data.success || !data.user || data.user.role !== 'admin') {
      document.getElementById('admin-forbidden').style.display = 'block';
      return;
    }
    document.getElementById('admin-main').style.display = 'block';
    loadDashboard();
  } catch (e) {
    document.getElementById('admin-forbidden').style.display = 'block';
  }
}

/* ---------- 数据看板 ---------- */
async function loadDashboard() {
  try {
    const res = await apiRequest('/admin/stats');
    const data = await res.json();
    if (!data.success) throw new Error(data.error || '加载失败');
    const s = data.stats;

    document.getElementById('stat-grid').innerHTML = `
      <div class="stat-card"><div class="stat-value">${s.total_users}</div><div class="stat-label">注册用户</div></div>
      <div class="stat-card"><div class="stat-value">${s.today_active}</div><div class="stat-label">今日活跃</div></div>
      <div class="stat-card"><div class="stat-value">${s.total_readings}</div><div class="stat-label">解读记录</div></div>
      <div class="stat-card"><div class="stat-value">${s.today_ai}</div><div class="stat-label">今日 AI 调用</div></div>
      <div class="stat-card"><div class="stat-value">${s.total_ai}</div><div class="stat-label">累计 AI 调用</div></div>
      <div class="stat-card"><div class="stat-value">${s.week_new_users}</div><div class="stat-label">近 7 日新增用户</div></div>
    `;

    renderTrendChart(s.daily);
    renderUsersChart(s.daily_users);
    renderTypeChart(s.by_type);
    renderAiChart(s.ai_endpoints);
  } catch (e) {
    document.getElementById('stat-grid').innerHTML =
      `<div class="stat-card" style="grid-column:1/-1;">加载失败：${escapeHtml(e.message)}</div>`;
  }
}

function chartOrFallback(id, message) {
  const el = document.getElementById(id);
  if (!window.echarts) {
    el.innerHTML = `<div style="padding:40px 10px;text-align:center;color:var(--text-muted);font-size:12px;">${message}<br>（ECharts 未加载，请检查 js/echarts.min.js）</div>`;
    return null;
  }
  if (adminState.charts[id]) adminState.charts[id].dispose();
  const chart = echarts.init(el, null, { renderer: 'canvas' });
  adminState.charts[id] = chart;
  return chart;
}

function renderTrendChart(daily) {
  const chart = chartOrFallback('chart-trend', '趋势数据');
  if (!chart) return;
  chart.setOption({
    backgroundColor: 'transparent',
    grid: { left: 34, right: 16, top: 20, bottom: 26 },
    xAxis: { type: 'category', data: daily.map(d => d.day.slice(5)), axisLine: { lineStyle: { color: '#475569' } }, axisLabel: { color: '#94a3b8' } },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: 'rgba(124,58,237,0.12)' } }, axisLabel: { color: '#94a3b8' } },
    tooltip: { trigger: 'axis' },
    series: [{ type: 'line', data: daily.map(d => d.count), smooth: true, symbolSize: 6, itemStyle: { color: '#a78bfa' }, areaStyle: { color: 'rgba(124,58,237,0.25)' } }]
  });
}

function renderUsersChart(dailyUsers) {
  const chart = chartOrFallback('chart-users', '新增用户数据');
  if (!chart) return;
  chart.setOption({
    backgroundColor: 'transparent',
    grid: { left: 34, right: 16, top: 20, bottom: 26 },
    xAxis: { type: 'category', data: dailyUsers.map(d => d.day.slice(5)), axisLine: { lineStyle: { color: '#475569' } }, axisLabel: { color: '#94a3b8' } },
    yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: 'rgba(124,58,237,0.12)' } }, axisLabel: { color: '#94a3b8' } },
    tooltip: { trigger: 'axis' },
    series: [{ type: 'bar', data: dailyUsers.map(d => d.count), itemStyle: { color: '#22d3ee', borderRadius: [4, 4, 0, 0] } }]
  });
}

function renderTypeChart(byType) {
  const chart = chartOrFallback('chart-type', '类型分布');
  if (!chart) return;
  chart.setOption({
    backgroundColor: 'transparent',
    tooltip: { trigger: 'item' },
    legend: { bottom: 0, textStyle: { color: '#94a3b8' } },
    series: [{
      type: 'pie', radius: ['42%', '68%'],
      data: byType.map(t => ({ name: t.type, value: t.count })),
      label: { color: '#e2e8f0' },
      itemStyle: { borderColor: '#1a1333', borderWidth: 2 }
    }],
    color: ['#a78bfa', '#f59e0b', '#22d3ee', '#34d399', '#f472b6', '#60a5fa']
  });
}

function renderAiChart(endpoints) {
  const chart = chartOrFallback('chart-ai', 'AI 调用统计');
  if (!chart) return;
  chart.setOption({
    backgroundColor: 'transparent',
    grid: { left: 70, right: 20, top: 16, bottom: 24 },
    xAxis: { type: 'value', splitLine: { lineStyle: { color: 'rgba(124,58,237,0.12)' } }, axisLabel: { color: '#94a3b8' } },
    yAxis: { type: 'category', data: endpoints.map(e => e.endpoint), axisLabel: { color: '#94a3b8' } },
    tooltip: { trigger: 'axis' },
    series: [{ type: 'bar', data: endpoints.map(e => e.count), itemStyle: { color: '#f59e0b', borderRadius: 6 } }]
  });
}

/* ---------- 用户管理 ---------- */
async function loadUsers(page = 1) {
  adminState.users.page = page;
  const keyword = document.getElementById('user-search').value.trim();
  const params = new URLSearchParams({ page, page_size: 10 });
  if (keyword) params.set('keyword', keyword);

  const res = await apiRequest(`/admin/users?${params}`);
  const data = await res.json();
  if (!data.success) return showToast(data.error || '加载失败', 'error');

  adminState.users.total = data.total;
  const table = document.getElementById('user-table');
  table.innerHTML = `
    <thead><tr><th>ID</th><th>用户名</th><th>角色</th><th>状态</th><th>注册时间</th><th>操作</th></tr></thead>
    <tbody>${data.users.map(u => `
      <tr>
        <td>${u.id}</td>
        <td>${escapeHtml(u.username)}</td>
        <td><span class="badge ${u.role}">${u.role === 'admin' ? '管理员' : '用户'}</span></td>
        <td><span class="badge ${u.status}">${u.status === 'active' ? '正常' : '禁用'}</span></td>
        <td>${formatAdminDate(u.created_at)}</td>
        <td>
          <button class="admin-btn ghost" onclick="openUserModal(${u.id})">详情</button>
          <button class="admin-btn ghost" onclick="toggleUserStatus(${u.id}, '${u.status === 'active' ? 'disabled' : 'active'}')">${u.status === 'active' ? '禁用' : '启用'}</button>
          <button class="admin-btn ghost" onclick="toggleUserRole(${u.id}, '${u.role === 'admin' ? 'user' : 'admin'}')">${u.role === 'admin' ? '降为用户' : '设为管理员'}</button>
          <button class="admin-btn ghost" onclick="openPasswordModal(${u.id})">重置密码</button>
        </td>
      </tr>`).join('')}</tbody>`;
  renderPager('user-pager', adminState.users, loadUsers);
}

async function toggleUserStatus(id, status) {
  const ok = await confirmDialog(`确定要${status === 'active' ? '启用' : '禁用'}该用户吗？`, '修改用户状态');
  if (!ok) return;
  const res = await apiRequest(`/admin/users/${id}/status`, {
    method: 'PUT', body: JSON.stringify({ status })
  });
  const data = await res.json();
  if (!data.success) return showToast(data.error || '操作失败', 'error');
  showToast('操作成功');
  loadUsers(adminState.users.page);
}

async function toggleUserRole(id, role) {
  const ok = await confirmDialog(`确定要将其设为${role === 'admin' ? '管理员' : '普通用户'}吗？`, '修改用户角色');
  if (!ok) return;
  const res = await apiRequest(`/admin/users/${id}/role`, {
    method: 'PUT', body: JSON.stringify({ role })
  });
  const data = await res.json();
  if (!data.success) return showToast(data.error || '操作失败', 'error');
  showToast('操作成功');
  loadUsers(adminState.users.page);
}

/* ---------- 用户详情 ---------- */
async function openUserModal(userId) {
  const res = await apiRequest(`/admin/users/${userId}/detail`);
  const data = await res.json();
  if (!data.success) return showToast(data.error || '加载失败', 'error');
  const u = data.user;
  document.getElementById('user-info-grid').innerHTML = `
    <div class="user-info-item"><div class="k">用户 ID</div><div class="v">#${u.id}</div></div>
    <div class="user-info-item"><div class="k">用户名</div><div class="v">${escapeHtml(u.username)}</div></div>
    <div class="user-info-item"><div class="k">角色</div><div class="v">${u.role === 'admin' ? '管理员' : '普通用户'}</div></div>
    <div class="user-info-item"><div class="k">状态</div><div class="v">${u.status === 'active' ? '正常' : '禁用'}</div></div>
    <div class="user-info-item"><div class="k">注册时间</div><div class="v">${formatAdminDate(u.created_at)}</div></div>
    <div class="user-info-item"><div class="k">出生日期</div><div class="v">${u.birth_date ? escapeHtml(u.birth_date) : '—'}</div></div>
    <div class="user-info-item"><div class="k">解读记录数</div><div class="v">${u.reading_count}</div></div>
    <div class="user-info-item"><div class="k">最近解读</div><div class="v">${formatAdminDate(u.last_reading_at)}</div></div>
  `;
  adminState.userReadings = { page: 1, total: 0, userId };
  document.getElementById('user-modal').classList.add('show');
  loadUserReadings(1);
}

function closeUserModal() {
  document.getElementById('user-modal').classList.remove('show');
}

async function loadUserReadings(page) {
  adminState.userReadings.page = page;
  const userId = adminState.userReadings.userId;
  const params = new URLSearchParams({ page, page_size: 10 });
  const res = await apiRequest(`/admin/users/${userId}/readings?${params}`);
  const data = await res.json();
  if (!data.success) return showToast(data.error || '加载失败', 'error');
  adminState.userReadings.total = data.total;
  const table = document.getElementById('user-reading-table');
  if (!data.items.length) {
    table.innerHTML = '<tbody><tr><td style="padding:16px;color:var(--text-muted);">暂无解读记录</td></tr></tbody>';
  } else {
    table.innerHTML = `
      <thead><tr><th>ID</th><th>类型</th><th>内容预览</th><th>时间</th></tr></thead>
      <tbody>${data.items.map(r => `
        <tr>
          <td>${r.id}</td>
          <td>${escapeHtml(r.type)}</td>
          <td class="cell-preview" title="${escapeHtml(r.input_data).slice(0, 200)}">${escapeHtml(r.input_data).slice(0, 60)}</td>
          <td>${formatAdminDate(r.created_at)}</td>
        </tr>`).join('')}</tbody>`;
  }
  renderPager('user-reading-pager', adminState.userReadings, loadUserReadings);
}


/* ---------- 重置密码 ---------- */
function openPasswordModal(userId) {
  adminState.resetUserId = userId;
  document.getElementById('new-password').value = '';
  document.getElementById('confirm-password').value = '';
  const s = document.getElementById('pw-strength');
  s.textContent = '';
  s.className = 'pw-strength';
  document.getElementById('password-modal').classList.add('show');
}

function closePasswordModal() {
  document.getElementById('password-modal').classList.remove('show');
  adminState.resetUserId = null;
}

function checkPasswordStrength(pw) {
  const el = document.getElementById('pw-strength');
  if (!pw) { el.textContent = ''; el.className = 'pw-strength'; return; }
  const hasLetter = /[A-Za-z]/.test(pw);
  const hasDigit = /\d/.test(pw);
  if (pw.length < 8) {
    el.textContent = '❌ 至少需要 8 位';
    el.className = 'pw-strength';
  } else if (!hasLetter || !hasDigit) {
    el.textContent = '❌ 需同时包含字母和数字';
    el.className = 'pw-strength';
  } else {
    el.textContent = '✅ 密码强度符合要求';
    el.className = 'pw-strength ok';
  }
}

async function submitResetPassword() {
  const pw = document.getElementById('new-password').value;
  const confirm = document.getElementById('confirm-password').value;
  if (pw !== confirm) return showToast('两次输入的密码不一致', 'error');
  if (!adminState.resetUserId) return;
  const btn = document.getElementById('reset-pwd-btn');
  await withLoading(btn, async () => {
    const res = await apiRequest(`/admin/users/${adminState.resetUserId}/password`, {
      method: 'PUT', body: JSON.stringify({ password: pw })
    });
    const data = await res.json();
    if (!data.success) return showToast(data.error || '操作失败', 'error');
    showToast('密码已重置');
    closePasswordModal();
    loadUsers(adminState.users.page);
  });
}

/* ---------- 记录管理 ---------- */
async function loadReadings(page = 1) {
  adminState.readings.page = page;
  const type = document.getElementById('reading-type').value;
  const keyword = document.getElementById('reading-search').value.trim();
  const params = new URLSearchParams({ page, page_size: 10 });
  if (type) params.set('type', type);
  if (keyword) params.set('keyword', keyword);

  const res = await apiRequest(`/admin/readings?${params}`);
  const data = await res.json();
  if (!data.success) return showToast(data.error || '加载失败', 'error');

  adminState.readings.total = data.total;
  const table = document.getElementById('reading-table');
  table.innerHTML = `
    <thead><tr><th>ID</th><th>用户</th><th>类型</th><th>内容预览</th><th>时间</th><th>操作</th></tr></thead>
    <tbody>${data.readings.map(r => `
      <tr>
        <td>${r.id}</td>
        <td>${escapeHtml(r.username)}</td>
        <td>${escapeHtml(r.type)}</td>
        <td class="cell-preview" title="${escapeHtml(r.input_data).slice(0, 200)}">${escapeHtml(r.input_data).slice(0, 60)}</td>
        <td>${formatAdminDate(r.created_at)}</td>
        <td>
          <button class="admin-btn ghost" onclick="openReadingModal(${r.id})">详情</button>
          <button class="admin-btn danger" onclick="deleteReading(${r.id})">删除</button>
        </td>
      </tr>`).join('')}</tbody>`;
  renderPager('reading-pager', adminState.readings, loadReadings);
}

async function deleteReading(id) {
  const ok = await confirmDialog('确定删除这条记录吗？删除后不可恢复。', '删除记录');
  if (!ok) return;
  const res = await apiRequest(`/admin/readings/${id}`, { method: 'DELETE' });
  const data = await res.json();
  if (!data.success) return showToast(data.error || '删除失败', 'error');
  showToast('记录已删除');
  loadReadings(adminState.readings.page);
}

/* ---------- 记录详情 ---------- */
async function openReadingModal(id) {
  const res = await apiRequest(`/admin/readings/${id}`);
  const data = await res.json();
  if (!data.success) return showToast(data.error || '加载失败', 'error');
  const r = data.reading;
  adminState.currentReadingId = r.id;
  document.getElementById('reading-info-grid').innerHTML = `
    <div class="user-info-item"><div class="k">记录 ID</div><div class="v">#${r.id}</div></div>
    <div class="user-info-item"><div class="k">用户</div><div class="v">${escapeHtml(r.username)}</div></div>
    <div class="user-info-item"><div class="k">类型</div><div class="v">${escapeHtml(r.type)}</div></div>
    <div class="user-info-item"><div class="k">时间</div><div class="v">${formatAdminDate(r.created_at)}</div></div>
  `;
  document.getElementById('reading-input').textContent = r.input_data || '（空）';
  document.getElementById('reading-result').textContent = r.result || '（空）';
  document.getElementById('reading-modal').classList.add('show');
}

function closeReadingModal() {
  document.getElementById('reading-modal').classList.remove('show');
  adminState.currentReadingId = null;
}

function copyReadingResult() {
  const text = document.getElementById('reading-result').textContent;
  navigator.clipboard.writeText(text).then(
    () => showToast('已复制'),
    () => showToast('复制失败', 'error')
  );
}

async function deleteReadingFromModal() {
  const id = adminState.currentReadingId;
  if (!id) return;
  const ok = await confirmDialog('确定删除这条记录吗？删除后不可恢复。', '删除记录');
  if (!ok) return;
  const res = await apiRequest(`/admin/readings/${id}`, { method: 'DELETE' });
  const data = await res.json();
  if (!data.success) return showToast(data.error || '删除失败', 'error');
  showToast('记录已删除');
  closeReadingModal();
  loadReadings(adminState.readings.page);
}

function exportReadings() {
  const type = document.getElementById('reading-type').value;
  const keyword = document.getElementById('reading-search').value.trim();
  const params = new URLSearchParams();
  if (type) params.set('type', type);
  if (keyword) params.set('keyword', keyword);
  const token = Auth.getToken();
  fetch(`${API_BASE}/admin/readings/export?${params}`, {
    headers: { 'Authorization': `Bearer ${token}` }
  }).then(res => {
    if (!res.ok) throw new Error('导出失败');
    return res.blob();
  }).then(blob => {
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'readings.csv';
    a.click();
    URL.revokeObjectURL(url);
    showToast('导出成功');
  }).catch(() => showToast('导出失败', 'error'));
}

/* ---------- 词条管理 ---------- */
async function loadDreams(page = 1) {
  adminState.dreams.page = page;
  const keyword = document.getElementById('dream-search').value.trim();
  const params = new URLSearchParams({ page, page_size: 10 });
  if (keyword) params.set('keyword', keyword);

  const res = await apiRequest(`/admin/dreams?${params}`);
  const data = await res.json();
  if (!data.success) return showToast(data.error || '加载失败', 'error');

  adminState.dreams.total = data.total;
  adminState.dreamCache = {};
  data.items.forEach(item => { adminState.dreamCache[item.id] = item; });

  const table = document.getElementById('dream-table');
  table.innerHTML = `
    <thead><tr><th>ID</th><th>标题</th><th>分类</th><th>关键词</th><th>操作</th></tr></thead>
    <tbody>${data.items.map(item => `
      <tr>
        <td>${item.id}</td>
        <td>${escapeHtml(item.title)}</td>
        <td>${escapeHtml(item.category)}</td>
        <td class="cell-preview">${escapeHtml((item.keywords || []).join('、'))}</td>
        <td>
          <button class="admin-btn ghost" onclick="openDreamModal('${item.id}')">编辑</button>
          <button class="admin-btn danger" onclick="deleteDream('${item.id}')">删除</button>
        </td>
      </tr>`).join('')}</tbody>`;
  renderPager('dream-pager', adminState.dreams, loadDreams);
}

function openDreamModal(id) {
  const item = id ? adminState.dreamCache[id] : null;
  document.getElementById('dream-modal-title').textContent = item ? '编辑词条' : '新增词条';
  document.getElementById('dream-id').value = item ? item.id : '';
  document.getElementById('dream-title').value = item ? item.title : '';
  document.getElementById('dream-category').value = item ? item.category : '动物';
  document.getElementById('dream-keywords').value = item ? (item.keywords || []).join(',') : '';
  document.getElementById('dream-traditional').value = item ? item.traditional : '';
  document.getElementById('dream-psychology').value = item ? item.psychology : '';
  document.getElementById('dream-modal').classList.add('show');
}

function closeDreamModal() {
  document.getElementById('dream-modal').classList.remove('show');
}

async function saveDream(btn) {
  const id = document.getElementById('dream-id').value;
  const payload = {
    title: document.getElementById('dream-title').value.trim(),
    category: document.getElementById('dream-category').value,
    keywords: document.getElementById('dream-keywords').value.trim(),
    traditional: document.getElementById('dream-traditional').value.trim(),
    psychology: document.getElementById('dream-psychology').value.trim()
  };
  if (!payload.title || !payload.traditional || !payload.psychology) {
    return showToast('标题、传统解梦、心理分析都不能为空', 'error');
  }
  await withLoading(btn, async () => {
    const res = await apiRequest(id ? `/admin/dreams/${id}` : '/admin/dreams', {
      method: id ? 'PUT' : 'POST',
      body: JSON.stringify(payload)
    });
    const data = await res.json();
    if (!data.success) return showToast(data.error || '保存失败', 'error');
    showToast('保存成功');
    closeDreamModal();
    loadDreams(adminState.dreams.page);
  });
}

async function deleteDream(id) {
  const ok = await confirmDialog('确定删除这个词条吗？删除后不可恢复。', '删除词条');
  if (!ok) return;
  const res = await apiRequest(`/admin/dreams/${id}`, { method: 'DELETE' });
  const data = await res.json();
  if (!data.success) return showToast(data.error || '删除失败', 'error');
  showToast('词条已删除');
  loadDreams(adminState.dreams.page);
}

/* ---------- 操作日志 ---------- */
async function loadLogs(page = 1) {
  adminState.logs.page = page;
  const keyword = document.getElementById('log-search').value.trim();
  const params = new URLSearchParams({ page, page_size: 10 });
  if (keyword) params.set('keyword', keyword);

  const res = await apiRequest(`/admin/logs?${params}`);
  const data = await res.json();
  if (!data.success) return showToast(data.error || '加载失败', 'error');

  adminState.logs.total = data.total;
  const table = document.getElementById('log-table');
  if (!data.items.length) {
    table.innerHTML = '<tbody><tr><td style="padding:16px;color:var(--text-muted);">暂无操作记录</td></tr></tbody>';
  } else {
    table.innerHTML = `
      <thead><tr><th>时间</th><th>操作人</th><th>动作</th><th>对象</th><th>详情</th><th>IP</th></tr></thead>
      <tbody>${data.items.map(l => `
        <tr>
          <td>${formatAdminDate(l.created_at)}</td>
          <td>${escapeHtml(l.admin_name)}</td>
          <td>${escapeHtml(l.action)}</td>
          <td>${escapeHtml(l.target)}</td>
          <td class="cell-preview">${escapeHtml(l.detail)}</td>
          <td>${escapeHtml(l.ip)}</td>
        </tr>`).join('')}</tbody>`;
  }
  renderPager('log-pager', adminState.logs, loadLogs);
}

/* ---------- AI 调用明细 ---------- */
async function loadAiUsage(page = 1) {
  adminState.ai.page = page;
  const keyword = document.getElementById('ai-keyword').value.trim();
  const endpoint = document.getElementById('ai-endpoint').value;
  const days = document.getElementById('ai-days').value;
  const params = new URLSearchParams({ page, page_size: 10 });
  if (keyword) params.set('keyword', keyword);
  if (endpoint) params.set('endpoint', endpoint);
  if (days) params.set('days', days);

  const res = await apiRequest(`/admin/ai-usage?${params}`);
  const data = await res.json();
  if (!data.success) return showToast(data.error || '加载失败', 'error');

  adminState.ai.total = data.total;
  const s = data.summary;
  document.getElementById('ai-stat-grid').innerHTML = `
    <div class="stat-card"><div class="stat-value">${s.total}</div><div class="stat-label">累计调用</div></div>
    <div class="stat-card"><div class="stat-value">${s.today}</div><div class="stat-label">今日调用</div></div>
    <div class="stat-card"><div class="stat-value">${s.week}</div><div class="stat-label">近 7 日调用</div></div>
  `;

  const sel = document.getElementById('ai-endpoint');
  const current = sel.value;
  sel.innerHTML = '<option value="">全部接口</option>' + s.endpoints.map(e =>
    `<option value="${escapeHtml(e.endpoint)}">${escapeHtml(e.endpoint)}（${e.count}）</option>`
  ).join('');
  sel.value = current;

  const table = document.getElementById('ai-table');
  if (!data.items.length) {
    table.innerHTML = '<tbody><tr><td style="padding:16px;color:var(--text-muted);">暂无调用记录</td></tr></tbody>';
  } else {
    table.innerHTML = `
      <thead><tr><th>时间</th><th>用户</th><th>接口</th></tr></thead>
      <tbody>${data.items.map(it => `
        <tr>
          <td>${formatAdminDate(it.created_at)}</td>
          <td>${escapeHtml(it.username || '—')}</td>
          <td>${escapeHtml(it.endpoint)}</td>
        </tr>`).join('')}</tbody>`;
  }
  renderPager('ai-pager', adminState.ai, loadAiUsage);
}

/* ---------- 会话管理 ---------- */
async function loadConversations(page = 1) {
  adminState.conversations.page = page;
  const keyword = document.getElementById('conv-keyword').value.trim();
  const params = new URLSearchParams({ page, page_size: 10 });
  if (keyword) params.set('keyword', keyword);

  const res = await apiRequest(`/admin/conversations?${params}`);
  const data = await res.json();
  if (!data.success) return showToast(data.error || '加载失败', 'error');

  adminState.conversations.total = data.total;
  const table = document.getElementById('conv-table');
  if (!data.items.length) {
    table.innerHTML = '<tbody><tr><td style="padding:16px;color:var(--text-muted);">暂无会话</td></tr></tbody>';
  } else {
    table.innerHTML = `
      <thead><tr><th>ID</th><th>用户</th><th>标题</th><th>更新时间</th><th>消息数</th><th>操作</th></tr></thead>
      <tbody>${data.items.map(c => `
        <tr>
          <td>${c.id}</td>
          <td>${escapeHtml(c.username || '—')}</td>
          <td>${escapeHtml(c.title)}</td>
          <td>${formatAdminDate(c.updated_at)}</td>
          <td>${c.message_count}</td>
          <td><button class="admin-btn ghost" onclick="openConversationModal(${c.id}, ${c.context_id || 0})">查看</button></td>
        </tr>`).join('')}</tbody>`;
  }
  renderPager('conv-pager', adminState.conversations, loadConversations);
}

function cleanMessageText(t) {
  return (t || '')
    .replace(/\[\[RESULT:[^\]]*\]\]/g, '')
    .replace(/\[\[ACTION:[a-z]+\]\]/g, '')
    .trim();
}

async function openConversationModal(id, contextId) {
  const res = await apiRequest(`/admin/conversations/${id}/messages`);
  const data = await res.json();
  if (!data.success) return showToast(data.error || '加载失败', 'error');

  // 关联解读：展示完整结果
  const block = document.getElementById('conv-reading-block');
  if (contextId) {
    const rres = await apiRequest(`/admin/readings/${contextId}`);
    const rdata = await rres.json();
    if (rdata.success) {
      const r = rdata.reading;
      block.innerHTML = `
        <div class="detail-label">📜 关联解读 #${r.id}（${escapeHtml(r.type)}）· ${escapeHtml(r.username)}</div>
        <div class="detail-block" style="margin-bottom:12px;">${escapeHtml(r.result || '')}</div>
      `;
    } else {
      block.innerHTML = '';
    }
  } else {
    block.innerHTML = '';
  }

  document.getElementById('conv-info-grid').innerHTML = `
    <div class="user-info-item"><div class="k">会话 ID</div><div class="v">#${id}</div></div>
    <div class="user-info-item"><div class="k">消息数</div><div class="v">${data.items.length}</div></div>
  `;

  const list = document.getElementById('conv-msg-list');
  if (!data.items.length) {
    list.textContent = '（无消息）';
  } else {
    list.innerHTML = data.items.map(m => {
      const who = m.role === 'user' ? '用户' : 'AI';
      const text = cleanMessageText(m.content);
      return `<div style="margin-bottom:10px;">
        <div style="color:var(--text-muted);font-size:11px;margin-bottom:3px;">${who} · ${formatAdminDate(m.created_at)}</div>
        <div style="white-space:pre-wrap;word-break:break-word;">${escapeHtml(text)}</div>
      </div>`;
    }).join('');
  }
  document.getElementById('conversation-modal').classList.add('show');
}

function closeConversationModal() {
  document.getElementById('conversation-modal').classList.remove('show');
}

/* ---------- 登录安全 ---------- */
async function loadLoginAttempts(page = 1) {
  adminState.login.page = page;
  const keyword = document.getElementById('login-keyword').value.trim();
  const params = new URLSearchParams({ page, page_size: 10 });
  if (keyword) params.set('keyword', keyword);

  const res = await apiRequest(`/admin/login-attempts?${params}`);
  const data = await res.json();
  if (!data.success) return showToast(data.error || '加载失败', 'error');

  adminState.login.total = data.total;
  document.getElementById('login-stat-grid').innerHTML = `
    <div class="stat-card"><div class="stat-value">${data.summary.total}</div><div class="stat-label">累计失败</div></div>
    <div class="stat-card"><div class="stat-value">${data.summary.recent}</div><div class="stat-label">近 15 分钟失败</div></div>
  `;

  const table = document.getElementById('login-table');
  if (!data.items.length) {
    table.innerHTML = '<tbody><tr><td style="padding:16px;color:var(--text-muted);">暂无失败记录</td></tr></tbody>';
  } else {
    table.innerHTML = `
      <thead><tr><th>时间</th><th>用户名</th><th>IP</th></tr></thead>
      <tbody>${data.items.map(it => `
        <tr>
          <td>${formatAdminDate(it.created_at)}</td>
          <td>${escapeHtml(it.username)}</td>
          <td>${escapeHtml(it.ip || '—')}</td>
        </tr>`).join('')}</tbody>`;
  }
  renderPager('login-pager', adminState.login, loadLoginAttempts);
}

async function clearLoginAttempts() {
  const ok = await confirmDialog('确定清空所有登录失败记录吗？', '清空记录');
  if (!ok) return;
  const res = await apiRequest('/admin/login-attempts/clear', { method: 'POST' });
  const data = await res.json();
  if (!data.success) return showToast(data.error || '操作失败', 'error');
  showToast('已清空');
  loadLoginAttempts(1);
}

/* ---------- 数据清理 ---------- */
function resetCleanupUI() {
  document.getElementById('cleanup-summary').textContent = '';
  document.getElementById('cleanup-table').innerHTML = '';
}

function cleanupPayload() {
  const keywords = document.getElementById('cleanup-keywords').value.trim();
  return {
    keywords: keywords ? keywords.split(',') : [],
    start_date: document.getElementById('cleanup-start').value,
    end_date: document.getElementById('cleanup-end').value,
    no_readings: document.getElementById('cleanup-no-readings').checked
  };
}

async function previewCleanup() {
  const res = await apiRequest('/admin/cleanup/preview', {
    method: 'POST', body: JSON.stringify(cleanupPayload())
  });
  const data = await res.json();
  if (!data.success) return showToast(data.error || '预览失败', 'error');

  document.getElementById('cleanup-summary').textContent =
    `命中 ${data.total} 个用户，连带 ${data.total_readings} 条解读记录（已排除管理员账号）`;

  const table = document.getElementById('cleanup-table');
  if (!data.users.length) {
    table.innerHTML = '<tbody><tr><td style="padding:16px;color:var(--text-muted);">没有匹配的用户</td></tr></tbody>';
    return;
  }
  table.innerHTML = `
    <thead><tr><th>ID</th><th>用户名</th><th>注册时间</th><th>解读记录数</th></tr></thead>
    <tbody>${data.users.map(u => `
      <tr>
        <td>${u.id}</td>
        <td>${escapeHtml(u.username)}</td>
        <td>${formatAdminDate(u.created_at)}</td>
        <td>${u.reading_count}</td>
      </tr>`).join('')}</tbody>`;
}

async function executeCleanup() {
  const prevRes = await apiRequest('/admin/cleanup/preview', {
    method: 'POST', body: JSON.stringify(cleanupPayload())
  });
  const prev = await prevRes.json();
  if (!prev.success) return showToast(prev.error || '预览失败', 'error');
  if (!prev.total) return showToast('没有匹配的用户', 'error');

  const ok = await confirmDialog(
    `将删除 ${prev.total} 个用户，连带 ${prev.total_readings} 条解读记录，操作不可恢复！`,
    '清理测试数据'
  );
  if (!ok) return;

  const res = await apiRequest('/admin/cleanup/execute', {
    method: 'POST', body: JSON.stringify(cleanupPayload())
  });
  const data = await res.json();
  if (!data.success) return showToast(data.error || '清理失败', 'error');
  showToast(`已清理 ${data.deleted} 个用户`);
  previewCleanup();
}

/* ---------- 通用 ---------- */
function renderPager(id, state, loader) {
  const totalPages = Math.max(1, Math.ceil(state.total / 10));
  document.getElementById(id).innerHTML = `
    <button onclick="${loader.name}(${Math.max(1, state.page - 1)})" ${state.page <= 1 ? 'disabled' : ''}>上一页</button>
    <span>第 ${state.page} / ${totalPages} 页，共 ${state.total} 条</span>
    <button onclick="${loader.name}(${Math.min(totalPages, state.page + 1)})" ${state.page >= totalPages ? 'disabled' : ''}>下一页</button>`;
}

function formatAdminDate(dateStr) {
  if (!dateStr) return '—';
  const d = new Date(dateStr.endsWith('Z') ? dateStr : dateStr + ' UTC');
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')} ${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
}

window.addEventListener('resize', () => {
  Object.values(adminState.charts).forEach(c => c.resize());
});

if (document.getElementById('page-admin')) {
  initAdmin();
}
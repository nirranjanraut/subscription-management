'use strict';

/* ═══════════════════════════════════════════════
   STATE
═══════════════════════════════════════════════ */
let plans = [];
let subsPage = 0;
let subsHasNext = true;
let trendChartInstance = null;

/* ═══════════════════════════════════════════════
   BOOTSTRAP HELPERS
═══════════════════════════════════════════════ */
const getModal = id => bootstrap.Modal.getOrCreateInstance(document.getElementById(id));

/* ═══════════════════════════════════════════════
   TOAST
═══════════════════════════════════════════════ */
function showToast(msg, type = 'success') {
    const el = document.getElementById('appToast');
    el.className = `toast align-items-center border-0 toast-${type}`;
    document.getElementById('toastMsg').textContent = msg;
    bootstrap.Toast.getOrCreateInstance(el, { delay: 3000 }).show();
}

/* ═══════════════════════════════════════════════
   VIEW SWITCHING
═══════════════════════════════════════════════ */
function showView(name) {
    document.querySelectorAll('[id^="view-"]').forEach(v => v.classList.add('d-none'));
    document.getElementById('view-' + name).classList.remove('d-none');

    // update nav active
    document.querySelectorAll('.navbar .nav-link').forEach(l => l.classList.remove('active'));
    const navLinks = document.querySelectorAll('.navbar .nav-link');
    navLinks.forEach(l => { if (l.getAttribute('onclick')?.includes(name)) l.classList.add('active'); });

    // lazy-load views
    if (name === 'dashboard') loadDashboard();
    if (name === 'subscribers') loadSubscribers(0);
    if (name === 'plans') loadPlans();
    if (name === 'enroll') initEnrollForm();
    if (name === 'reports') { /* user clicks Generate */ }
}

/* ═══════════════════════════════════════════════
   API HELPERS
═══════════════════════════════════════════════ */
async function api(method, url, body) {
    const opts = {
        method,
        headers: { 'Content-Type': 'application/json' }
    };
    if (body) opts.body = JSON.stringify(body);
    const res = await fetch(url, opts);
    const json = await res.json();
    if (!json.success) throw new Error(json.message || 'Request failed');
    return json.data;
}

/* ═══════════════════════════════════════════════
   DASHBOARD
═══════════════════════════════════════════════ */
async function loadDashboard() {
    try {
        const d = await api('GET', '/api/dashboard');
        document.getElementById('statActive').textContent  = d.activeCount;
        document.getElementById('statExpired').textContent = d.expiredCount;
        document.getElementById('statToday').textContent   = d.expiringTodayCount;
        document.getElementById('stat3Days').textContent   = d.expiringInThreeDaysCount;
        renderExpiryTable('tbodyToday',  d.expiringToday);
        renderExpiryTable('tbody3Days',  d.expiringInThreeDays);
    } catch (e) {
        showToast('Failed to load dashboard: ' + e.message, 'error');
    }
}

function renderExpiryTable(tbodyId, rows) {
    const tbody = document.getElementById(tbodyId);
    if (!rows || rows.length === 0) {
        tbody.innerHTML = '<tr><td colspan="4" class="text-center text-muted py-3">No subscribers</td></tr>';
        return;
    }
    tbody.innerHTML = rows.map(s => `
        <tr>
            <td><strong>${esc(s.name)}</strong></td>
            <td>${esc(s.phoneNumber)}</td>
            <td><span class="badge bg-primary">${esc(s.planName)}</span></td>
            <td>${s.expiryDate}</td>
        </tr>`).join('');
}

/* ═══════════════════════════════════════════════
   SUBSCRIBERS LIST
═══════════════════════════════════════════════ */
async function loadSubscribers(page) {
    subsPage = page;
    const tbody = document.getElementById('subsTableBody');
    tbody.innerHTML = '<tr class="loading-row"><td colspan="10"><i class="fa fa-spinner fa-spin me-2"></i>Loading...</td></tr>';
    try {
        const pg = await api('GET', `/api/subscribers/active?page=${page}&size=20`);
        subsHasNext = !pg.last;
        document.getElementById('btnPrev').disabled = pg.first;
        document.getElementById('btnNext').disabled = pg.last;
        document.getElementById('subsTotalBadge').textContent = pg.totalElements;
        document.getElementById('subsPageInfo').textContent =
            `Page ${pg.number + 1} of ${pg.totalPages} — ${pg.totalElements} subscribers`;

        if (pg.content.length === 0) {
            tbody.innerHTML = '<tr><td colspan="10" class="text-center text-muted py-4">No active subscribers found</td></tr>';
            return;
        }
        tbody.innerHTML = pg.content.map((s, i) => `
            <tr>
                <td class="text-muted">${pg.number * 20 + i + 1}</td>
                <td><strong>${esc(s.name)}</strong></td>
                <td>${esc(s.phoneNumber)}</td>
                <td>${genderBadge(s.gender)}</td>
                <td><span class="badge bg-primary">${esc(s.planName)}</span></td>
                <td>${s.enrollmentDate}</td>
                <td>${s.expiryDate}</td>
                <td class="${daysClass(s.daysUntilExpiry)}">${s.daysUntilExpiry}d</td>
                <td>${statusBadge(s.status)}</td>
                <td>
                    <button class="btn btn-sm btn-outline-primary py-0 px-2" onclick="viewSubscriber(${s.id})">
                        <i class="fa fa-eye"></i>
                    </button>
                    ${s.gender === 'FEMALE' ? `
                    <button class="btn btn-sm btn-outline-danger py-0 px-2 ms-1" onclick="openExtModal(${s.id})">
                        <i class="fa fa-heart"></i>
                    </button>` : ''}
                </td>
            </tr>`).join('');
    } catch (e) {
        tbody.innerHTML = `<tr><td colspan="10" class="text-center text-danger py-4">${e.message}</td></tr>`;
    }
}

function changeSubsPage(dir) {
    loadSubscribers(subsPage + dir);
}

/* ═══════════════════════════════════════════════
   SUBSCRIBER DETAIL MODAL
═══════════════════════════════════════════════ */
async function viewSubscriber(id) {
    getModal('subModal').show();
    document.getElementById('subModalBody').innerHTML =
        '<div class="text-center py-4"><i class="fa fa-spinner fa-spin fa-2x"></i></div>';
    try {
        const s = await api('GET', `/api/subscribers/${id}`);
        document.getElementById('subModalBody').innerHTML = `
            <div class="row g-3">
                <div class="col-md-6"><div class="info-label">Name</div><div class="fw-semibold">${esc(s.name)}</div></div>
                <div class="col-md-6"><div class="info-label">Phone</div><div>${esc(s.phoneNumber)}</div></div>
                <div class="col-md-6"><div class="info-label">Email</div><div>${esc(s.email || '—')}</div></div>
                <div class="col-md-6"><div class="info-label">Gender</div><div>${genderBadge(s.gender)}</div></div>
                <div class="col-md-6"><div class="info-label">Plan</div><div><span class="badge bg-primary">${esc(s.planName)}</span></div></div>
                <div class="col-md-6"><div class="info-label">Amount Paid</div><div class="fw-bold text-success">₹${s.amountPaid}</div></div>
                <div class="col-md-6"><div class="info-label">Enrolled</div><div>${s.enrollmentDate}</div></div>
                <div class="col-md-6"><div class="info-label">Expires</div><div>${s.expiryDate}</div></div>
                <div class="col-md-6"><div class="info-label">Days Left</div><div class="${daysClass(s.daysUntilExpiry)} fw-bold">${s.daysUntilExpiry} days</div></div>
                <div class="col-md-6"><div class="info-label">Status</div><div>${statusBadge(s.status)}</div></div>
                ${s.extensionDays > 0 ? `<div class="col-md-6"><div class="info-label">Extension Given</div><div class="text-danger">${s.extensionDays} days</div></div>` : ''}
                ${s.notes ? `<div class="col-12"><div class="info-label">Notes</div><div>${esc(s.notes)}</div></div>` : ''}
            </div>`;
        document.getElementById('subModalFooter').innerHTML =
            s.gender === 'FEMALE'
            ? `<button class="btn btn-danger btn-sm" onclick="getModal('subModal').hide(); openExtModal(${s.id})">
                   <i class="fa fa-heart me-1"></i>Grant Extension
               </button>` : '';
    } catch (e) {
        document.getElementById('subModalBody').innerHTML = `<div class="text-danger">${e.message}</div>`;
    }
}

/* ═══════════════════════════════════════════════
   EXTENSION MODAL
═══════════════════════════════════════════════ */
function openExtModal(subId) {
    document.getElementById('extSubId').value = subId;
    document.getElementById('extDays').value = 5;
    getModal('extModal').show();
}

async function submitExtension() {
    const id   = document.getElementById('extSubId').value;
    const days = parseInt(document.getElementById('extDays').value);
    if (!days || days < 1) { showToast('Enter valid days', 'error'); return; }
    try {
        await api('POST', `/api/subscribers/${id}/extend`, { days });
        showToast(`Extension of ${days} days granted successfully!`);
        getModal('extModal').hide();
        loadSubscribers(subsPage);
    } catch (e) {
        showToast(e.message, 'error');
    }
}

/* ═══════════════════════════════════════════════
   PLANS
═══════════════════════════════════════════════ */
async function loadPlans() {
    const grid = document.getElementById('plansGrid');
    grid.innerHTML = '<div class="col-12 text-center py-4"><i class="fa fa-spinner fa-spin"></i></div>';
    try {
        plans = await api('GET', '/api/plans');
        if (plans.length === 0) {
            grid.innerHTML = '<div class="col-12 text-center text-muted py-4">No plans yet. Add one!</div>';
            return;
        }
        grid.innerHTML = plans.map(p => `
            <div class="col-12 col-sm-6 col-lg-4">
                <div class="card border-0 shadow-sm plan-card h-100 ${!p.active ? 'opacity-50' : ''}">
                    <div class="card-body text-center py-4">
                        <div class="plan-price">₹${p.purchaseCost}</div>
                        <h5 class="fw-bold mt-1">${esc(p.name)}</h5>
                        <div class="plan-days mb-2"><i class="fa fa-calendar me-1"></i>${p.durationDays} days</div>
                        ${p.description ? `<p class="text-muted small">${esc(p.description)}</p>` : ''}
                        <span class="badge ${p.active ? 'bg-success' : 'bg-secondary'}">${p.active ? 'Active' : 'Inactive'}</span>
                    </div>
                    <div class="card-footer bg-white border-0 d-flex gap-2 justify-content-center pb-3">
                        <button class="btn btn-sm btn-outline-primary" onclick="openPlanModal(${p.id})">
                            <i class="fa fa-edit me-1"></i>Edit
                        </button>
                        <button class="btn btn-sm ${p.active ? 'btn-outline-secondary' : 'btn-outline-success'}" onclick="togglePlan(${p.id})">
                            <i class="fa fa-power-off me-1"></i>${p.active ? 'Disable' : 'Enable'}
                        </button>
                    </div>
                </div>
            </div>`).join('');
    } catch (e) {
        grid.innerHTML = `<div class="col-12 text-center text-danger py-4">${e.message}</div>`;
    }
}

function openPlanModal(id) {
    document.getElementById('planId').value    = '';
    document.getElementById('planName').value  = '';
    document.getElementById('planCost').value  = '';
    document.getElementById('planDays').value  = '';
    document.getElementById('planDesc').value  = '';
    document.getElementById('planActive').checked = true;
    document.getElementById('includeHoliday').checked = false;
    document.getElementById('planModalTitle').textContent = id ? 'Edit Plan' : 'Add Plan';

    if (id) {
        const p = plans.find(x => x.id === id);
        if (p) {
            document.getElementById('planId').value    = p.id;
            document.getElementById('planName').value  = p.name;
            document.getElementById('planCost').value  = p.purchaseCost;
            document.getElementById('planDays').value  = p.durationDays;
            document.getElementById('planDesc').value  = p.description || '';
            document.getElementById('planActive').checked = p.active;
            document.getElementById('includeHoliday').checked = p.includeHoliday;
        }
    }
    getModal('planModal').show();
}

async function submitPlan(event) {
    event.preventDefault();
    const id = document.getElementById('planId').value;
    const body = {
        name: document.getElementById('planName').value.trim(),
        purchaseCost: parseFloat(document.getElementById('planCost').value),
        durationDays: parseInt(document.getElementById('planDays').value),
        description: document.getElementById('planDesc').value.trim(),
        active: document.getElementById('planActive').checked,
        includeHoliday: document.getElementById('includeHoliday').checked
    };
    try {
        if (id) {
            await api('PUT', `/api/plans/${id}`, body);
            showToast('Plan updated successfully!');
        } else {
            await api('POST', '/api/plans', body);
            showToast('Plan created successfully!');
        }
        getModal('planModal').hide();
        loadPlans();
    } catch (e) {
        showToast(e.message, 'error');
    }
}

async function togglePlan(id) {
    try {
        await api('PATCH', `/api/plans/${id}/toggle`);
        showToast('Plan status updated');
        loadPlans();
    } catch (e) {
        showToast(e.message, 'error');
    }
}

/* ═══════════════════════════════════════════════
   ENROLL FORM
═══════════════════════════════════════════════ */
async function initEnrollForm() {
    // Set today's date
    document.getElementById('eEnrollDate').value = todayStr();
    // Load plans into dropdown
    const sel = document.getElementById('ePlan');
    sel.innerHTML = '<option value="">-- Select Plan --</option>';
    try {
        const activePlans = await api('GET', '/api/plans/active');
        plans = activePlans;
        activePlans.forEach(p => {
            const opt = document.createElement('option');
            opt.value = p.id;
            opt.textContent = `${p.name} — ₹${p.purchaseCost} / ${p.durationDays}d`;
            opt.dataset.cost = p.purchaseCost;
            opt.dataset.days = p.durationDays;
            sel.appendChild(opt);
        });
    } catch (e) {
        showToast('Failed to load plans: ' + e.message, 'error');
    }
}

function onPlanChange() {
    const sel = document.getElementById('ePlan');
    const opt = sel.options[sel.selectedIndex];
    if (opt && opt.dataset.cost) {
        document.getElementById('eAmount').value = opt.dataset.cost;
        calcExpiry();
    }
}

function calcExpiry() {
    const sel = document.getElementById('ePlan');
    const opt = sel.options[sel.selectedIndex];
    const enrollDate = document.getElementById('eEnrollDate').value;
    if (opt && opt.dataset.days && enrollDate) {
        const d = new Date(enrollDate);
        d.setDate(d.getDate() + parseInt(opt.dataset.days));
        document.getElementById('eExpiry').value = d.toISOString().split('T')[0];
    }
}

document.addEventListener('change', e => {
    if (e.target.id === 'eEnrollDate') calcExpiry();
});

async function lookupPhone() {
    const phone = document.getElementById('lookupPhone').value.trim();
    if (!phone) { showToast('Enter a phone number to lookup', 'info'); return; }
    try {
        const sub = await api('GET', `/api/subscribers/lookup?phone=${encodeURIComponent(phone)}`);
        if (sub) {
            document.getElementById('eName').value   = sub.name;
            document.getElementById('ePhone').value  = sub.phoneNumber;
            document.getElementById('eEmail').value  = sub.email || '';
            document.getElementById('eGender').value = sub.gender;
            showToast(`Found: ${sub.name} — form pre-filled`, 'info');
        } else {
            showToast('No subscriber found with that phone number', 'info');
        }
    } catch (e) {
        showToast(e.message, 'error');
    }
}

async function submitEnroll(event) {
    event.preventDefault();
    const body = {
        name:           document.getElementById('eName').value.trim(),
        phoneNumber:    document.getElementById('ePhone').value.trim(),
        email:          document.getElementById('eEmail').value.trim() || null,
        gender:         document.getElementById('eGender').value,
        planId:         parseInt(document.getElementById('ePlan').value),
        amountPaid:     parseFloat(document.getElementById('eAmount').value),
        enrollmentDate: document.getElementById('eEnrollDate').value,
        notes:          document.getElementById('eNotes').value.trim() || null
    };
    try {
        const s = await api('POST', '/api/subscribers', body);
        showToast(`${s.name} enrolled successfully! Expires: ${s.expiryDate}`);
        resetEnrollForm();
        showView('subscribers');
    } catch (e) {
        showToast(e.message, 'error');
    }
}

function resetEnrollForm() {
    document.getElementById('enrollForm').reset();
    document.getElementById('eExpiry').value = '';
    document.getElementById('eEnrollDate').value = todayStr();
    document.getElementById('lookupPhone').value = '';
}

/* ═══════════════════════════════════════════════
   REPORTS
═══════════════════════════════════════════════ */
function onPeriodChange() {
    const p = document.getElementById('reportPeriod').value;
    const show = p === 'CUSTOM';
    document.getElementById('customRange').classList.toggle('d-none', !show);
    document.getElementById('customRangeTo').classList.toggle('d-none', !show);
}

async function loadReport() {
    const period = document.getElementById('reportPeriod').value;
    let url = `/api/reports?period=${period}`;
    if (period === 'CUSTOM') {
        const from = document.getElementById('reportFrom').value;
        const to   = document.getElementById('reportTo').value;
        if (!from || !to) { showToast('Select date range', 'error'); return; }
        url += `&from=${from}&to=${to}`;
    }
    try {
        const r = await api('GET', url);
        document.getElementById('rActive').textContent   = r.activeSubscribers;
        document.getElementById('rExpired').textContent  = r.expiredSubscribers;
        document.getElementById('rInactive').textContent = r.inactiveSubscribers;
        document.getElementById('rRevenue').textContent  = '₹' + fmtNum(r.totalRevenue);

        // Monthly table
        const tbody = document.getElementById('rMonthlyTable');
        if (!r.monthlyStats || r.monthlyStats.length === 0) {
            tbody.innerHTML = '<tr><td colspan="3" class="text-center text-muted py-3">No data for selected period</td></tr>';
        } else {
            tbody.innerHTML = r.monthlyStats.map(m => `
                <tr>
                    <td>${m.monthLabel}</td>
                    <td class="fw-semibold">${m.subscriberCount}</td>
                    <td class="text-success fw-semibold">₹${fmtNum(m.revenue)}</td>
                </tr>`).join('');
        }

        // Chart
        renderTrendChart(r.monthlyStats || []);
    } catch (e) {
        showToast('Failed to load report: ' + e.message, 'error');
    }
}

function renderTrendChart(stats) {
    const canvas = document.getElementById('trendChart');
    if (trendChartInstance) { trendChartInstance.destroy(); trendChartInstance = null; }
    if (!stats.length) { canvas.style.display = 'none'; return; }
    canvas.style.display = '';
    trendChartInstance = new Chart(canvas, {
        type: 'bar',
        data: {
            labels: stats.map(m => m.monthLabel),
            datasets: [
                {
                    label: 'Subscribers',
                    data: stats.map(m => m.subscriberCount),
                    backgroundColor: 'rgba(13,110,253,0.7)',
                    borderRadius: 6,
                    yAxisID: 'y'
                },
                {
                    label: 'Revenue (₹)',
                    data: stats.map(m => m.revenue),
                    type: 'line',
                    borderColor: '#198754',
                    backgroundColor: 'rgba(25,135,84,0.1)',
                    fill: true,
                    tension: 0.35,
                    yAxisID: 'y1',
                    pointRadius: 4
                }
            ]
        },
        options: {
            responsive: true,
            interaction: { mode: 'index', intersect: false },
            plugins: { legend: { position: 'top' } },
            scales: {
                y:  { type: 'linear', position: 'left',  title: { display: true, text: 'Subscribers' } },
                y1: { type: 'linear', position: 'right', title: { display: true, text: 'Revenue (₹)' }, grid: { drawOnChartArea: false } }
            }
        }
    });
}

/* ═══════════════════════════════════════════════
   UTILITIES
═══════════════════════════════════════════════ */
function esc(str) {
    if (!str) return '';
    return str.toString()
        .replace(/&/g,'&amp;').replace(/</g,'&lt;')
        .replace(/>/g,'&gt;').replace(/"/g,'&quot;');
}
function todayStr() {
    return new Date().toISOString().split('T')[0];
}
function fmtNum(n) {
    if (n == null) return '0';
    return parseFloat(n).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}
function statusBadge(st) {
    const map = { ACTIVE: 'bg-success', EXPIRED: 'bg-danger', INACTIVE: 'bg-secondary' };
    return `<span class="badge ${map[st] || 'bg-secondary'}">${st}</span>`;
}
function genderBadge(g) {
    const map = { MALE: 'bg-primary', FEMALE: 'bg-danger', OTHER: 'bg-secondary' };
    return `<span class="badge ${map[g] || 'bg-secondary'}">${g}</span>`;
}
function daysClass(d) {
    if (d <= 0) return 'days-critical';
    if (d <= 3) return 'days-critical';
    if (d <= 7) return 'days-warning';
    return 'days-ok';
}

/* ═══════════════════════════════════════════════
   INIT
═══════════════════════════════════════════════ */
document.addEventListener('DOMContentLoaded', () => {
    showView('dashboard');
});

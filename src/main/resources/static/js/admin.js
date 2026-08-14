/**
 * TaxEase Admin Console JavaScript Client.
 * Strictly protected for ROLE_ADMIN. Provides real-time metrics, user status management,
 * dynamic tax slab configuration, financial year controls, and audit trails.
 */

document.addEventListener('DOMContentLoaded', () => {
    // 1. Role Verification Guard
    const user = window.api.getCurrentUser();
    if (!user || !user.roles || !user.roles.includes('ADMIN')) {
        // Non-admin trying to access admin panel
        window.showToast('Access restricted to System Administrators only', 'danger');
        setTimeout(() => {
            window.location.href = '/dashboard.html';
        }, 1200);
        return;
    }

    // 2. Initialize Page-Specific Handlers
    if (document.getElementById('statTotalUsers')) {
        loadAdminStats();
    }

    if (document.getElementById('adminUsersTableBody')) {
        loadAdminUsers();
        document.getElementById('adminUserSearchInput')?.addEventListener('input', applyUserFilters);
        document.getElementById('adminUserStatusFilter')?.addEventListener('change', applyUserFilters);
    }

    if (document.getElementById('adminSlabsTableBody')) {
        loadTaxSlabs();
    }

    if (document.getElementById('adminFyTableBody')) {
        loadFinancialYears();
    }

    if (document.getElementById('adminActivityTableBody')) {
        loadAuditActivityLogs();
    }
});

/* -------------------------------------------------------------------------- */
/* 1. Admin System Stats & Dashboard Metrics                                   */
/* -------------------------------------------------------------------------- */

async function loadAdminStats() {
    try {
        const res = await window.api.get('/api/v1/admin/stats');
        if (res && res.data) {
            const d = res.data;
            if (document.getElementById('statTotalUsers')) document.getElementById('statTotalUsers').textContent = d.totalUsers || 0;
            if (document.getElementById('statActiveUsers')) document.getElementById('statActiveUsers').textContent = d.activeUsers || 0;
            if (document.getElementById('statTotalCalcs')) document.getElementById('statTotalCalcs').textContent = d.totalTaxCalculations || 0;
            if (document.getElementById('statTotalDocs')) document.getElementById('statTotalDocs').textContent = d.totalDocumentsUploaded || 0;
            if (document.getElementById('statAvgTax')) document.getElementById('statAvgTax').textContent = window.formatINR(d.averageTaxCalculated || 0);
        }

        // Also load recent activity preview on dashboard
        loadDashboardActivityPreview();
    } catch (err) {
        console.error('Failed to load admin stats:', err);
    }
}

async function loadDashboardActivityPreview() {
    const tbody = document.getElementById('dashboardActivityPreviewBody');
    if (!tbody) return;

    try {
        const res = await window.api.get('/api/v1/admin/activity');
        if (res && res.data) {
            tbody.innerHTML = '';
            if (res.data.length === 0) {
                tbody.innerHTML = '<tr><td colspan="5" class="text-center text-muted py-4">No recent administrative logs.</td></tr>';
                return;
            }

            res.data.slice(0, 5).forEach(log => {
                const tr = document.createElement('tr');
                const logDate = new Date(log.createdAt).toLocaleString('en-IN');
                tr.innerHTML = `
                    <td><span class="mono font-bold" style="font-size:0.8125rem">#${log.id}</span></td>
                    <td><span class="font-bold">${escapeHtml(log.userEmail)}</span></td>
                    <td><span class="badge ${log.action.includes('STATUS') ? 'badge-warning' : 'badge-primary'}">${escapeHtml(log.action)}</span></td>
                    <td style="font-size:0.8125rem;">${escapeHtml(log.details)}</td>
                    <td style="font-size:0.8125rem; color:var(--text-subtle);">${logDate}</td>
                `;
                tbody.appendChild(tr);
            });
        }
    } catch (err) {
        console.error('Failed to load activity preview:', err);
    }
}

/* -------------------------------------------------------------------------- */
/* 2. User Accounts Management (View, Search, Activate/Deactivate)             */
/* -------------------------------------------------------------------------- */

let cachedUsers = [];

async function loadAdminUsers() {
    const tbody = document.getElementById('adminUsersTableBody');
    if (!tbody) return;

    try {
        const res = await window.api.get('/api/v1/admin/users?page=0&size=50');
        if (res && res.data && res.data.content) {
            cachedUsers = res.data.content;
            renderUsersTable(cachedUsers);
        }
    } catch (err) {
        console.error('Failed to load users:', err);
        tbody.innerHTML = `<tr><td colspan="7" class="text-center text-danger py-4">Failed to load users: ${err.message}</td></tr>`;
    }
}

function applyUserFilters() {
    const query = document.getElementById('adminUserSearchInput')?.value.toLowerCase().trim() || '';
    const status = document.getElementById('adminUserStatusFilter')?.value || '';

    const filtered = cachedUsers.filter(u => {
        const matchQ = !query || 
            u.fullName.toLowerCase().includes(query) || 
            u.email.toLowerCase().includes(query) || 
            (u.panNumber && u.panNumber.toLowerCase().includes(query));
        const matchStatus = !status || (status === 'ACTIVE' ? u.active : !u.active);
        return matchQ && matchStatus;
    });

    renderUsersTable(filtered);
}

function renderUsersTable(users) {
    const tbody = document.getElementById('adminUsersTableBody');
    if (!tbody) return;

    tbody.innerHTML = '';
    if (!users || users.length === 0) {
        tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">No users found.</td></tr>';
        return;
    }

    users.forEach(u => {
        const tr = document.createElement('tr');
        const rolesBadge = u.roles.includes('ADMIN') ? '<span class="badge badge-danger">ADMIN</span>' : '<span class="badge badge-primary">TAXPAYER</span>';
        const statusBadge = u.active ? '<span class="badge badge-success">Active</span>' : '<span class="badge badge-secondary">Deactivated</span>';
        const actionBtn = u.active
            ? `<button class="btn btn-sm btn-secondary" onclick="toggleUserActive(${u.id}, false)">Deactivate</button>`
            : `<button class="btn btn-sm btn-primary" onclick="toggleUserActive(${u.id}, true)">Activate</button>`;

        tr.innerHTML = `
            <td><span class="mono font-bold" style="font-size:0.8125rem">#${u.id}</span></td>
            <td>
                <span class="font-bold">${escapeHtml(u.fullName)}</span><br>
                <span class="text-muted" style="font-size:0.75rem">${escapeHtml(u.email)}</span>
            </td>
            <td><span class="mono font-bold">${u.panNumber || '-'}</span></td>
            <td>${rolesBadge}</td>
            <td>${statusBadge}</td>
            <td class="text-center"><span class="badge badge-outline">${u.totalCalculations} Calcs</span></td>
            <td>${actionBtn}</td>
        `;
        tbody.appendChild(tr);
    });
}

window.toggleUserActive = async function(userId, newActiveStatus) {
    const actionName = newActiveStatus ? 'activate' : 'deactivate';
    if (!confirm(`Are you sure you want to ${actionName} this user account?`)) return;

    try {
        await window.api.patch(`/api/v1/admin/users/${userId}/status`, {
            active: newActiveStatus,
            reason: `Admin requested account ${actionName}`
        });
        window.showToast(`User account ${actionName}d successfully`, 'success');
        loadAdminUsers();
    } catch (err) {
        window.showToast(err.message || `Failed to ${actionName} user`, 'danger');
    }
};

/* -------------------------------------------------------------------------- */
/* 3. Tax Slabs & Configuration Management                                    */
/* -------------------------------------------------------------------------- */

window.loadTaxSlabs = async function() {
    const fy = document.getElementById('adminFyFilter')?.value || '2024-25';
    const regime = document.getElementById('adminRegimeFilter')?.value || 'NEW_REGIME';
    const tbody = document.getElementById('adminSlabsTableBody');
    if (!tbody) return;

    try {
        const res = await window.api.get(`/api/v1/tax-rules/slabs?financialYear=${encodeURIComponent(fy)}&regime=${encodeURIComponent(regime)}`);
        if (res && res.data) {
            tbody.innerHTML = '';
            if (res.data.length === 0) {
                tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">No tax slabs configured for this financial year & regime.</td></tr>';
                return;
            }

            res.data.forEach(slab => {
                const tr = document.createElement('tr');
                const toAmt = slab.toAmount ? window.formatINR(slab.toAmount) : 'Above ' + window.formatINR(slab.fromAmount);
                tr.innerHTML = `
                    <td><span class="mono font-bold">#${slab.id}</span></td>
                    <td><span class="font-bold">${slab.financialYear}</span></td>
                    <td><span class="badge ${slab.regimeType === 'NEW_REGIME' ? 'badge-primary' : 'badge-secondary'}">${slab.regimeType}</span></td>
                    <td class="text-end">${window.formatINR(slab.fromAmount)}</td>
                    <td class="text-end font-bold">${toAmt}</td>
                    <td class="text-center font-bold text-primary">${slab.ratePercentage}%</td>
                    <td>
                        <button class="btn btn-sm btn-secondary" onclick="deleteTaxSlab(${slab.id})">🗑️ Delete</button>
                    </td>
                `;
                tbody.appendChild(tr);
            });
        }
    } catch (err) {
        console.error('Failed to load slabs:', err);
    }
};

window.deleteTaxSlab = async function(id) {
    if (!confirm('Are you sure you want to delete this tax slab? This affects future assessments.')) return;

    try {
        await window.api.delete(`/api/v1/admin/tax-config/slabs/${id}`);
        window.showToast('Tax slab deleted', 'info');
        loadTaxSlabs();
    } catch (err) {
        window.showToast(err.message || 'Failed to delete tax slab', 'danger');
    }
};

/* -------------------------------------------------------------------------- */
/* 4. Financial Years Configuration                                           */
/* -------------------------------------------------------------------------- */

window.loadFinancialYears = async function() {
    const tbody = document.getElementById('adminFyTableBody');
    if (!tbody) return;

    try {
        const res = await window.api.get('/api/v1/admin/tax-config/financial-years');
        if (res && res.data) {
            tbody.innerHTML = '';
            res.data.forEach(fy => {
                const tr = document.createElement('tr');
                tr.innerHTML = `
                    <td><span class="mono font-bold">#${fy.id}</span></td>
                    <td><span class="font-bold">${fy.yearCode}</span></td>
                    <td><span class="badge badge-primary">${fy.assessmentYear}</span></td>
                    <td>${fy.startDate} to ${fy.endDate}</td>
                    <td>${fy.current ? '<span class="badge badge-success">CURRENT FY</span>' : '<span class="badge badge-secondary">Past/Future</span>'}</td>
                    <td>${fy.filingActive ? '<span class="badge badge-success">ACTIVE</span>' : '<span class="badge badge-warning">CLOSED</span>'}</td>
                `;
                tbody.appendChild(tr);
            });
        }
    } catch (err) {
        console.error('Failed to load financial years:', err);
    }
};

/* -------------------------------------------------------------------------- */
/* 5. Security & Administrative Audit Logs Ledger                              */
/* -------------------------------------------------------------------------- */

window.loadAuditActivityLogs = async function() {
    const tbody = document.getElementById('adminActivityTableBody');
    if (!tbody) return;

    try {
        const res = await window.api.get('/api/v1/admin/activity');
        if (res && res.data) {
            tbody.innerHTML = '';
            if (res.data.length === 0) {
                tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">No audit logs recorded yet.</td></tr>';
                return;
            }

            res.data.forEach(log => {
                const tr = document.createElement('tr');
                const logDate = new Date(log.createdAt).toLocaleString('en-IN');
                tr.innerHTML = `
                    <td><span class="mono font-bold">#${log.id}</span></td>
                    <td><span class="font-bold">${escapeHtml(log.userEmail)}</span></td>
                    <td><span class="badge ${log.action.includes('ADMIN') ? 'badge-danger' : 'badge-primary'}">${escapeHtml(log.action)}</span></td>
                    <td>${escapeHtml(log.resourceName || '-')}</td>
                    <td style="font-size:0.8125rem;">${escapeHtml(log.details || '-')}</td>
                    <td><span class="mono" style="font-size:0.75rem">${escapeHtml(log.ipAddress || '127.0.0.1')}</span></td>
                    <td style="font-size:0.8125rem; color:var(--text-subtle);">${logDate}</td>
                `;
                tbody.appendChild(tr);
            });
        }
    } catch (err) {
        console.error('Failed to load audit logs:', err);
    }
};

function escapeHtml(str) {
    if (!str) return '';
    return str.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
}

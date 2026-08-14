/**
 * TaxEase Deduction & Investment Claim Management Module.
 */

document.addEventListener('DOMContentLoaded', () => {
    loadDeductionCategories();
    loadDeductions();

    const addDeductionForm = document.getElementById('addDeductionForm');
    if (addDeductionForm) {
        addDeductionForm.addEventListener('submit', handleAddDeduction);
    }

    const fyFilter = document.getElementById('deductionFyFilter');
    if (fyFilter) fyFilter.addEventListener('change', loadDeductions);

    const searchInput = document.getElementById('deductionSearchInput');
    if (searchInput) searchInput.addEventListener('input', debounce(loadDeductions, 300));
});

async function loadDeductionCategories() {
    try {
        const response = await window.api.get('/api/v1/deductions/categories');
        const select = document.getElementById('deductionCategoryId');
        if (select && response && response.data) {
            select.innerHTML = '<option value="">Select Section / Scheme...</option>';
            response.data.forEach(cat => {
                const capText = cat.maxLimit ? ` (Max ${window.formatINR(cat.maxLimit)})` : ' (No Cap)';
                select.innerHTML += `<option value="${cat.id}" data-cap="${cat.maxLimit || ''}">${cat.sectionName}${capText}</option>`;
            });
        }
    } catch (e) {
        console.error('Failed to load deduction categories:', e);
    }
}

async function loadDeductions() {
    const fy = document.getElementById('deductionFyFilter')?.value || '2024-25';
    const search = document.getElementById('deductionSearchInput')?.value || '';

    try {
        let endpoint = `/api/v1/deductions?financialYear=${encodeURIComponent(fy)}`;
        if (search) endpoint += `&search=${encodeURIComponent(search)}`;

        const [deductionsRes, summaryRes] = await Promise.all([
            window.api.get(endpoint),
            window.api.get(`/api/v1/deductions/summary?financialYear=${encodeURIComponent(fy)}`)
        ]);

        if (deductionsRes && deductionsRes.data) {
            renderDeductionsTable(deductionsRes.data);
        }

        if (summaryRes && summaryRes.data) {
            renderDeductionSummary(summaryRes.data);
        }
    } catch (err) {
        console.error('Failed to load deductions:', err);
    }
}

function renderDeductionsTable(deductions) {
    const tbody = document.getElementById('deductionsTableBody');
    if (!tbody) return;

    tbody.innerHTML = '';
    if (!deductions || deductions.length === 0) {
        tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">No deduction claims recorded. Click "+ Add Deduction" to claim Section 80C, 80D, etc.</td></tr>';
        return;
    }

    deductions.forEach(item => {
        const tr = document.createElement('tr');
        const statusBadge = item.status === 'VERIFIED' ? 'badge-success' : (item.status === 'REJECTED' ? 'badge-danger' : 'badge-warning');
        
        tr.innerHTML = `
            <td>
                <span class="font-bold">${escapeHtml(item.investmentName)}</span>
                ${item.description ? `<div class="text-muted" style="font-size:0.8rem">${escapeHtml(item.description)}</div>` : ''}
            </td>
            <td><span class="badge badge-primary">${escapeHtml(item.sectionCode)}</span></td>
            <td>${item.investmentDate || '-'}</td>
            <td class="font-bold">${window.formatINR(item.declaredAmount)}</td>
            <td class="text-emerald font-bold">${window.formatINR(item.eligibleAmount)}</td>
            <td><span class="badge ${statusBadge}">${item.status}</span></td>
            <td>
                <button class="btn btn-sm btn-secondary" onclick="deleteDeduction(${item.id})">🗑️</button>
            </td>
        `;
        tbody.appendChild(tr);
    });
}

function renderDeductionSummary(summary) {
    document.getElementById('sumDeclaredAmount').textContent = window.formatINR(summary.totalDeclaredAmount);
    document.getElementById('sumEligibleAmount').textContent = window.formatINR(summary.totalEligibleAmount);
    document.getElementById('sumDisallowedAmount').textContent = window.formatINR(summary.totalDisallowedAmount);

    // Render Section Progress Meters
    const metersContainer = document.getElementById('statutoryMetersContainer');
    if (!metersContainer) return;

    metersContainer.innerHTML = '';
    summary.sectionSummaries.forEach(sec => {
        const cap = Number(sec.statutoryCap || 0);
        const declared = Number(sec.declaredAmount || 0);
        const eligible = Number(sec.eligibleAmount || 0);

        let percentage = cap > 0 ? Math.min(100, Math.round((eligible / cap) * 100)) : 100;
        let fillClass = 'success';
        if (percentage >= 100) fillClass = 'warning';

        const div = document.createElement('div');
        div.className = 'cap-meter-container';
        div.innerHTML = `
            <div class="cap-meter-header">
                <span>${sec.sectionName} (${sec.sectionCode})</span>
                <span>${window.formatINR(eligible)} / ${cap > 0 ? window.formatINR(cap) : 'Uncapped'} (${percentage}%)</span>
            </div>
            <div class="progress-bar-track">
                <div class="progress-bar-fill ${fillClass}" style="width: ${percentage}%"></div>
            </div>
        `;
        metersContainer.appendChild(div);
    });
}

async function handleAddDeduction(e) {
    e.preventDefault();
    const btn = document.getElementById('saveDeductionBtn');
    btn.disabled = true;

    try {
        const payload = {
            financialYear: document.getElementById('deductionFinancialYear').value,
            categoryId: Number(document.getElementById('deductionCategoryId').value),
            investmentName: document.getElementById('deductionInvestmentName').value.trim(),
            description: document.getElementById('deductionDescription').value.trim(),
            investmentDate: document.getElementById('deductionDate').value || null,
            declaredAmount: Number(document.getElementById('deductionDeclaredAmount').value),
            notes: document.getElementById('deductionNotes').value.trim()
        };

        const res = await window.api.post('/api/v1/deductions', payload);
        if (res && res.data) {
            window.showToast('Deduction claim recorded and verified against limits', 'success');
            closeModal('addDeductionModal');
            document.getElementById('addDeductionForm').reset();
            loadDeductions();
        }
    } catch (err) {
        window.showToast(err.message || 'Failed to save deduction', 'danger');
    } finally {
        btn.disabled = false;
    }
}

window.deleteDeduction = async function(id) {
    if (!confirm('Are you sure you want to delete this deduction claim?')) return;
    try {
        await window.api.delete(`/api/v1/deductions/${id}`);
        window.showToast('Deduction claim deleted', 'info');
        loadDeductions();
    } catch (err) {
        window.showToast(err.message || 'Failed to delete deduction', 'danger');
    }
};

function debounce(func, wait) {
    let timeout;
    return function executedFunction(...args) {
        const later = () => {
            clearTimeout(timeout);
            func(...args);
        };
        clearTimeout(timeout);
        timeout = setTimeout(later, wait);
    };
}

function escapeHtml(str) {
    if (!str) return '';
    return str.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
}

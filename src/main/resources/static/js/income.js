/**
 * TaxEase Income Management Module.
 */

let incomePieChart = null;

document.addEventListener('DOMContentLoaded', () => {
    loadIncomeCategories();
    loadIncomes();

    const addIncomeForm = document.getElementById('addIncomeForm');
    if (addIncomeForm) {
        addIncomeForm.addEventListener('submit', handleAddIncome);
    }

    const fyFilter = document.getElementById('incomeFyFilter');
    if (fyFilter) fyFilter.addEventListener('change', loadIncomes);

    const searchInput = document.getElementById('incomeSearchInput');
    if (searchInput) searchInput.addEventListener('input', debounce(loadIncomes, 300));
});

async function loadIncomeCategories() {
    try {
        const response = await window.api.get('/api/v1/incomes/categories');
        const select = document.getElementById('incomeCategoryId');
        if (select && response && response.data) {
            select.innerHTML = '<option value="">Select Category...</option>';
            response.data.forEach(cat => {
                select.innerHTML += `<option value="${cat.id}">${cat.categoryName} (${cat.categoryCode})</option>`;
            });
        }
    } catch (e) {
        console.error('Failed to load categories:', e);
    }
}

async function loadIncomes() {
    const fy = document.getElementById('incomeFyFilter')?.value || '2024-25';
    const search = document.getElementById('incomeSearchInput')?.value || '';

    try {
        let endpoint = `/api/v1/incomes?financialYear=${encodeURIComponent(fy)}`;
        if (search) endpoint += `&search=${encodeURIComponent(search)}`;

        const [incomesRes, summaryRes] = await Promise.all([
            window.api.get(endpoint),
            window.api.get(`/api/v1/incomes/summary?financialYear=${encodeURIComponent(fy)}`)
        ]);

        if (incomesRes && incomesRes.data) {
            renderIncomeTable(incomesRes.data);
        }

        if (summaryRes && summaryRes.data) {
            renderIncomeSummary(summaryRes.data);
        }
    } catch (err) {
        console.error('Failed to load incomes:', err);
    }
}

function renderIncomeTable(incomes) {
    const tbody = document.getElementById('incomeTableBody');
    if (!tbody) return;

    tbody.innerHTML = '';
    if (!incomes || incomes.length === 0) {
        tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">No income entries found. Click "+ Add Income" to record one.</td></tr>';
        return;
    }

    incomes.forEach(item => {
        const tr = document.createElement('tr');
        tr.innerHTML = `
            <td>
                <span class="font-bold">${escapeHtml(item.sourceName)}</span>
                ${item.description ? `<div class="text-muted" style="font-size:0.8rem">${escapeHtml(item.description)}</div>` : ''}
            </td>
            <td><span class="badge badge-secondary">${escapeHtml(item.categoryName || item.categoryCode)}</span></td>
            <td>${item.incomeDate || '-'}</td>
            <td class="font-bold">${window.formatINR(item.grossAmount)}</td>
            <td class="text-emerald font-bold">${window.formatINR(item.exemptAmount)}</td>
            <td class="font-bold">${window.formatINR(item.taxableAmount)}</td>
            <td>
                <button class="btn btn-sm btn-secondary" onclick="deleteIncome(${item.id})">🗑️</button>
            </td>
        `;
        tbody.appendChild(tr);
    });
}

function renderIncomeSummary(summary) {
    document.getElementById('sumGrossIncome').textContent = window.formatINR(summary.totalGrossIncome);
    document.getElementById('sumExemptIncome').textContent = window.formatINR(summary.totalExemptIncome);
    document.getElementById('sumTaxableIncome').textContent = window.formatINR(summary.totalTaxableIncome);
    document.getElementById('sumTotalEntries').textContent = summary.totalIncomeEntries || 0;

    // Render chart
    const canvas = document.getElementById('incomeCategoryChart');
    if (!canvas) return;

    const labels = summary.categorySummaries.map(c => c.categoryName);
    const data = summary.categorySummaries.map(c => Number(c.grossAmount));

    const ctx = canvas.getContext('2d');
    if (incomePieChart) incomePieChart.destroy();

    incomePieChart = new Chart(ctx, {
        type: 'pie',
        data: {
            labels: labels.length ? labels : ['No Income'],
            datasets: [{
                data: data.length ? data : [1],
                backgroundColor: ['#3b82f6', '#10b981', '#f59e0b', '#8b5cf6', '#ec4899', '#64748b']
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: { position: 'right', labels: { boxWidth: 12 } }
            }
        }
    });
}

async function handleAddIncome(e) {
    e.preventDefault();
    const btn = document.getElementById('saveIncomeBtn');
    btn.disabled = true;

    try {
        const payload = {
            financialYear: document.getElementById('incomeFinancialYear').value,
            categoryId: Number(document.getElementById('incomeCategoryId').value),
            sourceName: document.getElementById('incomeSourceName').value.trim(),
            description: document.getElementById('incomeDescription').value.trim(),
            incomeDate: document.getElementById('incomeDate').value || null,
            grossAmount: Number(document.getElementById('incomeGrossAmount').value),
            exemptAmount: Number(document.getElementById('incomeExemptAmount').value || 0),
            notes: document.getElementById('incomeNotes').value.trim()
        };

        const res = await window.api.post('/api/v1/incomes', payload);
        if (res && res.data) {
            window.showToast('Income entry recorded successfully', 'success');
            closeModal('addIncomeModal');
            document.getElementById('addIncomeForm').reset();
            loadIncomes();
        }
    } catch (err) {
        window.showToast(err.message || 'Failed to save income', 'danger');
    } finally {
        btn.disabled = false;
    }
}

window.deleteIncome = async function(id) {
    if (!confirm('Are you sure you want to delete this income entry?')) return;
    try {
        await window.api.delete(`/api/v1/incomes/${id}`);
        window.showToast('Income entry deleted', 'info');
        loadIncomes();
    } catch (err) {
        window.showToast(err.message || 'Failed to delete income', 'danger');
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

window.openModal = function(id) {
    const el = document.getElementById(id);
    if (el) el.classList.add('show');
};

window.closeModal = function(id) {
    const el = document.getElementById(id);
    if (el) el.classList.remove('show');
};

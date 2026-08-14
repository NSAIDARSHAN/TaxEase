/**
 * TaxEase Complete User Dashboard Module.
 * Integrates real backend data, animated financial metrics, and Chart.js analytics.
 */

let incomeChartInstance = null;
let deductionChartInstance = null;
let trendChartInstance = null;

document.addEventListener('DOMContentLoaded', async () => {
    // 1. Set Welcome Header
    const user = window.api.getCurrentUser();
    const welcomeEl = document.getElementById('welcomeHeading');
    if (welcomeEl && user) {
        welcomeEl.textContent = `Welcome back, ${user.fullName || 'Taxpayer'}`;
    }

    // 2. Bind Financial Year Switcher
    const fySelect = document.getElementById('dashboardFySelect');
    if (fySelect) {
        fySelect.addEventListener('change', () => loadCompleteDashboard(fySelect.value));
    }

    // 3. Initial Load
    const currentFy = fySelect ? fySelect.value : '2024-25';
    await loadCompleteDashboard(currentFy);
});

async function loadCompleteDashboard(financialYear) {
    try {
        // Fetch real data in parallel from backend APIs
        const [incomeSummaryRes, deductionSummaryRes, historyRes, allHistoryRes] = await Promise.all([
            window.api.get(`/api/v1/incomes/summary?financialYear=${encodeURIComponent(financialYear)}`).catch(() => null),
            window.api.get(`/api/v1/deductions/summary?financialYear=${encodeURIComponent(financialYear)}`).catch(() => null),
            window.api.get(`/api/tax/history?financialYear=${encodeURIComponent(financialYear)}`).catch(() => null),
            window.api.get(`/api/tax/history`).catch(() => null)
        ]);

        const incomeData = incomeSummaryRes?.data;
        const deductionData = deductionSummaryRes?.data;
        const calcs = historyRes?.data || [];
        const allCalcs = allHistoryRes?.data || [];

        const grossIncome = Number(incomeData?.totalGrossIncome || 0);
        const exemptIncome = Number(incomeData?.totalExemptIncome || 0);
        const eligibleDeductions = Number(deductionData?.totalEligibleAmount || 0);
        const declaredDeductions = Number(deductionData?.totalDeclaredAmount || 0);

        // 1. Update Financial Stat Cards with Animated Numbers
        animateValue('dashGrossIncome', 0, grossIncome, 800);
        animateValue('dashEligibleDeductions', 0, eligibleDeductions, 800);

        // 2. Resolve Taxable Base, Tax, and Selected Regime
        let latestCalc = calcs.length > 0 ? calcs[0] : null;
        let taxableBase = 0;
        let estimatedTax = 0;
        let selectedRegime = 'No Data';

        if (latestCalc) {
            taxableBase = Number(latestCalc.taxableIncome || 0);
            estimatedTax = Number(latestCalc.totalTaxPayable || 0);
            selectedRegime = latestCalc.regime === 'NEW_REGIME' ? 'New Regime (115BAC)' : 'Old Regime';

            renderLastCalculationBanner(latestCalc);
        } else if (grossIncome > 0) {
            // Live Simulation if user entered income/deductions but hasn't saved calculation yet
            const simRes = await window.api.post('/api/tax/compare', {
                financialYear: financialYear,
                grossSalary: grossIncome,
                section80C: eligibleDeductions,
                saveComparison: false
            }).catch(() => null);

            if (simRes && simRes.data) {
                const rec = simRes.data.recommendedRegime;
                const recData = rec === 'NEW_REGIME' ? simRes.data.newRegime : simRes.data.oldRegime;
                taxableBase = Number(recData.taxableIncome || 0);
                estimatedTax = Number(recData.finalEstimatedLiability || 0);
                selectedRegime = rec === 'NEW_REGIME' ? 'New Regime (Simulated)' : 'Old Regime (Simulated)';
                
                renderSimulationBanner(simRes.data);
            }
        } else {
            renderEmptyCalculationBanner();
        }

        animateValue('dashTaxableIncome', 0, taxableBase, 800);
        animateValue('dashEstimatedTax', 0, estimatedTax, 800);
        
        const regimeEl = document.getElementById('dashSelectedRegime');
        if (regimeEl) regimeEl.textContent = selectedRegime;

        // 3. Render Chart.js Visualizations
        renderIncomeBreakdownChart(incomeData);
        renderDeductionBreakdownChart(deductionData);
        renderTaxTrendChart(calcs, allCalcs, grossIncome, estimatedTax);

        // 4. Render Recent Assessments Table
        renderRecentCalculationsTable(calcs);

        // 5. Render Recent Activity Feed
        renderRecentActivityFeed(incomeData, deductionData, calcs);

    } catch (err) {
        console.error('Failed to load dashboard:', err);
    }
}

/* -------------------------------------------------------------------------- */
/* Visualizations (Chart.js)                                                  */
/* -------------------------------------------------------------------------- */

function renderIncomeBreakdownChart(incomeData) {
    const canvas = document.getElementById('dashIncomeChart');
    if (!canvas) return;
    const ctx = canvas.getContext('2d');

    if (incomeChartInstance) incomeChartInstance.destroy();

    const categories = incomeData?.categorySummaries || [];
    const validCats = categories.filter(c => Number(c.grossAmount) > 0);

    if (validCats.length === 0) {
        document.getElementById('incomeChartEmpty').style.display = 'flex';
        canvas.style.display = 'none';
        return;
    }

    document.getElementById('incomeChartEmpty').style.display = 'none';
    canvas.style.display = 'block';

    const labels = validCats.map(c => c.categoryName);
    const values = validCats.map(c => Number(c.grossAmount));

    incomeChartInstance = new Chart(ctx, {
        type: 'doughnut',
        data: {
            labels: labels,
            datasets: [{
                data: values,
                backgroundColor: ['#1e3a8a', '#0369a1', '#15803d', '#b45309', '#64748b'],
                borderWidth: 1,
                borderColor: '#ffffff'
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: {
                    position: 'bottom',
                    labels: { boxWidth: 10, font: { family: "'Inter', sans-serif", size: 11 } }
                },
                tooltip: {
                    callbacks: {
                        label: (ctx) => ` ${ctx.label}: ${window.formatINR(ctx.raw)}`
                    }
                }
            },
            cutout: '65%'
        }
    });
}

function renderDeductionBreakdownChart(deductionData) {
    const canvas = document.getElementById('dashDeductionChart');
    if (!canvas) return;
    const ctx = canvas.getContext('2d');

    if (deductionChartInstance) deductionChartInstance.destroy();

    const sections = deductionData?.sectionSummaries || [];
    const validSecs = sections.filter(s => Number(s.eligibleAmount) > 0);

    if (validSecs.length === 0) {
        document.getElementById('deductionChartEmpty').style.display = 'flex';
        canvas.style.display = 'none';
        return;
    }

    document.getElementById('deductionChartEmpty').style.display = 'none';
    canvas.style.display = 'block';

    const labels = validSecs.map(s => `${s.sectionCode} (${s.sectionName})`);
    const values = validSecs.map(s => Number(s.eligibleAmount));

    deductionChartInstance = new Chart(ctx, {
        type: 'doughnut',
        data: {
            labels: labels,
            datasets: [{
                data: values,
                backgroundColor: ['#15803d', '#0284c7', '#7c3aed', '#d97706', '#475569'],
                borderWidth: 1,
                borderColor: '#ffffff'
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: {
                    position: 'bottom',
                    labels: { boxWidth: 10, font: { family: "'Inter', sans-serif", size: 11 } }
                },
                tooltip: {
                    callbacks: {
                        label: (ctx) => ` ${ctx.label}: ${window.formatINR(ctx.raw)}`
                    }
                }
            },
            cutout: '65%'
        }
    });
}

function renderTaxTrendChart(currentCalcs, allCalcs, grossIncome, currentTax) {
    const canvas = document.getElementById('dashTrendChart');
    if (!canvas) return;
    const ctx = canvas.getContext('2d');

    if (trendChartInstance) trendChartInstance.destroy();

    // Group calculations by FY or show dual regime comparison
    let labels = [];
    let taxData = [];
    let incomeData = [];

    if (allCalcs.length > 0) {
        const fyMap = {};
        allCalcs.forEach(c => {
            if (!fyMap[c.financialYear]) {
                fyMap[c.financialYear] = { tax: Number(c.totalTaxPayable), income: Number(c.grossIncome) };
            }
        });
        labels = Object.keys(fyMap).sort();
        taxData = labels.map(k => fyMap[k].tax);
        incomeData = labels.map(k => fyMap[k].income);
    } else if (grossIncome > 0) {
        labels = ['Current Assessment'];
        taxData = [currentTax];
        incomeData = [grossIncome];
    } else {
        document.getElementById('trendChartEmpty').style.display = 'flex';
        canvas.style.display = 'none';
        return;
    }

    document.getElementById('trendChartEmpty').style.display = 'none';
    canvas.style.display = 'block';

    trendChartInstance = new Chart(ctx, {
        type: 'bar',
        data: {
            labels: labels,
            datasets: [
                {
                    label: 'Gross Income',
                    data: incomeData,
                    backgroundColor: '#cbd5e1',
                    borderRadius: 3
                },
                {
                    label: 'Estimated Tax Liability',
                    data: taxData,
                    backgroundColor: '#1e3a8a',
                    borderRadius: 3
                }
            ]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: {
                    position: 'top',
                    labels: { boxWidth: 10, font: { family: "'Inter', sans-serif", size: 11 } }
                },
                tooltip: {
                    callbacks: {
                        label: (ctx) => ` ${ctx.dataset.label}: ${window.formatINR(ctx.raw)}`
                    }
                }
            },
            scales: {
                y: {
                    ticks: {
                        callback: function(value) {
                            return '₹' + (value >= 100000 ? (value / 100000).toFixed(1) + 'L' : value);
                        },
                        font: { size: 10 }
                    }
                },
                x: {
                    ticks: { font: { size: 11 } }
                }
            }
        }
    });
}

/* -------------------------------------------------------------------------- */
/* Tables and Banners                                                         */
/* -------------------------------------------------------------------------- */

function renderLastCalculationBanner(calc) {
    const banner = document.getElementById('lastCalcBanner');
    if (!banner) return;

    banner.className = 'alert alert-info';
    banner.style.display = 'block';
    banner.innerHTML = `
        <div style="width: 100%; display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 0.5rem;">
            <div>
                <strong>Latest Assessment: #${calc.calculationId} (${calc.financialYear})</strong> —
                ${calc.regime === 'NEW_REGIME' ? 'New Tax Regime' : 'Old Tax Regime'} computed at <strong>${window.formatINR(calc.totalTaxPayable)}</strong> (Effective Rate: ${calc.effectiveTaxRate}%).
            </div>
            <a href="/calculation-details.html?uuid=${calc.uuid}" class="btn btn-sm btn-outline" style="background:#fff;">View Detailed Breakdown →</a>
        </div>
    `;
}

function renderSimulationBanner(simData) {
    const banner = document.getElementById('lastCalcBanner');
    if (!banner) return;

    banner.className = 'alert alert-success';
    banner.style.display = 'block';
    banner.innerHTML = `
        <div style="width: 100%; display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 0.5rem;">
            <div>
                <strong>Simulation: ${simData.recommendationMessage}</strong>
            </div>
            <a href="/comparison.html" class="btn btn-sm btn-primary">Open Optimizer →</a>
        </div>
    `;
}

function renderEmptyCalculationBanner() {
    const banner = document.getElementById('lastCalcBanner');
    if (!banner) return;

    banner.className = 'alert alert-secondary';
    banner.style.display = 'block';
    banner.innerHTML = `
        <div style="width: 100%; display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 0.5rem;">
            <div>
                <strong>No assessment computed yet.</strong> Record your salary and investment proofs or launch the Tax Calculator.
            </div>
            <a href="/calculator.html" class="btn btn-sm btn-primary">Compute Tax Now →</a>
        </div>
    `;
}

function renderRecentCalculationsTable(calculations) {
    const tbody = document.getElementById('recentCalcsTableBody');
    if (!tbody) return;

    tbody.innerHTML = '';
    if (!calculations || calculations.length === 0) {
        tbody.innerHTML = `
            <tr>
                <td colspan="6" class="text-center py-4">
                    <div class="empty-state">
                        <div class="empty-state-icon">🧮</div>
                        <div class="empty-state-title">No Saved Assessments</div>
                        <p style="font-size:0.8125rem; margin-bottom:0.75rem;">Calculations saved via the Tax Calculator or Regime Optimizer will appear here.</p>
                        <a href="/calculator.html" class="btn btn-sm btn-primary">Start New Calculation</a>
                    </div>
                </td>
            </tr>
        `;
        return;
    }

    calculations.slice(0, 5).forEach(calc => {
        const tr = document.createElement('tr');
        const calcDate = new Date(calc.createdAt).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
        tr.innerHTML = `
            <td><span class="mono font-bold" style="font-size:0.8125rem">#${calc.calculationId}</span></td>
            <td><span class="font-bold">${calc.financialYear}</span></td>
            <td><span class="badge ${calc.regime === 'NEW_REGIME' ? 'badge-primary' : 'badge-secondary'}">${calc.regime}</span></td>
            <td class="text-end">${window.formatINR(calc.grossIncome)}</td>
            <td class="text-end font-bold text-primary">${window.formatINR(calc.totalTaxPayable)}</td>
            <td style="font-size:0.8125rem; color:var(--text-subtle);">${calcDate}</td>
            <td>
                <a href="/calculation-details.html?uuid=${calc.uuid}" class="btn btn-sm btn-outline">Details →</a>
            </td>
        `;
        tbody.appendChild(tr);
    });
}

function renderRecentActivityFeed(incomeData, deductionData, calcs) {
    const container = document.getElementById('activityFeedContainer');
    if (!container) return;

    container.innerHTML = '';
    const activities = [];

    if (calcs && calcs.length > 0) {
        calcs.slice(0, 2).forEach(c => {
            activities.push({
                icon: '🧮',
                title: `Tax Assessment #${c.calculationId} (${c.regime})`,
                subtitle: `Computed tax liability of ${window.formatINR(c.totalTaxPayable)} on ${new Date(c.createdAt).toLocaleDateString('en-IN')}`
            });
        });
    }

    if (incomeData && Number(incomeData.totalGrossIncome) > 0) {
        activities.push({
            icon: '💼',
            title: `${incomeData.totalIncomeEntries || 1} Income Stream(s) Recorded`,
            subtitle: `Total Gross Income across recorded heads: ${window.formatINR(incomeData.totalGrossIncome)}`
        });
    }

    if (deductionData && Number(deductionData.totalEligibleAmount) > 0) {
        activities.push({
            icon: '🛡️',
            title: `Chapter VI-A Investments Verified`,
            subtitle: `${window.formatINR(deductionData.totalEligibleAmount)} eligible out of ${window.formatINR(deductionData.totalDeclaredAmount)} declared`
        });
    }

    if (activities.length === 0) {
        container.innerHTML = `
            <div class="empty-state" style="padding: 1.5rem 0;">
                <div class="empty-state-icon">📜</div>
                <div class="empty-state-title">No Recent Activity</div>
                <p style="font-size:0.8125rem;">Start by adding an income stream or running a tax calculation.</p>
            </div>
        `;
        return;
    }

    activities.forEach(act => {
        const div = document.createElement('div');
        div.style.display = 'flex';
        div.style.gap = '0.75rem';
        div.style.alignItems = 'flex-start';
        div.style.padding = '0.65rem 0';
        div.style.borderBottom = '1px solid var(--border-light)';
        div.innerHTML = `
            <div style="font-size:1.15rem; line-height:1;">${act.icon}</div>
            <div>
                <div class="font-bold" style="font-size:0.8125rem;">${escapeHtml(act.title)}</div>
                <div class="text-muted" style="font-size:0.75rem;">${escapeHtml(act.subtitle)}</div>
            </div>
        `;
        container.appendChild(div);
    });
}

/* -------------------------------------------------------------------------- */
/* Subtle Number Count-Up Animation                                           */
/* -------------------------------------------------------------------------- */

function animateValue(elementId, start, end, duration) {
    const el = document.getElementById(elementId);
    if (!el) return;

    if (end === 0 || window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
        el.textContent = window.formatINR(end);
        return;
    }

    let startTimestamp = null;
    const step = (timestamp) => {
        if (!startTimestamp) startTimestamp = timestamp;
        const progress = Math.min((timestamp - startTimestamp) / duration, 1);
        const current = start + (end - start) * easeOutQuad(progress);
        el.textContent = window.formatINR(current);
        if (progress < 1) {
            window.requestAnimationFrame(step);
        } else {
            el.textContent = window.formatINR(end);
        }
    };
    window.requestAnimationFrame(step);
}

function easeOutQuad(x) {
    return 1 - (1 - x) * (1 - x);
}

function escapeHtml(str) {
    if (!str) return '';
    return str.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
}

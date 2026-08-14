/**
 * TaxEase Interactive Tax Calculator Module.
 */

let calculationChart = null;

document.addEventListener('DOMContentLoaded', () => {
    const calcForm = document.getElementById('taxCalcForm');
    if (!calcForm) return;

    calcForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        await performTaxCalculation();
    });

    // Auto-calculate on regime or financial year change
    const regimeSelect = document.getElementById('regime');
    const fySelect = document.getElementById('financialYear');
    if (regimeSelect) regimeSelect.addEventListener('change', performTaxCalculation);
    if (fySelect) fySelect.addEventListener('change', performTaxCalculation);

    // Initial calculation on load if values present
    performTaxCalculation();
});

async function performTaxCalculation() {
    const btn = document.getElementById('calcSubmitBtn');
    if (btn) {
        btn.disabled = true;
        btn.innerHTML = 'Computing...';
    }

    try {
        const payload = {
            financialYear: document.getElementById('financialYear')?.value || '2024-25',
            regime: document.getElementById('regime')?.value || 'NEW_REGIME',
            ageCategory: document.getElementById('ageCategory')?.value || 'GENERAL',
            grossSalary: Number(document.getElementById('grossSalary')?.value || 0),
            basicSalary: Number(document.getElementById('basicSalary')?.value || 0),
            hraReceived: Number(document.getElementById('hraReceived')?.value || 0),
            rentPaid: Number(document.getElementById('rentPaid')?.value || 0),
            isMetroCity: document.getElementById('isMetroCity')?.checked || false,
            incomeFromOtherSources: Number(document.getElementById('incomeFromOtherSources')?.value || 0),
            savingsInterestIncome: Number(document.getElementById('savingsInterestIncome')?.value || 0),
            housePropertyIncomeLoss: Number(document.getElementById('housePropertyIncomeLoss')?.value || 0),
            shortTermCapitalGains: Number(document.getElementById('shortTermCapitalGains')?.value || 0),
            longTermCapitalGains: Number(document.getElementById('longTermCapitalGains')?.value || 0),
            section80C: Number(document.getElementById('section80C')?.value || 0),
            section80CCD1B: Number(document.getElementById('section80CCD1B')?.value || 0),
            section80D: Number(document.getElementById('section80D')?.value || 0),
            section80DParents: Number(document.getElementById('section80DParents')?.value || 0),
            isParentsSeniorCitizen: document.getElementById('isParentsSeniorCitizen')?.checked || false,
            section80E: Number(document.getElementById('section80E')?.value || 0),
            section80G: Number(document.getElementById('section80G')?.value || 0),
            section80TTA: Number(document.getElementById('section80TTA')?.value || 0),
            homeLoanInterest24B: Number(document.getElementById('homeLoanInterest24B')?.value || 0),
            saveCalculation: window.api.isAuthenticated()
        };

        const response = await window.api.post('/api/tax/calculate', payload);
        if (response && response.data) {
            renderCalculationResult(response.data);
        }
    } catch (err) {
        console.error('Calculation failed:', err);
        window.showToast(err.message || 'Tax calculation failed', 'danger');
    } finally {
        if (btn) {
            btn.disabled = false;
            btn.innerHTML = 'Calculate Tax Liability';
        }
    }
}

function renderCalculationResult(result) {
    const resultsContainer = document.getElementById('calcResultsArea');
    if (!resultsContainer) return;
    resultsContainer.style.display = 'block';
    resultsContainer.classList.remove('result-card-highlight');
    void resultsContainer.offsetWidth; // trigger reflow
    resultsContainer.classList.add('result-card-highlight');

    // Summary numbers
    document.getElementById('resTotalIncome').textContent = window.formatINR(result.totalIncome);
    document.getElementById('resStdDeduction').textContent = window.formatINR(result.standardDeduction);
    document.getElementById('resTotalDeductions').textContent = window.formatINR(result.totalDeductions);
    document.getElementById('resNetTaxable').textContent = window.formatINR(result.taxableIncome);
    document.getElementById('resGrossTax').textContent = window.formatINR(result.taxBeforeApplicableComponents);
    document.getElementById('resRebate87A').textContent = window.formatINR(result.applicableComponents?.rebate87A || 0);
    document.getElementById('resCess').textContent = window.formatINR(result.applicableComponents?.healthAndEducationCess || 0);
    document.getElementById('resFinalTax').textContent = window.formatINR(result.finalEstimatedLiability);
    document.getElementById('resEffectiveRate').textContent = (result.effectiveTaxRate || 0) + '%';

    // Slab breakdown list
    const slabBody = document.getElementById('slabBreakdownBody');
    if (slabBody) {
        slabBody.innerHTML = '';
        if (result.slabWiseCalculation && result.slabWiseCalculation.length > 0) {
            result.slabWiseCalculation.forEach(slab => {
                const tr = document.createElement('tr');
                tr.innerHTML = `
                    <td>${slab.slabRange}</td>
                    <td class="text-center font-bold">${slab.ratePercentage}%</td>
                    <td>${window.formatINR(slab.taxableAmountInSlab)}</td>
                    <td class="font-bold text-end">${window.formatINR(slab.taxInSlab)}</td>
                `;
                slabBody.appendChild(tr);
            });
        } else {
            slabBody.innerHTML = '<tr><td colspan="4" class="text-center text-muted">Income within basic exemption threshold. ₹0 Tax.</td></tr>';
        }
    }

    // Render Chart.js
    renderTaxPieChart(result);
}

function renderTaxPieChart(result) {
    const canvas = document.getElementById('taxBreakdownChart');
    if (!canvas) return;

    const ctx = canvas.getContext('2d');
    if (calculationChart) {
        calculationChart.destroy();
    }

    const gross = Number(result.totalIncome || 0);
    const tax = Number(result.finalEstimatedLiability || 0);
    const deductions = Number(result.totalDeductions || 0) + Number(result.standardDeduction || 0);
    const netTakeHome = Math.max(0, gross - tax);

    calculationChart = new Chart(ctx, {
        type: 'doughnut',
        data: {
            labels: ['Take-Home Net', 'Tax Liability', 'Exemptions & Deductions'],
            datasets: [{
                data: [netTakeHome, tax, deductions],
                backgroundColor: ['#10b981', '#ef4444', '#3b82f6'],
                borderWidth: 2,
                borderColor: '#ffffff'
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: {
                    position: 'bottom',
                    labels: {
                        boxWidth: 12,
                        font: { family: "'Plus Jakarta Sans', sans-serif", size: 12 }
                    }
                },
                tooltip: {
                    callbacks: {
                        label: function(context) {
                            return ` ${context.label}: ${window.formatINR(context.raw)}`;
                        }
                    }
                }
            },
            cutout: '70%'
        }
    });
}

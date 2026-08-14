/**
 * TaxEase Side-by-Side Tax Regime Comparison Module.
 */

let comparisonBarChart = null;

document.addEventListener('DOMContentLoaded', () => {
    const compareForm = document.getElementById('compareForm');
    if (!compareForm) return;

    compareForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        await performRegimeComparison();
    });

    // Auto calculate on financial year change
    const fySelect = document.getElementById('financialYear');
    if (fySelect) fySelect.addEventListener('change', performRegimeComparison);

    // Initial run
    performRegimeComparison();
});

async function performRegimeComparison() {
    const btn = document.getElementById('compareSubmitBtn');
    if (btn) {
        btn.disabled = true;
        btn.innerHTML = 'Analyzing Regimes...';
    }

    try {
        const payload = {
            financialYear: document.getElementById('financialYear')?.value || '2024-25',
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
            saveComparison: window.api.isAuthenticated()
        };

        const response = await window.api.post('/api/tax/compare', payload);
        if (response && response.data) {
            renderComparisonResult(response.data);
        }
    } catch (err) {
        console.error('Comparison failed:', err);
        window.showToast(err.message || 'Regime comparison failed', 'danger');
    } finally {
        if (btn) {
            btn.disabled = false;
            btn.innerHTML = 'Compare Regimes';
        }
    }
}

function renderComparisonResult(data) {
    const area = document.getElementById('comparisonResultsArea');
    if (!area) return;
    area.style.display = 'block';

    const newReg = data.newRegime;
    const oldReg = data.oldRegime;

    // Recommendation Banner
    const recBanner = document.getElementById('recommendationBanner');
    const recText = document.getElementById('recommendationText');
    const savingsAmount = document.getElementById('savingsAmount');

    if (recText) recText.textContent = data.recommendationMessage;
    if (savingsAmount) savingsAmount.textContent = window.formatINR(data.taxSavings);

    // Cards highlight
    const newCard = document.getElementById('newRegimeCard');
    const oldCard = document.getElementById('oldRegimeCard');
    if (newCard) newCard.classList.remove('recommended');
    if (oldCard) oldCard.classList.remove('recommended');

    if (data.recommendedRegime === 'NEW_REGIME' && newCard) {
        newCard.classList.add('recommended');
    } else if (data.recommendedRegime === 'OLD_REGIME' && oldCard) {
        oldCard.classList.add('recommended');
    }

    // Populate New Regime Figures
    document.getElementById('newGross').textContent = window.formatINR(newReg.totalIncome);
    document.getElementById('newStdDed').textContent = window.formatINR(newReg.standardDeduction);
    document.getElementById('newDeductions').textContent = window.formatINR(newReg.totalDeductions);
    document.getElementById('newTaxable').textContent = window.formatINR(newReg.taxableIncome);
    document.getElementById('newGrossTax').textContent = window.formatINR(newReg.taxBeforeApplicableComponents);
    document.getElementById('newRebate').textContent = window.formatINR(newReg.applicableComponents?.rebate87A || 0);
    document.getElementById('newCess').textContent = window.formatINR(newReg.applicableComponents?.healthAndEducationCess || 0);
    document.getElementById('newFinalTax').textContent = window.formatINR(newReg.finalEstimatedLiability);
    document.getElementById('newEffRate').textContent = (newReg.effectiveTaxRate || 0) + '%';

    // Populate Old Regime Figures
    document.getElementById('oldGross').textContent = window.formatINR(oldReg.totalIncome);
    document.getElementById('oldStdDed').textContent = window.formatINR(oldReg.standardDeduction);
    document.getElementById('oldDeductions').textContent = window.formatINR(oldReg.totalDeductions);
    document.getElementById('oldTaxable').textContent = window.formatINR(oldReg.taxableIncome);
    document.getElementById('oldGrossTax').textContent = window.formatINR(oldReg.taxBeforeApplicableComponents);
    document.getElementById('oldRebate').textContent = window.formatINR(oldReg.applicableComponents?.rebate87A || 0);
    document.getElementById('oldCess').textContent = window.formatINR(oldReg.applicableComponents?.healthAndEducationCess || 0);
    document.getElementById('oldFinalTax').textContent = window.formatINR(oldReg.finalEstimatedLiability);
    document.getElementById('oldEffRate').textContent = (oldReg.effectiveTaxRate || 0) + '%';

    // Disclaimer
    const discEl = document.getElementById('statutoryDisclaimer');
    if (discEl) discEl.textContent = data.disclaimer;

    // Render Comparison Bar Chart
    renderComparativeBarChart(newReg, oldReg);
}

function renderComparativeBarChart(newReg, oldReg) {
    const canvas = document.getElementById('comparisonChart');
    if (!canvas) return;

    const ctx = canvas.getContext('2d');
    if (comparisonBarChart) {
        comparisonBarChart.destroy();
    }

    comparisonBarChart = new Chart(ctx, {
        type: 'bar',
        data: {
            labels: ['Total Deductions Claimed', 'Net Taxable Income', 'Final Tax Liability'],
            datasets: [
                {
                    label: 'New Tax Regime (Sec 115BAC)',
                    data: [
                        Number(newReg.totalDeductions || 0) + Number(newReg.standardDeduction || 0),
                        Number(newReg.taxableIncome || 0),
                        Number(newReg.finalEstimatedLiability || 0)
                    ],
                    backgroundColor: '#3b82f6',
                    borderRadius: 6
                },
                {
                    label: 'Old Tax Regime (With Exemptions)',
                    data: [
                        Number(oldReg.totalDeductions || 0) + Number(oldReg.standardDeduction || 0),
                        Number(oldReg.taxableIncome || 0),
                        Number(oldReg.finalEstimatedLiability || 0)
                    ],
                    backgroundColor: '#9333ea',
                    borderRadius: 6
                }
            ]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: {
                    position: 'top',
                    labels: { font: { family: "'Plus Jakarta Sans', sans-serif", weight: 600 } }
                },
                tooltip: {
                    callbacks: {
                        label: function(context) {
                            return ` ${context.dataset.label}: ${window.formatINR(context.raw)}`;
                        }
                    }
                }
            },
            scales: {
                y: {
                    ticks: {
                        callback: function(value) {
                            return '₹' + (value >= 100000 ? (value / 100000).toFixed(1) + 'L' : value);
                        }
                    }
                }
            }
        }
    });
}

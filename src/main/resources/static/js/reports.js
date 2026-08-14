/**
 * TaxEase Professional Tax Calculation Summary & Statement Module.
 */

document.addEventListener('DOMContentLoaded', () => {
    // Populate user profile info in report
    const user = window.api.getCurrentUser();
    if (user) {
        document.getElementById('repTaxpayerName').textContent = user.fullName || 'Taxpayer';
        document.getElementById('repTaxpayerEmail').textContent = user.email || '-';
        document.getElementById('repTaxpayerPan').textContent = user.panNumber || 'Not Specified';
    }
    document.getElementById('repGenDate').textContent = new Date().toLocaleDateString('en-IN', {
        day: '2-digit', month: 'short', year: 'numeric'
    });

    loadComputationReport();

    const fySelect = document.getElementById('reportFyFilter');
    if (fySelect) {
        fySelect.addEventListener('change', loadComputationReport);
    }
});

async function loadComputationReport() {
    const fy = document.getElementById('reportFyFilter')?.value || '2024-25';
    document.getElementById('repFyDisplay').textContent = `Financial Year ${fy} (Assessment Year ${getAssessmentYear(fy)})`;

    try {
        const [incomeSummary, deductionSummary, historyRes] = await Promise.all([
            window.api.get(`/api/v1/incomes/summary?financialYear=${encodeURIComponent(fy)}`).catch(() => null),
            window.api.get(`/api/v1/deductions/summary?financialYear=${encodeURIComponent(fy)}`).catch(() => null),
            window.api.get(`/api/tax/history?financialYear=${encodeURIComponent(fy)}`).catch(() => null)
        ]);

        const grossSalary = Number(incomeSummary?.data?.totalGrossIncome || 0);
        const exemptIncome = Number(incomeSummary?.data?.totalExemptIncome || 0);
        const taxableBaseIncome = Number(incomeSummary?.data?.totalTaxableIncome || grossSalary);
        const eligibleDeductions = Number(deductionSummary?.data?.totalEligibleAmount || 0);

        // 1. Render Incomes Table
        const incomeBody = document.getElementById('reportIncomeBody');
        if (incomeBody) {
            incomeBody.innerHTML = '';
            if (incomeSummary?.data?.categorySummaries && incomeSummary.data.categorySummaries.length > 0) {
                incomeSummary.data.categorySummaries.forEach(cat => {
                    const tr = document.createElement('tr');
                    tr.innerHTML = `
                        <td>${escapeHtml(cat.categoryName)}</td>
                        <td class="text-end">${window.formatINR(cat.grossAmount)}</td>
                        <td class="text-end">${window.formatINR(cat.exemptAmount)}</td>
                        <td class="text-end font-bold">${window.formatINR(cat.taxableAmount)}</td>
                    `;
                    incomeBody.appendChild(tr);
                });
            } else {
                incomeBody.innerHTML = `
                    <tr>
                        <td>Income from Salaries</td>
                        <td class="text-end">${window.formatINR(grossSalary)}</td>
                        <td class="text-end">₹0.00</td>
                        <td class="text-end font-bold">${window.formatINR(grossSalary)}</td>
                    </tr>
                `;
            }
            document.getElementById('reportGtiTotal').textContent = window.formatINR(grossSalary);
        }

        // 2. Render Deductions Table
        const dedBody = document.getElementById('reportDeductionsBody');
        if (dedBody) {
            dedBody.innerHTML = '';
            if (deductionSummary?.data?.sectionSummaries && deductionSummary.data.sectionSummaries.length > 0) {
                deductionSummary.data.sectionSummaries.forEach(sec => {
                    const cap = sec.statutoryCap ? window.formatINR(sec.statutoryCap) : 'Uncapped';
                    const tr = document.createElement('tr');
                    tr.innerHTML = `
                        <td><span class="font-bold">${escapeHtml(sec.sectionCode)}</span></td>
                        <td>${escapeHtml(sec.sectionName)}</td>
                        <td class="text-end">${cap}</td>
                        <td class="text-end font-bold text-emerald">${window.formatINR(sec.eligibleAmount)}</td>
                    `;
                    dedBody.appendChild(tr);
                });
            } else {
                dedBody.innerHTML = `
                    <tr>
                        <td><span class="font-bold">80C</span></td>
                        <td>Life Insurance, PPF, EPF, ELSS</td>
                        <td class="text-end">₹1,50,000.00</td>
                        <td class="text-end font-bold text-emerald">${window.formatINR(Math.min(eligibleDeductions, 150000))}</td>
                    </tr>
                `;
            }
            document.getElementById('reportTotalDeductions').textContent = window.formatINR(eligibleDeductions);
        }

        // 3. Compute live comparative analysis
        const compRes = await window.api.post('/api/tax/compare', {
            financialYear: fy,
            grossSalary: grossSalary,
            section80C: eligibleDeductions,
            saveComparison: false
        }).catch(() => null);

        if (compRes && compRes.data) {
            const data = compRes.data;
            const newReg = data.newRegime;
            const oldReg = data.oldRegime;

            document.getElementById('repNewGross').textContent = window.formatINR(newReg.totalIncome);
            document.getElementById('repOldGross').textContent = window.formatINR(oldReg.totalIncome);

            document.getElementById('repNewStdDed').textContent = window.formatINR(newReg.standardDeduction);
            document.getElementById('repOldStdDed').textContent = window.formatINR(oldReg.standardDeduction);

            document.getElementById('repNewDeductions').textContent = window.formatINR(newReg.totalDeductions);
            document.getElementById('repOldDeductions').textContent = window.formatINR(oldReg.totalDeductions);

            document.getElementById('repNewTaxable').textContent = window.formatINR(newReg.taxableIncome);
            document.getElementById('repOldTaxable').textContent = window.formatINR(oldReg.taxableIncome);

            document.getElementById('repNewGrossTax').textContent = window.formatINR(newReg.taxBeforeApplicableComponents);
            document.getElementById('repOldGrossTax').textContent = window.formatINR(oldReg.taxBeforeApplicableComponents);

            document.getElementById('repNewRebate').textContent = window.formatINR(newReg.applicableComponents?.rebate87A || 0);
            document.getElementById('repOldRebate').textContent = window.formatINR(oldReg.applicableComponents?.rebate87A || 0);

            document.getElementById('repNewCess').textContent = window.formatINR(newReg.applicableComponents?.healthAndEducationCess || 0);
            document.getElementById('repOldCess').textContent = window.formatINR(oldReg.applicableComponents?.healthAndEducationCess || 0);

            document.getElementById('repNewFinalTax').textContent = window.formatINR(newReg.finalEstimatedLiability);
            document.getElementById('repOldFinalTax').textContent = window.formatINR(oldReg.finalEstimatedLiability);

            document.getElementById('repRecommendedRegimeBadge').textContent = `RECOMMENDED: ${data.recommendedRegime === 'NEW_REGIME' ? 'NEW TAX REGIME (115BAC)' : 'OLD TAX REGIME'}`;
            document.getElementById('repTaxSavingsText').textContent = `Estimated Tax Savings: ${window.formatINR(data.taxSavings)}`;

            // 4. Render Slab-wise breakdown of the recommended regime
            renderReportSlabs(data.recommendedRegime === 'NEW_REGIME' ? newReg : oldReg);
        }

    } catch (err) {
        console.error('Failed to generate report:', err);
    }
}

function renderReportSlabs(regResult) {
    const slabBody = document.getElementById('reportSlabsBody');
    if (!slabBody) return;

    slabBody.innerHTML = '';
    if (regResult?.slabWiseCalculation && regResult.slabWiseCalculation.length > 0) {
        regResult.slabWiseCalculation.forEach(s => {
            const tr = document.createElement('tr');
            tr.innerHTML = `
                <td>${escapeHtml(s.slabRange)}</td>
                <td class="text-center font-bold">${s.ratePercentage}%</td>
                <td class="text-end">${window.formatINR(s.taxableAmountInSlab)}</td>
                <td class="text-end font-bold">${window.formatINR(s.taxInSlab)}</td>
            `;
            slabBody.appendChild(tr);
        });
    } else {
        slabBody.innerHTML = '<tr><td colspan="4" class="text-center text-muted">Income within zero-rate threshold.</td></tr>';
    }
}

function getAssessmentYear(fy) {
    const parts = fy.split('-');
    if (parts.length === 2) {
        const start = parseInt(parts[0], 10) + 1;
        const end = parseInt(parts[1], 10) + 1;
        return `${start}-${end}`;
    }
    return '2025-26';
}

function escapeHtml(str) {
    if (!str) return '';
    return str.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
}

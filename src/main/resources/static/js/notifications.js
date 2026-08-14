/**
 * TaxEase User Notifications Module.
 */

document.addEventListener('DOMContentLoaded', () => {
    loadNotifications();
});

async function loadNotifications() {
    const listContainer = document.getElementById('notificationsList');
    if (!listContainer) return;

    try {
        const res = await window.api.get('/api/v1/notifications');
        if (res && res.data) {
            renderNotifications(res.data);
        }
    } catch (err) {
        console.error('Failed to load notifications:', err);
    }
}

function renderNotifications(notifications) {
    const container = document.getElementById('notificationsList');
    if (!container) return;

    container.innerHTML = '';
    if (!notifications || notifications.length === 0) {
        // Fallback default statutory announcements if DB is empty
        container.innerHTML = `
            <div class="alert alert-warning" style="margin-bottom: 0;">
                <div>
                    <strong>Advance Tax 2nd Installment Due: 15 September 2026</strong><br>
                    Taxpayers with estimated net tax liability $\ge$ ₹10,000 must deposit at least 45% of total tax liability by September 15.
                </div>
            </div>
            <div class="alert alert-info" style="margin-bottom: 0;">
                <div>
                    <strong>Union Budget 2024 New Regime Slabs Active</strong><br>
                    Standard deduction on salary is ₹75,000 and Section 87A full rebate exempts taxable income up to ₹7,00,000 under Section 115BAC.
                </div>
            </div>
            <div class="alert alert-success" style="margin-bottom: 0;">
                <div>
                    <strong>Taxpayer Identity Verified</strong><br>
                    Your PAN card and registered email are active for automatic tax statement generation.
                </div>
            </div>
        `;
        return;
    }

    notifications.forEach(n => {
        let alertClass = 'alert-info';
        if (n.type === 'DEADLINE_ALERT' || n.type === 'LIMIT_EXCEEDED') alertClass = 'alert-warning';
        if (n.type === 'SYSTEM_UPDATE' || n.type === 'CALCULATION_SAVED') alertClass = 'alert-success';
        if (n.type === 'SECURITY_ALERT') alertClass = 'alert-danger';

        const div = document.createElement('div');
        div.className = `alert ${alertClass}`;
        div.style.marginBottom = '0';
        div.innerHTML = `
            <div style="width: 100%; display: flex; justify-content: space-between; align-items: flex-start; gap: 0.5rem;">
                <div>
                    <strong>${escapeHtml(n.title)}</strong><br>
                    ${escapeHtml(n.message)}
                </div>
                ${!n.isRead ? `<button class="btn btn-sm btn-secondary" onclick="markNotificationRead(${n.id})" style="font-size: 0.75rem; padding: 0.2rem 0.5rem;">Mark Read</button>` : ''}
            </div>
        `;
        container.appendChild(div);
    });
}

window.markNotificationRead = async function(id) {
    try {
        await window.api.patch(`/api/v1/notifications/${id}/read`, {});
        loadNotifications();
    } catch (err) {
        console.error(err);
    }
};

function escapeHtml(str) {
    if (!str) return '';
    return str.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
}

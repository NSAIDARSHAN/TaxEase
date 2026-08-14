/**
 * TaxEase Authentication and Route Guard Module.
 */

document.addEventListener('DOMContentLoaded', () => {
    // Check page auth requirements
    const path = window.location.pathname;

    const publicPages = [
        '/', '/index.html', '/about.html', '/features.html', '/learn.html', '/login.html', '/register.html'
    ];

    const adminPages = [
        '/admin-dashboard.html', '/admin-users.html', '/admin-tax-rules.html',
        '/admin-financial-years.html', '/admin-content.html', '/admin-activity.html'
    ];

    const isPublic = publicPages.some(p => path.endsWith(p)) || path === '/' || path === '';
    const isAdmin = adminPages.some(p => path.endsWith(p));

    if (!isPublic) {
        if (!window.api.isAuthenticated()) {
            window.location.href = '/login.html?redirect=' + encodeURIComponent(path);
            return;
        }

        if (isAdmin && !window.api.isAdmin()) {
            window.location.href = '/dashboard.html?unauthorized=true';
            return;
        }
    }

    // Bind login form if on login.html
    const loginForm = document.getElementById('loginForm');
    if (loginForm) {
        loginForm.addEventListener('submit', async (e) => {
            e.preventDefault();
            const email = document.getElementById('email').value.trim();
            const password = document.getElementById('password').value;
            const submitBtn = loginForm.querySelector('button[type="submit"]');

            try {
                submitBtn.disabled = true;
                submitBtn.innerHTML = 'Signing In...';

                const response = await window.api.post('/api/v1/auth/login', { email, password });
                if (response && response.data) {
                    const data = response.data;
                    window.api.setAuth(data.accessToken, {
                        id: data.userId,
                        uuid: data.uuid,
                        email: data.email,
                        fullName: data.fullName,
                        roles: data.roles
                    });

                    window.showToast('Login successful! Redirecting...', 'success');

                    const urlParams = new URLSearchParams(window.location.search);
                    const redirect = urlParams.get('redirect');
                    
                    setTimeout(() => {
                        if (redirect) {
                            window.location.href = redirect;
                        } else if (data.roles && data.roles.includes('ROLE_ADMIN')) {
                            window.location.href = '/admin-dashboard.html';
                        } else {
                            window.location.href = '/dashboard.html';
                        }
                    }, 500);
                }
            } catch (err) {
                window.showToast(err.message || 'Invalid email or password', 'danger');
            } finally {
                submitBtn.disabled = false;
                submitBtn.innerHTML = 'Sign In';
            }
        });
    }

    // Bind register form if on register.html
    const registerForm = document.getElementById('registerForm');
    if (registerForm) {
        registerForm.addEventListener('submit', async (e) => {
            e.preventDefault();
            const fullName = document.getElementById('fullName').value.trim();
            const email = document.getElementById('email').value.trim();
            const password = document.getElementById('password').value;
            const confirmPassword = document.getElementById('confirmPassword').value;
            const panNumber = document.getElementById('panNumber')?.value.trim();
            const employmentType = document.getElementById('employmentType')?.value;
            const isMetroCity = document.getElementById('isMetroCity')?.checked || false;

            if (password !== confirmPassword) {
                window.showToast('Passwords do not match', 'danger');
                return;
            }

            const submitBtn = registerForm.querySelector('button[type="submit"]');

            try {
                submitBtn.disabled = true;
                submitBtn.innerHTML = 'Creating Account...';

                const payload = {
                    fullName,
                    email,
                    password,
                    panNumber: panNumber || null,
                    employmentType: employmentType || 'SALARIED',
                    isMetroCity
                };

                const response = await window.api.post('/api/v1/auth/register', payload);
                if (response && response.data) {
                    const data = response.data;
                    window.api.setAuth(data.accessToken, {
                        id: data.userId,
                        uuid: data.uuid,
                        email: data.email,
                        fullName: data.fullName,
                        roles: data.roles
                    });

                    window.showToast('Registration successful! Welcome to TaxEase.', 'success');
                    setTimeout(() => {
                        window.location.href = '/dashboard.html';
                    }, 600);
                }
            } catch (err) {
                window.showToast(err.message || 'Registration failed', 'danger');
            } finally {
                submitBtn.disabled = false;
                submitBtn.innerHTML = 'Create Account';
            }
        });
    }

    // Update User Profile Bar in Sidebar if present
    const user = window.api.getCurrentUser();
    if (user) {
        const userNameEls = document.querySelectorAll('.user-name');
        userNameEls.forEach(el => el.textContent = user.fullName || user.email);

        const userAvatarEls = document.querySelectorAll('.user-avatar');
        userAvatarEls.forEach(el => {
            const initial = (user.fullName ? user.fullName[0] : user.email[0]).toUpperCase();
            el.textContent = initial;
        });

        const userRoleEls = document.querySelectorAll('.user-role');
        userRoleEls.forEach(el => {
            el.textContent = user.roles && user.roles.includes('ROLE_ADMIN') ? 'System Admin' : 'Taxpayer';
        });
    }
});

// Demo Credentials Autofill Helpers
window.fillDemoUser = function() {
    const emailEl = document.getElementById('email');
    const passEl = document.getElementById('password');
    if (emailEl && passEl) {
        emailEl.value = 'demo.user@taxease.com';
        passEl.value = 'DemoUser@123';
        window.showToast('Demo User credentials filled', 'info');
    }
};

window.fillDemoAdmin = function() {
    const emailEl = document.getElementById('email');
    const passEl = document.getElementById('password');
    if (emailEl && passEl) {
        emailEl.value = 'admin.demo@taxease.com';
        passEl.value = 'DemoAdmin@123';
        window.showToast('Demo Admin credentials filled', 'info');
    }
};

window.handleLogout = function() {
    window.api.post('/api/v1/auth/logout', {}).catch(() => {});
    window.api.clearAuth();
    window.showToast('Logged out successfully', 'info');
    setTimeout(() => {
        window.location.href = '/login.html';
    }, 400);
};

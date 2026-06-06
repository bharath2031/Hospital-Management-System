/**
 * Shared Utilities (UI formatting, modals, toasts)
 */

// Initialize Toast Container
document.addEventListener('DOMContentLoaded', () => {
    if (!document.getElementById('toastContainer')) {
        const container = document.createElement('div');
        container.id = 'toastContainer';
        document.body.appendChild(container);
    }
});

// Toast Notifications
function showToast(title, message, type = 'success') {
    const container = document.getElementById('toastContainer');
    if (!container) return;
    
    const toast = document.createElement('div');
    toast.className = `toast ${type}`;
    
    let icon = 'fa-check-circle';
    if (type === 'error') icon = 'fa-times-circle';
    if (type === 'warning') icon = 'fa-exclamation-triangle';
    
    toast.innerHTML = `
        <div class="toast-icon">
            <i class="fa-solid ${icon}"></i>
        </div>
        <div class="toast-content">
            <div class="toast-title">${title}</div>
            <div class="toast-msg">${message}</div>
        </div>
        <button class="toast-close" onclick="this.parentElement.style.animation='fadeOut 0.3s forwards'; setTimeout(() => this.parentElement.remove(), 300)">
            <i class="fa-solid fa-xmark"></i>
        </button>
    `;
    
    container.appendChild(toast);
    
    // Auto remove after 5 seconds
    setTimeout(() => {
        if (toast.parentElement) {
            toast.style.animation = 'fadeOut 0.3s forwards';
            setTimeout(() => toast.remove(), 300);
        }
    }, 5000);
}

// Loading Button State
function setLoading(btn, isLoading, originalText = '') {
    if (!btn) return;
    
    if (isLoading) {
        btn.disabled = true;
        btn.innerHTML = '<i class="fa-solid fa-circle-notch fa-spin"></i> Processing...';
        btn.style.opacity = '0.8';
    } else {
        btn.disabled = false;
        btn.innerHTML = originalText;
        btn.style.opacity = '1';
    }
}

// Modal Management
function openModal(id) {
    const modal = document.getElementById(id);
    if (modal) {
        modal.classList.add('show');
        // Prevent body scroll
        document.body.style.overflow = 'hidden';
    }
}

function closeModal(id) {
    const modal = document.getElementById(id);
    if (modal) {
        modal.classList.remove('show');
        document.body.style.overflow = '';
    }
}

// Close modals when clicking outside
document.addEventListener('click', (e) => {
    if (e.target.classList.contains('modal-backdrop')) {
        e.target.classList.remove('show');
        document.body.style.overflow = '';
    }
});

// Formatting Utilities
function formatDate(dateString) {
    if (!dateString) return 'N/A';
    const options = { year: 'numeric', month: 'short', day: 'numeric' };
    return new Date(dateString).toLocaleDateString(undefined, options);
}

function formatDateTime(dateTimeString) {
    if (!dateTimeString) return 'N/A';
    const options = { year: 'numeric', month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' };
    return new Date(dateTimeString).toLocaleDateString(undefined, options);
}

function formatTime(dateTimeString) {
    if (!dateTimeString) return 'N/A';
    const options = { hour: '2-digit', minute: '2-digit' };
    return new Date(dateTimeString).toLocaleTimeString(undefined, options);
}

function calculateAge(dateOfBirth) {
    if (!dateOfBirth) return 'N/A';
    const dob = new Date(dateOfBirth);
    const diff_ms = Date.now() - dob.getTime();
    const age_dt = new Date(diff_ms); 
    return Math.abs(age_dt.getUTCFullYear() - 1970);
}

function getStatusBadge(status) {
    if (!status) return '';
    const lower = status.toLowerCase();
    
    let colorClass = 'status-active'; // Default
    if (['pending', 'scheduled', 'requested'].includes(lower)) colorClass = 'status-pending';
    if (['completed', 'taken', 'confirmed'].includes(lower)) colorClass = 'status-completed';
    if (['cancelled', 'missed', 'discontinued'].includes(lower)) colorClass = 'status-cancelled';
    
    return `<span class="status-badge ${colorClass}">${status.replace('_', ' ')}</span>`;
}

// Load user info into UI elements
function loadUserInfo() {
    const userStr = localStorage.getItem('user');
    if (userStr) {
        const user = JSON.parse(userStr);
        document.querySelectorAll('.user-name-display').forEach(el => el.textContent = user.name);
        
        // Initials for avatar
        const initials = user.name.split(' ').map(n => n[0]).join('').substring(0, 2).toUpperCase();
        document.querySelectorAll('.avatar-text').forEach(el => el.textContent = initials);
    }
}

// View switching (for SPA feel)
function switchView(viewId, triggerElement) {
    // Hide all views
    document.querySelectorAll('.view-section').forEach(el => {
        el.classList.remove('active');
    });
    
    // Show target view
    const target = document.getElementById(viewId);
    if (target) target.classList.add('active');
    
    // Update nav items
    if (triggerElement) {
        document.querySelectorAll('.nav-item').forEach(el => {
            el.classList.remove('active');
        });
        triggerElement.classList.add('active');
    }
}

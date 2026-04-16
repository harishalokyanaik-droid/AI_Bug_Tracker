// ─── Toast Notification ───────────────────────────────────────────
function showToast(message, type = 'success') {
    const existing = document.querySelector('.toast');
    if (existing) existing.remove();

    const toast = document.createElement('div');
    toast.className = `toast toast-${type}`;
    toast.textContent = message;
    document.body.appendChild(toast);

    setTimeout(() => {
        toast.style.animation = 'slideIn 0.3s ease reverse';
        setTimeout(() => toast.remove(), 300);
    }, 3500);
}

// ─── Developer filter ─────────────────────────────────────────────
function filterByDeveloper(developerId) {
    if (developerId) {
        window.location.href = '/?developerId=' + developerId;
    } else {
        window.location.href = '/';
    }
}

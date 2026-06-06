/**
 * Patient Dashboard Logic
 */

document.addEventListener('DOMContentLoaded', async () => {
    // Auth Check
    const token = localStorage.getItem('token');
    const role = localStorage.getItem('role');
    
    if (!token || role !== 'PATIENT') {
        window.location.href = '/index.html';
        return;
    }
    
    loadUserInfo();
    
    // Load initial data for overview
    await loadDashboardData();
    
    // Poll for new reminders every minute
    setInterval(loadDashboardData, 60000);
});

async function loadDashboardData() {
    try {
        // Fetch upcoming reminders
        const reminders = await api.get('/patient/reminders');
        
        // Count pending
        const pendingCount = reminders.filter(r => r.status === 'PENDING').length;
        document.getElementById('statReminders').textContent = pendingCount;
        
        const badge = document.getElementById('reminderBadge');
        if (pendingCount > 0) {
            badge.textContent = pendingCount;
            badge.style.display = 'flex';
        } else {
            badge.style.display = 'none';
        }
        
        renderTodayReminders(reminders);
        
        // Fetch active meds count
        const meds = await api.get('/patient/medications');
        const activeMeds = meds.filter(m => m.status === 'ACTIVE');
        document.getElementById('statMeds').textContent = activeMeds.length;
        
        // Fetch next appointment
        const apts = await api.get('/patient/appointments');
        const upcoming = apts.filter(a => new Date(a.appointmentDate) > new Date() && a.status !== 'CANCELLED')
                             .sort((a,b) => new Date(a.appointmentDate) - new Date(b.appointmentDate));
        if (upcoming.length > 0) {
            document.getElementById('statApt').textContent = formatDateTime(upcoming[0].appointmentDate);
        }
        
        // Fetch recent labs
        const labs = await api.get('/patient/lab-results');
        renderRecentLabs(labs.slice(0, 3)); // Top 3
        
    } catch (error) {
        console.error('Error loading dashboard:', error);
    }
}

function renderTodayReminders(reminders) {
    const container = document.getElementById('todayRemindersList');
    
    // Filter for today's pending/snoozed reminders
    const today = new Date();
    const todayReminders = reminders.filter(r => {
        const rDate = new Date(r.scheduledTime);
        return rDate.getDate() === today.getDate() && 
               rDate.getMonth() === today.getMonth() &&
               (r.status === 'PENDING' || r.status === 'SNOOZED');
    });
    
    if (todayReminders.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <i class="fa-regular fa-face-smile"></i>
                <p>You're all caught up for today!</p>
            </div>
        `;
        return;
    }
    
    let html = '';
    todayReminders.forEach(r => {
        const schedTime = new Date(r.scheduledTime);
        const now = new Date();
        const diffMins = (schedTime - now) / (1000 * 60);
        
        let statusClass = '';
        let timeLabel = formatTime(r.scheduledTime);
        
        if (diffMins < 0) {
            statusClass = 'overdue';
            timeLabel = `Overdue (${timeLabel})`;
        } else if (diffMins <= 60) {
            statusClass = 'due-soon';
            timeLabel = `Due in ${Math.round(diffMins)}m`;
        }
        
        html += `
            <div class="reminder-item ${statusClass}" id="rem-${r.id}">
                <div class="reminder-info">
                    <h4>${r.medicationName}</h4>
                    <div class="reminder-time text-muted">
                        <i class="fa-regular fa-clock"></i> 
                        <span class="time-badge">${timeLabel}</span>
                        <span>• ${r.dosage}</span>
                    </div>
                </div>
                <div class="reminder-actions">
                    <button class="btn btn-sm btn-outline" onclick="actionReminder(${r.id}, 'snooze')">
                        <i class="fa-solid fa-bell-slash"></i> Snooze
                    </button>
                    <button class="btn btn-sm btn-primary" onclick="actionReminder(${r.id}, 'taken')">
                        <i class="fa-solid fa-check"></i> Taken
                    </button>
                </div>
            </div>
        `;
    });
    
    container.innerHTML = html;
}

async function actionReminder(id, action) {
    try {
        await api.put(`/patient/reminders/${id}/${action}`, {});
        showToast('Success', `Medication marked as ${action}`);
        loadDashboardData(); // Refresh UI
        if (document.getElementById('view-reminders').classList.contains('active')) {
            loadReminderPrefs(); // Refresh history table if on that view
        }
    } catch (error) {
        showToast('Error', error.message, 'error');
    }
}

function renderRecentLabs(labs) {
    const tbody = document.getElementById('labResultsTable');
    if (labs.length === 0) {
        tbody.innerHTML = '<tr><td colspan="3" class="text-center text-muted">No lab results found</td></tr>';
        return;
    }
    
    tbody.innerHTML = labs.map(lab => `
        <tr>
            <td class="font-medium">${lab.testName}</td>
            <td>${formatDate(lab.testDate)}</td>
            <td>
                ${lab.result ? `<strong>${lab.result}</strong> ${lab.unit || ''}` : '<span class="status-badge status-pending">Pending</span>'}
            </td>
        </tr>
    `).join('');
}

// --- Medications View ---
async function loadMedications() {
    try {
        const meds = await api.get('/patient/medications');
        const container = document.getElementById('medicationsList');
        
        if (meds.length === 0) {
            container.innerHTML = `
                <div class="empty-state" style="grid-column: span 2;">
                    <i class="fa-solid fa-pills"></i>
                    <p>You have no current medications.</p>
                </div>`;
            return;
        }
        
        container.innerHTML = meds.map(m => `
            <div class="card med-card ${m.status !== 'ACTIVE' ? 'inactive' : ''}">
                <div class="card-body">
                    <div class="med-header">
                        <div class="med-name">${m.name}</div>
                        ${getStatusBadge(m.status)}
                    </div>
                    <div class="med-dosage">${m.dosage}</div>
                    <div class="med-freq">
                        <i class="fa-solid fa-clock-rotate-left"></i> ${m.frequency}
                    </div>
                    ${m.notes ? `<p class="text-sm text-muted mt-2"><strong>Notes:</strong> ${m.notes}</p>` : ''}
                    <div class="text-sm text-muted mt-2">
                        Prescribed: ${formatDate(m.startDate)}
                        ${m.endDate ? ` until ${formatDate(m.endDate)}` : ''}
                    </div>
                </div>
            </div>
        `).join('');
    } catch (error) {
        showToast('Error loading medications', error.message, 'error');
    }
}

// --- Treatments View ---
async function loadTreatments() {
    try {
        const treatments = await api.get('/patient/treatments');
        const container = document.getElementById('treatmentsList');
        
        if (treatments.length === 0) {
            container.innerHTML = `
                <div class="empty-state">
                    <i class="fa-solid fa-notes-medical"></i>
                    <p>No treatment history found.</p>
                </div>`;
            return;
        }
        
        container.innerHTML = `<div class="treatment-timeline">
            ${treatments.map(t => `
                <div class="timeline-item">
                    <div class="timeline-date">${formatDate(t.startDate)} ${t.endDate ? `- ${formatDate(t.endDate)}` : '(Ongoing)'}</div>
                    <div class="timeline-content">
                        <div class="flex justify-between items-start">
                            <div class="timeline-title">${t.diagnosis}</div>
                            ${getStatusBadge(t.status)}
                        </div>
                        ${t.treatmentPlan ? `<p class="text-sm mt-2"><strong>Plan:</strong> ${t.treatmentPlan}</p>` : ''}
                        ${t.doctorNotes ? `<p class="text-sm mt-2 text-muted"><strong>Notes:</strong> ${t.doctorNotes}</p>` : ''}
                        <div class="text-xs text-muted mt-2">Doctor: ${t.prescribedByName || 'Unknown'}</div>
                    </div>
                </div>
            `).join('')}
        </div>`;
    } catch (error) {
        showToast('Error', error.message, 'error');
    }
}

// --- Appointments View ---
async function loadAppointments() {
    try {
        const apts = await api.get('/patient/appointments');
        const tbody = document.getElementById('appointmentsTable');
        
        if (apts.length === 0) {
            tbody.innerHTML = '<tr><td colspan="4" class="text-center text-muted">No appointments found</td></tr>';
            return;
        }
        
        tbody.innerHTML = apts.map(a => `
            <tr>
                <td class="font-medium">${formatDateTime(a.appointmentDate)}</td>
                <td>${a.doctorName || 'Not Assigned'}</td>
                <td>${a.type}</td>
                <td>${getStatusBadge(a.status)}</td>
            </tr>
        `).join('');
    } catch (error) {
        showToast('Error', error.message, 'error');
    }
}

async function submitAppointmentRequest(e) {
    e.preventDefault();
    const btn = document.getElementById('btnSubmitApt');
    setLoading(btn, true);
    
    const request = {
        appointmentDate: document.getElementById('aptDate').value,
        type: document.getElementById('aptType').value,
        notes: document.getElementById('aptNotes').value
    };
    
    try {
        await api.post('/patient/appointments/request', request);
        showToast('Success', 'Appointment request submitted successfully');
        closeModal('requestAptModal');
        document.getElementById('requestAptForm').reset();
        loadAppointments();
    } catch (error) {
        showToast('Error', error.message, 'error');
    } finally {
        setLoading(btn, false, 'Submit Request');
    }
}

// --- Reminders View ---
async function loadReminderPrefs() {
    try {
        // Load preferences
        const prefs = await api.get('/patient/reminders/preferences');
        document.getElementById('prefAdvance').value = prefs.advanceNotificationMinutes;
        document.getElementById('prefSms').checked = prefs.smsEnabled;
        document.getElementById('prefQuietStart').value = prefs.quietHoursStart ? prefs.quietHoursStart.substring(0,5) : '';
        document.getElementById('prefQuietEnd').value = prefs.quietHoursEnd ? prefs.quietHoursEnd.substring(0,5) : '';
        
        // Load history
        const history = await api.get('/patient/reminders/history');
        const tbody = document.getElementById('reminderHistoryTable');
        
        if (history.length === 0) {
            tbody.innerHTML = '<tr><td colspan="4" class="text-center text-muted">No reminder history</td></tr>';
            return;
        }
        
        tbody.innerHTML = history.map(r => {
            let actionBtn = '';
            if (r.status === 'PENDING' || r.status === 'SNOOZED') {
                actionBtn = `<button class="btn btn-sm btn-outline" onclick="actionReminder(${r.id}, 'taken')">Mark Taken</button>`;
            } else if (r.status === 'TAKEN') {
                actionBtn = `<span class="text-success text-sm"><i class="fa-solid fa-check"></i> ${formatTime(r.takenAt)}</span>`;
            } else {
                actionBtn = '-';
            }
            
            return `
            <tr>
                <td class="font-medium">
                    ${r.medicationName}
                    <div class="text-xs text-muted">${r.dosage}</div>
                </td>
                <td>${formatDateTime(r.scheduledTime)}</td>
                <td>${getStatusBadge(r.status)}</td>
                <td>${actionBtn}</td>
            </tr>
        `}).join('');
        
    } catch (error) {
        showToast('Error', error.message, 'error');
    }
}

async function saveReminderPrefs(e) {
    e.preventDefault();
    const btn = document.getElementById('btnSavePrefs');
    setLoading(btn, true);
    
    const request = {
        advanceNotificationMinutes: document.getElementById('prefAdvance').value,
        smsEnabled: document.getElementById('prefSms').checked,
        quietHoursStart: document.getElementById('prefQuietStart').value + ':00',
        quietHoursEnd: document.getElementById('prefQuietEnd').value + ':00'
    };
    
    // Handle empty time inputs
    if (request.quietHoursStart === ':00') request.quietHoursStart = null;
    if (request.quietHoursEnd === ':00') request.quietHoursEnd = null;
    
    try {
        await api.put('/patient/reminders/preferences', request);
        showToast('Success', 'Preferences saved successfully');
    } catch (error) {
        showToast('Error', error.message, 'error');
    } finally {
        setLoading(btn, false, 'Save Preferences');
    }
}

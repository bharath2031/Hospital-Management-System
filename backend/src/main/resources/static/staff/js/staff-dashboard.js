/**
 * Staff Dashboard Logic
 */

let currentPatientId = null;

document.addEventListener('DOMContentLoaded', () => {
    // Auth Check
    const token = localStorage.getItem('token');
    const role = localStorage.getItem('role');
    
    if (!token || (role !== 'DOCTOR' && role !== 'NURSE' && role !== 'ADMIN')) {
        window.location.href = '/index.html';
        return;
    }
    
    // Format role for display
    let displayRole = 'Hospital Staff';
    if (role === 'ADMIN') displayRole = 'Administrator';
    else if (role === 'DOCTOR') displayRole = 'Doctor';
    else if (role === 'NURSE') displayRole = 'Nurse';
    
    document.getElementById('userRoleDisplay').textContent = displayRole;
    
    if (role === 'ADMIN') {
        const staffNav = document.getElementById('navStaffManagement');
        if (staffNav) staffNav.style.display = 'flex';
    } else {
        // Show availability toggle for doctors/nurses
        const availContainer = document.getElementById('availabilityToggleContainer');
        if (availContainer) availContainer.style.display = 'flex';
        fetchCurrentAvailability();
    }

    loadUserInfo();
    loadStaffDashboard();
});

// --- Dashboard View ---
async function loadStaffDashboard() {
    try {
        const [patients, apts, logs] = await Promise.all([
            api.get('/staff/patients'),
            api.get('/staff/appointments'),
            api.get('/staff/audit-logs')
        ]);
        
        // Stats
        document.getElementById('statTotalPatients').textContent = patients.length;
        
        const today = new Date().toISOString().split('T')[0];
        const todayApts = apts.filter(a => a.appointmentDate.startsWith(today));
        document.getElementById('statTodayApts').textContent = todayApts.length;
        
        const pendingApts = apts.filter(a => a.status === 'REQUESTED');
        document.getElementById('statPendingReqs').textContent = pendingApts.length;
        
        // Recent Apts Table
        const recentApts = apts.filter(a => new Date(a.appointmentDate) >= new Date())
                               .sort((a,b) => new Date(a.appointmentDate) - new Date(b.appointmentDate))
                               .slice(0, 5);
                               
        const aptTbody = document.getElementById('recentAptsTable');
        if (recentApts.length === 0) {
            aptTbody.innerHTML = '<tr><td colspan="4" class="text-center text-muted">No upcoming appointments</td></tr>';
        } else {
            aptTbody.innerHTML = recentApts.map(a => `
                <tr>
                    <td class="font-medium">${a.patientName}</td>
                    <td>${formatTime(a.appointmentDate)}</td>
                    <td>${a.type}</td>
                    <td>${getStatusBadge(a.status)}</td>
                </tr>
            `).join('');
        }
        
        // Recent Logs Table
        const recentLogs = logs.slice(0, 5);
        const logsTbody = document.getElementById('recentLogsTable');
        if (recentLogs.length === 0) {
            logsTbody.innerHTML = '<tr><td colspan="4" class="text-center text-muted">No recent activity</td></tr>';
        } else {
            logsTbody.innerHTML = recentLogs.map(l => {
                const actionClass = l.actionType ? l.actionType.toLowerCase() : '';
                return `
                <tr>
                    <td class="font-medium">${l.staffName}</td>
                    <td><span class="audit-action ${actionClass}">${l.actionType}</span></td>
                    <td>${l.entityType} #${l.entityId}</td>
                    <td class="text-muted text-sm">${formatDateTime(l.createdAt)}</td>
                </tr>
            `}).join('');
        }
        
    } catch (error) {
        showToast('Dashboard Error', error.message, 'error');
    }
}

// --- Patients List View ---
let allPatients = [];

async function loadPatientsList() {
    try {
        allPatients = await api.get('/staff/patients');
        renderPatientsTable(allPatients);
    } catch (error) {
        showToast('Error', error.message, 'error');
    }
}

function renderPatientsTable(patients) {
    const tbody = document.getElementById('patientsTable');
    if (patients.length === 0) {
        tbody.innerHTML = '<tr><td colspan="5" class="text-center text-muted">No patients found</td></tr>';
        return;
    }
    
    tbody.innerHTML = patients.map(p => `
        <tr>
            <td class="font-medium">
                <a href="#" onclick="viewPatientDetail(${p.id}); return false;">${p.fullName}</a>
            </td>
            <td>${p.systemId}</td>
            <td>${p.phoneNumber || 'N/A'}</td>
            <td>${formatDate(p.dateOfBirth)}</td>
            <td>
                <button class="btn btn-sm btn-outline" onclick="viewPatientDetail(${p.id})">View Profile</button>
            </td>
        </tr>
    `).join('');
}

function filterPatients() {
    const query = document.getElementById('patientSearchInput').value.toLowerCase();
    const filtered = allPatients.filter(p => 
        p.fullName.toLowerCase().includes(query) || 
        p.systemId.toLowerCase().includes(query)
    );
    renderPatientsTable(filtered);
}

// Global search bar handler
function handleGlobalSearch(e) {
    if (e.key === 'Enter') {
        const query = e.target.value;
        if (query) {
            switchView('view-patients', document.querySelectorAll('.nav-item')[1]);
            document.getElementById('patientSearchInput').value = query;
            filterPatients();
        }
    }
}

// --- Create Patient ---
async function submitCreatePatient(e) {
    e.preventDefault();
    const btn = document.getElementById('btnSubmitCP');
    setLoading(btn, true);
    
    const request = {
        fullName: document.getElementById('cpName').value,
        phoneNumber: document.getElementById('cpPhone').value,
        dateOfBirth: document.getElementById('cpDob').value
    };
    
    try {
        await api.post('/staff/patients', request);
        showToast('Success', 'Patient registered successfully');
        closeModal('createPatientModal');
        document.getElementById('createPatientForm').reset();
        loadPatientsList();
    } catch (error) {
        showToast('Error', error.message, 'error');
    } finally {
        setLoading(btn, false, 'Register Patient');
    }
}

// --- Patient Detail View ---
async function viewPatientDetail(patientId) {
    currentPatientId = patientId;
    switchView('view-patient-detail');
    
    try {
        const patient = await api.get(`/staff/patients/${patientId}`);
        
        // Populate Header
        document.getElementById('detailName').textContent = patient.fullName;
        document.getElementById('detailSystemId').textContent = patient.systemId;
        document.getElementById('detailAvatar').textContent = patient.fullName.substring(0, 2).toUpperCase();
        
        // Populate Profile Details
        document.getElementById('detailPhone').textContent = patient.phoneNumber || 'N/A';
        document.getElementById('detailDob').textContent = `${formatDate(patient.dateOfBirth)} (Age: ${calculateAge(patient.dateOfBirth)})`;
        document.getElementById('detailBlood').textContent = patient.bloodType || 'Unknown';
        document.getElementById('detailAllergies').textContent = patient.allergies || 'None recorded';
        
        // Load initial tab (Medications)
        switchPatientTab('meds');
        
    } catch (error) {
        showToast('Error', error.message, 'error');
    }
}

function switchPatientTab(tabId) {
    // Update tabs
    const tabs = document.querySelector('.tabs.border-b').children;
    for (let tab of tabs) tab.classList.remove('active');
    
    let index = 0;
    if (tabId === 'treatments') index = 1;
    if (tabId === 'labs') index = 2;
    tabs[index].classList.add('active');
    
    // Update content
    document.querySelectorAll('.ptab-content').forEach(el => el.style.display = 'none');
    document.getElementById(`ptab-${tabId}`).style.display = 'block';
    
    // Load data
    if (tabId === 'meds') loadPatientMeds();
    else if (tabId === 'treatments') loadPatientTreatments();
    else if (tabId === 'labs') loadPatientLabs();
}

async function loadPatientMeds() {
    if (!currentPatientId) return;
    try {
        const meds = await api.get(`/staff/patients/${currentPatientId}/medications`);
        const container = document.getElementById('patientMedsList');
        
        if (meds.length === 0) {
            container.innerHTML = '<p class="text-muted text-center py-4">No medications prescribed.</p>';
            return;
        }
        
        container.innerHTML = `<table class="table">
            <thead><tr><th>Medication</th><th>Dosage</th><th>Schedule</th><th>Status</th></tr></thead>
            <tbody>
                ${meds.map(m => `
                    <tr>
                        <td class="font-medium">${m.name}</td>
                        <td>${m.dosage}</td>
                        <td>${m.frequency} (q${m.frequencyHours}h)</td>
                        <td>${getStatusBadge(m.status)}</td>
                    </tr>
                `).join('')}
            </tbody>
        </table>`;
    } catch (error) {
        showToast('Error', 'Could not load medications', 'error');
    }
}

async function loadPatientTreatments() {
    if (!currentPatientId) return;
    try {
        const treatments = await api.get(`/staff/patients/${currentPatientId}/treatments`);
        const container = document.getElementById('patientTreatmentsList');
        
        if (treatments.length === 0) {
            container.innerHTML = '<p class="text-muted text-center py-4">No treatments recorded.</p>';
            return;
        }
        
        container.innerHTML = `<table class="table">
            <thead><tr><th>Diagnosis</th><th>Plan</th><th>Date</th><th>Status</th></tr></thead>
            <tbody>
                ${treatments.map(t => `
                    <tr>
                        <td class="font-medium">${t.diagnosis}</td>
                        <td class="text-sm truncate" style="max-width: 200px;">${t.treatmentPlan || '-'}</td>
                        <td>${formatDate(t.startDate)}</td>
                        <td>${getStatusBadge(t.status)}</td>
                    </tr>
                `).join('')}
            </tbody>
        </table>`;
    } catch (error) {
        showToast('Error', 'Could not load treatments', 'error');
    }
}

async function loadPatientLabs() {
    if (!currentPatientId) return;
    try {
        const labs = await api.get(`/staff/patients/${currentPatientId}/lab-results`);
        const tbody = document.getElementById('patientLabsList');
        
        if (labs.length === 0) {
            tbody.innerHTML = '<tr><td colspan="3" class="text-center text-muted">No lab results recorded.</td></tr>';
            return;
        }
        
        tbody.innerHTML = labs.map(l => `
            <tr>
                <td class="font-medium">${l.testName}</td>
                <td>${formatDate(l.testDate)}</td>
                <td>${l.result ? `${l.result} ${l.unit || ''}` : '<span class="text-muted">Pending</span>'}</td>
            </tr>
        `).join('');
    } catch (error) {
        showToast('Error', 'Could not load labs', 'error');
    }
}

// --- Prescribe Medication ---
async function submitPrescribeMed(e) {
    e.preventDefault();
    if (!currentPatientId) return;
    
    const btn = document.getElementById('btnSubmitPM');
    setLoading(btn, true);
    
    const request = {
        name: document.getElementById('pmName').value,
        dosage: document.getElementById('pmDosage').value,
        frequency: document.getElementById('pmFreq').value,
        frequencyHours: parseInt(document.getElementById('pmFreqHrs').value),
        durationDays: document.getElementById('pmDays').value ? parseInt(document.getElementById('pmDays').value) : null,
        startDate: document.getElementById('pmStart').value
    };
    
    try {
        await api.post(`/staff/patients/${currentPatientId}/medications`, request);
        showToast('Success', 'Medication prescribed and reminders generated.');
        closeModal('prescribeMedModal');
        document.getElementById('prescribeMedForm').reset();
        loadPatientMeds(); // refresh table
    } catch (error) {
        showToast('Error', error.message, 'error');
    } finally {
        setLoading(btn, false, 'Prescribe & Generate Reminders');
    }
}

// --- Appointments View ---
async function loadAllAppointments() {
    try {
        const apts = await api.get('/staff/appointments');
        const tbody = document.getElementById('allAppointmentsTable');
        
        if (apts.length === 0) {
            tbody.innerHTML = '<tr><td colspan="5" class="text-center text-muted">No appointments found</td></tr>';
            return;
        }
        
        // Sort by date descending
        apts.sort((a,b) => new Date(b.appointmentDate) - new Date(a.appointmentDate));
        
        tbody.innerHTML = apts.map(a => `
            <tr>
                <td class="font-medium">${a.patientName}</td>
                <td>${formatDateTime(a.appointmentDate)}</td>
                <td>${a.type}</td>
                <td>${getStatusBadge(a.status)}</td>
                <td>
                    <button class="btn btn-sm btn-outline" onclick="openUpdateAptModal(${a.id}, '${a.status}')">
                        Update Status
                    </button>
                </td>
            </tr>
        `).join('');
    } catch (error) {
        showToast('Error', error.message, 'error');
    }
}

function openUpdateAptModal(id, currentStatus) {
    document.getElementById('uaId').value = id;
    document.getElementById('uaStatus').value = currentStatus === 'REQUESTED' ? 'SCHEDULED' : currentStatus;
    openModal('updateAptModal');
}

async function submitUpdateApt(e) {
    e.preventDefault();
    const id = document.getElementById('uaId').value;
    const status = document.getElementById('uaStatus').value;
    
    try {
        await api.put(`/staff/appointments/${id}`, { status });
        showToast('Success', 'Appointment updated');
        closeModal('updateAptModal');
        loadAllAppointments();
    } catch (error) {
        showToast('Error', error.message, 'error');
    }
}

// --- Audit Logs View ---
async function loadAuditLogs(e) {
    if (e) e.preventDefault();
    
    let url = '/staff/audit-logs?';
    
    // Get filter values
    const action = document.getElementById('filterAction')?.value;
    const start = document.getElementById('filterStart')?.value;
    const end = document.getElementById('filterEnd')?.value;
    
    if (action) url += `actionType=${action}&`;
    if (start) url += `startDate=${start}:00&`;
    if (end) url += `endDate=${end}:00&`;
    
    try {
        const logs = await api.get(url);
        const tbody = document.getElementById('auditLogsTable');
        
        if (logs.length === 0) {
            tbody.innerHTML = '<tr><td colspan="6" class="text-center text-muted">No logs found matching criteria</td></tr>';
            return;
        }
        
        tbody.innerHTML = logs.map(l => {
            const actionClass = l.actionType ? l.actionType.toLowerCase() : '';
            return `
            <tr>
                <td class="text-sm text-muted">${formatDateTime(l.createdAt)}</td>
                <td class="font-medium">${l.staffName}</td>
                <td><span class="audit-action ${actionClass}">${l.actionType}</span></td>
                <td>${l.entityType} #${l.entityId}</td>
                <td class="text-sm">${l.description}</td>
                <td class="text-xs font-mono text-muted">${l.ipAddress || 'unknown'}</td>
            </tr>
        `}).join('');
    } catch (error) {
        showToast('Error', 'Failed to load audit logs', 'error');
    }
}

// --- Staff Management View (Admin Only) ---
async function loadStaffList() {
    try {
        const staff = await api.get('/admin/staff');
        const tbody = document.getElementById('staffTable');
        if (staff.length === 0) {
            tbody.innerHTML = '<tr><td colspan="6" class="text-center text-muted">No staff found</td></tr>';
            return;
        }
        
        tbody.innerHTML = staff.map(s => {
            const statusClass = s.isAvailable ? 'status-success' : 'status-danger';
            const statusText = s.isAvailable ? 'Available' : 'Busy';
            const roleClass = s.role === 'DOCTOR' ? 'bg-blue-100 text-blue-800' : 'bg-purple-100 text-purple-800';
            
            return `
            <tr>
                <td class="font-medium">${s.fullName}</td>
                <td><span class="badge ${roleClass}">${s.role}</span></td>
                <td><span class="badge" style="background: rgba(14, 165, 233, 0.1); color: var(--color-primary); padding: 0.25rem 0.5rem; border-radius: var(--radius-sm);">${s.systemId}</span></td>
                <td>${s.phoneNumber || 'N/A'}</td>
                <td class="text-sm">${s.qualification}<br><span class="text-muted">${s.specialization}</span></td>
                <td><span class="status-badge ${statusClass}">${statusText}</span></td>
            </tr>
        `}).join('');
    } catch (error) {
        showToast('Error', 'Failed to load staff list', 'error');
    }
}

async function fetchCurrentAvailability() {
    try {
        const systemId = localStorage.getItem('systemId');
        // Get profile or staff details to fetch current availability
        // Since we don't have a direct "get my availability" endpoint, 
        // we can fetch the full staff list if admin, or we need a specific endpoint.
        // For simplicity, we'll assume it's true by default until toggled, 
        // or we can just leave the toggle checked initially.
        document.getElementById('availabilityToggle').checked = true;
    } catch (error) {
        console.error('Failed to fetch availability');
    }
}

async function toggleAvailability(isAvailable) {
    const systemId = localStorage.getItem('systemId');
    const statusText = document.getElementById('availabilityStatus');
    
    try {
        await api.put(`/staff/${systemId}/availability`, { isAvailable });
        
        if (isAvailable) {
            statusText.textContent = 'Available';
            statusText.className = 'text-sm font-bold text-success';
            showToast('Status Updated', 'You are now marked as Available.', 'success');
        } else {
            statusText.textContent = 'Busy';
            statusText.className = 'text-sm font-bold text-danger';
            showToast('Status Updated', 'You are now marked as Busy.', 'info');
        }
    } catch (error) {
        showToast('Error', 'Failed to update availability', 'error');
        // Revert toggle
        document.getElementById('availabilityToggle').checked = !isAvailable;
    }
}

async function submitCreateStaff(e) {
    e.preventDefault();
    const btn = document.getElementById('btnSubmitCS');
    setLoading(btn, true);
    
    const request = {
        fullName: document.getElementById('csName').value,
        phoneNumber: document.getElementById('csPhone').value,
        password: document.getElementById('csPassword').value,
        role: document.getElementById('csRole').value,
        qualification: document.getElementById('csQualification').value,
        specialization: document.getElementById('csSpecialization').value
    };
    
    try {
        const response = await api.post('/admin/staff', request);
        // Show an alert with the new system ID
        alert(`Staff registered successfully!\n\nSystem ID: ${response.systemId}\n\nPlease provide this ID to the staff member so they can log in.`);
        
        closeModal('createStaffModal');
        document.getElementById('createStaffForm').reset();
        loadStaffList();
    } catch (error) {
        showToast('Error', error.message, 'error');
    } finally {
        setLoading(btn, false, 'Create Staff');
    }
}

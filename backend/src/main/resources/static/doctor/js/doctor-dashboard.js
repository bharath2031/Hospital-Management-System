/**
 * Doctor Dashboard Logic
 */

let currentPatientId = null;
let doctorInfo = null;

document.addEventListener('DOMContentLoaded', () => {
    // Auth Check
    const token = localStorage.getItem('token');
    const role = localStorage.getItem('role');
    
    if (!token || role !== 'DOCTOR') {
        window.location.href = '/index.html';
        return;
    }
    
    // Set profile info
    const user = JSON.parse(localStorage.getItem('user') || '{}');
    document.querySelectorAll('.user-name-display').forEach(el => el.textContent = user.name || 'Doctor');
    if (user.name) {
        document.getElementById('doctorAvatarIcon').textContent = user.name.split(' ').map(n => n[0]).join('').substring(0, 2).toUpperCase();
    }
    
    // Set role
    document.getElementById('userRoleDisplay').textContent = 'Medical Doctor';
    
    // Load dashboard stats & initial data
    loadUserInfo();
    fetchCurrentAvailability();
    loadDoctorDashboard();
});

function loadUserInfo() {
    const user = JSON.parse(localStorage.getItem('user') || '{}');
    doctorInfo = user;
}

// --- Availability Toggle ---
async function fetchCurrentAvailability() {
    try {
        const staffList = await api.get('/admin/staff');
        const self = staffList.find(s => s.systemId === doctorInfo.systemId);
        if (self) {
            const toggle = document.getElementById('availabilityToggle');
            const statusLabel = document.getElementById('availabilityStatus');
            
            toggle.checked = self.isAvailable;
            updateAvailabilityUI(self.isAvailable);
        }
    } catch (error) {
        console.error('Failed to fetch availability', error);
    }
}

async function toggleAvailability(isAvailable) {
    try {
        await api.put(`/staff/${doctorInfo.systemId}/availability`, { isAvailable });
        updateAvailabilityUI(isAvailable);
        showToast('Success', `Availability updated to: ${isAvailable ? 'Available' : 'Unavailable'}`);
    } catch (error) {
        showToast('Error', 'Failed to toggle availability status.', 'error');
        document.getElementById('availabilityToggle').checked = !isAvailable;
    }
}

function updateAvailabilityUI(isAvailable) {
    const statusLabel = document.getElementById('availabilityStatus');
    if (isAvailable) {
        statusLabel.textContent = 'Available';
        statusLabel.className = 'text-sm font-bold text-success';
    } else {
        statusLabel.textContent = 'Busy';
        statusLabel.className = 'text-sm font-bold text-danger';
    }
}

// --- Dashboard Stats & Charts ---
async function loadDoctorDashboard() {
    try {
        const [patients, apts, logs] = await Promise.all([
            api.get('/staff/patients'),
            api.get('/staff/appointments'),
            api.get('/staff/audit-logs')
        ]);
        
        // Filter doctor specific appointments
        const myApts = apts.filter(a => a.doctorSystemId === doctorInfo.systemId || a.doctorName?.includes(doctorInfo.name));
        
        // Total Patients
        document.getElementById('statTotalPatients').textContent = patients.length;
        
        // Today's appointments (specifically for this doctor)
        const today = new Date().toISOString().split('T')[0];
        const todayApts = myApts.filter(a => a.appointmentDate.startsWith(today));
        document.getElementById('statTodayApts').textContent = todayApts.length;
        
        // Pending consultation requests
        const pendingReqs = myApts.filter(a => a.status === 'REQUESTED');
        document.getElementById('statPendingReqs').textContent = pendingReqs.length;
        
        // Load count of prescribed medications by this doctor
        // In this implementation, we default it to a healthy metric based on patient prescriptions or a custom state
        let medsCount = 0;
        for (let p of patients) {
            try {
                const meds = await api.get(`/staff/patients/${p.id}/medications`);
                medsCount += meds.length;
            } catch(e){}
        }
        document.getElementById('statPrescribedMeds').textContent = medsCount;
        
        // Render Recent Appointments (upcoming only)
        const recentApts = myApts.filter(a => new Date(a.appointmentDate) >= new Date() || a.status === 'SCHEDULED')
                               .sort((a,b) => new Date(a.appointmentDate) - new Date(b.appointmentDate))
                               .slice(0, 5);
                               
        const aptTbody = document.getElementById('recentAptsTable');
        if (recentApts.length === 0) {
            aptTbody.innerHTML = '<tr><td colspan="4" class="text-center text-muted">No upcoming assigned appointments</td></tr>';
        } else {
            aptTbody.innerHTML = recentApts.map(a => `
                <tr>
                    <td class="font-medium">${a.patientName}</td>
                    <td>${formatDateTime(a.appointmentDate)}</td>
                    <td>${a.type}</td>
                    <td>${getStatusBadge(a.status)}</td>
                </tr>
            `).join('');
        }
        
        // Render recent activity logs matching doctor name
        const recentLogs = logs.filter(l => l.staffName?.includes(doctorInfo.name) || l.staffId === doctorInfo.userId).slice(0, 5);
        const logsTbody = document.getElementById('recentLogsTable');
        if (recentLogs.length === 0) {
            logsTbody.innerHTML = '<tr><td colspan="4" class="text-center text-muted">No recent doctor activity logs found</td></tr>';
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
        showToast('Dashboard Loading Error', error.message, 'error');
    }
}

// --- Roster Views ---
let allPatients = [];

async function loadPatientsList() {
    try {
        allPatients = await api.get('/staff/patients');
        renderPatientsTable(allPatients);
    } catch (error) {
        showToast('Roster Loading Error', error.message, 'error');
    }
}

function renderPatientsTable(patients) {
    const tbody = document.getElementById('patientsTable');
    if (patients.length === 0) {
        tbody.innerHTML = '<tr><td colspan="5" class="text-center text-muted">No roster records found</td></tr>';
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
                <button class="btn btn-sm btn-outline" onclick="viewPatientDetail(${p.id})">Open Chart</button>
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
        showToast('Success', 'Patient registered successfully in clinic registry.');
        closeModal('createPatientModal');
        document.getElementById('createPatientForm').reset();
        loadPatientsList();
    } catch (error) {
        showToast('Registration Error', error.message, 'error');
    } finally {
        setLoading(btn, false, 'Register Patient');
    }
}

// --- Roster Chart View ---
async function viewPatientDetail(patientId) {
    currentPatientId = patientId;
    switchView('view-patient-detail');
    
    try {
        const patient = await api.get(`/staff/patients/${patientId}`);
        
        // Header
        document.getElementById('detailName').textContent = patient.fullName;
        document.getElementById('detailSystemId').textContent = patient.systemId;
        document.getElementById('detailAvatar').textContent = patient.fullName.substring(0, 2).toUpperCase();
        
        // Detailed Profile
        document.getElementById('detailPhone').textContent = patient.phoneNumber || 'N/A';
        document.getElementById('detailDob').textContent = `${formatDate(patient.dateOfBirth)} (Age: ${calculateAge(patient.dateOfBirth)})`;
        document.getElementById('detailBlood').textContent = patient.bloodType || 'Not specified';
        document.getElementById('detailAllergies').textContent = patient.allergies || 'No allergies recorded';
        
        switchPatientTab('meds');
    } catch (error) {
        showToast('Detail Error', 'Could not fetch patient medical records', 'error');
    }
}

function switchPatientTab(tabId) {
    const tabs = document.querySelector('.tabs.border-b').children;
    for (let tab of tabs) tab.classList.remove('active');
    
    let index = 0;
    if (tabId === 'treatments') index = 1;
    if (tabId === 'labs') index = 2;
    tabs[index].classList.add('active');
    
    document.querySelectorAll('.ptab-content').forEach(el => el.style.display = 'none');
    document.getElementById(`ptab-${tabId}`).style.display = 'block';
    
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
            container.innerHTML = '<p class="text-muted text-center py-4">No active prescriptions.</p>';
            return;
        }
        
        container.innerHTML = `<table class="table">
            <thead><tr><th>Prescription</th><th>Dosage</th><th>Schedule</th><th>Status</th></tr></thead>
            <tbody>
                ${meds.map(m => `
                    <tr>
                        <td class="font-medium">${m.name}</td>
                        <td>${m.dosage}</td>
                        <td>${m.frequency} (every ${m.frequencyHours} hrs)</td>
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
            container.innerHTML = '<p class="text-muted text-center py-4">No clinical diagnosis records found.</p>';
            return;
        }
        
        container.innerHTML = `<table class="table">
            <thead><tr><th>Clinical Diagnosis</th><th>Treatment Plan</th><th>Date Recorded</th><th>Status</th></tr></thead>
            <tbody>
                ${treatments.map(t => `
                    <tr>
                        <td class="font-medium">${t.diagnosis}</td>
                        <td class="text-sm" style="max-width: 280px;">${t.treatmentPlan || '-'}</td>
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
            tbody.innerHTML = '<tr><td colspan="3" class="text-center text-muted">No diagnostic labs recorded.</td></tr>';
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
        showToast('Error', 'Could not load lab diagnostic reports', 'error');
    }
}

// --- Prescriptions and Diagnoses Actions ---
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
        showToast('Success', 'Prescription active. Patient will receive automated SMS reminders.');
        closeModal('prescribeMedModal');
        document.getElementById('prescribeMedForm').reset();
        loadPatientMeds();
    } catch (error) {
        showToast('Error Prescribing', error.message, 'error');
    } finally {
        setLoading(btn, false, 'Prescribe Medication');
    }
}

async function submitAddTreatment(e) {
    e.preventDefault();
    if (!currentPatientId) return;
    
    const btn = document.getElementById('btnSubmitTR');
    setLoading(btn, true);
    
    const request = {
        diagnosis: document.getElementById('trDiagnosis').value,
        treatmentPlan: document.getElementById('trPlan').value,
        doctorNotes: document.getElementById('trNotes').value,
        startDate: document.getElementById('trStart').value,
        status: document.getElementById('trStatus').value
    };
    
    try {
        await api.post(`/staff/patients/${currentPatientId}/treatments`, request);
        showToast('Success', 'Patient diagnostic profile updated.');
        closeModal('addTreatmentModal');
        document.getElementById('addTreatmentForm').reset();
        loadPatientTreatments();
    } catch (error) {
        showToast('Error Recording Treatment', error.message, 'error');
    } finally {
        setLoading(btn, false, 'Record Diagnosis');
    }
}

async function submitAddLab(e) {
    e.preventDefault();
    if (!currentPatientId) return;
    
    const btn = document.getElementById('btnSubmitLR');
    setLoading(btn, true);
    
    const request = {
        testName: document.getElementById('lrTestName').value,
        result: document.getElementById('lrResult').value,
        unit: document.getElementById('lrUnit').value,
        referenceRange: document.getElementById('lrRange').value,
        testDate: document.getElementById('lrDate').value,
        status: document.getElementById('lrStatus').value,
        notes: document.getElementById('lrNotes').value
    };
    
    try {
        await api.post(`/staff/patients/${currentPatientId}/lab-results`, request);
        showToast('Success', 'Diagnostic lab report uploaded.');
        closeModal('addLabModal');
        document.getElementById('addLabForm').reset();
        loadPatientLabs();
    } catch (error) {
        showToast('Error Recording Lab Result', error.message, 'error');
    } finally {
        setLoading(btn, false, 'Save Result');
    }
}

// --- Assigned Appointments View ---
async function loadAllAppointments() {
    try {
        const apts = await api.get('/staff/appointments');
        const tbody = document.getElementById('allAppointmentsTable');
        
        // Filter doctor specific appointments
        const myApts = apts.filter(a => a.doctorSystemId === doctorInfo.systemId || a.doctorName?.includes(doctorInfo.name));
        
        if (myApts.length === 0) {
            tbody.innerHTML = '<tr><td colspan="5" class="text-center text-muted">No appointments assigned</td></tr>';
            return;
        }
        
        myApts.sort((a,b) => new Date(b.appointmentDate) - new Date(a.appointmentDate));
        
        tbody.innerHTML = myApts.map(a => `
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
        showToast('Error Loading Appointments', error.message, 'error');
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
        showToast('Update Error', error.message, 'error');
    }
}

// --- Audit Trail View ---
async function loadAuditLogs(e) {
    if (e) e.preventDefault();
    
    let url = '/staff/audit-logs?';
    
    const action = document.getElementById('filterAction')?.value;
    const start = document.getElementById('filterStart')?.value;
    const end = document.getElementById('filterEnd')?.value;
    
    if (action) url += `action=${action}&`;
    if (start) url += `startDate=${new Date(start).toISOString()}&`;
    if (end) url += `endDate=${new Date(end).toISOString()}&`;
    
    try {
        const logs = await api.get(url);
        // Filter doctor specific audit logs
        const myLogs = logs.filter(l => l.staffName?.includes(doctorInfo.name) || l.staffId === doctorInfo.userId);
        
        const tbody = document.getElementById('auditLogsTable');
        
        if (myLogs.length === 0) {
            tbody.innerHTML = '<tr><td colspan="6" class="text-center text-muted">No matching audit logs found</td></tr>';
            return;
        }
        
        tbody.innerHTML = myLogs.map(l => {
            const actionClass = l.actionType ? l.actionType.toLowerCase() : '';
            return `
            <tr>
                <td class="text-sm font-mono text-muted">${formatDateTime(l.createdAt)}</td>
                <td class="font-medium">${l.staffName}</td>
                <td><span class="audit-action ${actionClass}">${l.actionType}</span></td>
                <td class="text-sm">${l.entityType} #${l.entityId}</td>
                <td>${l.description}</td>
                <td class="text-sm text-muted">${l.ipAddress || '-'}</td>
            </tr>
        `}).join('');
    } catch (error) {
        showToast('Audit Log Error', error.message, 'error');
    }
}

// --- Layout Utilities ---
function switchView(viewId, navEl) {
    document.querySelectorAll('.view-section').forEach(el => el.classList.remove('active'));
    document.getElementById(viewId).classList.add('active');
    
    if (navEl) {
        document.querySelectorAll('.nav-item').forEach(el => el.classList.remove('active'));
        navEl.classList.add('active');
    }
    
    let title = 'Doctor Dashboard';
    if (viewId === 'view-patients') title = 'Patient Chart Roster';
    else if (viewId === 'view-appointments') title = 'My Schedule';
    else if (viewId === 'view-audit') title = 'Doctor Session Log';
    else if (viewId === 'view-patient-detail') title = 'Medical Chart Details';
    
    document.getElementById('pageTitle').textContent = title;
}

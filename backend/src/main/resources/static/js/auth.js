/**
 * Authentication logic for index.html
 * Uses System ID (STF-X, PAT-X, ADM-X) instead of email for login.
 */

async function handleLogin(e) {
    e.preventDefault();
    
    const systemId = document.getElementById('loginSystemId').value;
    const password = document.getElementById('loginPassword').value;
    const btn = document.getElementById('loginBtn');
    
    setLoading(btn, true, 'Sign In');
    
    try {
        const response = await fetch('/api/auth/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ systemId, password })
        });
        
        if (!response.ok) {
            throw new Error('Invalid ID or password');
        }
        
        const data = await response.json();
        
        // Save auth data
        localStorage.setItem('token', data.token);
        localStorage.setItem('role', data.role);
        localStorage.setItem('user', JSON.stringify({
            name: data.fullName,
            systemId: data.systemId,
            patientId: data.patientId
        }));
        
        // Redirect based on role
        if (data.role === 'DOCTOR') {
            window.location.href = '/doctor/dashboard.html';
        } else if (data.role === 'NURSE' || data.role === 'ADMIN') {
            window.location.href = '/staff/dashboard.html';
        } else {
            window.location.href = '/patient/dashboard.html';
        }
        
    } catch (error) {
        showAuthError(error.message);
    } finally {
        setLoading(btn, false, 'Sign In <i class="fa-solid fa-arrow-right ml-2"></i>');
    }
}

async function handleRegister(e) {
    e.preventDefault();
    
    const role = document.getElementById('registerRole').value;
    const fullName = document.getElementById('registerName').value;
    const email = document.getElementById('registerEmail').value;
    const phoneNumber = document.getElementById('registerPhone').value;
    const password = document.getElementById('registerPassword').value;
    
    // Patient specific fields
    let payload = { email, password, fullName, phoneNumber, role };
    
    if (role === 'PATIENT') {
        payload.dateOfBirth = document.getElementById('registerDob').value;
        payload.gender = document.getElementById('registerGender').value;
        payload.bloodType = document.getElementById('registerBlood').value;
        payload.address = document.getElementById('registerAddress').value;
        payload.emergencyContactName = document.getElementById('registerEmergName').value;
        payload.emergencyContactPhone = document.getElementById('registerEmergPhone').value;
        payload.medicalHistory = document.getElementById('registerHistory').value;
        payload.allergies = document.getElementById('registerAllergies').value;
    }
    
    const btn = document.getElementById('registerBtn');
    setLoading(btn, true, 'Create Account');
    
    try {
        const response = await fetch('/api/auth/register', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        
        const data = await response.json();
        
        if (!response.ok) {
            let errorMsg = data.message || 'Registration failed';
            if (data.fieldErrors) {
                const firstField = Object.keys(data.fieldErrors)[0];
                errorMsg = data.fieldErrors[firstField];
            }
            throw new Error(errorMsg);
        }
        
        // Show the generated system ID to the user
        alert('Registration successful!\n\nYour System ID is: ' + data.systemId + '\n\nPlease save this ID — you will use it to log in.');
        
        // Save auth data
        localStorage.setItem('token', data.token);
        localStorage.setItem('role', data.role);
        localStorage.setItem('user', JSON.stringify({
            name: data.fullName,
            systemId: data.systemId,
            patientId: data.patientId
        }));
        
        // Redirect based on role
        if (data.role === 'DOCTOR') {
            window.location.href = '/doctor/dashboard.html';
        } else if (data.role === 'NURSE' || data.role === 'ADMIN') {
            window.location.href = '/staff/dashboard.html';
        } else {
            window.location.href = '/patient/dashboard.html';
        }
        
    } catch (error) {
        showAuthError(error.message);
    } finally {
        setLoading(btn, false, 'Create Account <i class="fa-solid fa-user-plus ml-2"></i>');
    }
}

function showAuthError(message) {
    const alert = document.getElementById('authAlert');
    const alertMsg = document.getElementById('authAlertMsg');
    
    alertMsg.textContent = message;
    alert.style.display = 'flex';
}

function logout() {
    localStorage.removeItem('token');
    localStorage.removeItem('role');
    localStorage.removeItem('user');
    window.location.href = '/index.html';
}

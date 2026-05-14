const API_BASE = '/api';
let jwtToken = localStorage.getItem('jwt_token');
let currentUsername = localStorage.getItem('username');

// --- Initialization ---
document.addEventListener('DOMContentLoaded', () => {
    if (jwtToken) {
        showDashboard();
    } else {
        showAuth();
    }

    // Event Listeners
    document.getElementById('auth-form').addEventListener('submit', handleAuth);
    document.getElementById('logout-btn').addEventListener('click', handleLogout);
    document.getElementById('job-form').addEventListener('submit', saveJob);
    
    // Real-time search
    document.getElementById('search-input').addEventListener('input', (e) => {
        loadJobs(e.target.value);
    });
});

// --- UI Navigation ---
function showAuth() {
    document.getElementById('dashboard-section').classList.add('d-none');
    document.getElementById('auth-section').classList.remove('d-none');
    document.getElementById('auth-section').classList.add('d-flex');
}

function showDashboard() {
    document.getElementById('auth-section').classList.remove('d-flex');
    document.getElementById('auth-section').classList.add('d-none');
    document.getElementById('dashboard-section').classList.remove('d-none');
    document.getElementById('user-display').textContent = currentUsername || 'User';
    loadDashboardData();
}

// --- Auth (Login/Register fallback) ---
async function handleAuth(e) {
    e.preventDefault();
    const user = document.getElementById('username').value.trim();
    const pass = document.getElementById('password').value;
    const errorDiv = document.getElementById('auth-error');
    const btn = e.target.querySelector('button');

    try {
        btn.innerHTML = '<span class="spinner-border spinner-border-sm"></span> Processing...';
        btn.disabled = true;
        
        // Try Login first
        let res = await fetch(`${API_BASE}/auth/login`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username: user, password: pass })
        });

        // 1. If 401 Unauthorized -> Wrong password for existing user
        if (res.status === 401) {
            throw new Error('Invalid password for this username.');
        }

        // 2. If 404 Not Found -> User doesn't exist. Try to Register!
        if (res.status === 404) {
            if (pass.length < 8) {
                throw new Error('New user detected! Please use a password with at least 8 characters.');
            }

            // Sanitize username for dummy email (remove spaces/special chars)
            const safeEmail = user.toLowerCase().replace(/[^a-z0-9]/g, '') + '@test.com';

            res = await fetch(`${API_BASE}/auth/register`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ username: user, password: pass, email: safeEmail })
            });
            
            if (res.status === 400) {
                const errorData = await res.json();
                const fieldErrors = errorData.errors || {};
                const firstError = Object.values(fieldErrors)[0] || 'Validation failed';
                throw new Error(firstError);
            }
        }

        if (!res.ok) {
            const errorData = await res.json().catch(() => ({}));
            throw new Error(errorData.message || 'Authentication failed');
        }

        const data = await res.json();
        jwtToken = data.token;
        currentUsername = data.username;
        
        localStorage.setItem('jwt_token', jwtToken);
        localStorage.setItem('username', currentUsername);
        
        errorDiv.style.display = 'none';
        showDashboard();
    } catch (err) {
        errorDiv.textContent = err.message;
        errorDiv.style.display = 'block';
    } finally {
        btn.innerHTML = 'Login / Register';
        btn.disabled = false;
    }
}

function handleLogout() {
    jwtToken = null;
    currentUsername = null;
    localStorage.removeItem('jwt_token');
    localStorage.removeItem('username');
    document.getElementById('auth-form').reset();
    showAuth();
}

// --- Dashboard Data Loader ---
function loadDashboardData() {
    loadStats();
    loadJobs();
}

// Fetch helper with JWT injected
async function fetchWithAuth(url, options = {}) {
    if (!options.headers) options.headers = {};
    options.headers['Authorization'] = `Bearer ${jwtToken}`;
    
    const res = await fetch(url, options);
    if (res.status === 401 || res.status === 403) handleLogout();
    return res;
}

// --- Load Stats ---
async function loadStats() {
    const res = await fetchWithAuth(`${API_BASE}/jobs/stats`);
    if (!res.ok) return;
    const stats = await res.json();
    
    const container = document.getElementById('stats-container');
    container.innerHTML = '';
    
    const statCards = [
        { label: 'Applied', key: 'APPLIED', icon: 'bi-send', color: 'text-primary', bg: 'bg-primary' },
        { label: 'Interviewing', key: 'INTERVIEW', icon: 'bi-calendar-event', color: 'text-warning', bg: 'bg-warning' },
        { label: 'Offers', key: 'OFFER', icon: 'bi-trophy', color: 'text-success', bg: 'bg-success' },
        { label: 'Rejected', key: 'REJECTED', icon: 'bi-x-circle', color: 'text-danger', bg: 'bg-danger' }
    ];

    statCards.forEach(s => {
        const count = stats[s.key] || 0;
        container.innerHTML += `
            <div class="col-6 col-md-3">
                <div class="stat-card shadow-sm">
                    <div>
                        <h6 class="text-secondary mb-1">${s.label}</h6>
                        <h3 class="mb-0 fw-bold ${s.color}">${count}</h3>
                    </div>
                    <div class="stat-icon ${s.bg} bg-opacity-10 ${s.color}">
                        <i class="bi ${s.icon}"></i>
                    </div>
                </div>
            </div>
        `;
    });
}

// --- Load Jobs ---
async function loadJobs(keyword = '') {
    const url = keyword ? `${API_BASE}/jobs/search?q=${keyword}` : `${API_BASE}/jobs`;
    const res = await fetchWithAuth(url);
    if (!res.ok) return;
    const jobs = await res.json();
    
    const container = document.getElementById('jobs-container');
    container.innerHTML = '';
    
    if (jobs.length === 0) {
        container.innerHTML = `<div class="text-center text-muted py-5"><i class="bi bi-inbox fs-1 mb-3 d-block"></i>No applications found.</div>`;
        return;
    }

    jobs.forEach(job => {
        const aiSection = job.aiFeedback ? 
            `<div class="ai-feedback-box mt-3 text-light"><i class="bi bi-robot text-warning me-2"></i><strong>AI Tips:</strong><br>${job.aiFeedback.replace(/\n/g, '<br>')}</div>` :
            `<button class="btn btn-sm btn-outline-warning mt-3 rounded-pill border-secondary text-secondary hover-warning" onclick="getAiFeedback(${job.id}, this)">
                <i class="bi bi-magic me-1"></i> Get AI Tips
            </button>`;

        container.innerHTML += `
            <div class="col-md-6 col-xl-4">
                <div class="job-card shadow-sm h-100 d-flex flex-column">
                    <div class="d-flex justify-content-between align-items-start mb-2">
                        <h5 class="fw-bold text-light mb-0">${job.company}</h5>
                        <span class="badge bg-${job.statusBadgeColor} rounded-pill px-3">${job.statusDisplayName}</span>
                    </div>
                    <h6 class="text-secondary mb-3">${job.role}</h6>
                    <div class="small text-muted mb-2"><i class="bi bi-clock me-1"></i> Applied: ${job.appliedDate}</div>
                    ${job.notes ? `<p class="small text-light bg-dark border border-secondary p-2 rounded mb-0 opacity-75">${job.notes}</p>` : ''}
                    
                    <div class="mt-auto">
                        ${aiSection}
                        <div class="d-flex justify-content-end gap-2 mt-3 pt-3 border-top border-secondary">
                            <button class="btn btn-sm btn-link text-secondary p-0" onclick='editJob(${JSON.stringify(job)})'><i class="bi bi-pencil-square fs-5"></i></button>
                            <button class="btn btn-sm btn-link text-danger p-0" onclick="deleteJob(${job.id})"><i class="bi bi-trash fs-5"></i></button>
                        </div>
                    </div>
                </div>
            </div>
        `;
    });
}

// --- CRUD Operations ---
function prepareAddJob() {
    document.getElementById('job-form').reset();
    document.getElementById('job-id').value = '';
    document.getElementById('jobModalTitle').textContent = 'Add Application';
    document.getElementById('job-date').valueAsDate = new Date();
}

function editJob(job) {
    document.getElementById('jobModalTitle').textContent = 'Edit Application';
    document.getElementById('job-id').value = job.id;
    document.getElementById('job-company').value = job.company;
    document.getElementById('job-role').value = job.role;
    document.getElementById('job-status').value = job.status;
    document.getElementById('job-date').value = job.appliedDate;
    document.getElementById('job-notes').value = job.notes || '';
    
    const modal = new bootstrap.Modal(document.getElementById('jobModal'));
    modal.show();
}

async function saveJob(e) {
    e.preventDefault();
    const id = document.getElementById('job-id').value;
    const jobData = {
        company: document.getElementById('job-company').value,
        role: document.getElementById('job-role').value,
        status: document.getElementById('job-status').value,
        appliedDate: document.getElementById('job-date').value,
        notes: document.getElementById('job-notes').value
    };

    const url = id ? `${API_BASE}/jobs/${id}` : `${API_BASE}/jobs`;
    const method = id ? 'PUT' : 'POST';

    const res = await fetchWithAuth(url, {
        method: method,
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(jobData)
    });

    if (res.ok) {
        bootstrap.Modal.getInstance(document.getElementById('jobModal')).hide();
        loadDashboardData();
    }
}

async function deleteJob(id) {
    if (!confirm('Delete this application?')) return;
    const res = await fetchWithAuth(`${API_BASE}/jobs/${id}`, { method: 'DELETE' });
    if (res.ok) loadDashboardData();
}

// --- AI Integration ---
async function getAiFeedback(id, btn) {
    btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span> Analyzing...';
    btn.disabled = true;
    
    const res = await fetchWithAuth(`${API_BASE}/jobs/${id}/feedback`);
    if (res.ok) {
        loadJobs(); // Reload to show feedback box
    } else {
        btn.innerHTML = 'Failed. Try again.';
        btn.disabled = false;
    }
}

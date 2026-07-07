/* Dashboard JavaScript — Charts, Polling, Navigation */

let trafficChart = null;
let pipelineChart = null;

// ====== NAVIGATION ======
document.querySelectorAll('.nav-item[data-section]').forEach(item => {
    item.addEventListener('click', (e) => {
        e.preventDefault();
        const section = item.dataset.section;
        document.querySelectorAll('.section').forEach(s => s.classList.remove('active'));
        document.querySelectorAll('.nav-item').forEach(n => n.classList.remove('active'));
        document.getElementById('section-' + section).classList.add('active');
        item.classList.add('active');
        if (section === 'pipelines') loadPipelines();
        if (section === 'endpoints') loadEndpoints();
    });
});

// ====== INIT CHARTS ======
function initCharts(data) {
    // Traffic Chart
    const trafficCtx = document.getElementById('trafficChart');
    if (trafficCtx) {
        const labels = data.trafficLabels.length > 0 ? data.trafficLabels :
            Array.from({length: 24}, (_, i) => i + ':00');
        const values = data.trafficValues.length > 0 ? data.trafficValues :
            Array.from({length: 24}, () => Math.floor(Math.random() * 10));

        trafficChart = new Chart(trafficCtx, {
            type: 'line',
            data: {
                labels: labels,
                datasets: [{
                    label: 'Requests',
                    data: values,
                    borderColor: '#6366f1',
                    backgroundColor: 'rgba(99, 102, 241, 0.1)',
                    borderWidth: 2,
                    fill: true,
                    tension: 0.4,
                    pointRadius: 0,
                    pointHoverRadius: 5,
                    pointHoverBackgroundColor: '#6366f1'
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: {
                    legend: { display: false },
                    tooltip: {
                        backgroundColor: 'rgba(17, 20, 39, 0.95)',
                        titleColor: '#e2e8f0',
                        bodyColor: '#94a3b8',
                        borderColor: 'rgba(99, 102, 241, 0.3)',
                        borderWidth: 1,
                        cornerRadius: 8,
                        padding: 10
                    }
                },
                scales: {
                    x: {
                        grid: { color: 'rgba(255,255,255,0.04)' },
                        ticks: { color: '#64748b', font: { size: 10 } }
                    },
                    y: {
                        grid: { color: 'rgba(255,255,255,0.04)' },
                        ticks: { color: '#64748b', font: { size: 10 } },
                        beginAtZero: true
                    }
                }
            }
        });
    }

    // Pipeline Chart (Pie)
    const pipelineCtx = document.getElementById('pipelineChart');
    if (pipelineCtx) {
        pipelineChart = new Chart(pipelineCtx, {
            type: 'doughnut',
            data: {
                labels: ['Completed', 'Failed', 'Running', 'Pending'],
                datasets: [{
                    data: [data.completed || 0, data.failed || 0, data.running || 0, data.pending || 0],
                    backgroundColor: [
                        'rgba(16, 185, 129, 0.8)',
                        'rgba(239, 68, 68, 0.8)',
                        'rgba(245, 158, 11, 0.8)',
                        'rgba(59, 130, 246, 0.8)'
                    ],
                    borderColor: '#0b0d17',
                    borderWidth: 3,
                    hoverOffset: 8
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                cutout: '65%',
                plugins: {
                    legend: {
                        position: 'bottom',
                        labels: { color: '#94a3b8', padding: 12, font: { size: 11 } }
                    }
                }
            }
        });
    }
}

// ====== DATA LOADING ======
async function fetchJson(url) {
    try {
        const resp = await fetch(url);
        return await resp.json();
    } catch (e) { return null; }
}

async function refreshStats() {
    const stats = await fetchJson('/dashboard/api/stats');
    if (stats) {
        document.getElementById('statTotalJobs').textContent = stats.totalJobs || 0;
        document.getElementById('statCompleted').textContent = stats.completed || 0;
        document.getElementById('statFailed').textContent = stats.failed || 0;
        document.getElementById('statRunning').textContent = stats.running || 0;

        if (pipelineChart) {
            pipelineChart.data.datasets[0].data = [stats.completed, stats.failed, stats.running, stats.pending];
            pipelineChart.update();
        }
    }
}

async function refreshHealth() {
    const health = await fetchJson('/dashboard/api/health');
    if (health) {
        document.getElementById('memoryValue').textContent = health.usedMemoryMB + ' / ' + health.maxMemoryMB + ' MB';
        document.getElementById('memoryBar').style.width = health.memoryUsagePercent + '%';
        document.getElementById('cpuCores').textContent = health.availableProcessors;
    }
}

async function refreshJobs() {
    const jobs = await fetchJson('/dashboard/api/jobs');
    if (!jobs) return;
    const tbody = document.querySelector('#jobsTable tbody');
    tbody.innerHTML = jobs.map(job => {
        const statusClass = job.status === 'COMPLETED' ? 'success' :
            job.status === 'FAILED' ? 'error' :
            job.status === 'RUNNING' ? 'warning' : 'info';
        const progress = job.totalRows > 0 ? Math.round(job.processedRows / job.totalRows * 100) : 0;
        const time = job.createdAt ? job.createdAt.substring(11, 19) : '';
        return `<tr>
            <td class="mono">${(job.jobId || '').substring(0, 12)}</td>
            <td>${job.pipelineConfig ? job.pipelineConfig.name : 'N/A'}</td>
            <td><span class="status-badge ${statusClass}">${job.status}</span></td>
            <td><div class="progress-bar-mini"><div class="progress-fill" style="width:${progress}%"></div></div></td>
            <td>${job.triggeredBy || ''}</td>
            <td class="mono">${time}</td>
        </tr>`;
    }).join('');
}

async function refreshLogs() {
    const logs = await fetchJson('/dashboard/api/logs');
    if (!logs) return;
    const terminal = document.getElementById('logTerminal');
    terminal.innerHTML = logs.map(log => {
        const time = log.timestamp ? log.timestamp.substring(11, 23) : '';
        return `<div class="log-entry">
            <span class="log-time">${time}</span>
            <span class="log-level ${log.level}">${log.level}</span>
            <span class="log-logger">${log.logger || ''}</span>
            <span class="log-msg">${log.message || ''}</span>
        </div>`;
    }).join('') || '<div class="log-empty"><p>No log entries yet.</p></div>';
    terminal.scrollTop = 0;
}

async function loadPipelines() {
    const token = localStorage.getItem('jwt_token');
    const headers = token ? { 'Authorization': 'Bearer ' + token } : {};
    try {
        const resp = await fetch('/api/pipelines', { headers });
        const pipelines = await resp.json();
        const tbody = document.querySelector('#pipelinesTable tbody');
        tbody.innerHTML = pipelines.map(p => `<tr>
            <td class="mono">${p.id}</td>
            <td>${p.name}</td>
            <td><span class="status-badge info">${p.inputType}</span></td>
            <td class="mono">${p.cronExpression || '—'}</td>
            <td><span class="status-badge ${p.active ? 'success' : 'error'}">${p.active ? 'Active' : 'Inactive'}</span></td>
            <td><button class="refresh-btn" onclick="triggerPipeline(${p.id})">▶ Trigger</button></td>
        </tr>`).join('');
    } catch (e) { console.error(e); }
}

async function loadEndpoints() {
    const token = localStorage.getItem('jwt_token');
    const headers = token ? { 'Authorization': 'Bearer ' + token } : {};
    try {
        const resp = await fetch('/api/endpoints', { headers });
        const endpoints = await resp.json();
        const tbody = document.querySelector('#endpointsTable tbody');
        tbody.innerHTML = endpoints.map(ep => `<tr>
            <td class="mono">${ep.id}</td>
            <td class="mono">${ep.path}</td>
            <td><span class="status-badge info">${ep.httpMethod}</span></td>
            <td>${ep.description || '—'}</td>
            <td>${ep.linkedPipeline ? ep.linkedPipeline.name : '—'}</td>
            <td><span class="status-badge ${ep.active ? 'success' : 'error'}">${ep.active ? 'Yes' : 'No'}</span></td>
        </tr>`).join('');
    } catch (e) { console.error(e); }
}

async function triggerPipeline(id) {
    const token = localStorage.getItem('jwt_token');
    if (!token) { alert('Please login first'); return; }
    try {
        const resp = await fetch('/api/pipelines/' + id + '/trigger', {
            method: 'POST',
            headers: { 'Authorization': 'Bearer ' + token }
        });
        const data = await resp.json();
        alert('Pipeline triggered! Job ID: ' + data.jobId);
        refreshStats();
        refreshJobs();
    } catch (e) { alert('Error: ' + e.message); }
}

function filterLogs(level) {
    document.querySelectorAll('.filter-btn').forEach(b => b.classList.remove('active'));
    event.target.classList.add('active');
    document.querySelectorAll('.log-entry').forEach(entry => {
        const entryLevel = entry.querySelector('.log-level')?.textContent?.trim();
        entry.style.display = (level === 'ALL' || entryLevel === level) ? 'flex' : 'none';
    });
}

// ====== USER INFO ======
const username = localStorage.getItem('username') || 'Admin';
const roles = JSON.parse(localStorage.getItem('roles') || '[]');
document.getElementById('displayUsername').textContent = username;
document.getElementById('userAvatar').textContent = username.charAt(0).toUpperCase();
document.getElementById('displayRole').textContent = roles.includes('ROLE_ADMIN') ? 'Administrator' : 'User';

// ====== AUTO REFRESH ======
setInterval(() => { refreshStats(); refreshHealth(); }, 10000);
setInterval(refreshLogs, 5000);

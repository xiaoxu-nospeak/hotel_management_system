const API_BASE = '';

// 状态映射
const statusMap = {
    'OCCUPIED': { label: '已入住', class: 'status-occupied', icon: 'fa-user-check' },
    'AVAILABLE': { label: '空闲', class: 'status-available', icon: 'fa-check-circle' },
    'CLEANING': { label: '清洁中', class: 'status-cleaning', icon: 'fa-broom' },
    'MAINTENANCE': { label: '维修中', class: 'status-maintenance', icon: 'fa-tools' }
};

const bookingStatusMap = {
    'CHECKED_IN': { label: '已入住', class: 'bg-blue-100 text-blue-700' },
    'CONFIRMED': { label: '已确认', class: 'bg-green-100 text-green-700' },
    'PENDING': { label: '待确认', class: 'bg-yellow-100 text-yellow-700' },
    'CHECKED_OUT': { label: '已退房', class: 'bg-gray-100 text-gray-700' },
    'CANCELLED': { label: '已取消', class: 'bg-red-100 text-red-700' }
};

const memberLevelMap = {
    'DIAMOND': '钻石会员',
    'PLATINUM': '白金会员',
    'GOLD': '黄金会员',
    'SILVER': '白银会员',
    'REGULAR': '普通会员'
};

const staffStatusMap = {
    'ACTIVE': { label: '在职', class: 'bg-green-100 text-green-700' },
    'INACTIVE': { label: '离职', class: 'bg-red-100 text-red-700' },
    'ON_LEAVE': { label: '休假', class: 'bg-yellow-100 text-yellow-700' }
};

// 缓存数据
let roomsCache = [];
let guestsCache = [];
let reservationsCache = [];
let currentRoomFilter = 'ALL';

// 初始化
document.addEventListener('DOMContentLoaded', function() {
    document.getElementById('current-date').textContent = new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric' });
    loadDashboardData();

    // 全局搜索
    document.getElementById('global-search').addEventListener('input', function(e) {
        const keyword = e.target.value.trim();
        if (keyword.length > 0) {
            searchAll(keyword);
        }
    });
});

// ==================== 页面切换 ====================
function showPage(pageName) {
    document.querySelectorAll('[id^="page-"]').forEach(page => page.classList.add('hidden'));
    const target = document.getElementById(`page-${pageName}`);
    if (target) {
        target.classList.remove('hidden');
        target.classList.add('animate-fade-in');
    }

    document.querySelectorAll('.nav-item').forEach(item => item.classList.remove('active'));
    const navItem = document.querySelector(`[data-page="${pageName}"]`);
    if (navItem) navItem.classList.add('active');

    if (window.innerWidth < 1024) {
        document.getElementById('sidebar').classList.add('-translate-x-full');
    }

    // 加载对应页面数据
    switch(pageName) {
        case 'dashboard': loadDashboardData(); break;
        case 'rooms': loadRooms(); break;
        case 'reservations': loadReservations(); break;
        case 'guests': loadGuests(); break;
        case 'staff': loadStaff(); break;
    }
}

function toggleSidebar() {
    document.getElementById('sidebar').classList.toggle('-translate-x-full');
}

// ==================== API 请求封装 ====================
async function apiGet(endpoint) {
    try {
        const response = await fetch(`${API_BASE}${endpoint}`);
        if (!response.ok) throw new Error(`HTTP ${response.status}`);
        return await response.json();
    } catch (error) {
        showToast('请求失败: ' + error.message, 'error');
        throw error;
    }
}

async function apiPost(endpoint, data) {
    try {
        const response = await fetch(`${API_BASE}${endpoint}`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(data)
        });
        const result = await response.json();
        if (!response.ok || !result.success) {
            throw new Error(result.message || `HTTP ${response.status}`);
        }
        return result;
    } catch (error) {
        showToast('操作失败: ' + error.message, 'error');
        throw error;
    }
}

async function apiPut(endpoint, data) {
    try {
        const response = await fetch(`${API_BASE}${endpoint}`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(data)
        });
        const result = await response.json();
        if (!response.ok || !result.success) {
            throw new Error(result.message || `HTTP ${response.status}`);
        }
        return result;
    } catch (error) {
        showToast('操作失败: ' + error.message, 'error');
        throw error;
    }
}

async function apiDelete(endpoint) {
    try {
        const response = await fetch(`${API_BASE}${endpoint}`, { method: 'DELETE' });
        const result = await response.json();
        if (!response.ok || !result.success) {
            throw new Error(result.message || `HTTP ${response.status}`);
        }
        return result;
    } catch (error) {
        showToast('删除失败: ' + error.message, 'error');
        throw error;
    }
}

async function apiPatch(endpoint) {
    try {
        const response = await fetch(`${API_BASE}${endpoint}`, { method: 'POST' });
        const result = await response.json();
        if (!response.ok || !result.success) {
            throw new Error(result.message || `HTTP ${response.status}`);
        }
        return result;
    } catch (error) {
        showToast('操作失败: ' + error.message, 'error');
        throw error;
    }
}

// ==================== 仪表盘 ====================
async function loadDashboardData() {
    try {
        const statsRes = await apiGet('/api/dashboard/stats');
        if (statsRes.success) {
            const s = statsRes.data;
            animateNumber('stat-occupancy', s.occupiedRate || 0, '%');
            animateNumber('stat-revenue', s.todayRevenue || 0, '¥');
            animateNumber('stat-reservations', s.todayReservations || 0, '');
            animateNumber('stat-guests', s.totalGuests || 0, '');
            animateNumber('stat-total-rooms', s.totalRooms || 0, '');
            document.getElementById('bar-occupancy').style.width = (s.occupiedRate || 0) + '%';
        }

        // 加载房间状态统计
        const roomStatsRes = await apiGet('/api/rooms/stats');
        if (roomStatsRes.success) {
            renderRoomStatusLegend(roomStatsRes.data);
        }

        // 加载最近预订
        const resRes = await apiGet('/api/reservations');
        if (resRes.success) {
            reservationsCache = resRes.data;
            renderRecentReservations(resRes.data.slice(0, 3));
        }
    } catch (e) {
        console.error('加载仪表盘数据失败', e);
    }
}

function renderRoomStatusLegend(stats) {
    const container = document.getElementById('room-status-legend');
    const statusLabels = { 'OCCUPIED': '已入住', 'AVAILABLE': '空闲', 'CLEANING': '清洁中', 'MAINTENANCE': '维修中' };
    const statusColors = { 'OCCUPIED': 'bg-green-500', 'AVAILABLE': 'bg-gray-300', 'CLEANING': 'bg-yellow-500', 'MAINTENANCE': 'bg-red-500' };

    let html = '';
    let total = 0;
    stats.forEach(([status, count]) => total += Number(count));

    stats.forEach(([status, count]) => {
        const pct = total > 0 ? Math.round((Number(count) / total) * 100) : 0;
        html += `
            <div class="flex items-center justify-between">
                <div class="flex items-center space-x-2">
                    <div class="w-3 h-3 rounded-full ${statusColors[status] || 'bg-gray-300'}"></div>
                    <span class="text-sm text-gray-600">${statusLabels[status] || status}</span>
                </div>
                <span class="text-sm font-semibold text-gray-800">${count}间 (${pct}%)</span>
            </div>
        `;
    });
    container.innerHTML = html;
}

function renderRecentReservations(reservations) {
    const container = document.getElementById('recent-reservations');
    container.innerHTML = reservations.map(r => {
        const status = bookingStatusMap[r.status] || { label: r.status, class: 'bg-gray-100 text-gray-700' };
        return `
            <div class="flex items-center justify-between p-4 bg-white/60 rounded-xl hover:bg-white/80 transition-all cursor-pointer group">
                <div class="flex items-center space-x-4">
                    <div class="w-10 h-10 rounded-full bg-gradient-to-br from-blue-100 to-blue-200 flex items-center justify-center">
                        <i class="fas fa-receipt text-blue-600"></i>
                    </div>
                    <div>
                        <p class="font-medium text-gray-800 group-hover:text-primary transition-colors">${r.bookingNo} - ${r.room.roomType} ${r.room.roomNumber}</p>
                        <p class="text-sm text-gray-500">${r.guest.name} · ${r.nights}晚 · ${r.checkInDate} 入住</p>
                    </div>
                </div>
                <div class="text-right">
                    <p class="text-sm font-semibold text-gray-800">¥${r.amount.toLocaleString()}</p>
                    <span class="px-2 py-0.5 rounded-full text-xs font-medium ${status.class}">${status.label}</span>
                </div>
            </div>
        `;
    }).join('');
}

// ==================== 客房管理 ====================
async function loadRooms() {
    try {
        const res = await apiGet('/api/rooms');
        if (res.success) {
            roomsCache = res.data;
            renderRooms(res.data);
        }
    } catch (e) {
        console.error('加载房间失败', e);
    }
}

function renderRooms(rooms) {
    const grid = document.getElementById('rooms-grid');
    const filtered = currentRoomFilter === 'ALL' ? rooms : rooms.filter(r => r.status === currentRoomFilter);

    grid.innerHTML = filtered.map(room => {
        const status = statusMap[room.status] || { label: room.status, class: 'bg-gray-100 text-gray-700', icon: 'fa-circle' };
        return `
            <div class="room-card glass-effect rounded-2xl p-5 shadow-lg border border-white/50 cursor-pointer group">
                <div class="flex justify-between items-start mb-4">
                    <div>
                        <h4 class="text-lg font-bold text-gray-800 group-hover:text-primary transition-colors">${room.roomNumber}</h4>
                        <p class="text-sm text-gray-500">${room.roomType} · ${room.floor}</p>
                    </div>
                    <span class="px-3 py-1 rounded-full text-xs font-medium ${status.class} flex items-center space-x-1">
                        <i class="fas ${status.icon}"></i><span>${status.label}</span>
                    </span>
                </div>
                <div class="flex justify-between items-end">
                    <div>
                        <p class="text-2xl font-bold text-gray-800">¥${room.price}</p>
                        <p class="text-xs text-gray-400">每晚</p>
                    </div>
                    <div class="flex space-x-2">
                        <button onclick="event.stopPropagation(); updateRoomStatus(${room.id}, 'AVAILABLE')" class="px-3 py-1.5 rounded-lg bg-green-50 text-green-600 text-xs hover:bg-green-100 transition-all" title="设为空闲"><i class="fas fa-check"></i></button>
                        <button onclick="event.stopPropagation(); updateRoomStatus(${room.id}, 'CLEANING')" class="px-3 py-1.5 rounded-lg bg-yellow-50 text-yellow-600 text-xs hover:bg-yellow-100 transition-all" title="设为清洁中"><i class="fas fa-broom"></i></button>
                        <button onclick="event.stopPropagation(); updateRoomStatus(${room.id}, 'MAINTENANCE')" class="px-3 py-1.5 rounded-lg bg-red-50 text-red-600 text-xs hover:bg-red-100 transition-all" title="设为维修中"><i class="fas fa-tools"></i></button>
                    </div>
                </div>
            </div>
        `;
    }).join('');
}

function filterRooms(status) {
    currentRoomFilter = status;
    document.querySelectorAll('.room-filter').forEach(btn => {
        btn.classList.remove('bg-primary', 'text-white', 'shadow-lg');
        btn.classList.add('bg-white', 'text-gray-600', 'shadow-sm', 'border', 'border-gray-200');
    });
    event.target.classList.remove('bg-white', 'text-gray-600', 'shadow-sm', 'border', 'border-gray-200');
    event.target.classList.add('bg-primary', 'text-white', 'shadow-lg');
    renderRooms(roomsCache);
}

async function updateRoomStatus(id, status) {
    try {
        const res = await apiPatch(`/api/rooms/${id}/status?status=${status}`);
        if (res.success) {
            showToast('房间状态已更新', 'success');
            loadRooms();
            loadDashboardData();
        }
    } catch (e) {}
}

// ==================== 预订管理 ====================
async function loadReservations() {
    try {
        const res = await apiGet('/api/reservations');
        if (res.success) {
            reservationsCache = res.data;
            renderReservations(res.data);
        }
    } catch (e) {
        console.error('加载预订失败', e);
    }
}

function renderReservations(reservations) {
    const tbody = document.getElementById('reservations-table');
    tbody.innerHTML = reservations.map(r => {
        const status = bookingStatusMap[r.status] || { label: r.status, class: 'bg-gray-100 text-gray-700' };
        let actions = '';
        if (r.status === 'CONFIRMED' || r.status === 'PENDING') {
            actions += `<button onclick="checkInReservation(${r.id})" class="text-blue-600 hover:text-blue-800 mr-2" title="入住"><i class="fas fa-sign-in-alt"></i></button>`;
        }
        if (r.status === 'CHECKED_IN') {
            actions += `<button onclick="checkOutReservation(${r.id})" class="text-green-600 hover:text-green-800 mr-2" title="退房"><i class="fas fa-sign-out-alt"></i></button>`;
        }
        if (r.status !== 'CHECKED_OUT' && r.status !== 'CANCELLED') {
            actions += `<button onclick="cancelReservation(${r.id})" class="text-red-600 hover:text-red-800 mr-2" title="取消"><i class="fas fa-times-circle"></i></button>`;
        }
        actions += `<button onclick="deleteReservation(${r.id})" class="text-gray-400 hover:text-gray-600" title="删除"><i class="fas fa-trash"></i></button>`;

        return `
            <tr class="table-row">
                <td class="px-6 py-4 text-sm font-medium text-gray-800">${r.bookingNo}</td>
                <td class="px-6 py-4 text-sm text-gray-600">${r.guest.name}</td>
                <td class="px-6 py-4 text-sm text-gray-600">${r.room.roomNumber}</td>
                <td class="px-6 py-4 text-sm text-gray-600">${r.checkInDate}</td>
                <td class="px-6 py-4 text-sm text-gray-600">${r.checkOutDate}</td>
                <td class="px-6 py-4 text-sm font-semibold text-gray-800">¥${r.amount.toLocaleString()}</td>
                <td class="px-6 py-4"><span class="px-3 py-1 rounded-full text-xs font-medium ${status.class}">${status.label}</span></td>
                <td class="px-6 py-4">${actions}</td>
            </tr>
        `;
    }).join('');
}

async function checkInReservation(id) {
    try {
        const res = await apiPatch(`/api/reservations/${id}/checkin`);
        if (res.success) {
            showToast('入住办理成功', 'success');
            loadReservations();
            loadDashboardData();
        }
    } catch (e) {}
}

async function checkOutReservation(id) {
    try {
        const res = await apiPatch(`/api/reservations/${id}/checkout`);
        if (res.success) {
            showToast('退房办理成功', 'success');
            loadReservations();
            loadDashboardData();
        }
    } catch (e) {}
}

async function cancelReservation(id) {
    if (!confirm('确定要取消此预订吗？')) return;
    try {
        const res = await apiPatch(`/api/reservations/${id}/cancel`);
        if (res.success) {
            showToast('预订已取消', 'success');
            loadReservations();
            loadDashboardData();
        }
    } catch (e) {}
}

async function deleteReservation(id) {
    if (!confirm('确定要删除此预订吗？此操作不可恢复。')) return;
    try {
        const res = await apiDelete(`/api/reservations/${id}`);
        if (res.success) {
            showToast('预订已删除', 'success');
            loadReservations();
            loadDashboardData();
        }
    } catch (e) {}
}

// ==================== 客户管理 ====================
async function loadGuests() {
    try {
        const res = await apiGet('/api/guests');
        if (res.success) {
            guestsCache = res.data;
            renderGuests(res.data);
        }
    } catch (e) {
        console.error('加载客户失败', e);
    }
}

function renderGuests(guests) {
    const grid = document.getElementById('guests-grid');
    const levelClasses = {
        'DIAMOND': 'tag-gradient-gold text-white',
        'PLATINUM': 'bg-gray-100 text-gray-700 border border-gray-300',
        'GOLD': 'tag-gradient-blue text-white',
        'SILVER': 'bg-blue-50 text-blue-700',
        'REGULAR': 'bg-gray-50 text-gray-600'
    };

    grid.innerHTML = guests.map(guest => {
        const levelClass = levelClasses[guest.memberLevel] || 'bg-gray-50 text-gray-600';
        return `
            <div class="glass-effect rounded-2xl p-6 shadow-lg border border-white/50 card-hover group">
                <div class="flex items-start justify-between mb-4">
                    <div class="flex items-center space-x-4">
                        <img src="https://ui-avatars.com/api/?name=${encodeURIComponent(guest.name)}&background=random" class="w-14 h-14 rounded-full border-2 border-white shadow-md" alt="">
                        <div>
                            <h4 class="font-bold text-gray-800 group-hover:text-primary transition-colors">${guest.name}</h4>
                            <p class="text-xs text-gray-500">${guest.phone}</p>
                        </div>
                    </div>
                    <span class="px-3 py-1 rounded-full text-xs font-medium ${levelClass}">${memberLevelMap[guest.memberLevel] || guest.memberLevel}</span>
                </div>
                <div class="grid grid-cols-2 gap-4 mt-4 pt-4 border-t border-gray-100">
                    <div><p class="text-xs text-gray-400 mb-1">入住次数</p><p class="text-lg font-bold text-gray-800">${guest.totalVisits}次</p></div>
                    <div><p class="text-xs text-gray-400 mb-1">累计消费</p><p class="text-lg font-bold text-secondary">¥${guest.totalSpent.toLocaleString()}</p></div>
                </div>
                <div class="mt-4 flex space-x-2">
                    <button onclick="event.stopPropagation(); openGuestDetailModal(${guest.id})" class="flex-1 py-2 rounded-lg bg-primary/5 text-primary text-sm font-medium hover:bg-primary hover:text-white transition-all">查看详情</button>
                    <button onclick="deleteGuest(${guest.id})" class="flex-1 py-2 rounded-lg bg-red-50 text-red-600 text-sm font-medium hover:bg-red-500 hover:text-white transition-all">删除</button>
                </div>
            </div>
        `;
    }).join('');
}

async function deleteGuest(id) {
    if (!confirm('确定要删除此客户吗？')) return;
    try {
        const res = await apiDelete(`/api/guests/${id}`);
        if (res.success) {
            showToast('客户已删除', 'success');
            loadGuests();
            loadDashboardData();
        }
    } catch (e) {}
}

// ==================== 员工管理 ====================
async function loadStaff() {
    try {
        const res = await apiGet('/api/staff');
        if (res.success) {
            renderStaff(res.data);
        }
    } catch (e) {
        console.error('加载员工失败', e);
    }
}


//员工数据渲染成HTML表格
function renderStaff(staffList) {
    const tbody = document.getElementById('staff-table');
    tbody.innerHTML = staffList.map(s => {
        const status = staffStatusMap[s.status] || { label: s.status, class: 'bg-gray-100 text-gray-700' };
        return `
            <tr class="table-row cursor-pointer" onclick="openEditStaffModal(${s.id})">
                <td class="px-6 py-4">
                    <div class="flex items-center space-x-3">
                        <img src="https://ui-avatars.com/api/?name=${encodeURIComponent(s.name)}&background=1e3a5f&color=fff" class="w-10 h-10 rounded-full" alt="">
                        <div>
                            <p class="text-sm font-medium text-gray-800">${s.name}</p>
                            <p class="text-xs text-gray-500">${s.username}</p>
                        </div>
                    </div>
                </td>
                <td class="px-6 py-4 text-sm text-gray-600">${s.role}</td>
                <td class="px-6 py-4 text-sm text-gray-600">${s.department || '-'}</td>
                <td class="px-6 py-4 text-sm text-gray-600">${s.phone || '-'}</td>
                <td class="px-6 py-4 text-sm text-gray-600">${s.createdAt ? s.createdAt.substring(0, 10) : '-'}</td>
                <td class="px-6 py-4"><span class="px-3 py-1 rounded-full text-xs font-medium ${status.class}">${status.label}</span></td>
            </tr>
        `;
    }).join('');
}

// ==================== 搜索 ====================
async function searchAll(keyword) {
    try {
        const res = await apiGet(`/api/guests/search?keyword=${encodeURIComponent(keyword)}`);
        if (res.success && res.data.length > 0) {
            showPage('guests');
            renderGuests(res.data);
        }
    } catch (e) {}
}

// ==================== 模态框 ====================
function openModal(type) {
    const overlay = document.getElementById('modal-overlay');
    const content = document.getElementById('modal-content');
    const title = document.getElementById('modal-title');
    const body = document.getElementById('modal-body');

    overlay.classList.remove('hidden');
    setTimeout(() => {
        content.classList.remove('scale-95', 'opacity-0');
        content.classList.add('scale-100', 'opacity-100');
    }, 10);

    if (type === 'add-room') {
        title.textContent = '添加新房间';
        body.innerHTML = `
            <form onsubmit="submitRoom(event)" class="space-y-4">
                <div><label class="block text-sm font-medium text-gray-700 mb-1">房间号</label><input type="text" name="roomNumber" required class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary" placeholder="例：1206"></div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">房型</label><select name="roomType" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary"><option>豪华大床房</option><option>标准双床房</option><option>海景房</option><option>行政套房</option><option>总统套房</option></select></div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">楼层</label><input type="text" name="floor" required class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary" placeholder="例：12F"></div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">价格/晚</label><input type="number" name="price" required min="1" step="0.01" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary" placeholder="¥0"></div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">描述</label><textarea name="description" rows="2" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary" placeholder="房间描述..."></textarea></div>
                <button type="submit" class="w-full btn-gradient text-white py-3 rounded-xl font-medium shadow-lg mt-2">确认添加</button>
            </form>
        `;
    } else if (type === 'new-booking') {
        title.textContent = '新建预订';
        body.innerHTML = `
            <form onsubmit="submitReservation(event)" class="space-y-4">
                <div><label class="block text-sm font-medium text-gray-700 mb-1">选择客户</label>
                    <select name="guestId" id="modal-guest-select" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary">
                        <option value="">加载中...</option>
                    </select>
                </div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">选择房间</label>
                    <select name="roomId" id="modal-room-select" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary">
                        <option value="">加载中...</option>
                    </select>
                </div>
                <div class="grid grid-cols-2 gap-4">
                    <div><label class="block text-sm font-medium text-gray-700 mb-1">入住日期</label><input type="date" name="checkInDate" required class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary"></div>
                    <div><label class="block text-sm font-medium text-gray-700 mb-1">退房日期</label><input type="date" name="checkOutDate" required class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary"></div>
                </div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">备注</label><textarea name="remark" rows="2" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary" placeholder="特殊要求..."></textarea></div>
                <button type="submit" class="w-full btn-gradient text-white py-3 rounded-xl font-medium shadow-lg mt-2">确认预订</button>
            </form>
        `;
        // 加载客户和房间选项
        loadModalOptions();
    } else if (type === 'add-guest') {
        title.textContent = '添加新客户';
        body.innerHTML = `
            <form onsubmit="submitGuest(event)" class="space-y-4">
                <div><label class="block text-sm font-medium text-gray-700 mb-1">姓名</label><input type="text" name="name" required class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary" placeholder="客户姓名"></div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">电话</label><input type="tel" name="phone" required pattern="^1[3-9]\\d{9}$" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary" placeholder="138-0000-0000"></div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">邮箱</label><input type="email" name="email" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary" placeholder="example@email.com"></div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">身份证号</label><input type="text" name="idCard" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary" placeholder="18位身份证号"></div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">会员等级</label>
                    <select name="memberLevel" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary">
                        <option value="REGULAR">普通会员</option>
                        <option value="SILVER">白银会员</option>
                        <option value="GOLD">黄金会员</option>
                        <option value="PLATINUM">白金会员</option>
                        <option value="DIAMOND">钻石会员</option>
                    </select>
                </div>
                <button type="submit" class="w-full btn-gradient text-white py-3 rounded-xl font-medium shadow-lg mt-2">确认添加</button>
            </form>
        `;
    } else if (type === 'add-staff') {
        title.textContent = '添加新员工';
        body.innerHTML = `
            <form onsubmit="submitStaff(event)" class="space-y-4">
                <div><label class="block text-sm font-medium text-gray-700 mb-1">用户名</label><input type="text" name="username" required class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary" placeholder="登录用户名"></div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">密码</label><input type="password" name="password" required class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary" placeholder="登录密码"></div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">姓名</label><input type="text" name="name" required class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary" placeholder="真实姓名"></div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">职位</label><input type="text" name="role" required class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary" placeholder="例：前台经理"></div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">部门</label><input type="text" name="department" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary" placeholder="例：前厅部"></div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">电话</label><input type="tel" name="phone" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary" placeholder="联系电话"></div>
                <button type="submit" class="w-full btn-gradient text-white py-3 rounded-xl font-medium shadow-lg mt-2">确认添加</button>
            </form>
        `;
    }
}

async function loadModalOptions() {
    try {
        // 加载所有房间（与客房管理一致）和全部客户
        const [guestsRes, roomsRes] = await Promise.all([
            apiGet('/api/guests'),
            apiGet('/api/rooms')
        ]);

        if (guestsRes.success) {
            const select = document.getElementById('modal-guest-select');
            select.innerHTML = '<option value="">请选择客户</option>' +
                guestsRes.data.map(g => `<option value="${g.id}">${g.name} (${g.phone})</option>`).join('');
        }

        if (roomsRes.success) {
            const select = document.getElementById('modal-room-select');
            const rooms = roomsRes.data;

            // 按状态分组
            const availableRooms = rooms.filter(r => r.status === 'AVAILABLE');
            const occupiedRooms = rooms.filter(r => r.status === 'OCCUPIED');
            const cleaningRooms = rooms.filter(r => r.status === 'CLEANING');
            const maintenanceRooms = rooms.filter(r => r.status === 'MAINTENANCE');

            let html = '<option value="">请选择房间</option>';

            // 空闲房间 - 可选
            if (availableRooms.length > 0) {
                html += '<optgroup label="🟢 空闲房间（可预订）">';
                html += availableRooms.map(r =>
                    `<option value="${r.id}">${r.roomNumber} - ${r.roomType} (¥${r.price}/晚)</option>`
                ).join('');
                html += '</optgroup>';
            }

            // 已入住 - 禁用但可见
            if (occupiedRooms.length > 0) {
                html += '<optgroup label="🔴 已入住（不可选）">';
                html += occupiedRooms.map(r =>
                    `<option value="${r.id}" disabled>${r.roomNumber} - ${r.roomType} (¥${r.price}/晚) [${r.guest ? r.guest.name : '已入住'}]</option>`
                ).join('');
                html += '</optgroup>';
            }

            // 清洁中 - 禁用但可见
            if (cleaningRooms.length > 0) {
                html += '<optgroup label="🟡 清洁中（不可选）">';
                html += cleaningRooms.map(r =>
                    `<option value="${r.id}" disabled>${r.roomNumber} - ${r.roomType} (¥${r.price}/晚) [清洁中]</option>`
                ).join('');
                html += '</optgroup>';
            }

            // 维修中 - 禁用但可见
            if (maintenanceRooms.length > 0) {
                html += '<optgroup label="🔵 维修中（不可选）">';
                html += maintenanceRooms.map(r =>
                    `<option value="${r.id}" disabled>${r.roomNumber} - ${r.roomType} (¥${r.price}/晚) [维修中]</option>`
                ).join('');
                html += '</optgroup>';
            }

            select.innerHTML = html;
        }
    } catch (e) {
        console.error('加载选项失败', e);
    }
}

function closeModal() {
    const overlay = document.getElementById('modal-overlay');
    const content = document.getElementById('modal-content');
    content.classList.remove('scale-100', 'opacity-100');
    content.classList.add('scale-95', 'opacity-0');
    setTimeout(() => overlay.classList.add('hidden'), 300);
}

document.getElementById('modal-overlay').addEventListener('click', function(e) {
    if (e.target === this) closeModal();
});

// ==================== 表单提交 ====================
async function submitRoom(event) {
    event.preventDefault();
    const form = event.target;
    const data = {
        roomNumber: form.roomNumber.value,
        roomType: form.roomType.value,
        floor: form.floor.value,
        price: parseFloat(form.price.value),
        description: form.description.value
    };
    try {
        const res = await apiPost('/api/rooms', data);
        if (res.success) {
            showToast('房间添加成功', 'success');
            closeModal();
            loadRooms();
            loadDashboardData();
        }
    } catch (e) {}
}

async function submitReservation(event) {
    event.preventDefault();
    const form = event.target;
    const data = {
        guestId: parseInt(form.guestId.value),
        roomId: parseInt(form.roomId.value),
        checkInDate: form.checkInDate.value,
        checkOutDate: form.checkOutDate.value,
        remark: form.remark.value
    };
    try {
        const res = await apiPost('/api/reservations', data);
        if (res.success) {
            showToast('预订创建成功', 'success');
            closeModal();
            loadReservations();
            loadDashboardData();
            loadRooms();
        }
    } catch (e) {}
}

async function submitGuest(event) {
    event.preventDefault();
    const form = event.target;
    const data = {
        name: form.name.value,
        phone: form.phone.value,
        email: form.email.value,
        idCard: form.idCard.value,
        memberLevel: form.memberLevel.value
    };
    try {
        const res = await apiPost('/api/guests', data);
        if (res.success) {
            showToast('客户添加成功', 'success');
            closeModal();
            loadGuests();
            loadDashboardData();
        }
    } catch (e) {}
}

async function submitStaff(event) {
    event.preventDefault();
    const form = event.target;
    const data = {
        username: form.username.value,
        password: form.password.value,
        name: form.name.value,
        role: form.role.value,
        department: form.department.value,
        phone: form.phone.value
    };
    try {
        const res = await apiPost('/api/staff', data);
        if (res.success) {
            showToast('员工添加成功', 'success');
            closeModal();
            loadStaff();
        }
    } catch (e) {}
}

// ==================== 工具函数 ====================
function animateNumber(elementId, target, prefix = '') {
    const el = document.getElementById(elementId);
    if (!el) return;
    let current = 0;
    const increment = target / 40;
    const timer = setInterval(() => {
        current += increment;
        if (current >= target) {
            current = target;
            clearInterval(timer);
        }
        const display = prefix === '¥' ? prefix + Math.floor(current).toLocaleString() : Math.floor(current).toLocaleString() + prefix;
        el.textContent = display;
    }, 25);
}

function showToast(message, type = 'info') {
    const container = document.getElementById('toast-container');
    const toast = document.createElement('div');
    const colors = {
        success: 'bg-green-500',
        error: 'bg-red-500',
        info: 'bg-blue-500',
        warning: 'bg-yellow-500'
    };
    const icons = {
        success: 'fa-check-circle',
        error: 'fa-times-circle',
        info: 'fa-info-circle',
        warning: 'fa-exclamation-circle'
    };
    toast.className = `toast-enter ${colors[type] || colors.info} text-white px-6 py-3 rounded-xl shadow-lg flex items-center space-x-3 min-w-[280px]`;
    toast.innerHTML = `<i class="fas ${icons[type] || icons.info}"></i><span class="font-medium">${message}</span>`;
    container.appendChild(toast);
    setTimeout(() => {
        toast.style.opacity = '0';
        toast.style.transform = 'translateX(100%)';
        toast.style.transition = 'all 0.3s ease';
        setTimeout(() => toast.remove(), 300);
    }, 3000);
}


//员工管理的修改问题解决
async function openEditStaffModal(id) {
    try {
        const res = await apiGet(`/api/staff/${id}`);
        if (!res.success) return;
        const s = res.data;

        const overlay = document.getElementById('modal-overlay');
        const content = document.getElementById('modal-content');
        const title = document.getElementById('modal-title');
        const body = document.getElementById('modal-body');

        overlay.classList.remove('hidden');
        setTimeout(() => {
            content.classList.remove('scale-95', 'opacity-0');
            content.classList.add('scale-100', 'opacity-100');
        }, 10);

        title.textContent = '编辑员工';
        body.innerHTML = `
            <form onsubmit="submitEditStaff(event, ${s.id})" class="space-y-4">
                <div><label class="block text-sm font-medium text-gray-700 mb-1">姓名</label><input type="text" name="name" required value="${s.name}" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary"></div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">职位</label><input type="text" name="role" required value="${s.role}" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary"></div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">部门</label><input type="text" name="department" value="${s.department || ''}" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary"></div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">电话</label><input type="tel" name="phone" value="${s.phone || ''}" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary"></div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">邮箱</label><input type="email" name="email" value="${s.email || ''}" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary"></div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">状态</label>
                    <select name="status" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary">
                        <option value="ACTIVE" ${s.status === 'ACTIVE' ? 'selected' : ''}>在职</option>
                        <option value="INACTIVE" ${s.status === 'INACTIVE' ? 'selected' : ''}>离职</option>
                        <option value="ON_LEAVE" ${s.status === 'ON_LEAVE' ? 'selected' : ''}>休假</option>
                    </select>
                </div>
                <button type="submit" class="w-full btn-gradient text-white py-3 rounded-xl font-medium shadow-lg mt-2">保存修改</button>
            </form>
        `;
    } catch (e) {}
}

async function submitEditStaff(event, id) {
    event.preventDefault();
    const form = event.target;
    const data = {
        username: 'placeholder',
        name: form.name.value,
        role: form.role.value,
        department: form.department.value,
        phone: form.phone.value,
        email: form.email.value,
        status: form.status.value
    };
    try {
        const res = await apiPut(`/api/staff/${id}`, data);
        if (res.success) {
            showToast('员工信息已更新', 'success');
            closeModal();
            loadStaff();
        }
    } catch (e) {}
}

//用户详情弹窗效果
async function openGuestDetailModal(guestId) {
    try {
        // 并行加载客户信息和预订记录
        const [guestRes, bookingsRes] = await Promise.all([
            apiGet(`/api/guests/${guestId}`),
            apiGet(`/api/reservations/guest/${guestId}`)
        ]);

        if (!guestRes.success) return;
        const guest = guestRes.data;
        const bookings = bookingsRes.success ? bookingsRes.data : [];

        const overlay = document.getElementById('modal-overlay');
        const content = document.getElementById('modal-content');
        const title = document.getElementById('modal-title');
        const body = document.getElementById('modal-body');

        overlay.classList.remove('hidden');
        setTimeout(() => {
            content.classList.remove('scale-95', 'opacity-0');
            content.classList.add('scale-100', 'opacity-100');
        }, 10);

        title.textContent = '客户详情';

        const levelClass = {
            'DIAMOND': 'tag-gradient-gold text-white',
            'PLATINUM': 'bg-gray-100 text-gray-700 border border-gray-300',
            'GOLD': 'tag-gradient-blue text-white',
            'SILVER': 'bg-blue-50 text-blue-700',
            'REGULAR': 'bg-gray-50 text-gray-600'
        }[guest.memberLevel] || 'bg-gray-50 text-gray-600';

        let bookingsHtml = '';
        if (bookings.length === 0) {
            bookingsHtml = '<p class="text-center text-gray-400 py-8">暂无预订记录</p>';
        } else {
            bookingsHtml = `
                <table class="w-full text-sm">
                    <thead>
                        <tr class="border-b border-gray-200">
                            <th class="py-2 text-left text-xs font-semibold text-gray-500">预订号</th>
                            <th class="py-2 text-left text-xs font-semibold text-gray-500">房间</th>
                            <th class="py-2 text-left text-xs font-semibold text-gray-500">入住</th>
                            <th class="py-2 text-left text-xs font-semibold text-gray-500">退房</th>
                            <th class="py-2 text-left text-xs font-semibold text-gray-500">金额</th>
                            <th class="py-2 text-left text-xs font-semibold text-gray-500">状态</th>
                        </tr>
                    </thead>
                    <tbody class="divide-y divide-gray-100">
                        ${bookings.map(b => {
                const status = bookingStatusMap[b.status] || { label: b.status, class: 'bg-gray-100 text-gray-700' };
                return `
                                <tr class="hover:bg-gray-50 transition-colors">
                                    <td class="py-2 font-medium text-gray-800">${b.bookingNo}</td>
                                    <td class="py-2 text-gray-600">${b.room.roomNumber}</td>
                                    <td class="py-2 text-gray-600">${b.checkInDate}</td>
                                    <td class="py-2 text-gray-600">${b.checkOutDate}</td>
                                    <td class="py-2 font-semibold text-gray-800">¥${b.amount.toLocaleString()}</td>
                                    <td class="py-2"><span class="px-2 py-0.5 rounded-full text-xs font-medium ${status.class}">${status.label}</span></td>
                                </tr>
                            `;
            }).join('')}
                    </tbody>
                </table>
            `;
        }

        body.innerHTML = `
            <div class="space-y-6">
                <!-- 客户基本信息 -->
                <div class="flex items-center space-x-4 pb-4 border-b border-gray-100">
                    <img src="https://ui-avatars.com/api/?name=${encodeURIComponent(guest.name)}&background=random&size=128" class="w-16 h-16 rounded-full border-2 border-white shadow-md" alt="">
                    <div>
                        <h3 class="text-xl font-bold text-gray-800">${guest.name}</h3>
                        <div class="flex items-center space-x-2 mt-1">
                            <span class="px-2 py-0.5 rounded-full text-xs font-medium ${levelClass}">${memberLevelMap[guest.memberLevel] || guest.memberLevel}</span>
                            <span class="text-sm text-gray-500">${guest.phone}</span>
                        </div>
                        ${guest.email ? `<p class="text-sm text-gray-400 mt-0.5">${guest.email}</p>` : ''}
                    </div>
                </div>
                
                <!-- 统计信息 -->
                <div class="grid grid-cols-3 gap-4">
                    <div class="bg-gray-50 rounded-xl p-3 text-center">
                        <p class="text-xs text-gray-400">入住次数</p>
                        <p class="text-lg font-bold text-gray-800">${guest.totalVisits}次</p>
                    </div>
                    <div class="bg-gray-50 rounded-xl p-3 text-center">
                        <p class="text-xs text-gray-400">累计消费</p>
                        <p class="text-lg font-bold text-secondary">¥${guest.totalSpent.toLocaleString()}</p>
                    </div>
                    <div class="bg-gray-50 rounded-xl p-3 text-center">
                        <p class="text-xs text-gray-400">预订记录</p>
                        <p class="text-lg font-bold text-primary">${bookings.length}条</p>
                    </div>
                </div>
                
                <!-- 预订历史 -->
                <div>
                    <h4 class="text-sm font-bold text-gray-700 mb-3">预订历史</h4>
                    <div class="max-h-64 overflow-y-auto scrollbar-hide rounded-xl border border-gray-100">
                        ${bookingsHtml}
                    </div>
                </div>
            </div>
        `;
    } catch (e) {
        console.error('加载客户详情失败', e);
    }
}


// 响应式
window.addEventListener('resize', () => {
    if (window.innerWidth >= 1024) {
        document.getElementById('sidebar').classList.remove('-translate-x-full');
    }
});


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

// 预订分页状态
let reservationPage = { current: 0, size: 10, total: 0, totalPages: 0 };
let reservationFilterStatus = null;
let reservationSearchKeyword = '';
let reservationSearchTimer = null;

// 获取本地日期字符串（YYYY-MM-DD），不受 UTC 影响
function getLocalDateString(date = new Date()) {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
}

// 初始化 — 先检查登录状态，再加载数据
document.addEventListener('DOMContentLoaded', function() {
    // 【修改】先验证 JWT Token，未登录则跳转到登录页
    const token = localStorage.getItem('accessToken');
    if (!token) {
        window.location.href = '/login.html';
        return;
    }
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
        case 'operations': loadOperations(); break;
        case 'reservations': loadReservations(); break;
        case 'guests': loadGuests(); break;
        case 'customer-analytics': loadCustomerAnalytics(); break;
        case 'staff': loadStaff(); break;
        case 'finance': loadFinanceData(); break;
        case 'revenue': loadRevenueData(); break;
        case 'reviews': loadReviewPage(); break;
        case 'ai': break; // AI 助手页面不需要自动加载数据
    }
}

function toggleSidebar() {
    document.getElementById('sidebar').classList.toggle('-translate-x-full');
}

// ==================== API 请求封装（携带 JWT Token） ====================
// 【修改】所有 API 函数改为调用 apiRequest，自动携带 Authorization 头
async function apiGet(endpoint) {
    try {
        const result = await apiRequest(`${API_BASE}${endpoint}`);
        if (!result.success) throw new Error(result.message || '请求失败');
        return result;
    } catch (error) {
        showToast('请求失败: ' + error.message, 'error');
        throw error;
    }
}

async function apiPost(endpoint, data) {
    try {
        const result = await apiRequest(`${API_BASE}${endpoint}`, {
            method: 'POST',
            body: JSON.stringify(data)
        });
        if (!result.success) throw new Error(result.message || '操作失败');
        return result;
    } catch (error) {
        showToast('操作失败: ' + error.message, 'error');
        throw error;
    }
}

async function apiPut(endpoint, data) {
    try {
        const result = await apiRequest(`${API_BASE}${endpoint}`, {
            method: 'PUT',
            body: JSON.stringify(data)
        });
        if (!result.success) throw new Error(result.message || '操作失败');
        return result;
    } catch (error) {
        showToast('操作失败: ' + error.message, 'error');
        throw error;
    }
}

async function apiDelete(endpoint) {
    try {
        const result = await apiRequest(`${API_BASE}${endpoint}`, { method: 'DELETE' });
        if (!result.success) throw new Error(result.message || '删除失败');
        return result;
    } catch (error) {
        showToast('删除失败: ' + error.message, 'error');
        throw error;
    }
}

async function apiPatch(endpoint) {
    try {
        const result = await apiRequest(`${API_BASE}${endpoint}`, { method: 'POST' });
        if (!result.success) throw new Error(result.message || '操作失败');
        return result;
    } catch (error) {
        showToast('操作失败: ' + error.message, 'error');
        throw error;
    }
}

// ==================== 仪表盘（V2 增强版） ====================

// ECharts 实例缓存
let chartInstances = {};
let dashboardDays = 7;

function getOrCreateChart(containerId) {
    if (chartInstances[containerId]) {
        chartInstances[containerId].dispose();
    }
    const el = document.getElementById(containerId);
    if (!el) return null;
    const chart = echarts.init(el, null, { renderer: 'canvas' });
    chartInstances[containerId] = chart;
    return chart;
}

function changeDashboardPeriod(days) {
    dashboardDays = parseInt(days) || 7;
    loadDashboardData();
}

async function loadDashboardData() {
    const refreshIcon = document.getElementById('refresh-icon');
    if (refreshIcon) refreshIcon.classList.add('fa-spin');

    try {
        // 并行请求 V2 仪表盘 + 房间状态 + 最近预订
        const [v2Res, roomStatsRes, resRes] = await Promise.all([
            apiGet(`/api/dashboard/stats/v2?days=${dashboardDays}`).catch(() => null),
            apiGet('/api/rooms/stats').catch(() => null),
            apiGet('/api/reservations/page?page=0&size=5').catch(() => null)
        ]);

        // === V2 增强数据 ===
        if (v2Res && v2Res.success) {
            const s = v2Res.data;

            // 统计卡片
            animateNumber('stat-occupancy', s.occupiedRate || 0, '%');
            animateNumber('stat-revenue', s.todayRevenue || 0, '¥');
            animateNumber('stat-adr', s.adr || 0, '¥');
            animateNumber('stat-revpar', s.revpar || 0, '¥');
            animateNumber('stat-reservations', s.todayReservations || 0, '');
            animateNumber('stat-guests', s.totalGuests || 0, '');
            animateNumber('stat-total-rooms', s.totalRooms || 0, '');
            document.getElementById('bar-occupancy').style.width = (s.occupiedRate || 0) + '%';

            // 今日到店
            const checkedInEl = document.getElementById('stat-checked-in');
            if (checkedInEl) checkedInEl.textContent = s.checkedInToday || 0;

            // 营收趋势指标
            const trendEl = document.getElementById('stat-revenue-trend');
            if (trendEl && s.revenueTrend && s.revenueTrend.length >= 2) {
                const latest = s.revenueTrend[s.revenueTrend.length - 1].value || 0;
                const prev = s.revenueTrend[s.revenueTrend.length - 2].value || 0;
                if (prev > 0) {
                    const change = ((latest - prev) / prev * 100).toFixed(1);
                    const arrow = change >= 0 ? 'fa-arrow-up text-green-500' : 'fa-arrow-down text-red-500';
                    trendEl.innerHTML = `<i class="fas ${arrow} mr-1"></i> 较昨日 ${Math.abs(change)}%`;
                } else {
                    trendEl.innerHTML = '<span class="text-gray-400">暂无趋势数据</span>';
                }
            }

            // 营收 & 入住率趋势图
            renderRevenueTrendChart(s.revenueTrend, s.occupancyTrend);

            // 渠道分布
            renderChannelChart(s.channelDistribution);

            // 房型排行
            renderRoomTypeChart(s.roomTypeRevenues);

            // 月度目标
            renderTargetProgress(s.revenueProgress, s.occupancyProgress);

            // 异常预警
            renderAlerts(s.alerts);
        }

        // === 房间状态环形图 ===
        if (roomStatsRes && roomStatsRes.success) {
            renderRoomStatusChart(roomStatsRes.data);
        }

        // === 最近预订 ===
        if (resRes && resRes.success) {
            const items = resRes.data.content || resRes.data;
            renderRecentReservations(Array.isArray(items) ? items.slice(0, 5) : []);
        }
    } catch (e) {
        console.error('加载仪表盘数据失败', e);
    } finally {
        if (refreshIcon) refreshIcon.classList.remove('fa-spin');
    }
}

// --- 营收 & 入住率趋势（双 Y 轴面积图） ---
function renderRevenueTrendChart(revenueTrend, occupancyTrend) {
    const chart = getOrCreateChart('chart-revenue-trend');
    if (!chart) return;

    const dates = (revenueTrend || []).map(p => p.date);
    const revenues = (revenueTrend || []).map(p => p.value || 0);
    const occupancies = (occupancyTrend || []).map(p => p.value || 0);

    chart.setOption({
        tooltip: { trigger: 'axis', axisPointer: { type: 'cross' } },
        legend: { data: ['营收 (¥)', '入住率 (%)'], top: 0, textStyle: { fontSize: 12 } },
        grid: { left: 50, right: 50, top: 40, bottom: 30 },
        xAxis: { type: 'category', data: dates, axisLabel: { fontSize: 11, rotate: dates.length > 14 ? 45 : 0 }, boundaryGap: false },
        yAxis: [
            { type: 'value', name: '营收 (¥)', axisLabel: { formatter: v => v >= 10000 ? (v/10000).toFixed(1)+'w' : v }, splitLine: { lineStyle: { type: 'dashed' } } },
            { type: 'value', name: '入住率 (%)', min: 0, max: 100, axisLabel: { formatter: '{value}%' }, splitLine: { show: false } }
        ],
        series: [
            {
                name: '营收 (¥)', type: 'bar', data: revenues, barMaxWidth: 30, yAxisIndex: 0,
                itemStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                    { offset: 0, color: '#d4a574' }, { offset: 1, color: 'rgba(212,165,116,0.3)' }
                ]), borderRadius: [4, 4, 0, 0] }
            },
            {
                name: '入住率 (%)', type: 'line', data: occupancies, yAxisIndex: 1, smooth: true,
                lineStyle: { color: '#3b82f6', width: 2 },
                areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                    { offset: 0, color: 'rgba(59,130,246,0.25)' }, { offset: 1, color: 'rgba(59,130,246,0.02)' }
                ]) },
                itemStyle: { color: '#3b82f6' }, symbol: 'circle', symbolSize: 6
            }
        ]
    });
}

// --- 房间状态环形图 ---
function renderRoomStatusChart(stats) {
    const chart = getOrCreateChart('chart-room-status');
    if (!chart) return;

    const statusLabels = { 'OCCUPIED': '已入住', 'AVAILABLE': '空闲', 'CLEANING': '清洁中', 'MAINTENANCE': '维修中' };
    const statusColors = { 'OCCUPIED': '#ef4444', 'AVAILABLE': '#10b981', 'CLEANING': '#f59e0b', 'MAINTENANCE': '#6366f1' };

    let total = 0;
    const data = stats.map(([status, count]) => {
        total += Number(count);
        return { name: statusLabels[status] || status, value: Number(count), color: statusColors[status] || '#9ca3af' };
    });

    chart.setOption({
        tooltip: { trigger: 'item', formatter: '{b}: {c}间 ({d}%)' },
        series: [{
            type: 'pie', radius: ['55%', '80%'], center: ['50%', '50%'],
            data: data,
            label: { show: false },
            labelLine: { show: false },
            itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
            emphasis: { label: { show: true, fontSize: 14, fontWeight: 'bold' } }
        }],
        graphic: [{
            type: 'group', left: 'center', top: 'center',
            children: [
                { type: 'text', style: { text: total + '', fontSize: 28, fontWeight: 'bold', fill: '#1f2937', textAlign: 'center' }, left: 'center', top: -12 },
                { type: 'text', style: { text: '总房间', fontSize: 12, fill: '#9ca3af', textAlign: 'center' }, left: 'center', top: 18 }
            ]
        }]
    });

    // 图例
    const legend = document.getElementById('room-status-legend');
    if (legend) {
        legend.innerHTML = data.map(d => {
            const pct = total > 0 ? Math.round(d.value / total * 100) : 0;
            return `<div class="flex items-center justify-between">
                <div class="flex items-center space-x-2">
                    <div class="w-3 h-3 rounded-full" style="background:${d.color}"></div>
                    <span class="text-sm text-gray-600">${d.name}</span>
                </div>
                <span class="text-sm font-semibold text-gray-800">${d.value}间 (${pct}%)</span>
            </div>`;
        }).join('');
    }
}

// --- 渠道分布（南丁格尔玫瑰图） ---
function renderChannelChart(distribution) {
    const chart = getOrCreateChart('chart-channel');
    if (!chart || !distribution || distribution.length === 0) {
        if (chart) chart.setOption({ title: { text: '暂无渠道数据', left: 'center', top: 'center', textStyle: { fontSize: 14, color: '#9ca3af' } } });
        return;
    }

    const colors = ['#d4a574', '#3b82f6', '#10b981', '#f59e0b', '#ef4444', '#8b5cf6', '#ec4899'];
    const data = distribution.map((d, i) => ({
        name: d.channelName || d.channel,
        value: d.revenue || 0,
        itemStyle: { color: colors[i % colors.length] }
    }));

    chart.setOption({
        tooltip: { trigger: 'item', formatter: p => `${p.name}<br/>营收: ¥${(p.value||0).toLocaleString()}<br/>占比: ${p.percent}%` },
        legend: { orient: 'vertical', right: 10, top: 'center', textStyle: { fontSize: 12 }, formatter: name => {
            const item = distribution.find(d => (d.channelName || d.channel) === name);
            return item ? `${name} ${(item.percentage||0).toFixed(1)}%` : name;
        }},
        series: [{
            type: 'pie', radius: ['20%', '70%'], center: ['35%', '50%'], roseType: 'area',
            data: data,
            label: { show: false },
            itemStyle: { borderRadius: 5, borderColor: '#fff', borderWidth: 2 },
            emphasis: { label: { show: true, fontSize: 13, fontWeight: 'bold' } }
        }]
    });
}

// --- 房型收益排行（水平条形图） ---
function renderRoomTypeChart(roomTypes) {
    const chart = getOrCreateChart('chart-room-type');
    if (!chart || !roomTypes || roomTypes.length === 0) {
        if (chart) chart.setOption({ title: { text: '暂无房型数据', left: 'center', top: 'center', textStyle: { fontSize: 14, color: '#9ca3af' } } });
        return;
    }

    const sorted = [...roomTypes].sort((a, b) => a.revenue - b.revenue);
    const types = sorted.map(r => r.roomType);
    const revenues = sorted.map(r => r.revenue || 0);
    const avgPrices = sorted.map(r => r.avgPrice || 0);
    const occupancyRates = sorted.map(r => r.occupancyRate || 0);

    chart.setOption({
        tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
        legend: { data: ['总营收', '间夜均价', '入住率'], top: 0, textStyle: { fontSize: 11 } },
        grid: { left: 80, right: 60, top: 35, bottom: 10 },
        xAxis: [
            { type: 'value', name: '营收 (¥)', position: 'bottom', axisLabel: { formatter: v => v >= 10000 ? (v/10000).toFixed(1)+'w' : v } }
        ],
        yAxis: { type: 'category', data: types, axisLabel: { fontSize: 12 } },
        series: [
            {
                name: '总营收', type: 'bar', data: revenues, barMaxWidth: 24,
                itemStyle: { color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
                    { offset: 0, color: '#d4a574' }, { offset: 1, color: '#c9956b' }
                ]), borderRadius: [0, 4, 4, 0] },
                label: { show: true, position: 'right', formatter: p => '¥' + (p.value || 0).toLocaleString(), fontSize: 11 }
            }
        ]
    });
}

// --- 月度目标进度 ---
function renderTargetProgress(revenueProgress, occupancyProgress) {
    const section = document.getElementById('target-progress-section');
    const container = document.getElementById('target-progress-container');
    if (!section || !container) return;

    if (!revenueProgress && !occupancyProgress) {
        section.classList.add('hidden');
        return;
    }
    section.classList.remove('hidden');

    let html = '';
    if (revenueProgress) {
        const pct = Math.min(revenueProgress.progress || 0, 100);
        html += `
            <div>
                <div class="flex justify-between items-center mb-2">
                    <span class="text-sm font-medium text-gray-700">营收目标</span>
                    <span class="text-sm text-gray-500">¥${(revenueProgress.current||0).toLocaleString()} / ¥${(revenueProgress.target||0).toLocaleString()}</span>
                </div>
                <div class="h-3 bg-gray-200 rounded-full overflow-hidden">
                    <div class="h-full rounded-full transition-all duration-1000 ${pct >= 80 ? 'bg-green-500' : pct >= 50 ? 'bg-amber-500' : 'bg-red-400'}" style="width:${pct}%"></div>
                </div>
                <p class="text-xs text-gray-400 mt-1">${pct.toFixed(1)}% 完成</p>
            </div>`;
    }
    if (occupancyProgress) {
        const pct = Math.min(occupancyProgress.progress || 0, 100);
        html += `
            <div>
                <div class="flex justify-between items-center mb-2">
                    <span class="text-sm font-medium text-gray-700">入住率目标</span>
                    <span class="text-sm text-gray-500">${(occupancyProgress.current||0).toFixed(1)}% / ${(occupancyProgress.target||0).toFixed(1)}%</span>
                </div>
                <div class="h-3 bg-gray-200 rounded-full overflow-hidden">
                    <div class="h-full rounded-full transition-all duration-1000 ${pct >= 80 ? 'bg-green-500' : pct >= 50 ? 'bg-amber-500' : 'bg-red-400'}" style="width:${pct}%"></div>
                </div>
                <p class="text-xs text-gray-400 mt-1">${pct.toFixed(1)}% 完成</p>
            </div>`;
    }
    // ADR 目标（如果有）
    container.innerHTML = html;
}

// --- 异常预警 ---
function renderAlerts(alerts) {
    const container = document.getElementById('dashboard-alerts');
    if (!container) return;

    if (!alerts || alerts.length === 0) {
        container.classList.add('hidden');
        return;
    }

    container.classList.remove('hidden');
    container.innerHTML = alerts.map(a => {
        const isWarning = a.level === 'WARNING';
        const bgColor = isWarning ? 'bg-amber-50 border-amber-200' : 'bg-red-50 border-red-200';
        const iconColor = isWarning ? 'text-amber-500' : 'text-red-500';
        const icon = isWarning ? 'fa-exclamation-triangle' : 'fa-exclamation-circle';
        return `
            <div class="${bgColor} border rounded-xl p-4 mb-2 flex items-start space-x-3">
                <i class="fas ${icon} ${iconColor} mt-0.5"></i>
                <div>
                    <p class="text-sm font-medium text-gray-800">${a.message}</p>
                    <p class="text-xs text-gray-500 mt-1">当前值: ${a.value || '-'} | 阈值: ${a.threshold || '-'}</p>
                </div>
            </div>`;
    }).join('');
}

function renderRecentReservations(reservations) {
    const container = document.getElementById('recent-reservations');
    if (!container || !reservations.length) {
        if (container) container.innerHTML = '<p class="text-gray-400 text-sm text-center py-4">暂无预订记录</p>';
        return;
    }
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

// 窗口尺寸变化时重新调整图表
window.addEventListener('resize', () => {
    Object.values(chartInstances).forEach(chart => {
        if (chart && !chart.isDisposed()) chart.resize();
    });
});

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

// ==================== 预订管理（分页版） ====================
async function loadReservations(page = 0) {
    try {
        let url = `/api/reservations/page?page=${page}&size=${reservationPage.size}`;
        if (reservationFilterStatus) url += `&status=${reservationFilterStatus}`;
        if (reservationSearchKeyword) url += `&keyword=${encodeURIComponent(reservationSearchKeyword)}`;

        const res = await apiGet(url);
        if (res.success) {
            const p = res.data;
            reservationsCache = p.content;
            reservationPage.current = p.page;
            reservationPage.total = p.totalElements;
            reservationPage.totalPages = p.totalPages;
            renderReservations(p.content);
            renderReservationPagination();
        }
    } catch (e) {
        console.error('加载预订失败', e);
    }
}

function renderReservations(reservations) {
    const tbody = document.getElementById('reservations-table');
    if (!reservations || reservations.length === 0) {
        tbody.innerHTML = `<tr><td colspan="8" class="px-6 py-16 text-center text-gray-400">
            <i class="fas fa-calendar-times text-4xl mb-3 block"></i>
            <p>暂无预订数据</p></td></tr>`;
        return;
    }
    tbody.innerHTML = reservations.map(r => {
        const status = bookingStatusMap[r.status] || { label: r.status, class: 'bg-gray-100 text-gray-700' };

        // 操作按钮
        let actionButtons = '';
        if (r.status === 'CONFIRMED' || r.status === 'PENDING') {
            actionButtons += `<button onclick="event.stopPropagation(); checkInReservation(${r.id})" class="text-blue-600 hover:text-blue-800 mr-2" title="办理入住"><i class="fas fa-sign-in-alt"></i></button>`;
        }
        if (r.status === 'CHECKED_IN') {
            actionButtons += `<button onclick="event.stopPropagation(); checkOutReservation(${r.id})" class="text-green-600 hover:text-green-800 mr-2" title="办理退房"><i class="fas fa-sign-out-alt"></i></button>`;
        }
        if (r.status !== 'CHECKED_OUT' && r.status !== 'CANCELLED') {
            actionButtons += `<button onclick="event.stopPropagation(); cancelReservation(${r.id})" class="text-orange-600 hover:text-orange-800 mr-2" title="取消预订"><i class="fas fa-times-circle"></i></button>`;
        }
        actionButtons += `<button onclick="event.stopPropagation(); deleteReservation(${r.id})" class="text-red-600 hover:text-red-800" title="删除"><i class="fas fa-trash"></i></button>`;

        return `
            <tr class="table-row cursor-pointer hover:bg-blue-50/50 transition-all" onclick="openReservationDetailModal(${r.id})">
                <td class="px-6 py-4 text-sm font-medium text-gray-800">${r.bookingNo}</td>
                <td class="px-6 py-4 text-sm text-gray-600">${r.guest.name}</td>
                <td class="px-6 py-4 text-sm text-gray-600">${r.room.roomNumber}</td>
                <td class="px-6 py-4 text-sm text-gray-600">${r.checkInDate}</td>
                <td class="px-6 py-4 text-sm text-gray-600">${r.checkOutDate}</td>
                <td class="px-6 py-4 text-sm font-semibold text-gray-800">¥${r.amount.toLocaleString()}</td>
                <td class="px-6 py-4"><span class="px-3 py-1 rounded-full text-xs font-medium ${status.class}">${status.label}</span></td>
                <td class="px-6 py-4" onclick="event.stopPropagation()">${actionButtons}</td>
            </tr>
        `;
    }).join('');
}

// === 分页控件渲染 ===
function renderReservationPagination() {
    const info = document.getElementById('reservation-page-info');
    const buttons = document.getElementById('reservation-page-buttons');
    const { current, size, total, totalPages } = reservationPage;

    if (total === 0) {
        info.textContent = '共 0 条记录';
        buttons.innerHTML = '';
        return;
    }

    const start = current * size + 1;
    const end = Math.min((current + 1) * size, total);
    info.textContent = `显示 ${start}-${end} 条，共 ${total} 条`;

    let html = '';
    const btnBase = 'px-3 py-1.5 rounded-lg text-sm font-medium transition-all';
    const btnDisabled = 'text-gray-300 cursor-not-allowed';
    const btnActive = 'bg-primary text-white shadow';
    const btnNormal = 'text-gray-600 hover:bg-gray-100 border border-gray-200';

    // 上一页
    html += `<button onclick="loadReservations(${current - 1})" class="${btnBase} ${current === 0 ? btnDisabled : btnNormal}" ${current === 0 ? 'disabled' : ''}>
        <i class="fas fa-chevron-left text-xs"></i></button>`;

    // 页码按钮（最多显示 7 个）
    const pages = buildPageNumbers(current, totalPages);
    for (const p of pages) {
        if (p === '...') {
            html += `<span class="px-2 py-1.5 text-sm text-gray-400">...</span>`;
        } else {
            html += `<button onclick="loadReservations(${p})" class="${btnBase} ${p === current ? btnActive : btnNormal}">${p + 1}</button>`;
        }
    }

    // 下一页
    html += `<button onclick="loadReservations(${current + 1})" class="${btnBase} ${current >= totalPages - 1 ? btnDisabled : btnNormal}" ${current >= totalPages - 1 ? 'disabled' : ''}>
        <i class="fas fa-chevron-right text-xs"></i></button>`;

    buttons.innerHTML = html;
}

function buildPageNumbers(current, total) {
    if (total <= 7) return Array.from({length: total}, (_, i) => i);
    const pages = [];
    if (current <= 3) {
        for (let i = 0; i < 5; i++) pages.push(i);
        pages.push('...', total - 1);
    } else if (current >= total - 4) {
        pages.push(0, '...');
        for (let i = total - 5; i < total; i++) pages.push(i);
    } else {
        pages.push(0, '...', current - 1, current, current + 1, '...', total - 1);
    }
    return pages;
}

// === 状态筛选 ===
function filterReservationsByStatus(status) {
    reservationFilterStatus = status;
    // 更新标签高亮
    document.querySelectorAll('.reservation-tab').forEach(tab => {
        const tabStatus = tab.getAttribute('data-status');
        const isActive = (status === null && tabStatus === '') || tabStatus === status;
        if (isActive) {
            tab.className = 'reservation-tab active px-4 py-2 rounded-xl text-sm font-medium transition-all bg-primary text-white shadow';
        } else {
            tab.className = 'reservation-tab px-4 py-2 rounded-xl text-sm font-medium transition-all bg-white text-gray-600 border border-gray-200 hover:bg-gray-50';
        }
    });
    loadReservations(0);
}

// === 搜索防抖 ===
function debounceReservationSearch() {
    clearTimeout(reservationSearchTimer);
    reservationSearchTimer = setTimeout(() => {
        reservationSearchKeyword = document.getElementById('reservation-search-input').value.trim();
        loadReservations(0);
    }, 400);
}

async function openReservationDetailModal(id) {
    try {
        const res = await apiGet(`/api/reservations/${id}`);
        if (!res.success) return;

        const r = res.data;
        const overlay = document.getElementById('modal-overlay');
        const content = document.getElementById('modal-content');
        const title = document.getElementById('modal-title');
        const body = document.getElementById('modal-body');

        overlay.classList.remove('hidden');
        setTimeout(() => {
            content.classList.remove('scale-95', 'opacity-0');
            content.classList.add('scale-100', 'opacity-100');
        }, 10);

        title.textContent = '预订详情 / 修改';

        const status = bookingStatusMap[r.status] || { label: r.status, class: 'bg-gray-100 text-gray-700' };

        body.innerHTML = `
            <form id="reservation-edit-form" onsubmit="submitReservationEdit(event, ${r.id})" class="space-y-4">
                <div class="bg-gray-50 rounded-xl p-4 mb-4">
                    <div class="flex justify-between items-center">
                        <span class="text-sm text-gray-500">预订号</span>
                        <span class="text-sm font-bold text-gray-800">${r.bookingNo}</span>
                    </div>
                    <div class="flex justify-between items-center mt-2">
                        <span class="text-sm text-gray-500">当前状态</span>
                        <span class="px-3 py-1 rounded-full text-xs font-medium ${status.class}">${status.label}</span>
                    </div>
                </div>
                
                <div>
                    <label class="block text-sm font-medium text-gray-700 mb-1">客户</label>
                    <input type="text" value="${r.guest.name} (${r.guest.phone})" readonly 
                        class="w-full px-4 py-2 rounded-xl border border-gray-200 bg-gray-100 text-gray-500 cursor-not-allowed">
                </div>
                
                <div>
                    <label class="block text-sm font-medium text-gray-700 mb-1">房间</label>
                    <select name="roomId" id="edit-room-select" 
                        class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary">
                        <option value="${r.room.id}">${r.room.roomNumber} - ${r.room.roomType} (当前)</option>
                    </select>
                </div>
                
                <div class="grid grid-cols-2 gap-4">
                    <div>
                        <label class="block text-sm font-medium text-gray-700 mb-1">入住日期</label>
                        <input type="date" name="checkInDate" required value="${r.checkInDate}" 
                            class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary">
                    </div>
                    <div>
                        <label class="block text-sm font-medium text-gray-700 mb-1">退房日期</label>
                        <input type="date" name="checkOutDate" required value="${r.checkOutDate}" 
                            class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary">
                    </div>
                </div>
                
                <div>
                    <label class="block text-sm font-medium text-gray-700 mb-1">金额</label>
                    <div class="relative">
                        <span class="absolute left-3 top-2.5 text-gray-400">¥</span>
                        <input type="number" name="amount" required min="0.01" step="0.01" value="${r.amount}" 
                            class="w-full pl-8 pr-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary">
                    </div>
                </div>
                
                <div>
                    <label class="block text-sm font-medium text-gray-700 mb-1">备注</label>
                    <textarea name="remark" rows="2" 
                        class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary resize-none">${r.remark || ''}</textarea>
                </div>
                
                <div class="flex space-x-3 pt-2">
                    <button type="button" onclick="closeModal()" 
                        class="flex-1 py-3 rounded-xl border border-gray-200 text-gray-600 font-medium hover:bg-gray-50 transition-all">
                        取消
                    </button>
                    <button type="submit" 
                        class="flex-1 btn-gradient text-white py-3 rounded-xl font-medium shadow-lg hover:shadow-xl transition-all">
                        保存修改
                    </button>
                </div>
            </form>
        `;

        // 加载可用房间列表
        loadEditRoomOptions(r.room.id);

    } catch (e) {
        console.error('加载预订详情失败', e);
        showToast('加载失败', 'error');
    }
}

async function loadEditRoomOptions(currentRoomId) {
    try {
        const res = await apiGet('/api/rooms');
        if (!res.success) return;

        const select = document.getElementById('edit-room-select');
        const rooms = res.data.filter(r =>
            r.status === 'AVAILABLE' || r.id === currentRoomId
        );

        select.innerHTML = rooms.map(r => {
            const selected = r.id === currentRoomId ? 'selected' : '';
            const statusLabel = r.status === 'AVAILABLE' ? '' : `[${statusMap[r.status]?.label || r.status}]`;
            return `<option value="${r.id}" ${selected}>${r.roomNumber} - ${r.roomType} ¥${r.price}/晚 ${statusLabel}</option>`;
        }).join('');

    } catch (e) {
        console.error('加载房间选项失败', e);
    }
}

async function submitReservationEdit(event, id) {
    event.preventDefault();
    const form = event.target;

    const data = {
        guestId: null,
        roomId: parseInt(form.roomId.value),
        checkInDate: form.checkInDate.value,
        checkOutDate: form.checkOutDate.value,
        amount: parseFloat(form.amount.value),
        remark: form.remark.value
    };

    try {
        const res = await apiPut(`/api/reservations/${id}`, data);
        if (res.success) {
            showToast('预订信息已更新', 'success');
            closeModal();
            loadReservations(reservationPage.current);
            loadDashboardData();
        }
    } catch (e) {
        console.error('更新失败', e);
    }
}


async function checkInReservation(id) {
    try {
        const res = await apiPatch(`/api/reservations/${id}/checkin`);
        if (res.success) {
            showToast('入住办理成功', 'success');
            loadReservations(reservationPage.current);
            loadDashboardData();
        }
    } catch (e) {}
}

async function checkOutReservation(id) {
    try {
        const res = await apiPatch(`/api/reservations/${id}/checkout`);
        if (res.success) {
            showToast('退房办理成功', 'success');
            loadReservations(reservationPage.current);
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
            loadReservations(reservationPage.current);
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
            let targetPage = reservationPage.current;
            if (reservationsCache.length <= 1 && targetPage > 0) targetPage--;
            loadReservations(targetPage);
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
    } else if (type === 'add-cleaning-task') {
        title.textContent = '新建清洁任务';
        body.innerHTML = `
            <form onsubmit="submitCleaningTask(event)" class="space-y-4">
                <div><label class="block text-sm font-medium text-gray-700 mb-1">选择房间</label>
                    <select name="roomId" id="modal-cleaning-room" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary">
                        <option value="">加载中...</option>
                    </select>
                </div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">任务类型</label>
                    <select name="taskType" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary">
                        <option value="ROUTINE">日常清洁</option>
                        <option value="DEEP_CLEAN">深度清洁</option>
                        <option value="CHECKOUT">退房清洁</option>
                        <option value="EMERGENCY">紧急清洁</option>
                    </select>
                </div>
                <div class="grid grid-cols-2 gap-4">
                    <div><label class="block text-sm font-medium text-gray-700 mb-1">优先级</label>
                        <select name="priority" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary">
                            <option value="3">普通</option>
                            <option value="2">高</option>
                            <option value="1">紧急</option>
                        </select>
                    </div>
                    <div><label class="block text-sm font-medium text-gray-700 mb-1">计划日期</label>
                        <input type="date" name="scheduledDate" value="${getLocalDateString()}" required class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary">
                    </div>
                </div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">指派人员</label>
                    <input type="text" name="assignedTo" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary" placeholder="保洁人员姓名">
                </div>
                <div><label class="block text-sm font-medium text-gray-700 mb-1">备注</label>
                    <textarea name="remark" rows="2" class="w-full px-4 py-2 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary" placeholder="特殊要求..."></textarea>
                </div>
                <button type="submit" class="w-full btn-gradient text-white py-3 rounded-xl font-medium shadow-lg mt-2">确认创建</button>
            </form>
        `;
        loadCleaningRoomOptions();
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
        const numStr = Math.floor(current).toLocaleString();
        el.textContent = prefix ? prefix + numStr : numStr;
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

// ==================== 财务统计页面 - 独立模块 ====================
// 加载财务页面所有数据
async function loadFinanceData() {
    try {
        // 获取本地日期
        const todayStr = getLocalDateString();
        const currentMonth = todayStr.substring(0, 7); // "2026-05"

        console.log('本月:', currentMonth);

        // 1. 加载客房收入（本月）
        const roomRes = await apiGet('/api/reservations');
        let roomRevenueToday = 0;
        let roomRevenueMonth = 0;

        if (roomRes.success) {
            // 今日客房收入
            roomRevenueToday = roomRes.data
                .filter(r => r.status === 'CHECKED_IN' || r.status === 'CHECKED_OUT')
                .filter(r => r.checkInDate === todayStr)
                .reduce((sum, r) => sum + (r.amount || 0), 0);

            // 【本月】客房收入 - 用于收入构成
            roomRevenueMonth = roomRes.data
                .filter(r => r.status === 'CHECKED_IN' || r.status === 'CHECKED_OUT')
                .filter(r => r.checkInDate && r.checkInDate.startsWith(currentMonth))
                .reduce((sum, r) => sum + (r.amount || 0), 0);
        }

        // 2. 加载其他收入（本月）
        const ledgerRes = await apiGet('/api/ledger');
        let otherRevenueToday = 0;
        let otherRevenueMonth = 0;
        let ledgerList = [];

        if (ledgerRes.success) {
            ledgerList = ledgerRes.data;

            // 今日其他收入
            otherRevenueToday = ledgerList
                .filter(l => l.transactionDate === todayStr)
                .reduce((sum, l) => sum + (l.amount || 0), 0);

            // 【本月】其他收入 - 用于收入构成
            otherRevenueMonth = ledgerList
                .filter(l => l.transactionDate && l.transactionDate.startsWith(currentMonth))
                .reduce((sum, l) => sum + (l.amount || 0), 0);
        }

        // 3. 更新概览卡片（今日数据）
        animateNumber('finance-room-revenue', roomRevenueToday, '');
        animateNumber('finance-other-revenue', otherRevenueToday, '');
        animateNumber('finance-total-revenue', roomRevenueToday + otherRevenueToday, '');

        // 4. 【关键修改】收入构成改为本月数据
        const totalMonth = roomRevenueMonth + otherRevenueMonth;
        if (totalMonth > 0) {
            // 计算本月各类别收入
            const categories = { '餐饮收入': 0, '会议/宴会': 0, '其他服务': 0 };
            ledgerList.forEach(l => {
                // 只统计本月的记录
                if (l.transactionDate && l.transactionDate.startsWith(currentMonth)) {
                    if (categories[l.category] !== undefined) {
                        categories[l.category] += (l.amount || 0);
                    } else {
                        categories['其他服务'] += (l.amount || 0);
                    }
                }
            });

            // 更新进度条（基于本月总收入）
            updateFinanceBar('room', roomRevenueMonth, totalMonth);
            updateFinanceBar('food', categories['餐饮收入'], totalMonth);
            updateFinanceBar('meeting', categories['会议/宴会'], totalMonth);
            updateFinanceBar('other', categories['其他服务'], totalMonth);
        } else {
            // 无数据时归零
            updateFinanceBar('room', 0, 1);
            updateFinanceBar('food', 0, 1);
            updateFinanceBar('meeting', 0, 1);
            updateFinanceBar('other', 0, 1);
        }

        // 5. 渲染流水（显示本月记录）
        const monthLedgerList = ledgerList.filter(l =>
            l.transactionDate && l.transactionDate.startsWith(currentMonth)
        );
        renderLedgerList(monthLedgerList);

        // 6. 月度对比
        animateNumber('month-room', roomRevenueMonth, '');
        animateNumber('month-other', otherRevenueMonth, '');
        animateNumber('month-total', roomRevenueMonth + otherRevenueMonth, '');

    } catch (e) {
        console.error('加载财务数据失败', e);
    }
}

function updateFinanceBar(id, value, total, label) {
    const pct = total > 0 ? Math.round((value / total) * 100) : 0;
    const pctEl = document.getElementById('pct-' + id);
    const barEl = document.getElementById('bar-' + id);
    if (pctEl) pctEl.textContent = pct + '%';
    if (barEl) barEl.style.width = pct + '%';
}

function renderLedgerList(list) {
    const container = document.getElementById('ledger-list');
    if (!container) return;

    if (list.length === 0) {
        container.innerHTML = '<p class="text-center text-gray-400 py-8">暂无记录，点击"添加收入"录入</p>';
        return;
    }

    const categoryColors = {
        '餐饮收入': 'text-amber-600 bg-amber-50 border-amber-200',
        '会议/宴会': 'text-purple-600 bg-purple-50 border-purple-200',
        '其他服务': 'text-green-600 bg-green-50 border-green-200'
    };

    container.innerHTML = list.map(item => {
        const colorClass = categoryColors[item.category] || 'text-gray-600 bg-gray-50 border-gray-200';
        return `
            <div class="flex items-center justify-between p-3 mb-2 bg-white/60 rounded-xl hover:bg-white/80 transition-all border border-transparent hover:border-gray-200">
                <div class="flex items-center space-x-3">
                    <span class="px-2 py-1 rounded-lg text-xs font-medium border ${colorClass}">${item.category}</span>
                    <div>
                        <p class="text-sm font-medium text-gray-800">${item.itemName}</p>
                        <p class="text-xs text-gray-400">${item.transactionDate} · ${item.createdBy || '系统'}</p>
                    </div>
                </div>
                <div class="text-right">
                    <p class="text-sm font-bold text-gray-800">¥${item.amount.toLocaleString()}</p>
                    <button onclick="event.stopPropagation(); deleteLedgerItem(${item.id})" class="text-xs text-red-400 hover:text-red-600 mt-1">删除</button>
                </div>
            </div>
        `;
    }).join('');
}

async function deleteLedgerItem(id) {
    if (!confirm('确定删除这条收入记录吗？')) return;
    try {
        const res = await apiDelete(`/api/ledger/${id}`);
        if (res.success) {
            showToast('记录已删除', 'success');
            loadFinanceData();
            loadDashboardData();
        }
    } catch (e) {
        console.error('删除失败', e);
    }
}

// ==================== 财务专用模态框（与预订管理完全独立）====================

function openFinanceModal() {
    const overlay = document.getElementById('modal-overlay');
    const content = document.getElementById('modal-content');
    const title = document.getElementById('modal-title');
    const body = document.getElementById('modal-body');

    overlay.classList.remove('hidden');
    setTimeout(() => {
        content.classList.remove('scale-95', 'opacity-0');
        content.classList.add('scale-100', 'opacity-100');
    }, 10);

    title.textContent = '录入收入';
    body.innerHTML = `
        <form id="finance-form" onsubmit="submitFinanceLedger(event)" class="space-y-4">
            <div>
                <label class="block text-sm font-medium text-gray-700 mb-1">收入类别 <span class="text-red-500">*</span></label>
                <select name="category" required 
                    class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary focus:ring-2 focus:ring-secondary/20 transition-all bg-white">
                    <option value="">请选择类别</option>
                    <option value="餐饮收入">🍽️ 餐饮收入</option>
                    <option value="会议/宴会">🤝 会议/宴会</option>
                    <option value="其他服务">💼 其他服务</option>
                </select>
            </div>
            <div>
                <label class="block text-sm font-medium text-gray-700 mb-1">项目名称 <span class="text-red-500">*</span></label>
                <input type="text" name="itemName" required 
                    class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary focus:ring-2 focus:ring-secondary/20 transition-all" 
                    placeholder="例如：中餐厅午市、SPA服务等">
            </div>
            <div>
                <label class="block text-sm font-medium text-gray-700 mb-1">金额 <span class="text-red-500">*</span></label>
                <div class="relative">
                    <span class="absolute left-3 top-2.5 text-gray-400">¥</span>
                    <input type="number" name="amount" required min="0.01" step="0.01" 
                        class="w-full pl-8 pr-4 py-2.5 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary focus:ring-2 focus:ring-secondary/20 transition-all" 
                        placeholder="0.00">
                </div>
            </div>
            <div>
                <label class="block text-sm font-medium text-gray-700 mb-1">交易日期 <span class="text-red-500">*</span></label>
                <input type="date" name="transactionDate" required 
                    class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary focus:ring-2 focus:ring-secondary/20 transition-all">
            </div>
            <div>
                <label class="block text-sm font-medium text-gray-700 mb-1">备注</label>
                <textarea name="description" rows="2" 
                    class="w-full px-4 py-2.5 rounded-xl border border-gray-200 focus:outline-none focus:border-secondary focus:ring-2 focus:ring-secondary/20 transition-all resize-none" 
                    placeholder="可选填：客户名称、团队人数等"></textarea>
            </div>
            <div class="flex space-x-3 pt-2">
                <button type="button" onclick="closeModal()" 
                    class="flex-1 py-3 rounded-xl border border-gray-200 text-gray-600 font-medium hover:bg-gray-50 transition-all">
                    取消
                </button>
                <button type="submit" 
                    class="flex-1 btn-gradient text-white py-3 rounded-xl font-medium shadow-lg hover:shadow-xl transition-all">
                    确认录入
                </button>
            </div>
        </form>
    `;

    // 默认今天
    const todayInput = body.querySelector('[name="transactionDate"]');
    if (todayInput) todayInput.valueAsDate = new Date();
}

async function submitFinanceLedger(event) {
    event.preventDefault();
    const form = event.target;

    const data = {
        category: form.category.value,
        itemName: form.itemName.value,
        amount: parseFloat(form.amount.value),
        transactionDate: form.transactionDate.value,
        description: form.description.value,
        createdBy: '管理员'
    };

    try {
        const res = await apiPost('/api/ledger', data);
        if (res.success) {
            showToast('收入记录已录入', 'success');
            closeModal();
            loadFinanceData();
            loadDashboardData();
        }
    } catch (e) {
        console.error('录入失败', e);
    }
}


// 统一请求封装
async function apiRequest(url, options = {}) {
    const token = localStorage.getItem('accessToken');
    const headers = {
        'Content-Type': 'application/json',
        ...options.headers
    };
    if (token) {
        headers['Authorization'] = 'Bearer ' + token;
    }

    let response = await fetch(url, { ...options, headers });

    if (response.status === 401) {
        const refreshed = await refreshToken();
        if (refreshed) {
            headers['Authorization'] = 'Bearer ' + localStorage.getItem('accessToken');
            response = await fetch(url, { ...options, headers });
        } else {
            localStorage.clear();
            window.location.href = '/login.html';
        }
    }

    return response.json();
}

async function refreshToken() {
    const refreshTokenValue = localStorage.getItem('refreshToken');
    if (!refreshTokenValue) return false;

    const response = await fetch('/api/auth/refresh', {
        method: 'POST',
        headers: { 'Authorization': 'Bearer ' + refreshTokenValue }
    });
    const result = await response.json();

    if (result.success) {
        localStorage.setItem('accessToken', result.data.accessToken);
        return true;
    }
    return false;
}


// 页面加载时检查登录状态
function checkAuth() {
    const token = localStorage.getItem('accessToken');
    if (!token) {
        window.location.href = '/login.html';
        return;
    }
    const userInfo = JSON.parse(localStorage.getItem('userInfo'));
    if (userInfo.role === 'MANAGER') {
        document.getElementById('staff-menu').style.display = 'block';
    }
}


// 响应式
window.addEventListener('resize', () => {
    if (window.innerWidth >= 1024) {
        document.getElementById('sidebar').classList.remove('-translate-x-full');
    }
});

// ==================== AI 助手 ====================

function aiSendChat() {
    const input = document.getElementById('ai-chat-input');
    const question = input.value.trim();
    if (!question) return;
    input.value = '';
    aiAskQuestion(question);
}

function aiAskQuestion(question) {
    appendChatMessage('user', question);
    appendChatMessage('ai-loading', '正在分析中...');

    apiPost('/api/ai/chat', { question })
        .then(res => {
            removeChatLoading();
            if (res.success) {
                const data = res.data;
                const formatted = renderAiContent(data.content);
                appendChatMessage('ai', formatted, true);
                if (data.dataPoints && data.dataPoints.length > 0) {
                    renderAiChart(data.dataPoints, data.type);
                }
            } else {
                appendChatMessage('ai', '抱歉，分析过程中出现错误，请稍后重试。');
            }
        })
        .catch(() => {
            removeChatLoading();
            appendChatMessage('ai', '请求失败，请检查网络连接后重试。');
        });
}

function aiGenerateReport(period) {
    const resultSection = document.getElementById('ai-result-section');
    resultSection.classList.remove('hidden');
    resultSection.innerHTML = '<div class="glass-effect rounded-2xl p-6 shadow-lg border border-white/50"><div class="flex items-center space-x-3"><div class="loading-spinner"></div><span class="text-gray-600">正在生成报告...</span></div></div>';

    apiGet(`/api/ai/report?period=${period}`)
        .then(res => {
            if (res.success) {
                const data = res.data;
                resultSection.innerHTML = `
                    <div class="glass-effect rounded-2xl p-6 shadow-lg border border-white/50">
                        <div class="flex justify-between items-center mb-4">
                            <h3 class="text-lg font-bold text-gray-800"><i class="fas fa-file-alt text-blue-500 mr-2"></i>运营报告</h3>
                            <div class="flex space-x-2">
                                <button onclick="aiGenerateReport('week')" class="px-3 py-1 text-xs rounded-full ${period==='week'?'bg-primary text-white':'bg-gray-100 text-gray-600'}">周报</button>
                                <button onclick="aiGenerateReport('month')" class="px-3 py-1 text-xs rounded-full ${period==='month'?'bg-primary text-white':'bg-gray-100 text-gray-600'}">月报</button>
                                <button onclick="aiGenerateReport('quarter')" class="px-3 py-1 text-xs rounded-full ${period==='quarter'?'bg-primary text-white':'bg-gray-100 text-gray-600'}">季报</button>
                            </div>
                        </div>
                        <div class="prose prose-sm max-w-none">${renderAiContent(data.content)}</div>
                        ${data.dataPoints && data.dataPoints.length > 0 ? '<div id="ai-report-chart" style="height:250px;margin-top:16px;"></div>' : ''}
                    </div>`;
                if (data.dataPoints && data.dataPoints.length > 0) {
                    renderReportChart(data.dataPoints);
                }
            }
        })
        .catch(() => {
            resultSection.innerHTML = '<div class="glass-effect rounded-2xl p-6 shadow-lg border border-red-200 text-red-600">报告生成失败，请稍后重试。</div>';
        });
}

function aiDetectAnomalies() {
    const resultSection = document.getElementById('ai-result-section');
    resultSection.classList.remove('hidden');
    resultSection.innerHTML = '<div class="glass-effect rounded-2xl p-6 shadow-lg border border-white/50"><div class="flex items-center space-x-3"><div class="loading-spinner"></div><span class="text-gray-600">正在扫描异常...</span></div></div>';

    apiGet('/api/ai/anomalies')
        .then(res => {
            if (res.success) {
                resultSection.innerHTML = `
                    <div class="glass-effect rounded-2xl p-6 shadow-lg border border-white/50">
                        <h3 class="text-lg font-bold text-gray-800 mb-4"><i class="fas fa-exclamation-triangle text-red-500 mr-2"></i>异常检测结果</h3>
                        <div class="prose prose-sm max-w-none">${renderAiContent(res.data.content)}</div>
                    </div>`;
            }
        })
        .catch(() => {
            resultSection.innerHTML = '<div class="glass-effect rounded-2xl p-6 shadow-lg border border-red-200 text-red-600">异常检测失败，请稍后重试。</div>';
        });
}

function aiGetRecommendations() {
    const resultSection = document.getElementById('ai-result-section');
    resultSection.classList.remove('hidden');
    resultSection.innerHTML = '<div class="glass-effect rounded-2xl p-6 shadow-lg border border-white/50"><div class="flex items-center space-x-3"><div class="loading-spinner"></div><span class="text-gray-600">正在生成建议...</span></div></div>';

    apiGet('/api/ai/recommendations')
        .then(res => {
            if (res.success) {
                resultSection.innerHTML = `
                    <div class="glass-effect rounded-2xl p-6 shadow-lg border border-white/50">
                        <h3 class="text-lg font-bold text-gray-800 mb-4"><i class="fas fa-lightbulb text-green-500 mr-2"></i>经营建议</h3>
                        <div class="prose prose-sm max-w-none">${renderAiContent(res.data.content)}</div>
                    </div>`;
            }
        })
        .catch(() => {
            resultSection.innerHTML = '<div class="glass-effect rounded-2xl p-6 shadow-lg border border-red-200 text-red-600">建议生成失败，请稍后重试。</div>';
        });
}

// --- 聊天界面辅助函数 ---

function appendChatMessage(role, content, isHtml = false) {
    const container = document.getElementById('ai-chat-messages');
    const div = document.createElement('div');
    div.className = 'flex items-start space-x-3';

    if (role === 'user') {
        div.innerHTML = `
            <div class="flex-1 flex justify-end">
                <div class="bg-gradient-to-r from-primary to-accent text-white rounded-2xl rounded-tr-none px-4 py-3 max-w-[80%]">
                    <p class="text-sm">${escapeHtml(content)}</p>
                </div>
            </div>
            <div class="w-8 h-8 rounded-full bg-gradient-to-br from-secondary to-amber-600 flex items-center justify-center flex-shrink-0">
                <i class="fas fa-user text-white text-xs"></i>
            </div>`;
    } else if (role === 'ai-loading') {
        div.id = 'ai-loading-msg';
        div.innerHTML = `
            <div class="w-8 h-8 rounded-full bg-gradient-to-br from-purple-500 to-indigo-500 flex items-center justify-center flex-shrink-0">
                <i class="fas fa-robot text-white text-xs"></i>
            </div>
            <div class="bg-gray-50 rounded-2xl rounded-tl-none px-4 py-3">
                <div class="flex items-center space-x-2">
                    <div class="loading-spinner" style="width:16px;height:16px;border-width:2px;"></div>
                    <span class="text-sm text-gray-500">${content}</span>
                </div>
            </div>`;
    } else {
        div.innerHTML = `
            <div class="w-8 h-8 rounded-full bg-gradient-to-br from-purple-500 to-indigo-500 flex items-center justify-center flex-shrink-0">
                <i class="fas fa-robot text-white text-xs"></i>
            </div>
            <div class="bg-gray-50 rounded-2xl rounded-tl-none px-4 py-3 max-w-[80%]">
                <div class="text-sm text-gray-700 prose prose-sm max-w-none">${isHtml ? content : escapeHtml(content)}</div>
            </div>`;
    }

    container.appendChild(div);
    container.scrollTop = container.scrollHeight;
}

function removeChatLoading() {
    const loading = document.getElementById('ai-loading-msg');
    if (loading) loading.remove();
}

function renderAiContent(text) {
    if (!text) return '';
    let html = text
        .replace(/## (.+)/g, '<h3 class="text-base font-bold text-gray-800 mt-4 mb-2">$1</h3>')
        .replace(/### (.+)/g, '<h4 class="text-sm font-bold text-gray-700 mt-3 mb-1">$1</h4>')
        .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
        .replace(/^- (.+)/gm, '<div class="flex items-start space-x-2 ml-2 mb-1"><span class="text-secondary mt-1">•</span><span>$1</span></div>')
        .replace(/^(\d+)\. (.+)/gm, '<div class="flex items-start space-x-2 ml-2 mb-2"><span class="bg-primary text-white text-xs rounded-full w-5 h-5 flex items-center justify-center flex-shrink-0 mt-0.5">$1</span><span>$2</span></div>')
        .replace(/^> (.+)/gm, '<div class="border-l-4 border-secondary pl-3 py-1 my-2 text-sm text-gray-600 italic">$1</div>')
        .replace(/🔴/g, '<span class="inline-block w-3 h-3 rounded-full bg-red-500 mr-1"></span>')
        .replace(/🟠/g, '<span class="inline-block w-3 h-3 rounded-full bg-orange-500 mr-1"></span>')
        .replace(/🟡/g, '<span class="inline-block w-3 h-3 rounded-full bg-yellow-500 mr-1"></span>')
        .replace(/🔵/g, '<span class="inline-block w-3 h-3 rounded-full bg-blue-500 mr-1"></span>')
        .replace(/💡/g, '<i class="fas fa-lightbulb text-yellow-500 mr-1"></i>')
        .replace(/📊/g, '<i class="fas fa-chart-bar text-blue-500 mr-1"></i>')
        .replace(/🏨/g, '<i class="fas fa-hotel text-primary mr-1"></i>')
        .replace(/📱/g, '<i class="fas fa-mobile-alt text-green-500 mr-1"></i>')
        .replace(/🛏/g, '<i class="fas fa-bed text-purple-500 mr-1"></i>')
        .replace(/⭐/g, '<i class="fas fa-star text-yellow-400 mr-1"></i>')
        .replace(/👥/g, '<i class="fas fa-users text-green-500 mr-1"></i>')
        .replace(/🧹/g, '<i class="fas fa-broom text-amber-500 mr-1"></i>')
        .replace(/💰/g, '<i class="fas fa-coins text-yellow-600 mr-1"></i>')
        .replace(/📈/g, '<i class="fas fa-chart-line text-green-500 mr-1"></i>')
        .replace(/↑/g, '<i class="fas fa-arrow-up text-green-500"></i>')
        .replace(/↓/g, '<i class="fas fa-arrow-down text-red-500"></i>');
    return html;
}

function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

function renderAiChart(dataPoints, type) {
    // 简单数据展示，如果需要可后续扩展为 ECharts
}

function renderReportChart(dataPoints) {
    const chartEl = document.getElementById('ai-report-chart');
    if (!chartEl || typeof echarts === 'undefined') return;

    const chart = echarts.init(chartEl);
    const dates = dataPoints.map(p => p.label);
    const values = dataPoints.map(p => p.value || 0);

    chart.setOption({
        tooltip: { trigger: 'axis' },
        grid: { left: 50, right: 20, top: 10, bottom: 30 },
        xAxis: { type: 'category', data: dates, axisLabel: { fontSize: 11, rotate: dates.length > 14 ? 45 : 0 } },
        yAxis: { type: 'value', axisLabel: { formatter: v => v >= 10000 ? (v/10000).toFixed(1)+'w' : v } },
        series: [{
            type: 'line', data: values, smooth: true,
            areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: 'rgba(212,165,116,0.3)' }, { offset: 1, color: 'rgba(212,165,116,0.02)' }
            ]) },
            lineStyle: { color: '#d4a574', width: 2 },
            itemStyle: { color: '#d4a574' }, symbol: 'circle', symbolSize: 6
        }]
    });
}

// ==================== 房间运营页面 ====================

const taskTypeMap = {
    'ROUTINE': { label: '日常清洁', icon: 'fa-broom', color: 'text-blue-500' },
    'DEEP_CLEAN': { label: '深度清洁', icon: 'fa-spray-can-sparkles', color: 'text-purple-500' },
    'CHECKOUT': { label: '退房清洁', icon: 'fa-door-open', color: 'text-orange-500' },
    'EMERGENCY': { label: '紧急清洁', icon: 'fa-exclamation-circle', color: 'text-red-500' }
};

function getPriorityBadge(priority) {
    if (priority <= 1) return '<span class="text-xs px-2 py-0.5 rounded-full bg-red-100 text-red-600 font-medium">紧急</span>';
    if (priority === 2) return '<span class="text-xs px-2 py-0.5 rounded-full bg-orange-100 text-orange-600 font-medium">高</span>';
    return '<span class="text-xs px-2 py-0.5 rounded-full bg-blue-100 text-blue-600 font-medium">普通</span>';
}

async function loadOperations() {
    try {
        // 并行加载三个数据源
        const [cleaningRes, todayRes, roomsRes] = await Promise.all([
            apiGet('/api/cleaning-tasks/by-date?date=' + getLocalDateString()),
            apiGet('/api/reservations/today'),
            apiGet('/api/rooms')
        ]);

        // 缓存房间列表供看板使用
        if (roomsRes.success) roomsCache = roomsRes.data;

        if (cleaningRes.success) {
            renderCleaningKanban(cleaningRes.data);
            renderCleaningRateFromTasks(cleaningRes.data);
        }

        if (todayRes.success) {
            const { checkIns, checkOuts } = todayRes.data;
            document.getElementById('ops-checkin-count').textContent = checkIns ? checkIns.length : 0;
            document.getElementById('ops-checkout-count').textContent = checkOuts ? checkOuts.length : 0;
            renderTimeline(checkIns || [], checkOuts || []);
        }
    } catch (error) {
        console.error('加载运营数据失败:', error);
    }
}

function renderCleaningKanban(tasks) {
    const pending = tasks.filter(t => t.status === 'PENDING');
    const inProgress = tasks.filter(t => t.status === 'IN_PROGRESS');
    const completed = tasks.filter(t => t.status === 'COMPLETED');

    // 更新统计卡片
    document.getElementById('ops-pending-count').textContent = pending.length;
    document.getElementById('ops-inprogress-count').textContent = inProgress.length;

    // 更新看板计数
    document.getElementById('kanban-pending-count').textContent = `(${pending.length})`;
    document.getElementById('kanban-inprogress-count').textContent = `(${inProgress.length})`;
    document.getElementById('kanban-completed-count').textContent = `(${completed.length})`;

    // 按优先级排序（数字小 = 优先级高）
    const sortByPriority = (a, b) => (a.priority || 9) - (b.priority || 9);

    document.getElementById('kanban-pending').innerHTML = pending.sort(sortByPriority).map(t => renderKanbanCard(t, 'pending')).join('') || '<p class="text-sm text-gray-400 text-center py-8">暂无待处理任务</p>';
    document.getElementById('kanban-inprogress').innerHTML = inProgress.sort(sortByPriority).map(t => renderKanbanCard(t, 'inprogress')).join('') || '<p class="text-sm text-gray-400 text-center py-8">暂无进行中任务</p>';
    document.getElementById('kanban-completed').innerHTML = completed.map(t => renderKanbanCard(t, 'completed')).join('') || '<p class="text-sm text-gray-400 text-center py-8">暂无已完成任务</p>';
}

function renderKanbanCard(task, column) {
    const room = roomsCache.find(r => r.id === task.room?.id);
    const roomNumber = room ? room.roomNumber : (task.room?.roomNumber || '-');
    const roomType = room ? room.roomType : '';
    const tt = taskTypeMap[task.taskType] || { label: task.taskType, icon: 'fa-tasks', color: 'text-gray-500' };

    let actions = '';
    if (column === 'pending') {
        actions = `<button onclick="startCleaningTask(${task.id})" class="text-xs px-3 py-1 bg-blue-500 text-white rounded-lg hover:bg-blue-600 transition-colors">开始</button>`;
    } else if (column === 'inprogress') {
        actions = `<button onclick="completeCleaningTask(${task.id})" class="text-xs px-3 py-1 bg-green-500 text-white rounded-lg hover:bg-green-600 transition-colors">完成</button>`;
    } else {
        const completedAt = task.completedAt ? new Date(task.completedAt).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }) : '';
        actions = `<span class="text-xs text-gray-400">${completedAt}</span>`;
    }

    return `
        <div class="bg-white rounded-xl p-4 shadow-sm border border-gray-100 hover:shadow-md transition-all">
            <div class="flex items-center justify-between mb-2">
                <span class="font-bold text-gray-800">${roomNumber}</span>
                ${getPriorityBadge(task.priority)}
            </div>
            <div class="flex items-center space-x-1 mb-2 text-sm">
                <i class="fas ${tt.icon} ${tt.color}"></i>
                <span class="text-gray-600">${tt.label}</span>
            </div>
            ${roomType ? `<p class="text-xs text-gray-400 mb-2">${roomType}</p>` : ''}
            ${task.assignedTo ? `<p class="text-xs text-gray-500 mb-2"><i class="fas fa-user mr-1"></i>${task.assignedTo}</p>` : ''}
            <div class="flex items-center justify-between mt-3 pt-2 border-t border-gray-50">
                ${actions}
                ${task.remark ? `<span class="text-xs text-gray-400 truncate max-w-[120px]" title="${task.remark}">${task.remark}</span>` : ''}
            </div>
        </div>
    `;
}

function renderCleaningRateFromTasks(tasks) {
    const total = tasks.length;
    const completed = tasks.filter(t => t.status === 'COMPLETED').length;

    document.getElementById('cleaning-rate-text').textContent = `${completed} / ${total}`;

    const chartEl = document.getElementById('chart-cleaning-rate');
    if (!chartEl || typeof echarts === 'undefined') return;

    const chart = getOrCreateChart('chart-cleaning-rate');
    chart.setOption({
        series: [{
            type: 'pie',
            radius: ['65%', '85%'],
            avoidLabelOverlap: false,
            silent: true,
            label: { show: false },
            data: [
                { value: completed, name: '已完成', itemStyle: { color: '#10b981' } },
                { value: total - completed || 1, name: '未完成', itemStyle: { color: '#e5e7eb' } }
            ]
        }]
    });
}

function renderTimeline(checkIns, checkOuts) {
    document.getElementById('timeline-checkin-count').textContent = checkIns.length;
    document.getElementById('timeline-checkout-count').textContent = checkOuts.length;

    const renderList = (items, type) => {
        if (!items.length) return '<p class="text-sm text-gray-400 text-center py-4">今日暂无' + (type === 'in' ? '入住' : '退房') + '</p>';
        return items.map(r => {
            const roomNumber = r.room?.roomNumber || '-';
            const guestName = r.guest?.name || '-';
            const status = bookingStatusMap[r.status] || { label: r.status, class: 'bg-gray-100 text-gray-700' };
            const icon = type === 'in' ? 'fa-sign-in-alt text-green-500' : 'fa-sign-out-alt text-purple-500';
            return `
                <div class="flex items-center justify-between bg-white rounded-xl p-3 shadow-sm border border-gray-100 hover:shadow-md transition-all">
                    <div class="flex items-center space-x-3">
                        <div class="w-8 h-8 rounded-lg ${type === 'in' ? 'bg-green-50' : 'bg-purple-50'} flex items-center justify-center">
                            <i class="fas ${icon}"></i>
                        </div>
                        <div>
                            <p class="text-sm font-semibold text-gray-800">${roomNumber} <span class="text-gray-400 font-normal">· ${guestName}</span></p>
                            <p class="text-xs text-gray-400">${r.bookingNo || ''}</p>
                        </div>
                    </div>
                    <span class="text-xs px-2 py-1 rounded-full ${status.class} font-medium">${status.label}</span>
                </div>
            `;
        }).join('');
    };

    document.getElementById('timeline-checkins').innerHTML = renderList(checkIns, 'in');
    document.getElementById('timeline-checkouts').innerHTML = renderList(checkOuts, 'out');
}

// 清洁任务操作
async function startCleaningTask(id) {
    try {
        await apiPatch(`/api/cleaning-tasks/${id}/start`);
        showToast('任务已开始', 'success');
        loadOperations();
    } catch (error) {
        // apiPatch already shows error toast
    }
}

async function completeCleaningTask(id) {
    try {
        await apiPatch(`/api/cleaning-tasks/${id}/complete`);
        showToast('任务已完成', 'success');
        loadOperations();
    } catch (error) {
        // apiPatch already shows error toast
    }
}

// 提交清洁任务表单
async function submitCleaningTask(event) {
    event.preventDefault();
    const form = event.target;
    const data = {
        roomId: parseInt(form.roomId.value),
        assignedTo: form.assignedTo.value || null,
        taskType: form.taskType.value,
        priority: parseInt(form.priority.value),
        scheduledDate: form.scheduledDate.value,
        remark: form.remark.value || null
    };
    try {
        await apiPost('/api/cleaning-tasks', data);
        showToast('清洁任务创建成功', 'success');
        closeModal();
        loadOperations();
    } catch (error) {
        // apiPost already shows error toast
    }
}

// 加载清洁任务模态框的房间选项
async function loadCleaningRoomOptions() {
    try {
        const roomsRes = await apiGet('/api/rooms');
        if (roomsRes.success) {
            const select = document.getElementById('modal-cleaning-room');
            const rooms = roomsRes.data;
            let html = '<option value="">请选择房间</option>';
            const cleaning = rooms.filter(r => r.status === 'CLEANING');
            const occupied = rooms.filter(r => r.status === 'OCCUPIED');
            const available = rooms.filter(r => r.status === 'AVAILABLE');
            const maintenance = rooms.filter(r => r.status === 'MAINTENANCE');

            if (cleaning.length) {
                html += '<optgroup label="🟡 清洁中">';
                html += cleaning.map(r => `<option value="${r.id}">${r.roomNumber} - ${r.roomType}</option>`).join('');
                html += '</optgroup>';
            }
            if (occupied.length) {
                html += '<optgroup label="🔴 已入住">';
                html += occupied.map(r => `<option value="${r.id}">${r.roomNumber} - ${r.roomType}</option>`).join('');
                html += '</optgroup>';
            }
            if (available.length) {
                html += '<optgroup label="🟢 空闲">';
                html += available.map(r => `<option value="${r.id}">${r.roomNumber} - ${r.roomType}</option>`).join('');
                html += '</optgroup>';
            }
            if (maintenance.length) {
                html += '<optgroup label="🔧 维修中">';
                html += maintenance.map(r => `<option value="${r.id}">${r.roomNumber} - ${r.roomType}</option>`).join('');
                html += '</optgroup>';
            }
            select.innerHTML = html;
        }
    } catch (error) {
        console.error('加载房间列表失败:', error);
    }
}

// ==================== 营收分析页面 ====================

let revenueCache = null;

function getDateRange(days) {
    const end = getLocalDateString();
    const d = new Date();
    d.setDate(d.getDate() - days);
    const start = getLocalDateString(d);
    return { start, end };
}

async function loadRevenueData() {
    const days = parseInt(document.getElementById('revenue-period')?.value || '30');
    const { start, end } = getDateRange(days);
    try {
        const [summaryRes, dailyRes] = await Promise.all([
            apiGet(`/api/revenue/summary?start=${start}&end=${end}`),
            apiGet(`/api/revenue/channel-daily?start=${start}&end=${end}`)
        ]);
        if (summaryRes.success) {
            revenueCache = summaryRes.data;
            renderRevenueSummary(summaryRes.data);
            renderChannelRankingTable(summaryRes.data.channelStats || []);
        }
        if (dailyRes.success) {
            renderChannelRevenueChart(dailyRes.data);
        }
    } catch (e) {
        console.error('加载营收数据失败:', e);
    }
}

function changeRevenuePeriod() {
    loadRevenueData();
}

function renderRevenueSummary(data) {
    const fmt = v => '¥' + (v || 0).toLocaleString(undefined, { minimumFractionDigits: 0, maximumFractionDigits: 0 });
    document.getElementById('rev-total').textContent = fmt(data.totalRevenue);
    document.getElementById('rev-room').textContent = fmt(data.roomRevenue);
    document.getElementById('rev-other').textContent = fmt(data.otherRevenue);
    document.getElementById('rev-commission').textContent = ((data.avgCommissionRate || 0) * 100).toFixed(1) + '%';
}

function renderChannelRevenueChart(dailyData) {
    const chartEl = document.getElementById('chart-channel-revenue');
    if (!chartEl || typeof echarts === 'undefined') return;
    const chart = getOrCreateChart('chart-channel-revenue');

    // 按日期分组，按渠道堆叠
    const dateMap = {};
    const channels = new Set();
    dailyData.forEach(d => {
        if (!dateMap[d.statDate]) dateMap[d.statDate] = {};
        dateMap[d.statDate][d.channel] = d.revenue || 0;
        channels.add(d.channel);
    });

    const dates = Object.keys(dateMap).sort();
    const channelList = [...channels];
    const channelColors = { 'OFFLINE': '#3b82f6', 'CTRIP': '#f59e0b', 'MEITUAN': '#10b981', 'FLIGGY': '#8b5cf6', 'CORPORATE': '#06b6d4', 'MEMBER_APP': '#ec4899', 'OTHER_OTA': '#6b7280' };

    const series = channelList.map(ch => ({
        name: mapChannelDisplayName(ch),
        type: 'bar',
        stack: 'revenue',
        data: dates.map(dt => dateMap[dt][ch] || 0),
        itemStyle: { color: channelColors[ch] || '#94a3b8' },
        emphasis: { focus: 'series' }
    }));

    chart.setOption({
        tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
        legend: { data: series.map(s => s.name), bottom: 0, textStyle: { fontSize: 11 } },
        grid: { left: 60, right: 20, top: 10, bottom: 40 },
        xAxis: { type: 'category', data: dates, axisLabel: { fontSize: 10, rotate: dates.length > 20 ? 45 : 0 } },
        yAxis: { type: 'value', axisLabel: { formatter: v => v >= 10000 ? (v/10000).toFixed(1)+'w' : v } },
        series: series
    });
}

function mapChannelDisplayName(code) {
    const map = { 'OFFLINE': '线下散客', 'CTRIP': '携程', 'MEITUAN': '美团', 'FLIGGY': '飞猪', 'CORPORATE': '协议单位', 'MEMBER_APP': '会员直销', 'OTHER_OTA': '其他OTA' };
    return map[code] || code;
}

function renderChannelRankingTable(stats) {
    const tbody = document.getElementById('channel-ranking-table');
    if (!tbody) return;
    if (!stats.length) {
        tbody.innerHTML = '<tr><td colspan="8" class="text-center text-gray-400 py-8">暂无数据</td></tr>';
        return;
    }
    const sorted = [...stats].sort((a, b) => (b.revenue || 0) - (a.revenue || 0));
    tbody.innerHTML = sorted.map(s => `
        <tr class="table-row border-b border-gray-50">
            <td class="px-6 py-3 font-medium">${s.channelName || s.channel}</td>
            <td class="px-6 py-3 text-right">${s.bookingCount || 0}</td>
            <td class="px-6 py-3 text-right">${s.roomNights || 0}</td>
            <td class="px-6 py-3 text-right font-medium">¥${(s.revenue || 0).toLocaleString()}</td>
            <td class="px-6 py-3 text-right">¥${(s.avgPrice || 0).toFixed(0)}</td>
            <td class="px-6 py-3 text-right">${((s.cancelRate || 0) * 100).toFixed(1)}%</td>
            <td class="px-6 py-3 text-right">${((s.commissionRate || 0) * 100).toFixed(1)}%</td>
            <td class="px-6 py-3 text-right text-green-600 font-medium">¥${(s.netRevenue || 0).toLocaleString(undefined, { maximumFractionDigits: 0 })}</td>
        </tr>
    `).join('');
}

// ==================== 客户分析页面 ====================

async function loadCustomerAnalytics() {
    try {
        const [levelsRes, regionsRes, purposesRes, topRes] = await Promise.all([
            apiGet('/api/guests/analytics/levels'),
            apiGet('/api/guests/analytics/regions'),
            apiGet('/api/guests/analytics/purposes'),
            apiGet('/api/guests/analytics/top-spenders?limit=20')
        ]);
        if (levelsRes.success) renderMemberLevels(levelsRes.data);
        if (regionsRes.success) renderSourceRegions(regionsRes.data);
        if (purposesRes.success) renderTravelPurposes(purposesRes.data);
        if (topRes.success) renderTopSpenders(topRes.data);
    } catch (e) {
        console.error('加载客户分析失败:', e);
    }
}

function renderMemberLevels(data) {
    // ECharts 饼图
    const chartEl = document.getElementById('chart-member-levels');
    if (chartEl && typeof echarts !== 'undefined') {
        const chart = getOrCreateChart('chart-member-levels');
        const colors = ['#6366f1', '#8b5cf6', '#f59e0b', '#94a3b8', '#64748b'];
        chart.setOption({
            tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
            series: [{
                type: 'pie', radius: ['40%', '70%'], avoidLabelOverlap: true,
                label: { formatter: '{b}\n{d}%' },
                data: data.map((d, i) => ({ name: d.levelName, value: d.count, itemStyle: { color: colors[i % colors.length] } }))
            }]
        });
    }
    // 表格
    const tbody = document.getElementById('member-levels-table');
    if (tbody) {
        tbody.innerHTML = data.map(d => `
            <tr class="border-b border-gray-50">
                <td class="px-4 py-2 font-medium">${d.levelName}</td>
                <td class="px-4 py-2 text-right">${d.count}</td>
                <td class="px-4 py-2 text-right">¥${(d.avgSpent || 0).toFixed(0)}</td>
                <td class="px-4 py-2 text-right">${(d.avgVisits || 0).toFixed(1)}</td>
            </tr>
        `).join('');
    }
}

function renderSourceRegions(data) {
    const chartEl = document.getElementById('chart-source-regions');
    if (!chartEl || typeof echarts === 'undefined') return;
    const chart = getOrCreateChart('chart-source-regions');
    const regions = data.map(d => d.region);
    const counts = data.map(d => d.count);
    chart.setOption({
        tooltip: { trigger: 'axis' },
        grid: { left: 80, right: 30, top: 10, bottom: 10 },
        xAxis: { type: 'value' },
        yAxis: { type: 'category', data: regions.reverse(), axisLabel: { fontSize: 11 } },
        series: [{
            type: 'bar', data: counts.reverse(),
            itemStyle: { color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
                { offset: 0, color: '#d4a574' }, { offset: 1, color: '#1e3a5f' }
            ]), borderRadius: [0, 4, 4, 0] },
            label: { show: true, position: 'right', fontSize: 11, formatter: p => p.value + ' 人' }
        }]
    });
}

function renderTravelPurposes(data) {
    const chartEl = document.getElementById('chart-travel-purposes');
    if (!chartEl || typeof echarts === 'undefined') return;
    const chart = getOrCreateChart('chart-travel-purposes');
    const colors = ['#3b82f6', '#10b981', '#f59e0b', '#ec4899', '#6b7280'];
    chart.setOption({
        tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
        series: [{
            type: 'pie', radius: ['35%', '65%'],
            data: data.map((d, i) => ({ name: d.purposeName, value: d.count, itemStyle: { color: colors[i % colors.length] } })),
            label: { formatter: '{b}\n{c}人' }
        }]
    });
}

function renderTopSpenders(guests) {
    const tbody = document.getElementById('top-spenders-table');
    if (!tbody) return;
    if (!guests.length) {
        tbody.innerHTML = '<tr><td colspan="6" class="text-center text-gray-400 py-8">暂无数据</td></tr>';
        return;
    }
    tbody.innerHTML = guests.map((g, i) => `
        <tr class="table-row border-b border-gray-50 ${i < 3 ? 'bg-yellow-50/50' : ''}">
            <td class="px-6 py-3 font-bold ${i < 3 ? 'text-yellow-600' : 'text-gray-500'}">${i < 3 ? ['🥇','🥈','🥉'][i] : '#' + (i+1)}</td>
            <td class="px-6 py-3 font-medium">${g.name}</td>
            <td class="px-6 py-3"><span class="text-xs px-2 py-0.5 rounded-full bg-indigo-100 text-indigo-700">${memberLevelMap[g.memberLevel] || g.memberLevel}</span></td>
            <td class="px-6 py-3 text-right font-bold text-primary">¥${(g.totalSpent || 0).toLocaleString()}</td>
            <td class="px-6 py-3 text-right">${g.totalVisits || 0}</td>
            <td class="px-6 py-3 text-gray-500">${g.phone || '-'}</td>
        </tr>
    `).join('');
}

// ==================== 服务质量（评价管理）页面 ====================

let reviewPage = { current: 0, size: 10 };

async function loadReviewPage() {
    const days = parseInt(document.getElementById('review-period')?.value || '30');
    try {
        const statsRes = await apiGet(`/api/reviews/stats?days=${days}`);
        if (statsRes.success) renderReviewStats(statsRes.data);
    } catch (e) {
        console.error('加载评价统计失败:', e);
    }
    loadReviewList();
}

function changeReviewPeriod() {
    loadReviewPage();
}

function renderReviewStats(stats) {
    document.getElementById('review-avg-rating').textContent = (stats.avgRating || 0).toFixed(1);

    // 好评率 from countByType
    let positiveCount = 0, totalCount = 0;
    if (stats.countByType) {
        stats.countByType.forEach(row => {
            const type = Array.isArray(row) ? row[0] : Object.keys(row)[0];
            const count = Array.isArray(row) ? row[1] : Object.values(row)[0];
            totalCount += count;
            if (type === 'POSITIVE') positiveCount = count;
        });
    }
    const positiveRate = totalCount > 0 ? ((positiveCount / totalCount) * 100).toFixed(0) + '%' : '-';
    document.getElementById('review-positive-rate').textContent = positiveRate;
    document.getElementById('review-negative-unresolved').textContent = stats.unresolvedNegativeCount || 0;
    document.getElementById('review-pending').textContent = stats.unresolvedCount || 0;

    // 评分趋势
    if (stats.dailyRatingTrend) {
        renderRatingTrendChart(stats.dailyRatingTrend);
    }

    // 分类分布
    if (stats.countByCategory) {
        renderCategoryChart(stats.countByCategory);
    }
}

function renderRatingTrendChart(trend) {
    const chartEl = document.getElementById('chart-rating-trend');
    if (!chartEl || typeof echarts === 'undefined') return;
    const chart = getOrCreateChart('chart-rating-trend');
    const dates = trend.map(t => t.date);
    const values = trend.map(t => t.avgRating);
    chart.setOption({
        tooltip: { trigger: 'axis', formatter: p => p[0].name + '<br/>平均评分: ' + p[0].value.toFixed(1) },
        grid: { left: 40, right: 20, top: 20, bottom: 30 },
        xAxis: { type: 'category', data: dates, axisLabel: { fontSize: 10, rotate: dates.length > 14 ? 45 : 0 } },
        yAxis: { type: 'value', min: 1, max: 5, interval: 1 },
        series: [{
            type: 'line', data: values, smooth: true,
            markLine: { data: [{ yAxis: 4, label: { formatter: '基准线 4.0' }, lineStyle: { color: '#f59e0b', type: 'dashed' } }] },
            lineStyle: { color: '#d4a574', width: 2 },
            areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: 'rgba(212,165,116,0.25)' }, { offset: 1, color: 'rgba(212,165,116,0.02)' }
            ]) },
            itemStyle: { color: '#d4a574' }, symbol: 'circle', symbolSize: 5
        }]
    });
}

function renderCategoryChart(categoryData) {
    const chartEl = document.getElementById('chart-review-categories');
    if (!chartEl || typeof echarts === 'undefined') return;
    const chart = getOrCreateChart('chart-review-categories');
    const categoryLabels = { 'ROOM': '房间', 'SERVICE': '服务', 'FACILITY': '设施', 'FOOD': '餐饮', 'HYGIENE': '卫生', 'NOISE': '噪音', 'GENERAL': '综合' };
    const colors = ['#3b82f6', '#10b981', '#f59e0b', '#ec4899', '#8b5cf6', '#ef4444', '#6b7280'];
    const data = categoryData.map((row, i) => {
        const cat = Array.isArray(row) ? row[0] : Object.keys(row)[0];
        const count = Array.isArray(row) ? row[1] : Object.values(row)[0];
        return { name: categoryLabels[cat] || cat, value: count, itemStyle: { color: colors[i % colors.length] } };
    });
    chart.setOption({
        tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
        series: [{ type: 'pie', radius: ['40%', '70%'], data: data, label: { formatter: '{b}\n{c}' } }]
    });
}

async function loadReviewList() {
    const type = document.getElementById('review-filter-type')?.value || '';
    const resolved = document.getElementById('review-filter-resolved')?.value || '';
    let url = `/api/reviews?page=${reviewPage.current}&size=${reviewPage.size}`;
    if (type) url += `&type=${type}`;
    if (resolved) url += `&resolved=${resolved}`;
    try {
        const res = await apiGet(url);
        if (res.success) renderReviewList(res.data);
    } catch (e) {
        console.error('加载评价列表失败:', e);
    }
}

function renderReviewList(pageData) {
    const container = document.getElementById('review-list');
    if (!container) return;
    const reviews = pageData.content || [];
    if (!reviews.length) {
        container.innerHTML = '<p class="text-center text-gray-400 py-8">暂无评价数据</p>';
        return;
    }
    const typeLabels = { 'POSITIVE': { label: '好评', cls: 'bg-green-100 text-green-700' }, 'NEGATIVE': { label: '差评', cls: 'bg-red-100 text-red-700' }, 'NEUTRAL': { label: '中评', cls: 'bg-gray-100 text-gray-700' } };
    const categoryLabels = { 'ROOM': '房间', 'SERVICE': '服务', 'FACILITY': '设施', 'FOOD': '餐饮', 'HYGIENE': '卫生', 'NOISE': '噪音', 'GENERAL': '综合' };

    container.innerHTML = reviews.map(r => {
        const t = typeLabels[r.reviewType] || { label: r.reviewType, cls: 'bg-gray-100 text-gray-700' };
        const isNeg = r.reviewType === 'NEGATIVE';
        const stars = '★'.repeat(r.rating || 0) + '☆'.repeat(5 - (r.rating || 0));
        return `
            <div class="bg-white rounded-xl p-4 shadow-sm border ${isNeg ? 'border-l-4 border-l-red-400 border-gray-100' : 'border-gray-100'} hover:shadow-md transition-all">
                <div class="flex justify-between items-start mb-2">
                    <div class="flex items-center space-x-2">
                        <span class="font-bold text-gray-800">${r.guest?.name || '匿名'}</span>
                        <span class="text-yellow-400 text-sm">${stars}</span>
                        <span class="text-xs px-2 py-0.5 rounded-full ${t.cls}">${t.label}</span>
                        <span class="text-xs px-2 py-0.5 rounded-full bg-blue-50 text-blue-600">${categoryLabels[r.category] || r.category}</span>
                    </div>
                    <span class="text-xs text-gray-400">${r.reviewDate || ''}</span>
                </div>
                ${r.content ? `<p class="text-sm text-gray-600 mb-2">${r.content}</p>` : ''}
                ${r.replyContent ? `<div class="bg-gray-50 rounded-lg p-3 mt-2 text-sm text-gray-500"><i class="fas fa-reply mr-1"></i>${r.replyContent}</div>` : ''}
                <div class="flex items-center justify-between mt-3 pt-2 border-t border-gray-50">
                    <span class="text-xs text-gray-400">${r.channel || ''}</span>
                    <div class="flex space-x-2">
                        ${!r.isResolved ? `<button onclick="replyReview(${r.id})" class="text-xs px-3 py-1 bg-blue-500 text-white rounded-lg hover:bg-blue-600 transition-colors">回复</button>
                        <button onclick="resolveReview(${r.id})" class="text-xs px-3 py-1 bg-green-500 text-white rounded-lg hover:bg-green-600 transition-colors">解决</button>` : '<span class="text-xs text-green-500">已解决</span>'}
                    </div>
                </div>
            </div>
        `;
    }).join('');

    // 分页
    const info = document.getElementById('review-page-info');
    const btns = document.getElementById('review-page-buttons');
    if (info) info.textContent = `第 ${pageData.page + 1} / ${pageData.totalPages || 1} 页，共 ${pageData.totalElements || 0} 条`;
    if (btns) {
        let html = '';
        if (!pageData.first) html += `<button onclick="reviewPage.current=${pageData.page - 1}; loadReviewList()" class="px-3 py-1 text-sm bg-white border rounded-lg hover:bg-gray-50">上一页</button>`;
        if (!pageData.last) html += `<button onclick="reviewPage.current=${pageData.page + 1}; loadReviewList()" class="px-3 py-1 text-sm bg-white border rounded-lg hover:bg-gray-50">下一页</button>`;
        btns.innerHTML = html;
    }
}

function replyReview(id) {
    const content = prompt('请输入回复内容：');
    if (!content) return;
    apiPost(`/api/reviews/${id}/reply?replyContent=${encodeURIComponent(content)}&handledBy=管理员`, {})
        .then(() => { showToast('回复成功', 'success'); loadReviewPage(); })
        .catch(() => {});
}

function resolveReview(id) {
    apiPatch(`/api/reviews/${id}/resolve`)
        .then(() => { showToast('已标记为已解决', 'success'); loadReviewPage(); })
        .catch(() => {});
}

// ==================== 财务 - 支出分析 ====================

function switchFinanceTab(tab) {
    const incomeTab = document.getElementById('finance-tab-income');
    const expenseTab = document.getElementById('finance-tab-expense');
    const btnIncome = document.getElementById('tab-btn-income');
    const btnExpense = document.getElementById('tab-btn-expense');

    if (tab === 'income') {
        incomeTab.classList.remove('hidden');
        expenseTab.classList.add('hidden');
        btnIncome.className = 'px-5 py-2 rounded-xl text-sm font-semibold bg-primary text-white shadow-md transition-all';
        btnExpense.className = 'px-5 py-2 rounded-xl text-sm font-semibold bg-white text-gray-600 border border-gray-200 hover:border-primary transition-all';
    } else {
        incomeTab.classList.add('hidden');
        expenseTab.classList.remove('hidden');
        btnExpense.className = 'px-5 py-2 rounded-xl text-sm font-semibold bg-primary text-white shadow-md transition-all';
        btnIncome.className = 'px-5 py-2 rounded-xl text-sm font-semibold bg-white text-gray-600 border border-gray-200 hover:border-primary transition-all';
        loadExpenseAnalysis();
    }
}

function getFinanceDateRange(months) {
    const now = new Date();
    const end = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    const start = new Date(now.getFullYear(), now.getMonth() - months, 1);
    return {
        start: start.toISOString().slice(0, 10),
        end: end.toISOString().slice(0, 10)
    };
}

let expenseChartInstance = null;
let expenseCategoryChartInstance = null;
let energyTrendChartInstance = null;

async function loadExpenseAnalysis() {
    const range = getFinanceDateRange(6);

    try {
        const [comparisonRes, categoryRes, totalRes, energySummary, energyRanking] = await Promise.all([
            apiGet(`/api/ledger/monthly-comparison?start=${range.start}&end=${range.end}`),
            apiGet(`/api/ledger/expense/category?start=${range.start}&end=${range.end}`),
            apiGet(`/api/ledger/expense/total?start=${range.start}&end=${range.end}`),
            apiGet(`/api/energy/summary?start=${range.start}&end=${range.end}`),
            apiGet(`/api/energy/ranking?start=${range.start}&end=${range.end}`)
        ]);

        // 总支出
        const totalExpense = totalRes.success ? (totalRes.data || 0) : 0;
        document.getElementById('exp-total').textContent = totalExpense.toLocaleString();

        // 能耗费用
        let totalEnergyCost = 0;
        if (energySummary.success && energySummary.data) {
            totalEnergyCost = energySummary.data.reduce((s, r) => s + (r.totalCost || 0), 0);
        }
        document.getElementById('exp-energy').textContent = totalEnergyCost.toLocaleString();

        // 总收入 (from comparison)
        let totalIncome = 0;
        if (comparisonRes.success && comparisonRes.data) {
            comparisonRes.data.forEach(row => {
                if (row[2] === 'INCOME') totalIncome += Number(row[3] || 0);
            });
        }
        const profit = totalIncome - totalExpense;
        document.getElementById('exp-profit').textContent = profit.toLocaleString();
        const margin = totalIncome > 0 ? ((profit / totalIncome) * 100).toFixed(1) : 0;
        document.getElementById('exp-margin').textContent = margin;

        renderIncomeVsExpenseChart(comparisonRes.success ? comparisonRes.data : []);
        renderExpenseCategoryChart(categoryRes.success ? categoryRes.data : []);
        renderEnergyTrendChart();
        renderEnergyRanking(energyRanking.success ? energyRanking.data : []);

    } catch (e) {
        console.error('加载支出分析失败:', e);
    }
}

function renderIncomeVsExpenseChart(data) {
    const container = document.getElementById('chart-income-vs-expense');
    if (!container) return;
    expenseChartInstance = getOrCreateChart('chart-income-vs-expense');

    // data: [[year, month, type, sum], ...]
    const monthMap = {};
    (data || []).forEach(row => {
        const key = `${row[0]}-${String(row[1]).padStart(2, '0')}`;
        if (!monthMap[key]) monthMap[key] = { income: 0, expense: 0 };
        if (row[2] === 'INCOME') monthMap[key].income = Number(row[3] || 0);
        else if (row[2] === 'EXPENSE') monthMap[key].expense = Number(row[3] || 0);
    });

    const months = Object.keys(monthMap).sort();
    const incomeData = months.map(m => monthMap[m].income);
    const expenseData = months.map(m => monthMap[m].expense);

    expenseChartInstance.setOption({
        tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
        legend: { data: ['收入', '支出'], top: 5 },
        grid: { left: 60, right: 20, top: 40, bottom: 30 },
        xAxis: { type: 'category', data: months, axisLabel: { fontSize: 11 } },
        yAxis: { type: 'value', axisLabel: { formatter: '¥{value}' } },
        series: [
            { name: '收入', type: 'bar', data: incomeData, itemStyle: { color: '#3b82f6' }, barMaxWidth: 30 },
            { name: '支出', type: 'bar', data: expenseData, itemStyle: { color: '#ef4444' }, barMaxWidth: 30 }
        ]
    }, true);
}

function renderExpenseCategoryChart(data) {
    const container = document.getElementById('chart-expense-category');
    if (!container) return;
    expenseCategoryChartInstance = getOrCreateChart('chart-expense-category');

    const categoryNames = {
        'SALARY': '工资薪酬', 'MAINTENANCE': '维修保养', 'SUPPLIES': '物料采购',
        'UTILITY': '水电燃气', 'MARKETING': '营销推广', 'OTHER_EXPENSE': '其他支出'
    };
    const colors = ['#f97316', '#8b5cf6', '#06b6d4', '#eab308', '#ec4899', '#6b7280'];

    const pieData = (data || []).map((row, i) => ({
        name: categoryNames[row[0]] || row[0],
        value: Number(row[1] || 0)
    }));

    expenseCategoryChartInstance.setOption({
        tooltip: { trigger: 'item', formatter: '{b}: ¥{c} ({d}%)' },
        legend: { orient: 'vertical', right: 10, top: 'center' },
        color: colors,
        series: [{
            type: 'pie', radius: ['40%', '65%'], center: ['40%', '50%'],
            label: { formatter: '{b}\n{d}%', fontSize: 11 },
            data: pieData
        }]
    }, true);
}

async function renderEnergyTrendChart() {
    const range = getFinanceDateRange(6);
    energyTrendChartInstance = getOrCreateChart('chart-energy-trend');

    try {
        const res = await apiGet(`/api/energy/monthly-trend?start=${range.start}&end=${range.end}`);
        if (!res.success || !res.data) return;

        const typeNames = {
            'ELECTRICITY': '电力', 'WATER': '水', 'GAS': '燃气', 'HVAC': '暖通空调'
        };
        const typeColors = {
            'ELECTRICITY': '#f97316', 'WATER': '#3b82f6', 'GAS': '#eab308', 'HVAC': '#8b5cf6'
        };

        // data: [{year, month, meterType, totalConsumption, totalCost}, ...]
        const monthSet = new Set();
        const seriesMap = {};
        res.data.forEach(row => {
            const key = `${row.year}-${String(row.month).padStart(2, '0')}`;
            monthSet.add(key);
            const type = row.meterType;
            if (!seriesMap[type]) seriesMap[type] = {};
            seriesMap[type][key] = Number(row.totalCost || 0);
        });

        const months = Array.from(monthSet).sort();
        const series = Object.keys(seriesMap).map(type => ({
            name: typeNames[type] || type,
            type: 'line',
            smooth: true,
            data: months.map(m => seriesMap[type][m] || 0),
            itemStyle: { color: typeColors[type] }
        }));

        energyTrendChartInstance.setOption({
            tooltip: { trigger: 'axis' },
            legend: { data: series.map(s => s.name), top: 5 },
            grid: { left: 60, right: 20, top: 40, bottom: 30 },
            xAxis: { type: 'category', data: months, axisLabel: { fontSize: 11 } },
            yAxis: { type: 'value', axisLabel: { formatter: '¥{value}' } },
            series: series
        }, true);
    } catch (e) {
        console.error('加载能耗趋势失败:', e);
    }
}

function renderEnergyRanking(data) {
    const container = document.getElementById('energy-ranking-list');
    if (!container) return;

    if (!data || data.length === 0) {
        container.innerHTML = '<p class="text-center text-gray-400 py-8">暂无能耗数据</p>';
        return;
    }

    const maxCost = Math.max(...data.map(r => Number(r.totalCost || 0)));
    const sorted = [...data].sort((a, b) => Number(b.totalCost || 0) - Number(a.totalCost || 0));

    container.innerHTML = sorted.slice(0, 15).map((row, i) => {
        const cost = Number(row.totalCost || 0);
        const pct = maxCost > 0 ? Math.round((cost / maxCost) * 100) : 0;
        const barColor = i < 3 ? 'from-red-400 to-red-600' : (i < 7 ? 'from-amber-400 to-amber-600' : 'from-green-400 to-green-600');
        const medal = i === 0 ? '<i class="fas fa-trophy text-amber-500 mr-1"></i>' :
                      i === 1 ? '<i class="fas fa-medal text-gray-400 mr-1"></i>' :
                      i === 2 ? '<i class="fas fa-medal text-amber-700 mr-1"></i>' :
                      `<span class="text-gray-400 mr-1 text-xs">${i + 1}</span>`;
        return `
            <div class="flex items-center justify-between p-2.5 mb-1.5 bg-white/60 rounded-xl hover:bg-white/80 transition-all">
                <div class="flex items-center space-x-2 flex-1">
                    ${medal}
                    <span class="text-sm font-medium text-gray-700 w-20 truncate">${row.roomNumber || ('房间#' + row.roomId)}</span>
                    <div class="flex-1 h-2 bg-gray-100 rounded-full overflow-hidden">
                        <div class="h-full bg-gradient-to-r ${barColor} rounded-full transition-all duration-500" style="width: ${pct}%"></div>
                    </div>
                </div>
                <span class="text-sm font-bold text-gray-800 ml-3">¥${cost.toLocaleString()}</span>
            </div>
        `;
    }).join('');
}


/* global window, document, API, UI */
(function () {
    'use strict';

    const app = document.getElementById('app');
    const state = {
        route: 'dashboard',
        authMode: 'login',
        books: { data: null, page: 0, size: 10, keyword: '', type: '', status: '', available: '', types: [] },
        users: { data: null, page: 0, size: 10, keyword: '', role: '', enabled: '' },
        loans: { data: null, page: 0, size: 10, tab: API.isStaff ? 'all' : 'my', keyword: '', status: '' },
        reservations: { data: null, page: 0, size: 10, tab: API.isStaff ? 'all' : 'my', keyword: '', status: '' },
        logs: { data: null, page: 0, size: 10, keyword: '', success: '' },
        notifications: { items: [], unread: 0, open: false }
    };
    let renderToken = 0;
    let sse = null;
    let sseRetry = null;

    const PAGE_META = {
        dashboard: { title: '数据概览', crumb: '数据概览', sub: '馆藏、借阅与预约的实时概览' },
        books: { title: '馆藏图书', crumb: '馆藏图书', sub: '检索、借阅与维护馆藏图书' },
        loans: { title: '借阅记录', crumb: '借阅记录', sub: '查看借阅流水，办理借书与还书' },
        reservations: { title: '预约管理', crumb: '预约管理', sub: '按到馆顺序管理预约队列' },
        users: { title: '读者管理', crumb: '读者管理', sub: '查询读者信息与账号状态' },
        logs: { title: '操作日志', crumb: '操作日志', sub: '由 AOP 切面自动记录的关键操作' }
    };

    function isStaff() { return API.isStaff; }
    function isAdmin() { return API.isAdmin; }
    function canManageBooks() { return API.hasPermission('book:manage'); }

    function esc(value) { return UI.escapeHtml(value); }
    function attr(value) { return UI.escapeAttr(value); }
    function dateInput(value) { return value ? String(value).slice(0, 10) : ''; }

    function option(value, label, current) {
        return '<option value="' + attr(value) + '"' + (String(value) === String(current) ? ' selected' : '') + '>' + esc(label) + '</option>';
    }

    function roleOptions(current) {
        return '<option value="STUDENT"' + (current === 'STUDENT' ? ' selected' : '') + '>学生</option>' +
            '<option value="TEACHER"' + (current === 'TEACHER' ? ' selected' : '') + '>教师</option>' +
            '<option value="OPERATOR"' + (current === 'OPERATOR' ? ' selected' : '') + '>图书管理员</option>' +
            '<option value="ADMIN"' + (current === 'ADMIN' ? ' selected' : '') + '>系统管理员</option>';
    }

    function nowText() {
        const d = new Date();
        const weeks = ['日', '一', '二', '三', '四', '五', '六'];
        return d.getFullYear() + ' 年 ' + (d.getMonth() + 1) + ' 月 ' + d.getDate() + ' 日 · 星期' + weeks[d.getDay()];
    }

    function greeting() {
        const hour = new Date().getHours();
        if (hour < 6) return '夜深了';
        if (hour < 11) return '早上好';
        if (hour < 14) return '中午好';
        if (hour < 18) return '下午好';
        return '晚上好';
    }

    function showError(error) {
        UI.toast(error && error.message ? error.message : '操作失败，请稍后重试', 'error', 4600);
    }

    function setLoading(button, loading, text) {
        if (!button) return;
        if (loading) {
            button.dataset.originalText = button.innerHTML;
            button.disabled = true;
            button.innerHTML = '<span class="spinner"></span>' + esc(text || '处理中…');
        } else {
            button.disabled = false;
            if (button.dataset.originalText) button.innerHTML = button.dataset.originalText;
        }
    }

    /* ======================================================================
       Login / Register
       ====================================================================== */
    function renderLogin(mode) {
        disconnectSSE();
        state.authMode = mode || 'login';
        document.title = '登录 · 云栖图书馆';
        const loginActive = state.authMode === 'login';
        app.innerHTML =
            '<div class="auth-page">' +
            '<section class="auth-visual">' +
            '<div class="auth-brand">' + brandMark() + '<span>云栖图书馆<small>SPRINGBOOT LIBRARY 2026</small></span></div>' +
            '<div class="auth-copy">' +
            '<div class="auth-eyebrow">Knowledge, organized.</div>' +
            '<h1>让每一本书<br>都找到<em>它的读者</em></h1>' +
            '<p>基于 Spring Boot 3 + Spring Data JPA + MySQL 构建的图书馆信息管理系统，连接馆藏、读者与每一次借阅。</p>' +
            '</div>' +
            '<div class="auth-metrics">' +
            '<div><b>18</b><span>馆藏图书</span></div>' +
            '<div><b>35</b><span>在架副本</span></div>' +
            '<div><b>24h</b><span>预约通知</span></div>' +
            '</div>' +
            '<div class="book-stack"><div class="stack-book b1"></div><div class="stack-book b2"></div><div class="stack-book b3"></div><div class="stack-book b4"></div><span class="stack-label">HEJINGBO · 2026</span></div>' +
            '<div class="auth-visual-footer"><span>SPRINGBOOTLIBRARY2026</span><span>EST. 2026</span></div>' +
            '</section>' +
            '<section class="auth-panel"><div class="auth-card">' +
            '<div class="auth-card-head"><h2>' + (loginActive ? '欢迎回来' : '加入图书馆') + '</h2><p>' +
            (loginActive ? '登录后继续你的阅读旅程' : '注册学生或教师账号，开始借阅') + '</p></div>' +
            '<div class="auth-tabs"><button class="auth-tab ' + (loginActive ? 'active' : '') + '" type="button" data-action="auth-tab" data-mode="login">登录</button>' +
            '<button class="auth-tab ' + (!loginActive ? 'active' : '') + '" type="button" data-action="auth-tab" data-mode="register">注册</button></div>' +

            '<form id="login-form" class="auth-form ' + (loginActive ? 'active' : '') + '">' +
            '<div class="field"><label for="login-phone">手机号</label><input class="input" id="login-phone" name="phone" autocomplete="username" placeholder="请输入 11 位手机号" maxlength="11"></div>' +
            '<div class="field"><label for="login-password">密码</label><div class="password-wrap"><input class="input" id="login-password" name="password" type="password" autocomplete="current-password" placeholder="请输入密码">' +
            '<button class="password-toggle" type="button" data-action="toggle-password" data-target="login-password" aria-label="显示密码">' + UI.icon('eye', 17) + '</button></div></div>' +
            '<button class="btn primary auth-submit" type="submit">进入系统 ' + UI.icon('arrow-right', 16) + '</button>' +
            '<div class="auth-switch">还没有账号？<button type="button" data-action="auth-tab" data-mode="register">立即注册</button></div>' +
            '</form>' +

            '<form id="register-form" class="auth-form ' + (!loginActive ? 'active' : '') + '">' +
            '<div class="form-grid">' +
            '<div class="field full"><label>姓名</label><input class="input" name="name" placeholder="你的姓名" maxlength="50"></div>' +
            '<div class="field"><label>手机号</label><input class="input" name="phone" inputmode="numeric" placeholder="11 位手机号" maxlength="11"></div>' +
            '<div class="field"><label>角色</label><select class="select" name="role" data-register-role><option value="STUDENT">学生</option><option value="TEACHER">教师</option></select></div>' +
            '<div class="field"><label>密码</label><input class="input" name="password" type="password" placeholder="至少 6 位" autocomplete="new-password"></div>' +
            '<div class="field"><label>确认密码</label><input class="input" name="confirmPassword" type="password" placeholder="再次输入" autocomplete="new-password"></div>' +
            '<div class="field full"><label>专业</label><input class="input" name="major" placeholder="例如：计算机科学与技术" maxlength="100"></div>' +
            '<div class="field full" data-role-field="STUDENT"><label>年级</label><input class="input" name="grade" placeholder="例如：2024级" maxlength="20"></div>' +
            '<div class="field full" data-role-field="STUDENT"><label>所属学院</label><input class="input" name="studentCollege" placeholder="例如：计算机学院" maxlength="100"></div>' +
            '<div class="field full" data-role-field="TEACHER" style="display:none"><label>所属学院</label><input class="input" name="teacherCollege" placeholder="例如：计算机学院" maxlength="100"></div>' +
            '<div class="field full" data-role-field="TEACHER" style="display:none"><label>职称</label><input class="input" name="title" placeholder="例如：教授" maxlength="50"></div>' +
            '</div>' +
            '<button class="btn primary auth-submit" type="submit">创建账号 ' + UI.icon('arrow-right', 16) + '</button>' +
            '<div class="auth-switch">已有账号？<button type="button" data-action="auth-tab" data-mode="login">返回登录</button></div>' +
            '</form>' +

            '<div class="demo-accounts"><p>Demo accounts · 一键填入</p><div class="demo-chips">' +
            '<button class="demo-chip" type="button" data-action="demo-fill" data-phone="13800000000" data-password="admin123"><b>管理员</b> admin123</button>' +
            '<button class="demo-chip" type="button" data-action="demo-fill" data-phone="13800000002" data-password="student123"><b>学生</b> student123</button>' +
            '<button class="demo-chip" type="button" data-action="demo-fill" data-phone="13800000005" data-password="teacher123"><b>教师</b> teacher123</button>' +
            '</div></div>' +
            '<div class="auth-legal">SpringbootLibrary2026 · 课程作业演示系统</div>' +
            '</div></section></div>';
        syncRegisterRole();
    }

    function brandMark() {
        return '<svg class="brand-mark" viewBox="0 0 64 64" aria-hidden="true"><defs><linearGradient id="bm" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#818cf8"/><stop offset="1" stop-color="#c084fc"/></linearGradient></defs><rect width="64" height="64" rx="17" fill="url(#bm)"/><path d="M17 18h13c3 0 5 2 5 5v25c0-3-2-5-5-5H17z" fill="#fff" opacity=".95"/><path d="M47 18H34c-3 0-5 2-5 5v25c0-3 2-5 5-5h13z" fill="#fff" opacity=".68"/><path d="M32 23v25" stroke="#4f46e5" stroke-width="2" opacity=".5"/></svg>';
    }

    function syncRegisterRole() {
        const select = document.querySelector('[data-register-role]');
        if (!select) return;
        document.querySelectorAll('[data-role-field]').forEach(function (el) {
            el.style.display = el.getAttribute('data-role-field') === select.value ? '' : 'none';
        });
    }

    async function handleLogin(form) {
        const button = form.querySelector('button[type="submit"]');
        const phone = form.phone.value.trim();
        const password = form.password.value;
        if (!phone || !password) {
            UI.toast('请输入手机号和密码', 'warning');
            return;
        }
        setLoading(button, true, '登录中…');
        try {
            const result = await API.post('/api/auth/login', { phone: phone, password: password });
            API.setSession(result.token, result.user);
            state.notifications.open = false;
            state.loans.tab = isStaff() ? 'all' : 'my';
            state.reservations.tab = isStaff() ? 'all' : 'my';
            UI.toast('欢迎回来，' + result.user.name, 'success');
            await loadUnreadCount();
            navigate('dashboard');
            connectSSE();
        } catch (error) {
            showError(error);
        } finally {
            setLoading(button, false);
        }
    }

    function payloadRoleCollege(form) {
        const role = form.role ? form.role.value : '';
        if (role === 'TEACHER') {
            return form.teacherCollege ? form.teacherCollege.value.trim() : '';
        }
        return form.studentCollege ? form.studentCollege.value.trim() : '';
    }

    async function handleRegister(form) {
        const button = form.querySelector('button[type="submit"]');
        const payload = {
            name: form.name.value.trim(),
            phone: form.phone.value.trim(),
            password: form.password.value,
            role: form.role.value,
            major: form.major.value.trim(),
            grade: form.grade ? form.grade.value.trim() : '',
            college: payloadRoleCollege(form),
            title: form.title ? form.title.value.trim() : ''
        };
        if (!payload.name || !payload.phone || !payload.password) {
            UI.toast('请填写姓名、手机号和密码', 'warning');
            return;
        }
        if (payload.password.length < 6) {
            UI.toast('密码长度至少 6 位', 'warning');
            return;
        }
        if (payload.password !== form.confirmPassword.value) {
            UI.toast('两次输入的密码不一致', 'warning');
            return;
        }
        setLoading(button, true, '注册中…');
        try {
            await API.post('/api/auth/register', payload);
            UI.toast('注册成功，正在自动登录…', 'success');
            const result = await API.post('/api/auth/login', { phone: payload.phone, password: payload.password });
            API.setSession(result.token, result.user);
            state.loans.tab = isStaff() ? 'all' : 'my';
            state.reservations.tab = isStaff() ? 'all' : 'my';
            await loadUnreadCount();
            navigate('dashboard');
            connectSSE();
        } catch (error) {
            showError(error);
        } finally {
            setLoading(button, false);
        }
    }

    /* ======================================================================
       Shell
       ====================================================================== */
    function navItems() {
        const items = [
            { route: 'dashboard', label: '数据概览', icon: 'dashboard' },
            { route: 'books', label: '馆藏图书', icon: 'books' },
            { route: 'loans', label: '借阅记录', icon: 'loans' },
            { route: 'reservations', label: '预约管理', icon: 'reservations' }
        ];
        if (isStaff()) items.push({ route: 'users', label: '读者管理', icon: 'users' });
        if (isAdmin()) items.push({ route: 'logs', label: '操作日志', icon: 'logs' });
        return items;
    }

    function renderShell() {
        const user = API.user;
        if (!user) {
            renderLogin();
            return;
        }
        const meta = PAGE_META[state.route] || PAGE_META.dashboard;
        const nav = navItems().map(function (item) {
            return '<button type="button" class="nav-item ' + (state.route === item.route ? 'active' : '') + '" data-route="' + item.route + '">' +
                '<span class="nav-icon">' + UI.icon(item.icon, 18) + '</span><span>' + item.label + '</span>' +
                (item.route === 'reservations' && state.notifications.unread > 0 ? '<span class="nav-badge">' + state.notifications.unread + '</span>' : '') +
                '</button>';
        }).join('');

        app.innerHTML =
            '<div class="app-shell">' +
            '<aside class="sidebar" id="sidebar">' +
            '<div class="sidebar-brand">' + brandMark() + '<div><strong>云栖图书馆</strong><small>LIBRARY 2026</small></div></div>' +
            '<div class="sidebar-section-label">Workspace</div>' +
            '<nav class="nav-list">' + nav + '</nav>' +
            '<div class="sidebar-spacer"></div>' +
            '<div class="sidebar-card"><div class="side-label">SYSTEM</div><div class="side-value">Spring Boot 3 · JPA</div><div class="side-value" style="color:#64748b;font-weight:400;margin-top:2px">MySQL 8 · 前后端分离</div></div>' +
            '<div class="sidebar-user">' + UI.avatarMarkup(user.name, 'sm') +
            '<button type="button" class="user-meta" style="border:0;background:none;padding:0;text-align:left" data-action="open-profile"><b>' + esc(user.name) + '</b><span>' + esc(UI.roleLabel(user.role)) + '</span></button>' +
            '<button type="button" class="logout-mini" data-action="logout" title="退出登录">' + UI.icon('logout', 16) + '</button></div>' +
            '</aside>' +
            '<div class="mobile-overlay" id="mobile-overlay" data-action="close-sidebar"></div>' +
            '<main class="main-area">' +
            '<header class="topbar">' +
            '<div class="topbar-left"><button type="button" class="mobile-menu" data-action="open-sidebar" aria-label="打开菜单">' + UI.icon('menu', 19) + '</button>' +
            '<div class="crumb"><span>云栖图书馆</span><span style="color:#cbd5e1">/</span><b>' + esc(meta.crumb) + '</b></div></div>' +
            '<div class="topbar-right"><span class="topbar-date">' + nowText() + '</span>' +
            '<div class="notify-wrap"><button type="button" class="icon-btn" data-action="toggle-notifications" aria-label="消息通知" title="消息通知">' + UI.icon('bell', 18) +
            '<span class="dot ' + (state.notifications.unread > 0 ? '' : 'hidden') + '" data-unread-dot></span></button><div id="notify-slot"></div></div>' +
            '<button type="button" class="topbar-user" data-action="open-profile">' + UI.avatarMarkup(user.name, 'sm') +
            '<div class="user-text"><b>' + esc(user.name) + '</b><span>' + esc(UI.roleLabel(user.role)) + '</span></div>' + UI.icon('chevron-down', 14, 'chev') + '</button>' +
            '</div></header>' +
            '<section class="content" id="view"></section>' +
            '</main></div>';
        updateUnreadIndicators();
    }

    function setView(html) {
        const view = document.getElementById('view');
        if (view) view.innerHTML = html;
    }

    function pageHead(title, subtitle, actions) {
        return '<div class="page-head"><div><div class="eyebrow">Library workspace</div><h1>' + esc(title) + '</h1><p>' + esc(subtitle) + '</p></div>' +
            '<div class="page-actions">' + (actions || '') + '</div></div>';
    }

    function renderCurrent() {
        if (!API.token || !API.user) {
            renderLogin();
            return;
        }
        const route = state.route;
        renderShell();
        const token = ++renderToken;
        switch (route) {
            case 'dashboard': renderDashboard(token); break;
            case 'books': renderBooks(token); break;
            case 'loans': renderLoans(token); break;
            case 'reservations': renderReservations(token); break;
            case 'users': renderUsers(token); break;
            case 'logs': renderLogs(token); break;
            default: state.route = 'dashboard'; renderCurrent();
        }
    }

    function navigate(route) {
        if (!API.token) { renderLogin(); return; }
        if (!canAccess(route)) route = 'dashboard';
        state.notifications.open = false;
        if (window.location.hash === '#/' + route) {
            state.route = route;
            renderCurrent();
        } else {
            window.location.hash = '#/' + route;
        }
        closeSidebar();
    }

    function canAccess(route) {
        if (route === 'users') return isStaff();
        if (route === 'logs') return isAdmin();
        return ['dashboard', 'books', 'loans', 'reservations'].indexOf(route) >= 0;
    }

    function routeFromHash() {
        const raw = window.location.hash.replace(/^#\/?/, '');
        return raw || 'dashboard';
    }

    function openSidebar() {
        const sidebar = document.getElementById('sidebar');
        const overlay = document.getElementById('mobile-overlay');
        if (sidebar) sidebar.classList.add('open');
        if (overlay) overlay.classList.add('open');
    }

    function closeSidebar() {
        const sidebar = document.getElementById('sidebar');
        const overlay = document.getElementById('mobile-overlay');
        if (sidebar) sidebar.classList.remove('open');
        if (overlay) overlay.classList.remove('open');
    }

    /* ======================================================================
       Dashboard
       ====================================================================== */
    async function renderDashboard(token) {
        setView('<div class="dashboard-hero"><div class="hero-copy"><div class="hero-eyebrow">Library overview</div><h2>正在整理今日馆藏数据…</h2><p>请稍候</p></div></div>' +
            '<div class="stat-grid">' + skeletonStat() + skeletonStat() + skeletonStat() + skeletonStat() + '</div>' +
            '<div class="dashboard-grid"><div class="panel"><div class="panel-body">' + UI.skeletonTable(4, 4) + '</div></div><div class="panel"><div class="panel-body">' + UI.skeletonTable(4, 3) + '</div></div></div>');
        try {
            const results = await Promise.all([
                API.get('/api/statistics/overview'),
                API.get('/api/statistics/monthly'),
                API.get('/api/statistics/popular'),
                API.get('/api/statistics/recent-loans')
            ]);
            if (token !== renderToken) return;
            const overview = results[0];
            const monthly = results[1];
            const popular = results[2];
            const recent = results[3];
            const staff = isStaff();
            const actions = staff
                ? '<button class="btn ghost" type="button" data-action="new-book">' + UI.icon('plus', 15) + ' 新增图书</button>' +
                  '<button class="btn ghost" type="button" data-route="loans">查看借阅</button>'
                : '<button class="btn ghost" type="button" data-route="books">去借一本书</button>' +
                  '<button class="btn ghost" type="button" data-route="reservations">我的预约</button>';
            setView(
                '<div class="dashboard-hero">' +
                '<div class="hero-copy"><div class="hero-eyebrow">' + greeting() + '，' + esc(API.user.name) + '</div>' +
                '<h2>今天也来读一本好书吧。</h2><p>馆内共有 <b>' + overview.totalBooks + '</b> 种图书、<b>' + overview.totalCopies + '</b> 册副本，当前有 <b>' + overview.activeLoans + '</b> 册正在读者手中。</p></div>' +
                '<div class="hero-date"><b>' + new Date().getDate() + '</b><span>' + (new Date().getMonth() + 1) + ' 月 · ' + new Date().getFullYear() + '</span></div>' +
                '<div class="hero-actions">' + actions + '</div></div>' +

                '<div class="stat-grid">' +
                statCard('books', '馆藏图书', overview.totalBooks, '共 ' + overview.totalCopies + ' 册副本', '#4f46e5', '#eef2ff') +
                statCard('loans', '在借图书', overview.activeLoans, overview.todayBorrows + ' 册今日新借', '#0284c7', '#e8f6ff') +
                statCard('alert', '逾期未还', overview.overdueLoans, overview.overdueLoans ? '需要及时提醒读者' : '当前没有逾期', '#dc2626', '#fff0f0') +
                statCard('reservations', '预约待处理', overview.activeReservations, '读者总数 ' + overview.totalUsers + ' 人', '#b45309', '#fff7e8') +
                '</div>' +

                '<div class="dashboard-grid">' +
                '<div class="panel"><div class="panel-head"><div><h3>近六个月借阅趋势</h3><p>按月统计的借阅册数</p></div><div class="chart-legend"><i></i> 借阅量</div></div>' +
                '<div class="chart-wrap"><div class="chart">' + chartMarkup(monthly) + '</div></div></div>' +
                '<div class="panel"><div class="panel-head"><div><h3>热门图书</h3><p>按累计借阅次数排序</p></div></div><div class="panel-body" style="padding-top:10px">' +
                (popular.length ? '<div class="popular-list">' + popular.map(popularItem).join('') + '</div>' : UI.emptyState('暂无借阅数据', '有借阅记录后会显示热门榜单')) +
                '</div></div></div>' +

                '<div class="dashboard-grid lower">' +
                '<div class="panel"><div class="panel-head"><div><h3>快捷入口</h3><p>常用操作一目了然</p></div></div><div class="panel-body">' +
                '<div class="quick-grid">' +
                quickAction('books', '浏览馆藏', '检索图书并办理借阅', '#4f46e5') +
                quickAction('loans', '借阅记录', '查看借还流水', '#0284c7') +
                quickAction('reservations', '预约队列', '到书通知与排队', '#b45309') +
                (staff ? quickAction('users', '读者管理', '查询与维护账号', '#15803d') : quickAction('dashboard', '我的首页', '回到数据概览', '#7c3aed')) +
                '</div></div></div>' +
                '<div class="panel"><div class="panel-head"><div><h3>最近借阅</h3><p>最新发生的借还记录</p></div><button class="btn-link" type="button" data-route="loans">查看全部 ' + UI.icon('arrow-right', 12) + '</button></div>' +
                '<div class="table-wrap"><table class="data-table compact"><thead><tr><th>图书</th><th>读者</th><th>借出日期</th><th>状态</th></tr></thead><tbody>' +
                (recent.length ? recent.map(recentRow).join('') : '<tr><td colspan="4">' + UI.emptyState('暂无借阅记录', '') + '</td></tr>') +
                '</tbody></table></div></div></div>'
            );
        } catch (error) {
            if (token === renderToken) {
                setView('<div class="panel"><div class="panel-body">' + UI.emptyState('数据加载失败', error.message || '请稍后刷新') + '</div></div>');
                showError(error);
            }
        }
    }

    function skeletonStat() {
        return '<div class="stat-card"><div class="skeleton" style="width:40px;height:40px;border-radius:12px"></div><div class="skeleton" style="width:60%;height:12px;margin-top:16px"></div><div class="skeleton" style="width:40%;height:25px;margin-top:10px"></div></div>';
    }

    function statCard(iconName, label, value, sub, tone, tint) {
        return '<div class="stat-card" style="--tone:' + tone + ';--tint:' + tint + '">' +
            '<div class="stat-top"><div class="stat-icon">' + UI.icon(iconName, 18) + '</div><span class="stat-label">' + esc(label) + '</span></div>' +
            '<div class="stat-value">' + UI.formatNumber(value) + '</div><div class="stat-sub">' + esc(sub) + '</div></div>';
    }

    function chartMarkup(monthly) {
        if (!monthly || !monthly.length) return '<div class="muted" style="margin:auto">暂无数据</div>';
        const max = Math.max.apply(null, monthly.map(function (m) { return m.count; }).concat([1]));
        return monthly.map(function (m) {
            const height = Math.max(6, Math.round(m.count / max * 154));
            return '<div class="chart-col" title="' + esc(m.month + '：' + m.count + ' 册') + '"><span class="chart-value">' + m.count + '</span>' +
                '<div class="chart-bar-track"><div class="chart-bar" style="height:' + height + 'px"></div></div>' +
                '<span class="chart-month">' + esc(m.month.slice(5)) + '月</span></div>';
        }).join('');
    }

    function popularItem(item, index) {
        return '<div class="popular-item"><span class="popular-rank">' + (index + 1) + '</span>' + UI.coverMarkup(item, 'xs') +
            '<div class="popular-info"><b>' + esc(item.title) + '</b><span>' + esc(item.author) + '</span></div>' +
            '<span class="popular-count"><b>' + item.borrowCount + '</b> 次</span></div>';
    }

    function quickAction(route, title, sub, color) {
        return '<button type="button" class="quick-action" data-route="' + route + '"><span class="quick-icon" style="background:' + color + '18;color:' + color + '">' + UI.icon(route === 'dashboard' ? 'dashboard' : route, 18) + '</span>' +
            '<span><b>' + esc(title) + '</b><small>' + esc(sub) + '</small></span>' + UI.icon('arrow-right', 14) + '</button>';
    }

    function recentRow(loan) {
        return '<tr><td>' + UI.bookCell({ title: loan.bookTitle, author: loan.author, coverUrl: loan.coverUrl }, { meta: false }) + '</td>' +
            '<td><div class="cell-primary">' + esc(loan.userName) + '</div><div class="cell-sub">' + esc(loan.userPhone) + '</div></td>' +
            '<td class="nowrap">' + UI.formatDate(loan.borrowDate) + '</td><td>' + UI.loanStatusBadge(loan.status) + '</td></tr>';
    }

    /* ======================================================================
       Books
       ====================================================================== */
    async function renderBooks(token) {
        if (!state.books.types.length) {
            try {
                state.books.types = await API.get('/api/books/types');
            } catch (error) {
                state.books.types = [];
            }
            if (token !== renderToken) return;
        }
        const f = state.books;
        setView(
            pageHead('馆藏图书', '支持书名、作者、出版社检索，以及类型、状态与可借状态组合筛选。',
                canManageBooks() ? '<button class="btn primary" type="button" data-action="new-book">' + UI.icon('plus', 15) + ' 新增图书</button>' : '') +
            '<form id="book-filter" class="toolbar">' +
            '<div class="search-box">' + UI.icon('search', 16) + '<input class="input" name="keyword" placeholder="搜索书名 / 作者 / 出版社" value="' + attr(f.keyword) + '"></div>' +
            '<select class="select" name="type"><option value="">全部类型</option>' + f.types.map(function (type) { return option(type, type, f.type); }).join('') + '</select>' +
            '<select class="select" name="status"><option value="">全部状态</option>' + option('NORMAL', '正常', f.status) + option('DISCARDED', '已废弃', f.status) + '</select>' +
            '<select class="select" name="available"><option value="">全部库存</option>' + option('true', '有可借副本', f.available) + option('false', '暂无库存', f.available) + '</select>' +
            '<button class="btn primary" type="submit">' + UI.icon('filter', 14) + ' 筛选</button>' +
            '<button class="btn ghost" type="button" data-action="reset-book-filter">重置</button>' +
            '</form>' +
            '<div id="books-table">' + UI.skeletonTable(7, 5) + '</div>'
        );
        await loadBooks(f.page, token);
    }

    async function loadBooks(page, token) {
        const f = state.books;
        f.page = Math.max(0, page || 0);
        const params = new URLSearchParams();
        params.set('page', f.page);
        params.set('size', f.size);
        if (f.keyword) params.set('keyword', f.keyword);
        if (f.type) params.set('type', f.type);
        if (f.status) params.set('status', f.status);
        if (f.available) params.set('available', f.available);
        try {
            const data = await API.get('/api/books?' + params.toString());
            if (token !== undefined && token !== renderToken) return;
            f.data = data;
            renderBookTable();
        } catch (error) {
            if (token !== undefined && token !== renderToken) return;
            const el = document.getElementById('books-table');
            if (el) el.innerHTML = '<div class="table-panel"><div class="panel-body">' + UI.emptyState('图书加载失败', error.message) + '</div></div>';
            showError(error);
        }
    }

    function renderBookTable() {
        const data = state.books.data;
        const target = document.getElementById('books-table');
        if (!target) return;
        if (!data || !data.content.length) {
            target.innerHTML = '<div class="table-panel">' + UI.emptyState('没有找到符合条件的图书', '试试更换关键词或清空筛选条件',
                canManageBooks() ? '<button class="btn primary btn sm" type="button" data-action="new-book">' + UI.icon('plus', 13) + ' 新增图书</button>' : '') + '</div>';
            return;
        }
        target.innerHTML =
            '<div class="table-panel"><div class="table-wrap"><table class="data-table"><thead><tr>' +
            '<th>图书</th><th>分类</th><th>出版社</th><th>价格</th><th>库存</th><th>状态</th><th class="text-right">操作</th>' +
            '</tr></thead><tbody>' + data.content.map(bookRow).join('') + '</tbody></table></div>' +
            UI.pager(data, 'books') + '</div>';
    }

    function bookRow(book) {
        const staff = canManageBooks();
        const normal = book.status === 'NORMAL';
        return '<tr><td>' + UI.bookCell(book, { size: 'sm' }) + '</td>' +
            '<td><span class="badge info">' + esc(book.type) + '</span></td>' +
            '<td class="muted">' + esc(book.publisher || '—') + '</td>' +
            '<td class="nowrap">' + UI.money(book.price) + '</td>' +
            '<td><span class="cell-primary">' + book.stock + '</span><span class="cell-sub" style="display:inline;margin-left:2px"> / ' + book.totalCopies + '</span></td>' +
            '<td>' + UI.bookStatusBadge(book.status) + '</td>' +
            '<td class="cell-actions">' +
            '<button class="btn ghost sm icon-only" type="button" data-action="view-book" data-id="' + attr(book.id) + '" title="查看详情">' + UI.icon('eye', 14) + '</button>' +
            (normal && book.stock > 0 ? '<button class="btn soft sm" type="button" data-action="borrow-book" data-id="' + attr(book.id) + '">借阅</button>' : '') +
            (normal && book.stock === 0 ? '<button class="btn ghost sm" type="button" data-action="reserve-book" data-id="' + attr(book.id) + '">' + UI.icon('bookmark', 13) + ' 预约</button>' : '') +
            (staff ? '<button class="btn ghost sm icon-only" type="button" data-action="edit-book" data-id="' + attr(book.id) + '" title="编辑">' + UI.icon('edit', 14) + '</button>' +
                '<button class="btn danger sm icon-only" type="button" data-action="delete-book" data-id="' + attr(book.id) + '" data-title="' + attr(book.title) + '" title="删除">' + UI.icon('trash', 14) + '</button>' : '') +
            '</td></tr>';
    }

    async function openBookDetail(id) {
        try {
            const book = await API.get('/api/books/' + encodeURIComponent(id));
            const staff = canManageBooks();
            const normal = book.status === 'NORMAL';
            const attachments = book.attachments || [];
            const copies = book.copies || [];
            const body =
                '<div class="detail-hero">' + UI.coverMarkup(book, 'lg') +
                '<div class="detail-hero-info"><div class="eyebrow" style="color:#94a3b8;font-size:9px;letter-spacing:2px;text-transform:uppercase">' + esc(book.type) + '</div>' +
                '<h2>' + esc(book.title) + '</h2><div class="detail-author">' + esc(book.author) + ' 著</div>' +
                '<div class="detail-tags">' + UI.bookStatusBadge(book.status) + '<span class="badge info">' + esc(book.publisher || '出版社未知') + '</span><span class="badge neutral">借期 ' + book.days + ' 天</span></div>' +
                '<p class="detail-desc">' + esc(book.introduction || '这本书还没有简介。') + '</p>' +
                '<div class="detail-meta-grid">' +
                '<div><div class="label">定价</div><div class="value">' + UI.money(book.price) + '</div></div>' +
                '<div><div class="label">馆藏副本</div><div class="value">' + book.totalCopies + ' 册</div></div>' +
                '<div><div class="label">可借库存</div><div class="value" style="color:' + (book.stock > 0 ? '#15803d' : '#b45309') + '">' + book.stock + ' 册</div></div>' +
                '</div></div></div>' +
                '<div class="form-section"><div class="form-section-title">副本状态 · ' + copies.length + ' 册</div><div class="copy-grid">' +
                (copies.length ? copies.map(function (copy) {
                    return '<div class="copy-chip ' + (copy.borrowed ? 'borrowed' : (copy.reserved ? 'reserved' : '')) + '"><b>' + esc(copy.copyCode) + '</b>' +
                        (copy.borrowed ? '已借出' : (copy.reserved ? '预约保留' + (copy.reservedForName ? ' · ' + esc(copy.reservedForName) : '') : '可借')) + '</div>';
                }).join('') : '<span class="muted small">暂无副本</span>') +
                '</div></div>' +
                '<div class="form-section"><div class="form-section-title">相关图片 · ' + attachments.length + ' 张</div>' +
                (attachments.length ? '<div class="gallery-grid">' + attachments.map(function (a) {
                    return '<div class="attachment-item" data-action="preview-image" data-url="' + attr(UI.assetUrl(a.url)) + '" data-title="' + attr(a.originalName) + '">' +
                        '<img src="' + attr(UI.assetUrl(a.url)) + '" alt="' + attr(a.originalName) + '" loading="lazy">' +
                        (a.cover ? '<span class="attachment-badge">封面</span>' : '') + '</div>';
                }).join('') + '</div>' : '<div class="muted small" style="padding:8px 0">还没有上传相关图片，管理员可在编辑图书时补充。</div>') +
                '</div>';
            let actions = '<button class="btn ghost" type="button" data-modal-close>关闭</button>';
            if (normal && book.stock > 0) actions += '<button class="btn primary" type="button" data-action="borrow-book" data-id="' + attr(book.id) + '">立即借阅</button>';
            if (normal && book.stock === 0) actions += '<button class="btn primary" type="button" data-action="reserve-book" data-id="' + attr(book.id) + '">预约这本书</button>';
            if (staff) actions += '<button class="btn ghost" type="button" data-action="edit-book" data-id="' + attr(book.id) + '">' + UI.icon('edit', 14) + ' 编辑</button>';
            UI.openModal({ title: '图书详情', subtitle: '馆藏信息与副本状态', size: 'wide', body: body, footer: actions });
        } catch (error) {
            showError(error);
        }
    }

    async function openBookForm(id) {
        try {
            const book = id ? await API.get('/api/books/' + encodeURIComponent(id)) : null;
            const b = book || { title: '', author: '', type: '', publisher: '', days: 30, price: '', totalCopies: 3, status: 'NORMAL', introduction: '', coverUrl: '', attachments: [] };
            const attachments = b.attachments || [];
            const coverHtml = b.coverUrl
                ? '<img src="' + attr(UI.assetUrl(b.coverUrl)) + '" alt="封面">'
                : '<div style="text-align:center;padding:10px">' + UI.icon('image', 28) + '<div class="small">暂无封面</div></div>';
            const body =
                '<form id="book-form" data-id="' + attr(id || '') + '">' +
                '<div class="form-grid">' +
                '<div class="field full"><label>书名 <span class="req">*</span></label><input class="input" name="title" value="' + attr(b.title) + '" maxlength="200" placeholder="请输入书名"></div>' +
                '<div class="field"><label>作者 <span class="req">*</span></label><input class="input" name="author" value="' + attr(b.author) + '" maxlength="100" placeholder="请输入作者"></div>' +
                '<div class="field"><label>类型 <span class="req">*</span></label><input class="input" name="type" value="' + attr(b.type) + '" list="book-types" maxlength="50" placeholder="例如：计算机"><datalist id="book-types">' +
                state.books.types.map(function (t) { return '<option value="' + attr(t) + '">'; }).join('') + '</datalist></div>' +
                '<div class="field"><label>出版社</label><input class="input" name="publisher" value="' + attr(b.publisher || '') + '" maxlength="100"></div>' +
                '<div class="field"><label>还书期限（天） <span class="req">*</span></label><input class="input" name="days" type="number" min="1" max="365" value="' + attr(b.days || 30) + '"></div>' +
                '<div class="field"><label>价格（元）</label><input class="input" name="price" type="number" min="0" step="0.01" value="' + attr(b.price === null || b.price === undefined ? '' : b.price) + '"></div>' +
                '<div class="field"><label>副本数量 <span class="req">*</span></label><input class="input" name="copyCount" type="number" min="0" max="1000" value="' + attr(b.totalCopies || 0) + '"><div class="hint">编辑时减少副本会受到已借出/借阅历史限制</div></div>' +
                '<div class="field"><label>状态 <span class="req">*</span></label><select class="select" name="status">' + option('NORMAL', '正常', b.status) + option('DISCARDED', '已废弃', b.status) + '</select></div>' +
                '<div class="field full"><label>图书简介</label><textarea class="textarea" name="introduction" maxlength="5000" placeholder="介绍这本书的内容、适合的读者…">' + esc(b.introduction || '') + '</textarea></div>' +
                '</div>' +
                '<div class="form-section"><div class="form-section-title">封面与相关图片</div><div class="upload-grid">' +
                '<div><div class="cover-preview" id="cover-preview">' + coverHtml + '</div>' +
                '<label class="btn ghost sm" style="width:100%;margin-top:8px;cursor:pointer">' + UI.icon('upload', 13) + ' 选择封面<input type="file" id="book-cover-input" data-cover-input accept="image/jpeg,image/png,image/webp,image/gif" style="display:none"></label></div>' +
                '<div><div class="upload-drop"><label><div class="upload-icon">' + UI.icon('image', 18) + '</div><b>添加相关图片</b><span>支持 jpg / png / webp / gif，单张不超过 15MB</span>' +
                '<input type="file" id="book-gallery-input" data-gallery-input accept="image/jpeg,image/png,image/webp,image/gif" multiple style="display:none"></label></div>' +
                '<div id="gallery-preview" class="attachment-grid"></div>' +
                (attachments.length ? '<div class="form-section-title" style="margin-top:14px">已有图片</div><div class="attachment-grid">' + attachments.map(function (a) {
                    return '<div class="attachment-item"><img src="' + attr(UI.assetUrl(a.url)) + '" alt="' + attr(a.originalName) + '" data-action="preview-image" data-url="' + attr(UI.assetUrl(a.url)) + '" data-title="' + attr(a.originalName) + '">' +
                        '<button type="button" class="attachment-remove" data-action="delete-attachment" data-book-id="' + attr(b.id) + '" data-id="' + attr(a.id) + '" title="删除图片">' + UI.icon('trash', 11) + '</button>' +
                        (a.cover ? '<span class="attachment-badge">封面</span>' : '') + '</div>';
                }).join('') + '</div>' : '') +
                '</div></div></div>' +
                '</form>';
            UI.openModal({
                title: id ? '编辑图书' : '新增图书',
                subtitle: id ? '修改馆藏信息，或补充封面与图片' : '录入一本新书，可同时上传封面和相关图片',
                size: 'wide', body: body,
                footer: '<button class="btn ghost" type="button" data-modal-close>取消</button><button class="btn primary" type="submit" form="book-form">' + UI.icon('check', 14) + ' 保存图书</button>'
            });
        } catch (error) {
            showError(error);
        }
    }

    async function handleBookForm(form) {
        const button = document.querySelector('button[form="book-form"]');
        const id = form.dataset.id;
        const payload = {
            title: form.title.value.trim(),
            author: form.author.value.trim(),
            type: form.type.value.trim(),
            publisher: form.publisher.value.trim(),
            days: Number(form.days.value),
            price: form.price.value ? Number(form.price.value) : null,
            copyCount: Number(form.copyCount.value),
            status: form.status.value,
            introduction: form.introduction.value.trim()
        };
        if (!payload.title || !payload.author || !payload.type) {
            UI.toast('请填写书名、作者和类型', 'warning');
            return;
        }
        setLoading(button, true, '保存中…');
        try {
            const saved = id ? await API.put('/api/books/' + encodeURIComponent(id), payload) : await API.post('/api/books', payload);
            const coverFile = document.getElementById('book-cover-input').files[0];
            if (coverFile) {
                const fd = new FormData();
                fd.append('file', coverFile);
                await API.upload('/api/books/' + encodeURIComponent(saved.id) + '/cover', fd);
            }
            const gallery = document.getElementById('book-gallery-input').files;
            if (gallery && gallery.length) {
                const fd = new FormData();
                Array.prototype.forEach.call(gallery, function (file) { fd.append('files', file); });
                await API.upload('/api/books/' + encodeURIComponent(saved.id) + '/attachments', fd);
            }
            UI.closeModal();
            UI.toast(id ? '图书信息已更新' : '图书已新增', 'success');
            if (state.route !== 'books') navigate('books'); else await loadBooks(state.books.page);
        } catch (error) {
            showError(error);
        } finally {
            setLoading(button, false);
        }
    }

    /* ======================================================================
       Loans
       ====================================================================== */
    async function renderLoans(token) {
        const f = state.loans;
        setView(
            pageHead('借阅记录', '借书和还书都会实时更新库存；逾期记录由定时任务自动标记。', '') +
            (isStaff() ? '<div class="tabs-line"><button class="' + (f.tab === 'all' ? 'active' : '') + '" type="button" data-tab="loans" data-value="all">全部借阅</button><button class="' + (f.tab === 'my' ? 'active' : '') + '" type="button" data-tab="loans" data-value="my">我的借阅</button></div>' : '') +
            '<form id="loan-filter" class="toolbar">' +
            (f.tab === 'all' ? '<div class="search-box">' + UI.icon('search', 16) + '<input class="input" name="keyword" placeholder="搜索书名 / 读者 / 副本编号" value="' + attr(f.keyword) + '"></div>' : '') +
            '<select class="select" name="status"><option value="">全部状态</option>' + option('BORROWED', '借阅中', f.status) + option('OVERDUE', '已逾期', f.status) + option('RETURNED', '已归还', f.status) + '</select>' +
            '<button class="btn primary" type="submit">' + UI.icon('filter', 14) + ' 筛选</button>' +
            '<button class="btn ghost" type="button" data-action="reset-loan-filter">重置</button>' +
            '</form><div id="loans-table">' + UI.skeletonTable(7, 5) + '</div>'
        );
        await loadLoans(f.page, token);
    }

    async function loadLoans(page, token) {
        const f = state.loans;
        f.page = Math.max(0, page || 0);
        const params = new URLSearchParams();
        params.set('page', f.page);
        params.set('size', f.size);
        if (f.status) params.set('status', f.status);
        if (f.tab === 'all') {
            if (f.keyword) params.set('keyword', f.keyword);
            try {
                const data = await API.get('/api/loans?' + params.toString());
                if (token !== undefined && token !== renderToken) return;
                f.data = data;
                renderLoanTable();
            } catch (error) {
                if (token !== undefined && token !== renderToken) return;
                showError(error);
            }
        } else {
            try {
                const data = await API.get('/api/loans/my?' + params.toString());
                if (token !== undefined && token !== renderToken) return;
                f.data = data;
                renderLoanTable();
            } catch (error) {
                if (token !== undefined && token !== renderToken) return;
                showError(error);
            }
        }
    }

    function renderLoanTable() {
        const data = state.loans.data;
        const target = document.getElementById('loans-table');
        if (!target) return;
        if (!data || !data.content.length) {
            target.innerHTML = '<div class="table-panel">' + UI.emptyState('暂无借阅记录', '这里会显示借书与还书流水') + '</div>';
            return;
        }
        target.innerHTML = '<div class="table-panel"><div class="table-wrap"><table class="data-table"><thead><tr>' +
            '<th>图书</th>' + (state.loans.tab === 'all' ? '<th>读者</th>' : '') + '<th>副本编号</th><th>借出日期</th><th>应还日期</th><th>状态</th><th class="text-right">操作</th>' +
            '</tr></thead><tbody>' + data.content.map(function (loan) {
                const active = loan.status === 'BORROWED' || loan.status === 'OVERDUE';
                return '<tr class="' + (loan.overdue ? 'is-overdue' : '') + '"><td>' + UI.bookCell({ title: loan.bookTitle, author: loan.author, coverUrl: loan.coverUrl }, { size: 'sm' }) + '</td>' +
                    (state.loans.tab === 'all' ? '<td><div class="cell-primary">' + esc(loan.userName) + '</div><div class="cell-sub">' + esc(loan.userPhone) + '</div></td>' : '') +
                    '<td class="muted nowrap">' + esc(loan.copyCode) + '</td>' +
                    '<td class="nowrap">' + UI.formatDate(loan.borrowDate) + '</td>' +
                    '<td class="nowrap ' + (loan.overdue ? 'text-danger' : '') + '">' + UI.formatDate(loan.dueDate) + '</td>' +
                    '<td>' + UI.loanStatusBadge(loan.status) + '</td>' +
                    '<td class="cell-actions">' + (active ? '<button class="btn success sm" type="button" data-action="return-loan" data-id="' + attr(loan.id) + '">' + UI.icon('return', 13) + ' 归还</button>' : '<span class="muted small">—</span>') + '</td></tr>';
            }).join('') + '</tbody></table></div>' + UI.pager(data, 'loans') + '</div>';
    }

    async function borrowBook(bookId) {
        try {
            const loan = await API.post('/api/loans/borrow', { bookId: bookId });
            UI.closeModal();
            UI.toast('借阅成功，应还日期 ' + UI.formatDate(loan.dueDate), 'success');
            await loadUnreadCount();
            renderCurrent();
        } catch (error) {
            showError(error);
        }
    }

    async function reserveBook(bookId) {
        try {
            const res = await API.post('/api/reservations', { bookId: bookId });
            UI.closeModal();
            UI.toast('预约成功，当前排在第 ' + res.queuePosition + ' 位', 'success');
            await loadUnreadCount();
            renderCurrent();
        } catch (error) {
            showError(error);
        }
    }

    async function returnLoan(id) {
        const confirmed = await UI.confirmDialog({
            title: '确认归还',
            message: '归还后库存会立即增加；如果该书有人在预约，副本将自动保留给队列中的下一位读者。',
            confirmText: '确认归还',
            type: 'warning'
        });
        if (!confirmed) return;
        try {
            await API.post('/api/loans/' + encodeURIComponent(id) + '/return');
            UI.toast('归还成功', 'success');
            await loadUnreadCount();
            await loadLoans(state.loans.page);
        } catch (error) {
            showError(error);
        }
    }

    /* ======================================================================
       Reservations
       ====================================================================== */
    async function renderReservations(token) {
        const f = state.reservations;
        setView(
            pageHead('预约管理', '无可借副本时可预约；副本归还后系统会按队列顺序锁定并推送 SSE 到书通知。', '') +
            (isStaff() ? '<div class="tabs-line"><button class="' + (f.tab === 'all' ? 'active' : '') + '" type="button" data-tab="reservations" data-value="all">全部预约</button><button class="' + (f.tab === 'my' ? 'active' : '') + '" type="button" data-tab="reservations" data-value="my">我的预约</button></div>' : '') +
            '<form id="reservation-filter" class="toolbar">' +
            (f.tab === 'all' ? '<div class="search-box">' + UI.icon('search', 16) + '<input class="input" name="keyword" placeholder="搜索书名 / 读者" value="' + attr(f.keyword) + '"></div>' : '') +
            '<select class="select" name="status"><option value="">全部状态</option>' + option('WAITING', '排队中', f.status) + option('READY', '待取书', f.status) + option('FULFILLED', '已借阅', f.status) + option('CANCELLED', '已取消', f.status) + option('EXPIRED', '已过期', f.status) + '</select>' +
            '<button class="btn primary" type="submit">' + UI.icon('filter', 14) + ' 筛选</button>' +
            '<button class="btn ghost" type="button" data-action="reset-reservation-filter">重置</button>' +
            '</form><div id="reservations-table">' + UI.skeletonTable(6, 5) + '</div>'
        );
        await loadReservations(f.page, token);
    }

    async function loadReservations(page, token) {
        const f = state.reservations;
        f.page = Math.max(0, page || 0);
        const params = new URLSearchParams();
        params.set('page', f.page);
        params.set('size', f.size);
        if (f.status) params.set('status', f.status);
        if (f.tab === 'all') {
            if (f.keyword) params.set('keyword', f.keyword);
            try {
                const data = await API.get('/api/reservations?' + params.toString());
                if (token !== undefined && token !== renderToken) return;
                f.data = data;
                renderReservationTable();
            } catch (error) {
                if (token !== undefined && token !== renderToken) return;
                showError(error);
            }
        } else {
            try {
                const data = await API.get('/api/reservations/my?' + params.toString());
                if (token !== undefined && token !== renderToken) return;
                f.data = data;
                renderReservationTable();
            } catch (error) {
                if (token !== undefined && token !== renderToken) return;
                showError(error);
            }
        }
    }

    function renderReservationTable() {
        const data = state.reservations.data;
        const target = document.getElementById('reservations-table');
        if (!target) return;
        if (!data || !data.content.length) {
            target.innerHTML = '<div class="table-panel">' + UI.emptyState('暂无预约记录', '当所有副本都被借出时，可以在图书详情中预约') + '</div>';
            return;
        }
        target.innerHTML = '<div class="table-panel"><div class="table-wrap"><table class="data-table"><thead><tr>' +
            '<th>图书</th>' + (state.reservations.tab === 'all' ? '<th>读者</th>' : '') + '<th>预约时间</th><th>队列</th><th>保留截止</th><th>状态</th><th class="text-right">操作</th>' +
            '</tr></thead><tbody>' + data.content.map(function (res) {
                const canCancel = res.status === 'WAITING' || res.status === 'READY';
                return '<tr><td>' + UI.bookCell({ title: res.bookTitle, author: res.author, coverUrl: res.coverUrl }, { size: 'sm' }) + '</td>' +
                    (state.reservations.tab === 'all' ? '<td><div class="cell-primary">' + esc(res.userName) + '</div><div class="cell-sub">' + esc(res.userPhone) + '</div></td>' : '') +
                    '<td class="nowrap">' + UI.formatDateTime(res.reserveTime) + '</td>' +
                    '<td>' + (res.status === 'WAITING' ? '<span class="badge warning">第 ' + res.queuePosition + ' 位</span>' : (res.status === 'READY' ? '<span class="badge success">已到书</span>' : '<span class="muted small">—</span>')) + '</td>' +
                    '<td class="nowrap muted">' + (res.expireTime ? UI.formatDateTime(res.expireTime) : '—') + '</td>' +
                    '<td>' + UI.reservationStatusBadge(res.status) + '</td>' +
                    '<td class="cell-actions">' + (res.status === 'READY' ? '<button class="btn primary sm" type="button" data-action="borrow-book" data-id="' + attr(res.bookId) + '">去借阅</button>' : '') +
                    (canCancel ? '<button class="btn ghost sm" type="button" data-action="cancel-reservation" data-id="' + attr(res.id) + '">取消</button>' : '') +
                    (!canCancel ? '<span class="muted small">—</span>' : '') + '</td></tr>';
            }).join('') + '</tbody></table></div>' + UI.pager(data, 'reservations') + '</div>';
    }

    /* ======================================================================
       Users
       ====================================================================== */
    async function renderUsers(token) {
        if (!isStaff()) {
            navigate('dashboard');
            return;
        }
        const f = state.users;
        setView(
            pageHead('读者管理', '支持姓名、手机号、专业组合查询；管理员可维护账号和启用状态。',
                isAdmin() ? '<button class="btn primary" type="button" data-action="new-user">' + UI.icon('plus', 15) + ' 新增用户</button>' : '') +
            '<form id="user-filter" class="toolbar">' +
            '<div class="search-box">' + UI.icon('search', 16) + '<input class="input" name="keyword" placeholder="搜索姓名 / 手机号 / 专业" value="' + attr(f.keyword) + '"></div>' +
            '<select class="select" name="role"><option value="">全部角色</option>' + option('ADMIN', '系统管理员', f.role) + option('OPERATOR', '图书管理员', f.role) + option('STUDENT', '学生', f.role) + option('TEACHER', '教师', f.role) + '</select>' +
            '<select class="select" name="enabled"><option value="">全部状态</option>' + option('true', '启用', f.enabled) + option('false', '停用', f.enabled) + '</select>' +
            '<button class="btn primary" type="submit">' + UI.icon('filter', 14) + ' 查询</button>' +
            '<button class="btn ghost" type="button" data-action="reset-user-filter">重置</button>' +
            '</form><div id="users-table">' + UI.skeletonTable(7, 5) + '</div>'
        );
        await loadUsers(f.page, token);
    }

    async function loadUsers(page, token) {
        const f = state.users;
        f.page = Math.max(0, page || 0);
        const params = new URLSearchParams();
        params.set('page', f.page);
        params.set('size', f.size);
        if (f.keyword) params.set('keyword', f.keyword);
        if (f.role) params.set('role', f.role);
        if (f.enabled) params.set('enabled', f.enabled);
        try {
            const data = await API.get('/api/users?' + params.toString());
            if (token !== undefined && token !== renderToken) return;
            f.data = data;
            renderUserTable();
        } catch (error) {
            if (token !== undefined && token !== renderToken) return;
            showError(error);
        }
    }

    function renderUserTable() {
        const data = state.users.data;
        const target = document.getElementById('users-table');
        if (!target) return;
        if (!data || !data.content.length) {
            target.innerHTML = '<div class="table-panel">' + UI.emptyState('没有找到读者', '换一个姓名、手机号或角色试试') + '</div>';
            return;
        }
        target.innerHTML = '<div class="table-panel"><div class="table-wrap"><table class="data-table"><thead><tr>' +
            '<th>读者</th><th>角色</th><th>专业 / 学院</th><th>手机号</th><th>最近登录</th><th>状态</th><th class="text-right">操作</th>' +
            '</tr></thead><tbody>' + data.content.map(function (user) {
                const admin = isAdmin();
                const self = user.id === API.user.id;
                return '<tr><td><div class="user-cell">' + UI.avatarMarkup(user.name, 'sm') + '<div><div class="cell-primary">' + esc(user.name) + (self ? ' <span class="badge neutral" style="font-size:8px">我</span>' : '') + '</div><div class="cell-sub">' + esc(user.phone) + '</div></div></div></td>' +
                    '<td><span class="badge ' + UI.roleTone(user.role) + '">' + esc(UI.roleLabel(user.role)) + '</span></td>' +
                    '<td><div>' + esc(user.major || '—') + '</div><div class="cell-sub">' + esc([user.college, user.grade].filter(Boolean).join(' · ') || '—') + '</div></td>' +
                    '<td class="nowrap muted">' + esc(user.phone) + '</td>' +
                    '<td class="nowrap muted">' + (user.loginTime ? UI.formatDateTime(user.loginTime) : '从未登录') + '</td>' +
                    '<td><span class="badge ' + (user.enabled ? 'success' : 'neutral') + '">' + (user.enabled ? '启用' : '停用') + '</span></td>' +
                    '<td class="cell-actions">' +
                    (admin ? '<button class="btn ghost sm icon-only" type="button" data-action="edit-user" data-id="' + attr(user.id) + '" title="编辑">' + UI.icon('edit', 14) + '</button>' : '') +
                    (admin ? '<button class="btn ' + (user.enabled ? 'ghost' : 'success') + ' sm" type="button" data-action="toggle-user" data-id="' + attr(user.id) + '" data-enabled="' + (user.enabled ? 'true' : 'false') + '">' + (user.enabled ? '停用' : '启用') + '</button>' : '') +
                    (admin && !self ? '<button class="btn danger sm icon-only" type="button" data-action="delete-user" data-id="' + attr(user.id) + '" data-name="' + attr(user.name) + '" title="删除">' + UI.icon('trash', 14) + '</button>' : '') +
                    (!admin ? '<span class="muted small">只读</span>' : '') +
                    '</td></tr>';
            }).join('') + '</tbody></table></div>' + UI.pager(data, 'users') + '</div>';
    }

    async function openUserForm(id) {
        if (!isAdmin()) {
            UI.toast('只有系统管理员可以维护用户', 'warning');
            return;
        }
        try {
            const user = id ? await API.get('/api/users/' + encodeURIComponent(id)) : null;
            const u = user || { name: '', phone: '', role: 'STUDENT', major: '', grade: '', college: '', title: '', area: '', duty: '', permissionLevel: 1, entryTime: '', enabled: true };
            const body =
                '<form id="user-form" data-id="' + attr(id || '') + '"><div class="form-grid">' +
                '<div class="field"><label>姓名 <span class="req">*</span></label><input class="input" name="name" value="' + attr(u.name) + '" maxlength="50"></div>' +
                '<div class="field"><label>手机号 <span class="req">*</span></label><input class="input" name="phone" value="' + attr(u.phone) + '" maxlength="11" inputmode="numeric"></div>' +
                '<div class="field"><label>' + (id ? '重置密码' : '初始密码') + (id ? '' : ' <span class="req">*</span>') + '</label><input class="input" name="password" type="password" placeholder="' + (id ? '留空则不修改' : '至少 6 位') + '" autocomplete="new-password"></div>' +
                '<div class="field"><label>角色</label><select class="select" name="role" data-user-role ' + (id ? 'disabled' : '') + '>' + roleOptions(u.role) + '</select>' + (id ? '<div class="hint">角色创建后不可修改</div>' : '') + '</div>' +
                '<div class="field full"><label>专业</label><input class="input" name="major" value="' + attr(u.major || '') + '" maxlength="100"></div>' +
                '<div class="field" data-user-group="STUDENT"><label>年级</label><input class="input" name="grade" value="' + attr(u.grade || '') + '" maxlength="20"></div>' +
                '<div class="field" data-user-group="STUDENT"><label>学院</label><input class="input" name="studentCollege" value="' + attr(u.college || '') + '" maxlength="100"></div>' +
                '<div class="field" data-user-group="TEACHER" style="display:none"><label>学院</label><input class="input" name="teacherCollege" value="' + attr(u.college || '') + '" maxlength="100"></div>' +
                '<div class="field" data-user-group="TEACHER" style="display:none"><label>职称</label><input class="input" name="title" value="' + attr(u.title || '') + '" maxlength="50"></div>' +
                '<div class="field" data-user-group="OPERATOR" style="display:none"><label>负责区域</label><input class="input" name="area" value="' + attr(u.area || '') + '" maxlength="100"></div>' +
                '<div class="field" data-user-group="OPERATOR" style="display:none"><label>职务</label><input class="input" name="duty" value="' + attr(u.duty || '') + '" maxlength="100"></div>' +
                '<div class="field" data-user-group="ADMIN" style="display:none"><label>权限等级</label><input class="input" name="permissionLevel" type="number" min="1" max="9" value="' + attr(u.permissionLevel || 1) + '"></div>' +
                '<div class="field" data-user-group="ADMIN" style="display:none"><label>入职时间</label><input class="input" name="entryTime" type="date" value="' + attr(dateInput(u.entryTime)) + '"></div>' +
                '<div class="field full"><label class="check-row"><input type="checkbox" name="enabled" ' + (u.enabled ? 'checked' : '') + '> 启用该账号</label></div>' +
                '</div></form>';
            UI.openModal({
                title: id ? '编辑用户' : '新增用户',
                subtitle: '管理员可以创建不同角色的账号，并设置初始密码。',
                size: 'wide', body: body,
                footer: '<button class="btn ghost" type="button" data-modal-close>取消</button><button class="btn primary" type="submit" form="user-form">' + UI.icon('check', 14) + ' 保存用户</button>'
            });
            syncUserRoleFields(u.role);
        } catch (error) {
            showError(error);
        }
    }

    function syncUserRoleFields(role) {
        document.querySelectorAll('[data-user-group]').forEach(function (el) {
            el.style.display = el.getAttribute('data-user-group') === role ? '' : 'none';
        });
    }

    async function handleUserForm(form) {
        const button = document.querySelector('button[form="user-form"]');
        const id = form.dataset.id;
        const role = form.role.value;
        const payload = {
            name: form.name.value.trim(),
            phone: form.phone.value.trim(),
            role: role,
            major: form.major.value.trim(),
            enabled: form.enabled.checked
        };
        if (form.password.value) payload.password = form.password.value;
        if (role === 'STUDENT') {
            payload.grade = form.grade ? form.grade.value.trim() : '';
            payload.college = form.studentCollege ? form.studentCollege.value.trim() : '';
        } else if (role === 'TEACHER') {
            payload.college = form.teacherCollege ? form.teacherCollege.value.trim() : '';
            payload.title = form.title ? form.title.value.trim() : '';
        } else if (role === 'OPERATOR') {
            payload.area = form.area ? form.area.value.trim() : '';
            payload.duty = form.duty ? form.duty.value.trim() : '';
        } else if (role === 'ADMIN') {
            payload.permissionLevel = Number(form.permissionLevel.value || 1);
            payload.entryTime = form.entryTime.value || null;
        }
        if (!payload.name || !payload.phone) {
            UI.toast('请填写姓名和手机号', 'warning');
            return;
        }
        setLoading(button, true, '保存中…');
        try {
            if (id) await API.put('/api/users/' + encodeURIComponent(id), payload);
            else await API.post('/api/users', payload);
            UI.closeModal();
            UI.toast(id ? '用户信息已更新' : '用户已创建', 'success');
            await loadUsers(state.users.page);
        } catch (error) {
            showError(error);
        } finally {
            setLoading(button, false);
        }
    }

    /* ======================================================================
       Logs
       ====================================================================== */
    async function renderLogs(token) {
        if (!isAdmin()) {
            navigate('dashboard');
            return;
        }
        const f = state.logs;
        setView(
            pageHead('操作日志', '登录、借还、图书维护、预约等关键操作均由 AOP 切面自动记录。', '') +
            '<form id="log-filter" class="toolbar">' +
            '<div class="search-box">' + UI.icon('search', 16) + '<input class="input" name="keyword" placeholder="搜索操作人 / 动作 / URI" value="' + attr(f.keyword) + '"></div>' +
            '<select class="select" name="success"><option value="">全部结果</option>' + option('true', '成功', f.success) + option('false', '失败', f.success) + '</select>' +
            '<button class="btn primary" type="submit">' + UI.icon('filter', 14) + ' 筛选</button>' +
            '<button class="btn ghost" type="button" data-action="reset-log-filter">重置</button>' +
            '</form><div id="logs-table">' + UI.skeletonTable(8, 5) + '</div>'
        );
        await loadLogs(f.page, token);
    }

    async function loadLogs(page, token) {
        const f = state.logs;
        f.page = Math.max(0, page || 0);
        const params = new URLSearchParams();
        params.set('page', f.page);
        params.set('size', f.size);
        if (f.keyword) params.set('keyword', f.keyword);
        if (f.success) params.set('success', f.success);
        try {
            const data = await API.get('/api/logs?' + params.toString());
            if (token !== undefined && token !== renderToken) return;
            f.data = data;
            const target = document.getElementById('logs-table');
            if (!target) return;
            if (!data.content.length) {
                target.innerHTML = '<div class="table-panel">' + UI.emptyState('暂无日志', '执行一次业务操作后就能看到 AOP 记录') + '</div>';
                return;
            }
            target.innerHTML = '<div class="table-panel"><div class="table-wrap"><table class="data-table"><thead><tr>' +
                '<th>时间</th><th>操作人</th><th>动作</th><th>请求</th><th>IP</th><th>耗时</th><th>结果</th>' +
                '</tr></thead><tbody>' + data.content.map(function (log) {
                    return '<tr><td class="nowrap muted">' + UI.formatDateTime(log.createTime) + '</td>' +
                        '<td class="cell-primary">' + esc(log.userName || '匿名') + '</td>' +
                        '<td>' + esc(log.action) + '</td>' +
                        '<td><span class="badge neutral">' + esc(log.method) + '</span> <span class="muted small">' + esc(log.uri) + '</span></td>' +
                        '<td class="muted small nowrap">' + esc(log.ip || '—') + '</td>' +
                        '<td class="muted small nowrap">' + (log.durationMs === null || log.durationMs === undefined ? '—' : log.durationMs + ' ms') + '</td>' +
                        '<td>' + (log.success ? '<span class="badge success">成功</span>' : '<span class="badge danger" title="' + attr(log.errorMessage || '') + '">失败</span>') + '</td></tr>';
                }).join('') + '</tbody></table></div>' + UI.pager(data, 'logs') + '</div>';
        } catch (error) {
            if (token !== undefined && token !== renderToken) return;
            showError(error);
        }
    }

    /* ======================================================================
       Notifications / SSE
       ====================================================================== */
    async function loadUnreadCount() {
        if (!API.token) return;
        try {
            const data = await API.get('/api/notifications/unread-count');
            state.notifications.unread = data.count || 0;
            updateUnreadIndicators();
        } catch (error) {
            // 登录页或网络异常时忽略
        }
    }

    function updateUnreadIndicators() {
        const dot = document.querySelector('[data-unread-dot]');
        if (dot) dot.classList.toggle('hidden', state.notifications.unread <= 0);
        const navBadge = document.querySelector('.nav-item[data-route="reservations"] .nav-badge');
        if (navBadge) navBadge.textContent = state.notifications.unread;
    }

    async function toggleNotifications() {
        if (state.notifications.open) {
            state.notifications.open = false;
            const slot = document.getElementById('notify-slot');
            if (slot) slot.innerHTML = '';
            return;
        }
        state.notifications.open = true;
        const slot = document.getElementById('notify-slot');
        if (slot) slot.innerHTML = '<div class="notify-dropdown"><div class="notify-empty">正在加载消息…</div></div>';
        try {
            const items = await API.get('/api/notifications');
            state.notifications.items = items || [];
            renderNotificationDropdown();
            await loadUnreadCount();
        } catch (error) {
            showError(error);
        }
    }

    function renderNotificationDropdown() {
        if (!state.notifications.open) return;
        const slot = document.getElementById('notify-slot');
        if (!slot) return;
        const items = state.notifications.items || [];
        slot.innerHTML = '<div class="notify-dropdown">' +
            '<div class="notify-head"><b>消息通知</b><button class="btn-link" type="button" data-action="mark-all-read">全部已读</button></div>' +
            '<div class="notify-list">' + (items.length ? items.map(function (item) {
                return '<div class="notify-item ' + (item.read ? '' : 'unread') + '" data-action="notification-item" data-id="' + attr(item.id) + '" data-link="' + attr(item.link || '') + '">' +
                    '<span class="notify-dot"></span><div class="notify-content"><b>' + esc(item.title) + '</b><p>' + esc(item.content) + '</p><time>' + UI.relativeTime(item.createTime) + '</time></div></div>';
            }).join('') : '<div class="notify-empty">暂时没有新消息</div>') + '</div>' +
            '<div class="notify-foot"><button class="btn-link" type="button" data-action="close-notify">收起</button></div></div>';
    }

    async function openNotification(id, link) {
        const item = state.notifications.items.find(function (n) { return n.id === id; });
        if (item && !item.read) {
            try {
                await API.put('/api/notifications/' + encodeURIComponent(id) + '/read');
                item.read = true;
                state.notifications.unread = Math.max(0, state.notifications.unread - 1);
                updateUnreadIndicators();
            } catch (error) {
                // 已读失败不阻断跳转
            }
        }
        state.notifications.open = false;
        const slot = document.getElementById('notify-slot');
        if (slot) slot.innerHTML = '';
        if (link && link.indexOf('#/') === 0) navigate(link.slice(2));
    }

    function connectSSE() {
        disconnectSSE();
        if (!API.token) return;
        try {
            const url = (API.base || '') + '/api/notifications/stream?token=' + encodeURIComponent(API.token);
            sse = new EventSource(url);
            sse.addEventListener('connected', function (event) {
                try {
                    const data = JSON.parse(event.data);
                    state.notifications.unread = data.unread || 0;
                    updateUnreadIndicators();
                } catch (e) { /* ignore */ }
            });
            sse.addEventListener('notification', function (event) {
                try {
                    const notification = JSON.parse(event.data);
                    state.notifications.items.unshift(notification);
                    state.notifications.items = state.notifications.items.slice(0, 30);
                    state.notifications.unread += 1;
                    updateUnreadIndicators();
                    if (state.notifications.open) renderNotificationDropdown();
                    UI.toast(notification.title + '：' + notification.content, 'info', 6000);
                    if (state.route === 'reservations') loadReservations(state.reservations.page);
                } catch (e) { /* ignore */ }
            });
            sse.onerror = function () {
                disconnectSSE();
                if (API.token && !sseRetry) {
                    sseRetry = setTimeout(function () {
                        sseRetry = null;
                        connectSSE();
                    }, 12000);
                }
            };
        } catch (e) {
            // 浏览器不支持 EventSource 时退化为轮询未读数
            setTimeout(loadUnreadCount, 15000);
        }
    }

    function disconnectSSE() {
        if (sse) {
            sse.close();
            sse = null;
        }
        if (sseRetry) {
            clearTimeout(sseRetry);
            sseRetry = null;
        }
    }

    /* ======================================================================
       Profile
       ====================================================================== */
    function openProfile() {
        const user = API.user;
        if (!user) return;
        const roleFields =
            (user.role === 'STUDENT' ? '<div class="field"><label>年级</label><input class="input" name="grade" value="' + attr(user.grade || '') + '"></div><div class="field"><label>学院</label><input class="input" name="college" value="' + attr(user.college || '') + '"></div>' : '') +
            (user.role === 'TEACHER' ? '<div class="field"><label>学院</label><input class="input" name="college" value="' + attr(user.college || '') + '"></div><div class="field"><label>职称</label><input class="input" name="title" value="' + attr(user.title || '') + '"></div>' : '') +
            (user.role === 'OPERATOR' ? '<div class="field"><label>负责区域</label><input class="input" name="area" value="' + attr(user.area || '') + '"></div><div class="field"><label>职务</label><input class="input" name="duty" value="' + attr(user.duty || '') + '"></div>' : '');

        const body =
            '<div class="profile-banner">' + UI.avatarMarkup(user.name, 'lg') +
            '<div><h2>' + esc(user.name) + '</h2><p>' + esc(UI.roleLabel(user.role)) + ' · ' + esc(user.phone) + '</p></div><span class="badge">' + esc(user.role) + '</span></div>' +
            '<div class="profile-columns">' +
            '<div class="panel"><div class="panel-head"><div><h3>个人资料</h3><p>更新姓名、手机号和角色信息</p></div></div><div class="panel-body">' +
            '<form id="profile-form"><div class="form-grid"><div class="field"><label>姓名</label><input class="input" name="name" value="' + attr(user.name) + '"></div>' +
            '<div class="field"><label>手机号</label><input class="input" name="phone" value="' + attr(user.phone) + '" maxlength="11"></div>' +
            '<div class="field full"><label>专业</label><input class="input" name="major" value="' + attr(user.major || '') + '"></div>' + roleFields + '</div>' +
            '<div class="form-actions"><button class="btn primary" type="submit">保存资料</button></div></form></div></div>' +
            '<div class="panel"><div class="panel-head"><div><h3>修改密码</h3><p>建议定期更换登录密码</p></div></div><div class="panel-body">' +
            '<form id="password-form"><div class="field"><label>原密码</label><input class="input" name="oldPassword" type="password" autocomplete="current-password"></div>' +
            '<div class="field" style="margin-top:12px"><label>新密码</label><input class="input" name="newPassword" type="password" autocomplete="new-password" placeholder="至少 6 位"></div>' +
            '<div class="field" style="margin-top:12px"><label>确认新密码</label><input class="input" name="confirmPassword" type="password" autocomplete="new-password"></div>' +
            '<div class="form-actions"><button class="btn ghost" type="submit">更新密码</button></div></form></div></div>' +
            '</div>';
        UI.openModal({ title: '个人中心', subtitle: '账号资料与安全设置', size: 'wide', body: body });
    }

    async function handleProfile(form) {
        const button = form.querySelector('button[type="submit"]');
        const payload = {
            name: form.name.value.trim(),
            phone: form.phone.value.trim(),
            major: form.major.value.trim(),
            grade: form.grade ? form.grade.value.trim() : '',
            college: form.college ? form.college.value.trim() : '',
            title: form.title ? form.title.value.trim() : '',
            area: form.area ? form.area.value.trim() : '',
            duty: form.duty ? form.duty.value.trim() : ''
        };
        setLoading(button, true, '保存中…');
        try {
            const updated = await API.put('/api/users/me', payload);
            API.updateUser(updated);
            UI.closeModal();
            UI.toast('个人资料已更新', 'success');
            renderCurrent();
        } catch (error) {
            showError(error);
        } finally {
            setLoading(button, false);
        }
    }

    async function handlePassword(form) {
        if (form.newPassword.value.length < 6) {
            UI.toast('新密码至少 6 位', 'warning');
            return;
        }
        if (form.newPassword.value !== form.confirmPassword.value) {
            UI.toast('两次输入的新密码不一致', 'warning');
            return;
        }
        const button = form.querySelector('button[type="submit"]');
        setLoading(button, true, '更新中…');
        try {
            await API.put('/api/users/me/password', {
                oldPassword: form.oldPassword.value,
                newPassword: form.newPassword.value
            });
            form.reset();
            UI.toast('密码已更新', 'success');
        } catch (error) {
            showError(error);
        } finally {
            setLoading(button, false);
        }
    }

    /* ======================================================================
       Event handlers
       ====================================================================== */
    async function handleAction(action, element) {
        const id = element.getAttribute('data-id');
        switch (action) {
            case 'auth-tab':
                renderLogin(element.getAttribute('data-mode'));
                break;
            case 'toggle-password': {
                const input = document.getElementById(element.getAttribute('data-target'));
                if (input) {
                    input.type = input.type === 'password' ? 'text' : 'password';
                    element.innerHTML = UI.icon(input.type === 'password' ? 'eye' : 'close', 17);
                }
                break;
            }
            case 'demo-fill': {
                const phone = document.getElementById('login-phone');
                const password = document.getElementById('login-password');
                if (phone) phone.value = element.getAttribute('data-phone');
                if (password) password.value = element.getAttribute('data-password');
                UI.toast('演示账号已填入，点击“进入系统”即可登录', 'info');
                break;
            }
            case 'logout': {
                try { await API.post('/api/auth/logout'); } catch (e) { /* ignore */ }
                API.clearSession();
                disconnectSSE();
                state.notifications = { items: [], unread: 0, open: false };
                renderLogin();
                UI.toast('已安全退出', 'success');
                break;
            }
            case 'open-profile': openProfile(); break;
            case 'open-sidebar': openSidebar(); break;
            case 'close-sidebar': closeSidebar(); break;
            case 'toggle-notifications': await toggleNotifications(); break;
            case 'close-notify': {
                state.notifications.open = false;
                const slot = document.getElementById('notify-slot');
                if (slot) slot.innerHTML = '';
                break;
            }
            case 'mark-all-read': {
                try {
                    await API.put('/api/notifications/read-all');
                    state.notifications.items.forEach(function (n) { n.read = true; });
                    state.notifications.unread = 0;
                    updateUnreadIndicators();
                    renderNotificationDropdown();
                    UI.toast('全部消息已标记为已读', 'success');
                } catch (error) { showError(error); }
                break;
            }
            case 'notification-item':
                await openNotification(id, element.getAttribute('data-link'));
                break;
            case 'new-book': openBookForm(); break;
            case 'edit-book':
                if (!canManageBooks()) { UI.toast('没有图书管理权限', 'warning'); break; }
                openBookForm(id);
                break;
            case 'view-book': openBookDetail(id); break;
            case 'delete-book': {
                if (!canManageBooks()) break;
                const title = element.getAttribute('data-title') || '这本书';
                const ok = await UI.confirmDialog({
                    title: '删除图书',
                    message: '确定删除 <b>' + esc(title) + '</b> 吗？有借阅历史或预约记录的图书不能删除，可将状态改为“已废弃”。',
                    confirmText: '删除'
                });
                if (!ok) break;
                try {
                    await API.del('/api/books/' + encodeURIComponent(id));
                    UI.toast('图书已删除', 'success');
                    await loadBooks(state.books.page);
                } catch (error) { showError(error); }
                break;
            }
            case 'borrow-book': await borrowBook(id); break;
            case 'reserve-book': await reserveBook(id); break;
            case 'return-loan': await returnLoan(id); break;
            case 'cancel-reservation': {
                const ok = await UI.confirmDialog({ title: '取消预约', message: '取消后该预约将从队列中移除，确定继续吗？', confirmText: '取消预约', type: 'warning' });
                if (!ok) break;
                try {
                    await API.del('/api/reservations/' + encodeURIComponent(id));
                    UI.toast('预约已取消', 'success');
                    await loadReservations(state.reservations.page);
                    await loadUnreadCount();
                } catch (error) { showError(error); }
                break;
            }
            case 'new-user': openUserForm(); break;
            case 'edit-user': openUserForm(id); break;
            case 'delete-user': {
                const name = element.getAttribute('data-name') || '该用户';
                const ok = await UI.confirmDialog({ title: '删除用户', message: '确定删除用户 <b>' + esc(name) + '</b> 吗？存在借阅或预约记录的用户不能删除，可改为停用。', confirmText: '删除' });
                if (!ok) break;
                try {
                    await API.del('/api/users/' + encodeURIComponent(id));
                    UI.toast('用户已删除', 'success');
                    await loadUsers(state.users.page);
                } catch (error) { showError(error); }
                break;
            }
            case 'toggle-user': {
                const enabled = element.getAttribute('data-enabled') !== 'true';
                try {
                    await API.patch('/api/users/' + encodeURIComponent(id) + '/status?enabled=' + enabled);
                    UI.toast(enabled ? '账号已启用' : '账号已停用', 'success');
                    await loadUsers(state.users.page);
                } catch (error) { showError(error); }
                break;
            }
            case 'preview-image': {
                const url = element.getAttribute('data-url');
                const title = element.getAttribute('data-title') || '图片预览';
                UI.openModal({ title: title, size: 'wide', body: '<img src="' + attr(url) + '" alt="' + attr(title) + '" style="width:100%;border-radius:12px">' });
                break;
            }
            case 'delete-attachment': {
                const bookId = element.getAttribute('data-book-id');
                const ok = await UI.confirmDialog({ title: '删除图片', message: '确定删除这张图片吗？删除后不可恢复。', confirmText: '删除' });
                if (!ok) break;
                try {
                    await API.del('/api/books/' + encodeURIComponent(bookId) + '/attachments/' + encodeURIComponent(id));
                    UI.closeModal();
                    UI.toast('图片已删除', 'success');
                    await loadBooks(state.books.page);
                    openBookForm(bookId);
                } catch (error) { showError(error); }
                break;
            }
            case 'reset-book-filter':
                state.books.keyword = ''; state.books.type = ''; state.books.status = ''; state.books.available = ''; state.books.page = 0;
                renderBooks(++renderToken);
                break;
            case 'reset-user-filter':
                state.users.keyword = ''; state.users.role = ''; state.users.enabled = ''; state.users.page = 0;
                renderUsers(++renderToken);
                break;
            case 'reset-loan-filter':
                state.loans.keyword = ''; state.loans.status = ''; state.loans.page = 0;
                renderLoans(++renderToken);
                break;
            case 'reset-reservation-filter':
                state.reservations.keyword = ''; state.reservations.status = ''; state.reservations.page = 0;
                renderReservations(++renderToken);
                break;
            case 'reset-log-filter':
                state.logs.keyword = ''; state.logs.success = ''; state.logs.page = 0;
                renderLogs(++renderToken);
                break;
            default:
                break;
        }
    }

    async function handlePager(key, page) {
        if (page < 0) return;
        if (key === 'books') await loadBooks(page);
        else if (key === 'users') await loadUsers(page);
        else if (key === 'loans') await loadLoans(page);
        else if (key === 'reservations') await loadReservations(page);
        else if (key === 'logs') await loadLogs(page);
    }

    document.addEventListener('click', function (event) {
        const routeEl = event.target.closest('[data-route]');
        if (routeEl && !event.target.closest('[data-action]')) {
            event.preventDefault();
            navigate(routeEl.getAttribute('data-route'));
            return;
        }
        const pagerEl = event.target.closest('[data-pager]');
        if (pagerEl) {
            event.preventDefault();
            handlePager(pagerEl.getAttribute('data-pager'), Number(pagerEl.getAttribute('data-page')));
            return;
        }
        const tabEl = event.target.closest('[data-tab]');
        if (tabEl) {
            event.preventDefault();
            const tab = tabEl.getAttribute('data-tab');
            const value = tabEl.getAttribute('data-value');
            if (tab === 'loans') { state.loans.tab = value; state.loans.page = 0; renderLoans(++renderToken); }
            if (tab === 'reservations') { state.reservations.tab = value; state.reservations.page = 0; renderReservations(++renderToken); }
            return;
        }
        const actionEl = event.target.closest('[data-action]');
        if (actionEl) {
            event.preventDefault();
            handleAction(actionEl.getAttribute('data-action'), actionEl);
            return;
        }
        if (state.notifications.open && !event.target.closest('.notify-wrap')) {
            state.notifications.open = false;
            const slot = document.getElementById('notify-slot');
            if (slot) slot.innerHTML = '';
        }
    });

    document.addEventListener('submit', function (event) {
        const form = event.target;
        if (!form.id) return;
        event.preventDefault();
        if (form.id === 'login-form') handleLogin(form);
        else if (form.id === 'register-form') handleRegister(form);
        else if (form.id === 'book-filter') {
            state.books.keyword = form.keyword.value.trim();
            state.books.type = form.type.value;
            state.books.status = form.status.value;
            state.books.available = form.available.value;
            state.books.page = 0;
            loadBooks(0);
        } else if (form.id === 'user-filter') {
            state.users.keyword = form.keyword.value.trim();
            state.users.role = form.role.value;
            state.users.enabled = form.enabled.value;
            state.users.page = 0;
            loadUsers(0);
        } else if (form.id === 'loan-filter') {
            state.loans.keyword = form.keyword ? form.keyword.value.trim() : '';
            state.loans.status = form.status.value;
            state.loans.page = 0;
            loadLoans(0);
        } else if (form.id === 'reservation-filter') {
            state.reservations.keyword = form.keyword ? form.keyword.value.trim() : '';
            state.reservations.status = form.status.value;
            state.reservations.page = 0;
            loadReservations(0);
        } else if (form.id === 'log-filter') {
            state.logs.keyword = form.keyword.value.trim();
            state.logs.success = form.success.value;
            state.logs.page = 0;
            loadLogs(0);
        } else if (form.id === 'book-form') {
            handleBookForm(form);
        } else if (form.id === 'user-form') {
            handleUserForm(form);
        } else if (form.id === 'profile-form') {
            handleProfile(form);
        } else if (form.id === 'password-form') {
            handlePassword(form);
        }
    });

    document.addEventListener('change', function (event) {
        const target = event.target;
        if (target.matches('[data-register-role]')) syncRegisterRole();
        if (target.matches('[data-user-role]')) syncUserRoleFields(target.value);
        if (target.matches('[data-cover-input]')) {
            const preview = document.getElementById('cover-preview');
            const file = target.files && target.files[0];
            if (preview && file) {
                const url = URL.createObjectURL(file);
                preview.innerHTML = '<img src="' + attr(url) + '" alt="封面预览">';
            }
        }
        if (target.matches('[data-gallery-input]')) {
            const preview = document.getElementById('gallery-preview');
            if (preview) {
                preview.innerHTML = Array.prototype.map.call(target.files || [], function (file) {
                    const url = URL.createObjectURL(file);
                    return '<div class="attachment-item"><img src="' + attr(url) + '" alt="' + attr(file.name) + '"></div>';
                }).join('');
            }
        }
    });

    window.addEventListener('hashchange', function () {
        const route = routeFromHash();
        if (!API.token) { renderLogin(); return; }
        if (!canAccess(route)) { navigate('dashboard'); return; }
        state.route = route;
        renderCurrent();
    });

    window.addEventListener('auth:expired', function (event) {
        disconnectSSE();
        API.clearSession();
        state.notifications = { items: [], unread: 0, open: false };
        renderLogin();
        UI.toast((event.detail && event.detail.message) || '登录已过期，请重新登录', 'warning', 5000);
    });

    async function boot() {
        if (!API.token) {
            renderLogin();
            return;
        }
        try {
            const me = await API.get('/api/auth/me');
            API.updateUser(me);
            const route = routeFromHash();
            state.route = canAccess(route) ? route : 'dashboard';
            if (state.route !== route) window.location.hash = '#/' + state.route;
            state.loans.tab = isStaff() ? 'all' : 'my';
            state.reservations.tab = isStaff() ? 'all' : 'my';
            await loadUnreadCount();
            renderCurrent();
            connectSSE();
        } catch (error) {
            if (error.status !== 401) {
                renderLogin();
                UI.toast('会话恢复失败，请重新登录', 'warning');
            }
        }
    }

    boot();
})();

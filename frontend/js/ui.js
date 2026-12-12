/* global window, API */
(function (global) {
    'use strict';

    const ICONS = {
        dashboard: '<rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/>',
        books: '<path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/><path d="M8 7h8M8 11h6"/>',
        loans: '<path d="M3 12a9 9 0 0 1 9-9 9 9 0 0 1 9 9"/><path d="M3 12h4l2-5 4 10 2-5h6"/><path d="m19 19 3-3-3-3"/>',
        reservations: '<path d="M6 3h12a1 1 0 0 1 1 1v17l-7-4-7 4V4a1 1 0 0 1 1-1z"/>',
        users: '<path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/>',
        logs: '<path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6M8 13h8M8 17h5"/>',
        bell: '<path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.73 21a2 2 0 0 1-3.46 0"/>',
        search: '<circle cx="11" cy="11" r="8"/><path d="m21 21-4.35-4.35"/>',
        plus: '<path d="M12 5v14M5 12h14"/>',
        edit: '<path d="M12 20h9"/><path d="M16.5 3.5a2.12 2.12 0 0 1 3 3L7 19l-4 1 1-4z"/>',
        trash: '<path d="M3 6h18M8 6V4a1 1 0 0 1 1-1h6a1 1 0 0 1 1 1v2M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"/><path d="M10 11v6M14 11v6"/>',
        eye: '<path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7-10-7-10-7z"/><circle cx="12" cy="12" r="3"/>',
        'arrow-left': '<path d="M19 12H5M12 19l-7-7 7-7"/>',
        'arrow-right': '<path d="M5 12h14M12 5l7 7-7 7"/>',
        logout: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="m16 17 5-5-5-5M21 12H9"/>',
        settings: '<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06A1.65 1.65 0 0 0 9 4.6a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06A1.65 1.65 0 0 0 19.4 9c.14.35.43.63.78.77H21a2 2 0 0 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/>',
        upload: '<path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><path d="m17 8-5-5-5 5M12 3v12"/>',
        close: '<path d="M18 6 6 18M6 6l12 12"/>',
        check: '<path d="M20 6 9 17l-5-5"/>',
        alert: '<path d="M10.29 3.86 1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><path d="M12 9v4M12 17h.01"/>',
        refresh: '<path d="M23 4v6h-6M1 20v-6h6"/><path d="M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15"/>',
        'chevron-down': '<path d="m6 9 6 6 6-6"/>',
        menu: '<path d="M4 6h16M4 12h16M4 18h16"/>',
        calendar: '<rect x="3" y="4" width="18" height="18" rx="2"/><path d="M16 2v4M8 2v4M3 10h18"/>',
        chart: '<path d="M3 3v18h18"/><path d="M18 17V9M13 17V5M8 17v-3"/>',
        shield: '<path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/><path d="m9 12 2 2 4-4"/>',
        return: '<path d="M9 14 4 9l5-5"/><path d="M4 9h10.5a5.5 5.5 0 0 1 0 11H11"/>',
        clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
        filter: '<path d="M22 3H2l8 9.46V19l4 2v-8.54z"/>',
        image: '<rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/><path d="m21 15-5-5L5 21"/>',
        sparkles: '<path d="m12 3-1.9 5.1L5 10l5.1 1.9L12 17l1.9-5.1L19 10l-5.1-1.9z"/><path d="M5 3v4M3 5h4M19 17v4M17 19h4"/>',
        lock: '<rect x="3" y="11" width="18" height="10" rx="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/>',
        phone: '<path d="M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72c.13.96.36 1.9.7 2.81a2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45c.91.34 1.85.57 2.81.7A2 2 0 0 1 22 16.92z"/>',
        user: '<path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/>',
        info: '<circle cx="12" cy="12" r="9"/><path d="M12 16v-4M12 8h.01"/>',
        bookmark: '<path d="M6 3h12a1 1 0 0 1 1 1v17l-7-4-7 4V4a1 1 0 0 1 1-1z"/>',
        star: '<path d="m12 2 3.09 6.26L22 9.27l-5 4.87 1.18 6.88L12 17.77l-6.18 3.25L7 14.14 2 9.27l6.91-1.01z"/>'
    };

    function icon(name, size, cls) {
        const path = ICONS[name] || ICONS.info;
        return '<svg class="icon ' + (cls || '') + '" width="' + (size || 18) + '" height="' + (size || 18) +
            '" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
            path + '</svg>';
    }

    function escapeHtml(value) {
        if (value === null || value === undefined) return '';
        return String(value)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function escapeAttr(value) {
        return escapeHtml(value);
    }

    function parseDate(value) {
        if (!value) return null;
        const date = new Date(value);
        return isNaN(date.getTime()) ? null : date;
    }

    function pad(n) {
        return n < 10 ? '0' + n : String(n);
    }

    function formatDate(value) {
        const date = parseDate(value);
        if (!date) return '—';
        return date.getFullYear() + '-' + pad(date.getMonth() + 1) + '-' + pad(date.getDate());
    }

    function formatDateTime(value) {
        const date = parseDate(value);
        if (!date) return '—';
        return formatDate(date) + ' ' + pad(date.getHours()) + ':' + pad(date.getMinutes());
    }

    function relativeTime(value) {
        const date = parseDate(value);
        if (!date) return '刚刚';
        const diff = Date.now() - date.getTime();
        if (diff < 60 * 1000) return '刚刚';
        if (diff < 60 * 60 * 1000) return Math.floor(diff / 60000) + ' 分钟前';
        if (diff < 24 * 60 * 60 * 1000) return Math.floor(diff / 3600000) + ' 小时前';
        if (diff < 30 * 24 * 60 * 60 * 1000) return Math.floor(diff / 86400000) + ' 天前';
        return formatDate(date);
    }

    const ROLE_LABELS = { ADMIN: '系统管理员', OPERATOR: '图书管理员', STUDENT: '学生', TEACHER: '教师' };
    const BOOK_STATUS = { NORMAL: '正常', DISCARDED: '已废弃' };
    const LOAN_STATUS = { BORROWED: '借阅中', RETURNED: '已归还', OVERDUE: '已逾期' };
    const RESERVATION_STATUS = { WAITING: '排队中', READY: '待取书', FULFILLED: '已借阅', CANCELLED: '已取消', EXPIRED: '已过期' };

    function roleLabel(role) { return ROLE_LABELS[role] || role || '—'; }
    function roleTone(role) {
        if (role === 'ADMIN') return 'purple';
        if (role === 'OPERATOR') return 'info';
        if (role === 'TEACHER') return 'warning';
        return 'success';
    }

    function bookStatusBadge(status) {
        return '<span class="badge ' + (status === 'DISCARDED' ? 'neutral' : 'success') + '">' +
            escapeHtml(BOOK_STATUS[status] || status) + '</span>';
    }

    function loanStatusBadge(status) {
        const tone = status === 'OVERDUE' ? 'danger' : (status === 'RETURNED' ? 'neutral' : 'info');
        return '<span class="badge ' + tone + '">' + escapeHtml(LOAN_STATUS[status] || status) + '</span>';
    }

    function reservationStatusBadge(status) {
        const tones = { WAITING: 'warning', READY: 'success', FULFILLED: 'info', CANCELLED: 'neutral', EXPIRED: 'neutral' };
        return '<span class="badge ' + (tones[status] || 'neutral') + '">' +
            escapeHtml(RESERVATION_STATUS[status] || status) + '</span>';
    }

    function initials(name) {
        if (!name) return '?';
        const clean = String(name).trim();
        return clean.length <= 2 ? clean : clean.slice(0, 2);
    }

    function hashString(str) {
        let hash = 0;
        for (let i = 0; i < String(str || '').length; i++) {
            hash = ((hash << 5) - hash) + String(str).charCodeAt(i);
            hash |= 0;
        }
        return Math.abs(hash);
    }

    const COVER_PALETTES = [
        ['#4f46e5', '#7c3aed'], ['#0f766e', '#14b8a6'], ['#b45309', '#f59e0b'],
        ['#be123c', '#fb7185'], ['#1d4ed8', '#38bdf8'], ['#4d7c0f', '#84cc16'],
        ['#7e22ce', '#c084fc'], ['#0f172a', '#475569']
    ];

    function coverPalette(title) {
        return COVER_PALETTES[hashString(title) % COVER_PALETTES.length];
    }

    function assetUrl(url) {
        if (!url) return '';
        if (/^https?:\/\//i.test(url)) return url;
        if (url.indexOf('/uploads/') === 0) return (API.base || '') + url;
        return url;
    }

    function coverMarkup(book, size) {
        const title = (book && book.title) || '未知图书';
        const palette = coverPalette(title);
        const image = book && book.coverUrl
            ? '<img src="' + escapeAttr(assetUrl(book.coverUrl)) + '" alt="' + escapeAttr(title) + '" loading="lazy" onerror="this.remove()">'
            : '';
        return '<div class="book-cover ' + (size || 'sm') + '" style="--c1:' + palette[0] + ';--c2:' + palette[1] + '">' +
            '<span>' + escapeHtml(title.slice(0, 2)) + '</span>' + image + '</div>';
    }

    function bookCell(book, options) {
        const opts = options || {};
        const size = opts.size || 'sm';
        const meta = opts.meta === false ? '' :
            '<span>' + escapeHtml(book.author || '') + (book.type ? ' · ' + escapeHtml(book.type) : '') + '</span>';
        return '<div class="book-cell">' + coverMarkup(book, size) +
            '<div class="book-meta"><b title="' + escapeAttr(book.title) + '">' + escapeHtml(book.title) + '</b>' + meta + '</div></div>';
    }

    function avatarMarkup(name, size) {
        const palette = coverPalette(name || '?');
        return '<div class="avatar ' + (size || '') + '" style="background:linear-gradient(135deg,' + palette[0] + ',' + palette[1] + ')">' +
            escapeHtml(initials(name)) + '</div>';
    }

    function toast(message, type, duration) {
        const root = document.getElementById('toast-root');
        if (!root) return;
        const tone = type || 'success';
        const iconName = tone === 'error' ? 'alert' : (tone === 'warning' ? 'alert' : (tone === 'info' ? 'info' : 'check'));
        const el = document.createElement('div');
        el.className = 'toast ' + tone;
        el.innerHTML = '<div class="toast-icon">' + icon(iconName, 14) + '</div><div>' + escapeHtml(message) +
            '</div><button class="toast-close" aria-label="关闭">' + icon('close', 13) + '</button>';
        root.appendChild(el);
        const close = function () {
            if (!el.parentNode) return;
            el.classList.add('out');
            setTimeout(function () { if (el.parentNode) el.remove(); }, 240);
        };
        el.querySelector('.toast-close').addEventListener('click', close);
        setTimeout(close, duration || 3600);
    }

    function openModal(options) {
        const opts = options || {};
        const root = document.getElementById('modal-root');
        const layer = document.createElement('div');
        layer.className = 'modal-layer';
        layer.setAttribute('data-modal-layer', '');
        layer.innerHTML =
            '<div class="modal ' + (opts.size || '') + '" role="dialog" aria-modal="true">' +
            '<div class="modal-head"><div><h2>' + escapeHtml(opts.title || '') + '</h2>' +
            (opts.subtitle ? '<p>' + escapeHtml(opts.subtitle) + '</p>' : '') + '</div>' +
            '<button class="modal-close" type="button" data-modal-close aria-label="关闭">' + icon('close', 17) + '</button></div>' +
            '<div class="modal-body">' + (opts.body || '') + '</div>' +
            (opts.footer ? '<div class="modal-foot">' + opts.footer + '</div>' : '') +
            '</div>';
        root.innerHTML = '';
        root.appendChild(layer);
        document.body.style.overflow = 'hidden';

        let onKey = null;
        const close = function () {
            if (layer.parentNode) layer.remove();
            document.body.style.overflow = '';
            if (onKey) document.removeEventListener('keydown', onKey);
            if (typeof opts.onClose === 'function') opts.onClose();
        };
        layer.addEventListener('click', function (event) {
            if (event.target === layer || event.target.closest('[data-modal-close]')) close();
        });
        onKey = function (event) {
            if (event.key === 'Escape') {
                close();
            }
        };
        document.addEventListener('keydown', onKey);
        const modal = layer.querySelector('.modal');
        if (typeof opts.onMount === 'function') opts.onMount(modal, close);
        return { layer: layer, modal: modal, close: close };
    }

    function closeModal() {
        const root = document.getElementById('modal-root');
        if (root) root.innerHTML = '';
        document.body.style.overflow = '';
    }

    function confirmDialog(options) {
        const opts = options || {};
        return new Promise(function (resolve) {
            let settled = false;
            const finish = function (value, close) {
                if (settled) return;
                settled = true;
                resolve(value);
                if (close) close();
            };
            const ref = openModal({
                title: opts.title || '确认操作',
                size: 'modal-confirm',
                body: '<div class="confirm-icon ' + (opts.type === 'warning' ? 'warning' : '') + '">' +
                    icon(opts.type === 'warning' ? 'alert' : 'trash', 22) + '</div>' +
                    '<div class="confirm-text">' + (opts.message || '确定执行该操作吗？') + '</div>',
                footer: '<button class="btn ghost" type="button" data-confirm-cancel>取消</button>' +
                    '<button class="btn ' + (opts.type === 'warning' ? 'primary' : 'danger') + '" type="button" data-confirm-ok>' +
                    escapeHtml(opts.confirmText || '确认') + '</button>',
                onClose: function () { finish(false, null); }
            });
            ref.modal.querySelector('[data-confirm-cancel]').addEventListener('click', function () {
                finish(false, ref.close);
            });
            ref.modal.querySelector('[data-confirm-ok]').addEventListener('click', function () {
                finish(true, ref.close);
            });
        });
    }

    function pager(pageData, key) {
        if (!pageData) return '';
        const page = pageData.page || 0;
        const totalPages = pageData.totalPages || 0;
        const total = pageData.totalElements || 0;
        const from = total === 0 ? 0 : page * pageData.size + 1;
        const to = total === 0 ? 0 : Math.min(total, (page + 1) * pageData.size);
        let buttons = '';
        if (totalPages > 0) {
            const pages = [];
            const start = Math.max(0, page - 2);
            const end = Math.min(totalPages - 1, page + 2);
            for (let i = start; i <= end; i++) pages.push(i);
            if (start > 0) {
                buttons += '<button type="button" data-pager="' + key + '" data-page="0">1</button>';
                if (start > 1) buttons += '<span class="pager-ellipsis">…</span>';
            }
            pages.forEach(function (p) {
                buttons += '<button type="button" class="' + (p === page ? 'active' : '') + '" data-pager="' + key + '" data-page="' + p + '">' + (p + 1) + '</button>';
            });
            if (end < totalPages - 1) {
                if (end < totalPages - 2) buttons += '<span class="pager-ellipsis">…</span>';
                buttons += '<button type="button" data-pager="' + key + '" data-page="' + (totalPages - 1) + '">' + totalPages + '</button>';
            }
        }
        return '<div class="table-footer"><span>共 <b>' + total + '</b> 条数据' +
            (total ? '，当前显示 ' + from + '–' + to + ' 条' : '') + '</span>' +
            '<div class="pager">' +
            '<button type="button" data-pager="' + key + '" data-page="' + (page - 1) + '" ' + (page <= 0 ? 'disabled' : '') + '>' + icon('arrow-left', 13) + '</button>' +
            buttons +
            '<button type="button" data-pager="' + key + '" data-page="' + (page + 1) + '" ' + (totalPages === 0 || page >= totalPages - 1 ? 'disabled' : '') + '>' + icon('arrow-right', 13) + '</button>' +
            '</div></div>';
    }

    function emptyState(title, description, actionHtml) {
        return '<div class="empty-state"><div class="empty-icon">' + icon('books', 25) + '</div>' +
            '<h3>' + escapeHtml(title || '暂无数据') + '</h3>' +
            '<p>' + escapeHtml(description || '换个筛选条件试试') + '</p>' +
            (actionHtml || '') + '</div>';
    }

    function skeletonTable(rows, cols) {
        let html = '<div class="table-panel"><div class="table-wrap"><div style="padding:6px 0">';
        for (let r = 0; r < (rows || 6); r++) {
            html += '<div class="skeleton-row">';
            for (let c = 0; c < (cols || 5); c++) {
                html += '<div class="skeleton" style="flex:' + (c === 0 ? 2 : 1) + ';height:13px"></div>';
            }
            html += '</div>';
        }
        html += '</div></div></div>';
        return html;
    }

    function debounce(fn, wait) {
        let timer = null;
        return function () {
            const context = this;
            const args = arguments;
            clearTimeout(timer);
            timer = setTimeout(function () { fn.apply(context, args); }, wait || 320);
        };
    }

    function formatNumber(value) {
        const n = Number(value || 0);
        return n.toLocaleString('zh-CN');
    }

    function money(value) {
        if (value === null || value === undefined) return '—';
        return '¥ ' + Number(value).toFixed(2);
    }

    global.UI = {
        icon,
        escapeHtml,
        escapeAttr,
        formatDate,
        formatDateTime,
        relativeTime,
        roleLabel,
        roleTone,
        bookStatusBadge,
        loanStatusBadge,
        reservationStatusBadge,
        bookStatusText: function (s) { return BOOK_STATUS[s] || s; },
        loanStatusText: function (s) { return LOAN_STATUS[s] || s; },
        reservationStatusText: function (s) { return RESERVATION_STATUS[s] || s; },
        initials,
        coverMarkup,
        bookCell,
        avatarMarkup,
        toast,
        openModal,
        closeModal,
        confirmDialog,
        pager,
        emptyState,
        skeletonTable,
        debounce,
        formatNumber,
        money,
        assetUrl
    };
})(window);

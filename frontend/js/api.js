/* global window */
(function (global) {
    'use strict';

    const config = global.LIBRARY_CONFIG || {};
    const API_BASE = String(config.apiBase || '').replace(/\/+$/, '');
    const STORAGE_KEY = 'library.session.v1';

    class ApiError extends Error {
        constructor(message, status, payload) {
            super(message);
            this.name = 'ApiError';
            this.status = status;
            this.payload = payload;
        }
    }

    function readSession() {
        try {
            const raw = global.localStorage.getItem(STORAGE_KEY);
            if (!raw) return null;
            const value = JSON.parse(raw);
            return value && value.token ? value : null;
        } catch (e) {
            return null;
        }
    }

    let session = readSession();

    function persist() {
        try {
            if (session) {
                global.localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
            } else {
                global.localStorage.removeItem(STORAGE_KEY);
            }
        } catch (e) {
            // localStorage 不可用时仅保留内存态
        }
    }

    function setSession(token, user) {
        session = { token, user };
        persist();
    }

    function updateUser(user) {
        if (!session) return;
        session = { ...session, user };
        persist();
    }

    function clearSession() {
        session = null;
        persist();
    }

    function token() {
        return session ? session.token : null;
    }

    function user() {
        return session ? session.user : null;
    }

    async function request(path, options) {
        const opts = options || {};
        const headers = new Headers(opts.headers || {});
        let body = opts.body;

        if (body && !(body instanceof FormData) && typeof body !== 'string') {
            headers.set('Content-Type', 'application/json;charset=UTF-8');
            body = JSON.stringify(body);
        }
        if (token()) {
            headers.set('Authorization', 'Bearer ' + token());
        }

        let response;
        try {
            response = await fetch(API_BASE + path, {
                method: opts.method || 'GET',
                headers,
                body,
                cache: 'no-store'
            });
        } catch (e) {
            throw new ApiError('无法连接服务器，请确认后端已启动', 0, null);
        }

        let payload = null;
        const text = await response.text();
        if (text) {
            try {
                payload = JSON.parse(text);
            } catch (e) {
                payload = null;
            }
        }

        if (response.status === 401) {
            const isLoginRequest = path.indexOf('/api/auth/login') === 0;
            if (!isLoginRequest) {
                clearSession();
                global.dispatchEvent(new CustomEvent('auth:expired', {
                    detail: { message: (payload && payload.message) || '登录已过期，请重新登录' }
                }));
            }
            throw new ApiError((payload && payload.message) || '请先登录', 401, payload);
        }

        if (!response.ok || (payload && payload.code !== 200)) {
            throw new ApiError((payload && payload.message) || ('请求失败 (' + response.status + ')'), response.status, payload);
        }

        return payload ? payload.data : null;
    }

    function get(path) {
        return request(path, { method: 'GET' });
    }

    function post(path, body) {
        return request(path, { method: 'POST', body });
    }

    function put(path, body) {
        return request(path, { method: 'PUT', body });
    }

    function patch(path, body) {
        return request(path, { method: 'PATCH', body });
    }

    function del(path) {
        return request(path, { method: 'DELETE' });
    }

    function upload(path, formData) {
        return request(path, { method: 'POST', body: formData });
    }

    global.API = {
        base: API_BASE,
        request,
        get,
        post,
        put,
        patch,
        del,
        upload,
        ApiError,
        setSession,
        updateUser,
        clearSession,
        get token() { return token(); },
        get user() { return user(); },
        get isStaff() { return !!user() && ['ADMIN', 'OPERATOR'].indexOf(user().role) >= 0; },
        get isAdmin() { return !!user() && user().role === 'ADMIN'; },
        hasPermission(permission) {
            const current = user();
            return !!(current && current.permissions && current.permissions.indexOf(permission) >= 0);
        }
    };
})(window);

layui.define(['jquery', 'layer'], function(exports) {
	"use strict";

	var jquery = layui.jquery;
	var layer = layui.layer;
	var baseurl = window.FRONT_API_BASE || '/postgraduate/';
	var redirecting = false;
	var lastError = '';
	var sessionKeys = ['Token', 'role', 'userTable', 'sessionTable', 'account', 'userId', 'userName', 'iframeUrl'];

	function clearSession() {
		sessionKeys.forEach(function(key) { localStorage.removeItem(key); });
	}

	function notify(message) {
		if (!message || message === lastError) return;
		lastError = message;
		layer.msg(message, { time: 2000, icon: 5 }, function() {
			lastError = '';
		});
	}

	function loginUrl() {
		return (window.FRONT_BASE || '/postgraduate/front/') + 'pages/login/login.html';
	}

	function redirectToLogin() {
		if (redirecting) return;
		redirecting = true;
		clearSession();
		notify('登录已过期，请重新登录');
		setTimeout(function() {
			var topWindow = window.top;
			if (topWindow !== window && /\/front\/index\.html$/.test(topWindow.location.pathname)) {
				topWindow.location.href = loginUrl();
			} else {
				window.location.href = loginUrl();
			}
		}, 500);
	}

	function errorMessage(xhr) {
		if (xhr.status === 0) return '无法连接服务器，请确认后端已启动';
		if (xhr.status === 401) return '登录已过期，请重新登录';
		if (xhr.status === 403) return '没有权限执行此操作';
		var response = xhr.responseJSON;
		if (!response && xhr.responseText) {
			try { response = JSON.parse(xhr.responseText); } catch (ignore) {}
		}
		return response && (response.msg || response.message) || '请求失败（' + xhr.status + '），请稍后重试';
	}

	function handleError(result, errorCallback) {
		var code = result && Number(result.code);
		if (code === 401 || (result && result.status === 401)) {
			redirectToLogin();
		} else {
			notify(result && (result.msg || result.message) || errorMessage(result) || '请求失败，请稍后重试');
		}
		if (errorCallback) errorCallback(result);
	}

	function send(options) {
		var data = options.data || {};
		if (options.formData && data && typeof data === 'object') data.t = jquery.now();
		var loading = layer.load(1, { shade: [0.1, '#fff'] });
		var request = {
			url: baseurl + options.url,
			type: options.type,
			data: data,
			dataType: 'json',
			contentType: options.contentType,
			xhrFields: { withCredentials: true },
			beforeSend: function(xhr) {
				var token = localStorage.getItem('Token');
				if (token) xhr.setRequestHeader('Token', token);
			},
			success: function(result) {
				if (result && Number(result.code) === 401) {
					redirectToLogin();
					if (options.errorCallback) options.errorCallback(result);
				} else if (result && Number(result.code) === 0) {
					if (options.callback) options.callback(result);
				} else {
					handleError(result, options.errorCallback);
				}
			},
			error: function(xhr) {
				if (xhr.status === 401) redirectToLogin();
				else notify(errorMessage(xhr));
				if (options.errorCallback) options.errorCallback(xhr);
			},
			complete: function() { layer.close(loading); }
		};
		return jquery.ajax(request);
	}

	var http = {
		getParam: function(name) {
			var reg = new RegExp('(^|&)' + name + '=([^&]*)(&|$)');
			var result = window.location.search.substr(1).match(reg);
			return result == null ? null : decodeURIComponent(result[2]);
		},
		request: function(url, type, data, callback, errorCallback) {
			return send({
				url: url, type: type, data: data || {}, callback: callback,
				errorCallback: errorCallback, contentType: 'application/x-www-form-urlencoded', formData: true
			});
		},
		requestJson: function(url, type, data, callback, errorCallback) {
			return send({
				url: url, type: type, data: data ? JSON.stringify(data) : null, callback: callback,
				errorCallback: errorCallback, contentType: 'application/json'
			});
		},
		upload: function(file, fileName, callback, errorCallback) {
			var formData = new FormData();
			formData.append('file', file);
			formData.append('fileName', fileName);
			return send({
				url: 'file/upload', type: 'post', data: formData, callback: callback,
				errorCallback: errorCallback, contentType: false
			});
		},
		logout: function(role) {
			var endpointRole = role === 'teacher' ? 'teacher' : (role === 'admin' ? 'admin' : 'student');
			var completed = false;
			function finish(serverRevoked) {
				if (completed) return;
				completed = true;
				clearSession();
				if (!serverRevoked) {
					layer.msg('服务端退出未完成，已清除本地登录状态', { time: 1500, icon: 5 });
				}
				setTimeout(function() {
					var target = loginUrl();
					try {
						if (window.top && window.top.location.origin === window.location.origin) {
							window.top.location.replace(target);
							return;
						}
					} catch (ignore) {}
					window.location.replace(target);
				}, serverRevoked ? 0 : 600);
			}
			jquery.ajax({
				url: baseurl + endpointRole + '/logout',
				type: 'POST',
				dataType: 'json',
				timeout: 5000,
				beforeSend: function(xhr) {
					var token = localStorage.getItem('Token');
					if (token) xhr.setRequestHeader('Token', token);
				},
				success: function(result) { finish(result && Number(result.code) === 0); },
				error: function() { finish(false); }
			});
		}
	};

	exports('http', http);
});

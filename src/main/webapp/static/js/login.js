/**
 * 登录页脚本（公共模块）
 *
 * 关键点：接口地址不能写死 "/api/..."。
 * 上下文路径由 JSP 注入到 window.__CTX__（login.jsp 里用
 * ${pageContext.request.contextPath} 输出），这样部署在 /campus-cms
 * 或根路径下都能正确拼出接口地址。
 */
(function () {
    'use strict';

    var CTX = (typeof window.__CTX__ === 'string') ? window.__CTX__ : '';

    function api(path) {
        return CTX + '/api' + path;
    }

    var $form = $('#loginForm');
    var $btn = $('#loginBtn');

    /* ---------- 密码显隐 ---------- */
    $('#togglePwd').on('click', function () {
        var $pwd = $('#password');
        var isPwd = $pwd.attr('type') === 'password';
        $pwd.attr('type', isPwd ? 'text' : 'password');
        $(this).text(isPwd ? '隐藏' : '显示');
    });

    /* ---------- 记住账号 ---------- */
    var saved = localStorage.getItem('cms.username');
    if (saved) {
        $('#username').val(saved);
        $('#remember').prop('checked', true);
    }

    /* ---------- 测试账号一键填入 ---------- */
    $('#fillDemo').on('click', function (e) {
        e.preventDefault();
        $('#username').val('admin');
        $('#password').val('123456');
    });

    $('.demo-btn').on('click', function () {
        $('#username').val($(this).data('user'));
        $('#password').val('123456');
    });

    /* ---------- 提交登录 ---------- */
    $form.on('submit', function (e) {
        e.preventDefault();

        var username = $.trim($('#username').val());
        var password = $('#password').val();

        // 前端校验只为体验，服务端还有同样的校验兜底
        if (!username) {
            Swal.fire({icon: 'warning', title: '请输入账号', confirmButtonText: '好'});
            return;
        }
        if (!password || password.length < 6) {
            Swal.fire({icon: 'warning', title: '密码至少 6 位', confirmButtonText: '好'});
            return;
        }

        $btn.prop('disabled', true).text('登录中…');

        $.ajax({
            url: api('/user/login'),
            type: 'POST',
            contentType: 'application/json; charset=UTF-8',
            data: JSON.stringify({username: username, password: password}),
            dataType: 'json'
        }).done(function (res) {
            if (res && res.code === 200) {
                if ($('#remember').prop('checked')) {
                    localStorage.setItem('cms.username', username);
                } else {
                    localStorage.removeItem('cms.username');
                }
                window.location.href = CTX + '/index';
                return;
            }
            Swal.fire({icon: 'error', title: '登录失败', text: (res && res.message) || '未知错误'});
        }).fail(function (xhr) {
            var msg = '网络异常，请稍后重试';
            if (xhr.responseJSON && xhr.responseJSON.message) {
                msg = xhr.responseJSON.message;
            }
            Swal.fire({icon: 'error', title: '登录失败', text: msg});
        }).always(function () {
            $btn.prop('disabled', false).text('登 录');
        });
    });

    /* ---------- 回车提交 ---------- */
    $('#password').on('keydown', function (e) {
        if (e.key === 'Enter') {
            $form.trigger('submit');
        }
    });

    /* ================= 注册 ================= */

    var $regForm = $('#registerForm');
    var $regBtn = $('#registerBtn');

    // 登录 / 注册两个面板切换
    $('#toRegister').on('click', function (e) {
        e.preventDefault();
        $form.hide();
        $regForm.show();
        $('#regUsername').trigger('focus');
    });
    $('#toLogin').on('click', function (e) {
        e.preventDefault();
        $regForm.hide();
        $form.show();
        $('#username').trigger('focus');
    });

    // 注册密码显隐
    $('#regTogglePwd').on('click', function () {
        var $pwd = $('#regPassword');
        var isPwd = $pwd.attr('type') === 'password';
        $pwd.attr('type', isPwd ? 'text' : 'password');
        $(this).text(isPwd ? '隐藏' : '显示');
    });

    $regForm.on('submit', function (e) {
        e.preventDefault();

        var username = $.trim($('#regUsername').val());
        var realName = $.trim($('#regRealName').val());
        var email = $.trim($('#regEmail').val());
        var password = $('#regPassword').val();
        var password2 = $('#regPassword2').val();

        // 前端校验只为体验，服务端 RegisterDTO 上有同样的注解校验兜底
        if (username.length < 3 || username.length > 50) {
            Swal.fire({icon: 'warning', title: '账号长度需在 3 到 50 之间', confirmButtonText: '好'});
            return;
        }
        if (!password || password.length < 6) {
            Swal.fire({icon: 'warning', title: '密码至少 6 位', confirmButtonText: '好'});
            return;
        }
        if (password !== password2) {
            Swal.fire({icon: 'warning', title: '两次输入的密码不一致', confirmButtonText: '好'});
            return;
        }
        if (email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
            Swal.fire({icon: 'warning', title: '邮箱格式不正确', confirmButtonText: '好'});
            return;
        }

        $regBtn.prop('disabled', true).text('注册中…');

        $.ajax({
            url: api('/user/register'),
            type: 'POST',
            contentType: 'application/json; charset=UTF-8',
            data: JSON.stringify({
                username: username,
                password: password,
                realName: realName || null,
                email: email || null
            }),
            dataType: 'json'
        }).done(function (res) {
            if (res && res.code === 200) {
                Swal.fire({
                    icon: 'success',
                    title: '注册成功',
                    text: '账号已创建，默认普通用户角色，现在可以登录了',
                    confirmButtonText: '去登录'
                }).then(function () {
                    $('#username').val(username);
                    $('#remember').prop('checked', true);
                    $regForm.hide();
                    $form.show();
                    $('#password').val('').trigger('focus');
                });
                return;
            }
            Swal.fire({icon: 'error', title: '注册失败', text: (res && res.message) || '未知错误'});
        }).fail(function (xhr) {
            var msg = '网络异常，请稍后重试';
            if (xhr.responseJSON && xhr.responseJSON.message) {
                msg = xhr.responseJSON.message;
            }
            Swal.fire({icon: 'error', title: '注册失败', text: msg});
        }).always(function () {
            $regBtn.prop('disabled', false).text('注 册');
        });
    });

    $('#regPassword2').on('keydown', function (e) {
        if (e.key === 'Enter') {
            $regForm.trigger('submit');
        }
    });
})();

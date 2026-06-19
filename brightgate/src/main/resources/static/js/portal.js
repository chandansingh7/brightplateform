/**
 * BrightPlateform developer portal — shared UI behavior.
 */
(function () {
    'use strict';

    function initMobileNav() {
        const sidebar = document.querySelector('.sidebar');
        const shell = document.querySelector('.shell');
        if (!sidebar || !shell) {
            return;
        }

        let toggle = document.querySelector('.mobile-nav-toggle');
        if (!toggle) {
            toggle = document.createElement('button');
            toggle.type = 'button';
            toggle.className = 'mobile-nav-toggle button secondary';
            toggle.setAttribute('aria-label', 'Toggle navigation');
            toggle.textContent = 'Menu';
            const main = document.querySelector('.main');
            if (main) {
                main.insertBefore(toggle, main.firstChild);
            }
        }

        toggle.addEventListener('click', function () {
            sidebar.classList.toggle('open');
            document.body.classList.toggle('nav-open');
        });

        document.addEventListener('click', function (event) {
            if (!sidebar.classList.contains('open')) {
                return;
            }
            if (sidebar.contains(event.target) || toggle.contains(event.target)) {
                return;
            }
            sidebar.classList.remove('open');
            document.body.classList.remove('nav-open');
        });
    }

    function initFormLoading() {
        document.querySelectorAll('form[data-portal-form]').forEach(function (form) {
            form.addEventListener('submit', function () {
                const submit = form.querySelector('[type="submit"]');
                if (!submit || submit.dataset.loading === 'true') {
                    return;
                }
                submit.dataset.loading = 'true';
                submit.dataset.originalText = submit.textContent;
                submit.textContent = 'Saving…';
                submit.disabled = true;
                submit.classList.add('is-loading');
            });
        });
    }

    function initFormValidation() {
        document.querySelectorAll('form[data-validate]').forEach(function (form) {
            form.addEventListener('submit', function (event) {
                clearFieldErrors(form);
                let valid = true;

                form.querySelectorAll('[required]').forEach(function (field) {
                    if (!field.value || !field.value.trim()) {
                        valid = false;
                        markInvalid(field, 'This field is required.');
                    }
                });

                form.querySelectorAll('[data-validate-email]').forEach(function (field) {
                    // Allow local dev addresses such as admin@localhost (no TLD required).
                    if (field.value && !/^[^\s@]+@[^\s@]+$/.test(field.value.trim())) {
                        valid = false;
                        markInvalid(field, 'Enter a valid email address.');
                    }
                });

                if (!valid) {
                    event.preventDefault();
                    showToast('Please fix the highlighted fields.', 'error');
                }
            });
        });
    }

    function markInvalid(field, message) {
        field.classList.add('field-invalid');
        field.setAttribute('aria-invalid', 'true');
        const error = document.createElement('div');
        error.className = 'field-error';
        error.textContent = message;
        field.insertAdjacentElement('afterend', error);
    }

    function clearFieldErrors(form) {
        form.querySelectorAll('.field-error').forEach(function (el) {
            el.remove();
        });
        form.querySelectorAll('.field-invalid').forEach(function (el) {
            el.classList.remove('field-invalid');
            el.removeAttribute('aria-invalid');
        });
    }

    function showToast(message, type) {
        let root = document.getElementById('toast-root');
        if (!root) {
            root = document.createElement('div');
            root.id = 'toast-root';
            root.setAttribute('aria-live', 'polite');
            document.body.appendChild(root);
        }

        const toast = document.createElement('div');
        toast.className = 'toast toast-' + (type || 'info');
        toast.textContent = message;
        root.appendChild(toast);

        requestAnimationFrame(function () {
            toast.classList.add('visible');
        });

        window.setTimeout(function () {
            toast.classList.remove('visible');
            window.setTimeout(function () {
                toast.remove();
            }, 300);
        }, 4500);
    }

    function initNoticesAsToasts() {
        document.querySelectorAll('.notice[data-toast]').forEach(function (notice) {
            const type = notice.classList.contains('error') ? 'error'
                : notice.classList.contains('warning') ? 'warning'
                    : 'success';
            showToast(notice.textContent.trim(), type);
            notice.hidden = true;
        });
    }

    document.addEventListener('DOMContentLoaded', function () {
        initMobileNav();
        initFormLoading();
        initFormValidation();
        initNoticesAsToasts();
    });
})();

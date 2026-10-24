(() => {
    function runActions(element, event, attribute) {
        const actions = (element.dataset[attribute] || '')
            .split(',')
            .map(action => action.trim())
            .filter(Boolean);

        actions.forEach(action => {
            if (typeof window[action] === 'function') {
                if (attribute === 'clickAction' && element.dataset.actionArgument === 'id') {
                    window[action](element.dataset.id, element, event);
                } else if (attribute === 'clickAction') {
                    window[action](element, event);
                } else {
                    window[action](event, element);
                }
            }
        });
    }

    document.addEventListener('click', event => {
        const element = event.target.closest('[data-click-action], [data-confirm]');
        if (!element) {
            return;
        }

        if (element.dataset.confirm && !confirm(element.dataset.confirm)) {
            event.preventDefault();
            return;
        }

        if (element.matches('a[href="#"]') && element.dataset.clickAction) {
            event.preventDefault();
        }

        runActions(element, event, 'clickAction');
    });

    document.addEventListener('input', event => {
        if (event.target.matches('[data-input-action]')) {
            runActions(event.target, event, 'inputAction');
        }
    });

    document.addEventListener('change', event => {
        if (event.target.matches('[data-change-action]')) {
            runActions(event.target, event, 'changeAction');
        }
    });

    document.addEventListener('keyup', event => {
        if (event.target.matches('[data-keyup-action]')) {
            runActions(event.target, event, 'keyupAction');
        }
    });

    document.addEventListener('submit', event => {
        const form = event.target;
        if (!form.matches('[data-submit-confirm]')) {
            return;
        }

        if (!confirm(form.dataset.submitConfirm)) {
            event.preventDefault();
        }
    });

    window.printPage = () => window.print();
})();

(() => {
    function initialize() {
        document.querySelectorAll('form[data-max-selected]').forEach(form => {
            const maxScelte = Number(form.dataset.maxSelected);
            const summary = form.querySelector('#riepilogo-scelte');
            const groups = [
                {delega: 'false', statusId: 'limite-proprio', label: 'In proprio'},
                {delega: 'true', statusId: 'limite-delega', label: 'Per delega'}
            ].map(group => ({
                ...group,
                inputs: Array.from(form.querySelectorAll(`input[data-delega='${group.delega}']`)),
                status: form.querySelector(`#${group.statusId}`)
            })).filter(group => group.inputs.length > 0);

            function updateGroup(group) {
                const selected = group.inputs.filter(input => input.checked).length;
                const available = Math.min(maxScelte, group.inputs.length);
                const remaining = available - selected;
                const invalid = selected > maxScelte;
                const limitMessage = `Puoi selezionare al massimo ${maxScelte} ${maxScelte === 1 ? 'opzione' : 'opzioni'}.`;
                group.inputs.forEach(input => {
                    input.disabled = input.type === 'checkbox' && !input.checked && selected >= maxScelte;
                    input.setCustomValidity(invalid ? limitMessage : '');
                });
                if (group.status) {
                    let message = `${group.label}: ${selected} di ${available} ${available === 1 ? 'scelta selezionata' : 'scelte selezionate'}.`;
                    if (invalid) {
                        message += ` ${limitMessage} Deseleziona le opzioni in eccesso.`;
                    } else if (selected === 0) {
                        message += " Se invii il voto senza selezionare opzioni, verrà registrata un'astensione.";
                    } else if (remaining > 0) {
                        message += ` Puoi selezionare ancora ${remaining === 1 ? "un'opzione" : remaining + " opzioni"}.`;
                    } else if (maxScelte > 1 && group.inputs.length > selected) {
                        message += " Limite raggiunto. Deseleziona un'opzione per sceglierne un'altra.";
                    }
                    group.status.textContent = message;
                }
                return remaining;
            }

            function update() {
                const remaining = groups.map(updateGroup);
                const invalid = remaining.some(count => count < 0);
                const incomplete = remaining.some(count => count > 0);
                summary.classList.toggle('alert-error', invalid);
                summary.classList.toggle('alert-warning', !invalid && incomplete);
                summary.classList.toggle('alert-success', !invalid && !incomplete);
                return !invalid;
            }

            groups.forEach(group => {
                group.inputs.forEach(input => input.addEventListener('change', update));
            });
            update();
            window.addEventListener('pageshow', update);
            form.addEventListener('submit', event => {
                if (!update()) {
                    event.preventDefault();
                    form.reportValidity();
                }
            });
        });
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', initialize);
    } else {
        initialize();
    }
})();

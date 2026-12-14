const main = document.querySelector('#main'),
    notice = document.querySelector('#notice'),
    logout = document.querySelector('#logout');
let auth = JSON.parse(sessionStorage.getItem('trainerAuth') || '{}'),
    selected,
    model,
    demo,
    saving = false;
const node = (tag, text, parent) => {
    const el = document.createElement(tag);
    if (text !== undefined) el.textContent = text;
    if (parent) parent.append(el);
    return el;
};
function keepAuth(value) {
    auth = value;
    sessionStorage.setItem('trainerAuth', JSON.stringify(auth));
}
async function api(path, data, retry = true) {
    const response = await fetch('/api/' + path, {
        method: data ? 'POST' : 'GET',
        headers: {
            'Content-Type': 'application/json',
            Authorization: 'Bearer ' + (auth.access_token || ''),
        },
        body: data ? JSON.stringify(data) : undefined,
    });
    const value = await response.json();
    if (response.status === 403 && auth.refresh_token && retry && path !== 'refresh') {
        keepAuth(await api('refresh', { refresh_token: auth.refresh_token }, false));
        return api(path, data, false);
    }
    if (!response.ok) throw Error(value.error || 'Request failed');
    return value;
}
function group(parent, title) {
    const el = node('details', undefined, parent);
    node('summary', title, el);
    return el;
}
function choice(parent, label, values) {
    const field = node('label', label, parent),
        select = node('select', undefined, field);
    for (const v of values) {
        const [key, name] = Array.isArray(v) ? v : [v, v];
        node('option', name, select).value = key;
    }
    return select;
}
function button(parent, title, fn) {
    const b = node('button', title, parent);
    b.type = 'button';
    b.onclick = () =>
        Promise.resolve()
            .then(fn)
            .catch((e) => (notice.textContent = e.message));
    return b;
}
async function save(action, data = {}) {
    if (saving) return;
    saving = true;
    try {
        notice.textContent = 'Saving…';
        const result = await api('action', { action, trainer: selected, ...data });
        notice.textContent = result.code ? 'One-time pairing code   ' + result.code : 'Saved';
        await refresh();
    } finally {
        saving = false;
    }
}
function form(parent, title, fields, submit) {
    const f = node('form', undefined, parent),
        inputs = {};
    for (const [key, label, type = 'text', value = '', options] of fields) {
        let input;
        if (type === 'select') {
            input = choice(f, label, options);
        } else {
            const wrap = node('label', label, f);
            input = node(type === 'json' ? 'textarea' : 'input', undefined, wrap);
            if (type !== 'json') input.type = type;
            if (type === 'checkbox') input.checked = Boolean(value);
            else if (type === 'file') {
                input.accept = 'image/jpeg';
                input.required = true;
            } else {
                input.value = value;
                input.required = ![
                    'expected',
                    'message',
                    'zone',
                    'speciality',
                    'certifications',
                    'user',
                    'alias',
                    'endsOptional',
                ].includes(key);
            }
        }
        inputs[key] = [input, type];
    }
    node('button', title, f).type = 'submit';
    f.onsubmit = async (e) => {
        e.preventDefault();
        try {
            const values = {};
            for (const [key, [input, type]] of Object.entries(inputs)) {
                if (type === 'datetime-local')
                    values[key] = input.value ? new Date(input.value).toISOString() : null;
                else if (type === 'checkbox') values[key] = input.checked;
                else if (type === 'file') {
                    const file = input.files[0];
                    if (file.size > 1500000) throw Error('Choose a JPEG under 1.5 MB');
                    values[key] = await new Promise((resolve, reject) => {
                        const r = new FileReader();
                        r.onload = () => resolve(r.result.split(',')[1]);
                        r.onerror = reject;
                        r.readAsDataURL(file);
                    });
                } else values[key] = type === 'json' ? JSON.parse(input.value) : input.value;
            }
            await submit(values);
        } catch (err) {
            notice.textContent = err.message;
        }
    };
}
function login() {
    main.replaceChildren();
    logout.hidden = true;
    const area = node('section', undefined, main);
    node('h2', demo ? 'Sample gym sign-in' : 'Staff sign-in', area);
    form(
        area,
        'Sign in',
        [
            ['email', demo ? 'Demo account' : 'Email', demo ? 'text' : 'email'],
            ['password', 'Password', 'password'],
        ],
        async (data) => {
            keepAuth(await api('login', data));
            notice.textContent = '';
            await refresh();
        }
    );
}
logout.onclick = () => {
    keepAuth({});
    selected = undefined;
    notice.textContent = '';
    login();
};
const names = (s) => s.toLowerCase().replaceAll('_', ' ');
const local = (s) =>
    new Date(s).toLocaleString(undefined, {
        timeZone: model.timezone,
        dateStyle: 'medium',
        timeStyle: 'short',
    });
const day = (s) => new Date(s).toLocaleDateString('en-CA', { timeZone: model.timezone });
function actionForm(parent, title, action, fields, fixed = {}) {
    form(group(parent, title), title, fields, (data) => save(action, { ...fixed, ...data }));
}
async function refresh() {
    model = await api('panel');
    logout.hidden = false;
    main.replaceChildren();
    if (model.demo) node('p', 'Demonstration · Sample gym records', main);
    const admin = model.role !== 'trainer';
    if (admin) ownerPanel();
    const t = model.trainers.find((t) => t.id === selected) || model.trainers[0];
    if (!t) {
        node('p', 'No active trainer assigned.', main);
        return;
    }
    selected = t.id;
    if (admin) {
        const selector = choice(
            main,
            'Trainer',
            model.trainers.map((t) => [t.id, t.name])
        );
        selector.value = t.id;
        selector.onchange = () => {
            selected = selector.value;
            refresh().catch((e) => (notice.textContent = e.message));
        };
    }
    const card = node('article', undefined, main);
    node('h2', t.name, card);
    const present = t.attendance.some((a) => !a.check_out);
    node('p', names(t.status) + '   ·   ' + (present ? 'Checked in' : 'Checked out'), card);
    const active = t.sessions.find((s) => ['IN_PROGRESS', 'PAUSED'].includes(s.state));
    const bar = node('div', undefined, card);
    bar.className = 'actions';
    if (!active)
        button(bar, present ? 'Check out' : 'Check in', () =>
            save(present ? 'check_out' : 'check_in')
        );
    if (present && !active) {
        for (const state of ['AVAILABLE', 'ON_BREAK', 'BUSY', 'AWAY'])
            button(
                bar,
                state === 'AVAILABLE' && t.status === 'ON_BREAK' ? 'End break' : names(state),
                () => save('status', { status: state })
            );
        actionForm(card, 'Set status and return time', 'status', [
            ['status', 'Status', 'select', '', ['ON_BREAK', 'AWAY', 'BUSY', 'AVAILABLE']],
            ['expected', 'Expected return (your local time)', 'datetime-local'],
            ['message', 'Public status message'],
        ]);
    }
    const today = day(Date.now());
    node(
        'p',
        t.sessions.filter((s) => s.finished && day(s.finished) === today).length +
            ' completed today   ·   ' +
            t.sessions.filter((s) => day(s.start_at) === today && s.state === 'SCHEDULED').length +
            ' remaining',
        card
    );
    for (const [title, list] of [
        ['Today', t.sessions.filter((s) => day(s.start_at) === today || s === active)],
        ['Upcoming', t.sessions.filter((s) => day(s.start_at) > today && s !== active)],
    ]) {
        const area = node('section', undefined, main);
        node('h3', title, area);
        if (!list.length) node('p', 'No sessions', area);
        for (const s of list) {
            const row = node('article', undefined, area);
            node('p', local(s.start_at) + '   ·   ' + s.client + '   ·   ' + names(s.state), row);
            const args = { session: s.id };
            if (s.state === 'SCHEDULED') {
                if (present && !active) button(row, 'Start', () => save('start', args));
                if (admin) {
                    actionForm(row, 'Reschedule', 'reschedule', times, args);
                    button(row, 'Cancel session', () => save('cancel', args));
                    button(row, 'No-show', () => save('no_show', args));
                }
            }
            if (s === active) {
                const paused = s.state === 'PAUSED';
                button(row, paused ? 'Resume' : 'Pause', () =>
                    save(paused ? 'resume' : 'pause', args)
                );
                const next = choice(row, 'After completing', [
                    'AVAILABLE',
                    'ON_BREAK',
                    'BUSY',
                    'AWAY',
                ]);
                button(row, 'Complete session', () =>
                    save('complete', { ...args, status: next.value })
                );
            }
        }
    }
    actionForm(main, 'Update profile', 'profile', [
        ['name', 'Display name', 'text', t.name],
        ['speciality', 'Specialisation', 'text', t.speciality],
        ['zone', 'Public floor location', 'text', t.zone || ''],
        ...(admin
            ? [
                  ['designation', 'Designation', 'text', t.designation],
                  ['certifications', 'Verified certifications', 'text', t.certifications || ''],
              ]
            : []),
    ]);
    actionForm(main, 'Request leave', 'leave', [
        ['starts', 'From', 'date'],
        ['ends', 'Through', 'date'],
    ]);
    if (admin) manage(t);
}
const times = [
    ['starts', 'Start (your local time)', 'datetime-local'],
    ['ends', 'End (your local time)', 'datetime-local'],
];
function ownerPanel() {
    const a = group(main, 'Gym administration');
    actionForm(a, 'Add trainer', 'add', [
        ['name', 'Display name'],
        ['user', 'Supabase Auth user UUID (optional)'],
    ]);
    actionForm(a, 'Register television', 'pair', [['name', 'TV location']]);
    actionForm(a, 'Operating hours', 'hours', [
        ['hours', 'Hours by weekday', 'json', model.operating_hours],
    ]);
    for (const device of model.devices) {
        const g = group(a, device.name);
        const cfg = JSON.parse(device.config || '{}');
        actionForm(
            g,
            'Save overlay settings',
            'overlay',
            [
                [
                    'config',
                    'Interval, duration and cooldown in seconds, screen and status filters, position',
                    'json',
                    JSON.stringify(
                        {
                            interval: 60,
                            duration: 10,
                            cooldown: 120,
                            position: 'left',
                            screens: [
                                'Home',
                                'Live Gym',
                                'Exercise',
                                'Video',
                                'Education',
                                'Signage',
                            ],
                            ...cfg,
                        },
                        null,
                        2
                    ),
                ],
            ],
            { device: device.id }
        );
        if (model.trainers.length) {
            const who = choice(
                g,
                'Broadcast trainer',
                model.trainers.map((t) => [t.id, t.name])
            );
            button(g, 'Queue broadcast', () =>
                save('overlay', { device: device.id, config: { ...cfg, broadcast: who.value } })
            );
        }
        actionForm(
            g,
            'Content preferences',
            'device_preferences',
            [
                [
                    'preferences',
                    'Show videos and fitness education',
                    'json',
                    JSON.stringify(
                        { videos: true, education: true, ...JSON.parse(device.preferences) },
                        null,
                        2
                    ),
                ],
            ],
            { device: device.id }
        );
        button(g, 'Revoke display access', () => save('device_off', { device: device.id }));
    }
    const audit = group(a, 'Audit history');
    for (const row of model.audit)
        node('p', local(row.created) + '   ·   ' + row.action + '   ·   ' + row.actor, audit);
}
function manage(t) {
    const a = group(main, 'Manage ' + t.name);
    actionForm(a, 'Public display and activation', 'visibility', [
        ['visible', 'Show on gym televisions', 'checkbox', t.visible],
        ['active', 'Active trainer', 'checkbox', t.active],
    ]);
    actionForm(a, 'Upload profile photo', 'photo', [['image', 'JPEG photograph', 'file']]);
    if (model.role === 'owner')
        actionForm(a, 'Assign staff role', 'role', [
            ['role', 'Role', 'select', '', ['trainer', 'admin']],
        ]);
    actionForm(a, 'Add weekly shift', 'shift', [
        [
            'weekday',
            'Day',
            'select',
            '',
            ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'].map(
                (v, i) => [i, v]
            ),
        ],
        ['starts', 'Shift start', 'time'],
        ['ends', 'Shift end', 'time'],
    ]);
    for (const s of t.shifts)
        node(
            'p',
            ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'][s.weekday] +
                '   ' +
                s.starts +
                ' – ' +
                s.ends,
            a
        );
    actionForm(a, 'Assign new client', 'client', [['name', 'Private client name']]);
    if (t.clients.length) {
        const clients = t.clients.map((c) => [c.id, c.name]);
        actionForm(a, 'Schedule session', 'schedule', [
            ['client', 'Client', 'select', '', clients],
            ...times,
        ]);
        actionForm(a, 'Record public display consent', 'consent', [
            ['client', 'Client', 'select', '', clients],
            ['consent', 'Client has consented to displaying this alias', 'checkbox'],
            ['alias', 'Public first name or alias'],
        ]);
    }
    button(a, 'Mark absent', () => save('absent'));
    actionForm(a, 'Correct availability', 'status', [
        [
            'status',
            'Status',
            'select',
            '',
            ['AVAILABLE', 'ON_BREAK', 'BUSY', 'AWAY', 'ABSENT', 'OFF_DUTY', 'ON_LEAVE', 'UNKNOWN'],
        ],
    ]);
    for (const l of t.leave) {
        node('p', l.starts + ' – ' + l.ends + '   ' + (l.approved ? 'Approved' : 'Requested'), a);
        if (!l.approved) button(a, 'Approve leave', () => save('approve', { leave: l.id }));
    }
    const history = group(a, 'Attendance history');
    for (const r of t.attendance) {
        node(
            'p',
            local(r.check_in) + ' – ' + (r.check_out ? local(r.check_out) : 'Present'),
            history
        );
        form(
            group(history, 'Correct record'),
            'Save correction',
            [times[0], ['endsOptional', 'Checkout (optional)', 'datetime-local']],
            (v) => save('attendance', { attendance: r.id, starts: v.starts, ends: v.endsOptional })
        );
    }
}
try {
    demo = (await api('config')).demo;
    if (auth.access_token) await refresh();
    else login();
} catch (e) {
    notice.textContent = e.message;
    login();
}

// Pages only an ADMIN sees: students, teachers, courses, classes, login accounts and fees.

const choose = (text, rows, label) => [['', text], ...rows.map(r => [r.id, label(r)])];
const loadPage = (path) => (params) => getJson(`${path}?${params}&sort=${SORT[path]}`);

/** The two login fields for a new student or teacher, or for one without a login yet. */
const loginFields = [
  { name: 'username', label: 'Login username', minlength: 3, maxlength: 50, autocomplete: 'off', hint: 'Optional. Leave both empty for no login.' },
  { name: 'password', label: 'Login password', type: 'password', minlength: 6, maxlength: 100, autocomplete: 'new-password', hint: 'At least 6 characters' }];
const loginNote = (person) => person?.username
  ? `Login: ${person.username}. To change the password, use the Accounts page.` : '';

function deleteButton(what, path, name, warning, done) {
  return { label: 'Delete', style: 'danger', run: (row) => confirmDialog({
    title: `Delete ${name(row)}?`, text: warning, button: 'Delete',
    run: async () => { await send('DELETE', `${path}/${row.id}`); toast(`${what} deleted`); done(); } }) };
}

/** Creates (no row) or updates (row given) a record, then reloads the list. */
const saver = (what, path, row, reload) => async (values) => {
  await send(row ? 'PUT' : 'POST', row ? `${path}/${row.id}` : path, values);
  toast(`${what} ${row ? 'saved' : 'added'}`);
  reload();
};

// ---------- students

async function studentsPage(view) {
  const classes = await getAll('/api/classes');
  async function edit(row) {
    const parents = await getJson('/api/auth/users?role=PARENT');
    formDialog({
      title: row ? `Edit ${row.fullName}` : 'Add student', note: loginNote(row),
      fields: [
        { name: 'studentNumber', label: 'Student number', required: true, maxlength: 20, value: row?.studentNumber },
        { name: 'email', label: 'Email', type: 'email', required: true, maxlength: 120, value: row?.email },
        { name: 'firstName', label: 'First name', required: true, maxlength: 50, value: row?.firstName },
        { name: 'lastName', label: 'Last name', required: true, maxlength: 50, value: row?.lastName },
        { name: 'classId', label: 'Class', value: row?.classId, options: choose('No class', classes, c => c.name) },
        { name: 'parentUserId', label: 'Parent account', value: row?.parentUserId, options: choose('No parent', parents, p => `${p.fullName} (${p.username})`), hint: 'Create parents on the Accounts page' },
        { name: 'gender', label: 'Gender', value: row?.gender, options: [['', 'Not given'], ['FEMALE', 'Female'], ['MALE', 'Male'], ['OTHER', 'Other']] },
        { name: 'dateOfBirth', label: 'Date of birth', type: 'date', max: today(), value: row?.dateOfBirth },
        { name: 'phone', label: 'Phone', maxlength: 30, value: row?.phone },
        { name: 'address', label: 'Address', maxlength: 255, value: row?.address },
        { name: 'enrollmentDate', label: 'Enrollment date', type: 'date', value: row?.enrollmentDate ?? today() },
        { name: 'status', label: 'Status', value: row?.status ?? 'ACTIVE', options: STUDENT_STATUS },
        ...(row?.username ? [] : loginFields)],
      onSave: saver('Student', '/api/students', row, reload)
    });
  }
  const reload = listPage(view, {
    title: 'Students', search: 'Search by name, number or email',
    add: { label: 'Add student', run: () => edit() },
    filters: [{ name: 'classId', label: 'All classes', options: classes.map(c => [c.id, c.name]) },
      { name: 'status', label: 'Any status', options: STUDENT_STATUS }],
    load: loadPage('/api/students'), empty: 'No students found.',
    columns: [['Number', s => esc(s.studentNumber)], ['Name', s => esc(s.fullName)], ['Class', s => esc(s.className ?? '-')],
      ['Email', s => esc(s.email)], ['Login', s => esc(s.username ?? '-')], ['Status', s => esc(nice(s.status))]],
    actions: [{ label: 'Edit', run: edit },
      deleteButton('Student', '/api/students', s => s.fullName,
        'This also deletes their login, grades, attendance, fees, payments and submitted assignments. It cannot be undone.', () => reload())]
  });
}
const STUDENT_STATUS = ['ACTIVE', 'INACTIVE', 'GRADUATED', 'SUSPENDED'].map(s => [s, nice(s)]);

// ---------- teachers

function teachersPage(view) {
  const edit = (row) => formDialog({
    title: row ? `Edit ${row.fullName}` : 'Add teacher', note: loginNote(row),
    fields: [
      { name: 'staffNumber', label: 'Staff number', required: true, maxlength: 20, value: row?.staffNumber },
      { name: 'email', label: 'Email', type: 'email', required: true, maxlength: 120, value: row?.email },
      { name: 'firstName', label: 'First name', required: true, maxlength: 50, value: row?.firstName },
      { name: 'lastName', label: 'Last name', required: true, maxlength: 50, value: row?.lastName },
      { name: 'department', label: 'Department', maxlength: 80, value: row?.department },
      { name: 'phone', label: 'Phone', maxlength: 30, value: row?.phone },
      { name: 'hireDate', label: 'Hire date', type: 'date', max: today(), value: row?.hireDate },
      ...(row?.username ? [] : loginFields)],
    onSave: saver('Teacher', '/api/teachers', row, reload)
  });
  const reload = listPage(view, {
    title: 'Teachers', search: 'Search by name, number or email', add: { label: 'Add teacher', run: () => edit() },
    load: loadPage('/api/teachers'), empty: 'No teachers found.',
    columns: [['Number', t => esc(t.staffNumber)], ['Name', t => esc(t.fullName)], ['Department', t => esc(t.department ?? '-')],
      ['Email', t => esc(t.email)], ['Login', t => esc(t.username ?? '-')]],
    actions: [{ label: 'Edit', run: edit },
      deleteButton('Teacher', '/api/teachers', t => t.fullName,
        'This also deletes their login. Courses they teach must be given to another teacher first.', () => reload())]
  });
}

// ---------- courses, and which students take them

async function coursesPage(view) {
  const [teachers, classes] = await Promise.all([getAll('/api/teachers'), getAll('/api/classes')]);
  const edit = (row) => formDialog({
    title: row ? `Edit ${row.code}` : 'Add course',
    fields: [
      { name: 'code', label: 'Course code', required: true, maxlength: 20, value: row?.code },
      { name: 'title', label: 'Title', required: true, maxlength: 120, value: row?.title },
      { name: 'credits', label: 'Credits', type: 'number', required: true, min: 1, max: 10, value: row?.credits ?? 3 },
      { name: 'teacherId', label: 'Teacher', value: row?.teacherId, options: choose('No teacher', teachers, t => t.fullName) },
      { name: 'classId', label: 'Class', value: row?.classId, options: choose('No class', classes, c => c.name) },
      { name: 'description', label: 'Description', type: 'textarea', maxlength: 1000, value: row?.description }],
    onSave: saver('Course', '/api/courses', row, reload)
  });
  const reload = listPage(view, {
    title: 'Courses', search: 'Search by code or title', add: { label: 'Add course', run: () => edit() },
    filters: [{ name: 'classId', label: 'All classes', options: classes.map(c => [c.id, c.name]) },
      { name: 'teacherId', label: 'All teachers', options: teachers.map(t => [t.id, t.fullName]) }],
    load: loadPage('/api/courses'), empty: 'No courses found.',
    columns: [['Code', c => esc(c.code)], ['Title', c => esc(c.title)], ['Credits', c => c.credits],
      ['Teacher', c => esc(c.teacherName ?? '-')], ['Class', c => esc(c.className ?? '-')]],
    actions: [{ label: 'Students', run: courseStudents }, { label: 'Edit', run: edit },
      deleteButton('Course', '/api/courses', c => c.code,
        'This also deletes its grades, attendance, timetable, exams and assignments. It cannot be undone.', () => reload())]
  });
}

/** Pop-up to put students in a course or take them out. Only these students can get grades and attendance. */
async function courseStudents(course) {
  const students = await getAll('/api/students?status=ACTIVE');
  const d = openDialog(`Students in ${course.code}`, `<p class="sub">Teachers can only grade and mark attendance for students on this list.</p>
    <form class="toolbar"><select aria-label="Student to add" required></select><button type="submit">Add to course</button></form>
    <p class="error" role="alert"></p><div data-list>Loading...</div>`, true);
  const list = d.querySelector('[data-list]'), select = d.querySelector('select'), error = d.querySelector('.error');
  let rows = [];
  const draw = () => fill(list, async () => {
    rows = await getJson(`/api/courses/${course.id}/enrollments`);
    const taken = new Set(rows.map(r => r.studentId));
    select.innerHTML = choose('Choose a student', students.filter(s => !taken.has(s.id)), s => `${s.fullName} (${s.studentNumber})`)
      .map(([v, t]) => `<option value="${v}">${esc(t)}</option>`).join('');
    list.innerHTML = table(['Student', 'Since', 'Grade', ''], rows.map((r, i) => [esc(r.studentName), day(r.enrolledOn),
      esc(r.letterGrade ?? '-'), `<button type="button" class="small danger" data-remove="${i}">Remove</button>`]), 'No students in this course yet.');
  });
  d.querySelector('form').onsubmit = async (e) => {
    e.preventDefault();
    error.textContent = '';
    try { await send('POST', '/api/enrollments', { studentId: Number(select.value), courseId: course.id }); toast('Student added to course'); await draw(); }
    catch (err) { error.textContent = err.message; }
  };
  list.onclick = (e) => {
    const b = e.target.closest('[data-remove]');
    if (!b) return;
    const r = rows[b.dataset.remove];
    confirmDialog({ title: `Remove ${r.studentName}?`, button: 'Remove',
      text: `This takes the student out of ${course.code} and deletes their grade in it.`,
      run: async () => { await send('DELETE', `/api/enrollments/${r.id}`); toast('Student removed from course'); await draw(); } });
  };
  await draw();
}

// ---------- classes

async function classesPage(view) {
  const teachers = await getAll('/api/teachers');
  const year = new Date().getMonth() >= 7 ? new Date().getFullYear() : new Date().getFullYear() - 1;
  const edit = (row) => formDialog({
    title: row ? `Edit ${row.name}` : 'Add class',
    fields: [
      { name: 'name', label: 'Class name', required: true, maxlength: 60, value: row?.name },
      { name: 'gradeLevel', label: 'Grade level', type: 'number', required: true, min: 1, max: 12, value: row?.gradeLevel ?? 1 },
      { name: 'academicYear', label: 'Academic year', required: true, maxlength: 9, value: row?.academicYear ?? `${year}/${year + 1}`, hint: 'For example 2026/2027' },
      { name: 'room', label: 'Room', maxlength: 30, value: row?.room },
      { name: 'capacity', label: 'Capacity', type: 'number', min: 1, value: row?.capacity },
      { name: 'classTeacherId', label: 'Class teacher', value: row?.classTeacherId, options: choose('No class teacher', teachers, t => t.fullName) }],
    onSave: saver('Class', '/api/classes', row, reload)
  });
  const reload = listPage(view, {
    title: 'Classes', search: 'Search by name', add: { label: 'Add class', run: () => edit() },
    load: loadPage('/api/classes'), empty: 'No classes found.',
    columns: [['Name', c => esc(c.name)], ['Grade level', c => c.gradeLevel], ['Year', c => esc(c.academicYear)], ['Room', c => esc(c.room ?? '-')],
      ['Class teacher', c => esc(c.classTeacherName ?? '-')], ['Students', c => esc(c.studentCount + (c.capacity ? ' / ' + c.capacity : ''))]],
    actions: [{ label: 'Edit', run: edit },
      deleteButton('Class', '/api/classes', c => c.name,
        'This also deletes its timetable. A class that still has students cannot be deleted.', () => reload())]
  });
}

// ---------- login accounts

function accountsPage(view) {
  const me = currentUser().username;
  const add = () => formDialog({
    title: 'Add account', note: 'Logins for students and teachers are made on the Students and Teachers pages, so they are linked to the right person.',
    fields: [
      { name: 'role', label: 'Role', value: 'PARENT', options: [['PARENT', 'Parent'], ['ADMIN', 'Admin']] },
      { name: 'fullName', label: 'Full name', required: true, maxlength: 100 },
      { name: 'username', label: 'Username', required: true, minlength: 3, maxlength: 50, autocomplete: 'off' },
      { name: 'password', label: 'Password', type: 'password', required: true, minlength: 6, maxlength: 100, autocomplete: 'new-password', hint: 'At least 6 characters' },
      { name: 'email', label: 'Email', type: 'email', maxlength: 120 }],
    onSave: saver('Account', '/api/auth/register', null, () => reload())
  });
  const edit = (row) => formDialog({
    title: `Edit ${row.username}`,
    fields: [
      { name: 'fullName', label: 'Full name', required: true, maxlength: 100, value: row.fullName },
      { name: 'email', label: 'Email', type: 'email', maxlength: 120, value: row.email },
      { name: 'password', label: 'New password', type: 'password', minlength: 6, maxlength: 100, autocomplete: 'new-password', hint: 'Leave empty to keep the current password' }],
    onSave: saver('Account', '/api/auth/users', row, () => reload())
  });
  const reload = listPage(view, {
    title: 'Accounts', note: 'Everyone who can sign in.', search: 'Search by name or username', add: { label: 'Add account', run: add },
    filters: [{ name: 'role', label: 'All roles', options: ['ADMIN', 'TEACHER', 'STUDENT', 'PARENT'].map(r => [r, nice(r)]) }],
    // This endpoint returns every account at once, so searching and paging happen here.
    load: async (params) => {
      const q = (params.get('q') || '').toLowerCase(), role = params.get('role');
      const all = (await getJson('/api/auth/users' + (role ? '?role=' + role : '')))
        .filter(u => (u.username + ' ' + u.fullName).toLowerCase().includes(q));
      const page = Number(params.get('page')), size = Number(params.get('size'));
      return { content: all.slice(page * size, (page + 1) * size), totalPages: Math.ceil(all.length / size), totalElements: all.length };
    },
    empty: 'No accounts found.',
    columns: [['Username', u => esc(u.username)], ['Name', u => esc(u.fullName)], ['Role', u => esc(nice(u.role))],
      ['Email', u => esc(u.email ?? '-')], ['Status', u => u.enabled ? 'Active' : '<span class="badge HIGH">Disabled</span>']],
    actions: [{ label: 'Edit', run: edit },
      { label: u => u.enabled ? 'Disable' : 'Enable', show: u => u.username !== me, run: async (u) => {
        await send('PATCH', `/api/auth/users/${u.id}/enabled?value=${!u.enabled}`);
        toast(`${u.username} ${u.enabled ? 'can no longer sign in' : 'can sign in again'}`); reload(); } },
      { ...deleteButton('Account', '/api/auth/users', u => u.username,
        'This person can no longer sign in. Their student or teacher record is kept.', () => reload()), show: u => u.username !== me }]
  });
}

// ---------- fees and payments

const FEE_STATUS = ['UNPAID', 'PARTIALLY_PAID', 'PAID'].map(s => [s, nice(s)]);
const PAYMENT_METHODS = ['CASH', 'CARD', 'BANK_TRANSFER', 'MOBILE_MONEY'].map(s => [s, nice(s)]);
const feeStatus = (f) => esc(nice(f.status)) + (f.overdue ? ' <span class="badge HIGH">Overdue</span>' : '');

async function feesPage(view) {
  const students = await getAll('/api/students');
  const edit = (row) => formDialog({
    title: row ? 'Edit fee' : 'Add fee', note: row ? `For ${row.studentName}` : '',
    fields: [
      ...(row ? [] : [{ name: 'studentId', label: 'Student', required: true, options: choose('Choose a student', students, s => `${s.fullName} (${s.studentNumber})`) }]),
      { name: 'description', label: 'Description', required: true, maxlength: 120, value: row?.description },
      { name: 'amount', label: 'Amount', type: 'number', required: true, min: 0.01, step: 0.01, value: row?.amount },
      { name: 'dueDate', label: 'Due date', type: 'date', required: true, value: row?.dueDate }],
    onSave: (values) => saver('Fee', '/api/fees', row, reload)(row ? { ...values, studentId: row.studentId } : values)
  });
  const pay = (row) => formDialog({
    title: 'Record payment', note: `${row.studentName}: ${row.description}. Still to pay: ${money(row.balance)}`, button: 'Record payment',
    fields: [
      { name: 'amount', label: 'Amount', type: 'number', required: true, min: 0.01, max: row.balance, step: 0.01, value: row.balance },
      { name: 'paymentDate', label: 'Payment date', type: 'date', required: true, max: today(), value: today() },
      { name: 'method', label: 'Method', value: 'CASH', options: PAYMENT_METHODS },
      { name: 'reference', label: 'Reference', maxlength: 60, hint: 'For example a receipt number' }],
    onSave: async (values) => { await send('POST', `/api/fees/${row.id}/payments`, values); toast('Payment recorded'); reload(); }
  });
  const history = async (row) => {
    const payments = await getJson(`/api/fees/${row.id}/payments`);
    openDialog('Payments', `<p class="sub">${esc(row.studentName)}: ${esc(row.description)}</p>` +
      table(['Date', 'Amount', 'Method', 'Reference', 'Recorded by'], payments.map(p => [day(p.paymentDate), amount(p.amount), esc(nice(p.method)),
        esc(p.reference ?? '-'), esc(p.recordedBy)]), 'No payments yet.'), true);
  };
  const reload = listPage(view, {
    title: 'Fees', add: { label: 'Add fee', run: () => edit() },
    filters: [{ name: 'studentId', label: 'All students', options: students.map(s => [s.id, `${s.fullName} (${s.studentNumber})`]) },
      { name: 'status', label: 'Any status', options: FEE_STATUS }],
    load: loadPage('/api/fees'), empty: 'No fees found.',
    columns: [['Student', f => esc(f.studentName)], ['Description', f => esc(f.description)], ['Amount', f => amount(f.amount)],
      ['Paid', f => amount(f.amountPaid)], ['Balance', f => amount(f.balance)], ['Due', f => day(f.dueDate)], ['Status', feeStatus]],
    actions: [{ label: 'Record payment', style: 'primary', show: f => f.status !== 'PAID', run: pay }, { label: 'Payments', run: history }, { label: 'Edit', run: edit },
      deleteButton('Fee', '/api/fees', f => `${f.description} for ${f.studentName}`,
        'This also deletes the payments recorded for it. It cannot be undone.', () => reload())]
  });
}

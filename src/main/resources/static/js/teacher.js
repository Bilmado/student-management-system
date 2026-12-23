// Pages a TEACHER sees: enter grades, mark attendance, and manage assignments for their own courses.

async function myCourses() {
  const me = await getJson('/api/teachers/me');
  return getAll('/api/courses?teacherId=' + me.id);
}
const courseOptions = (courses) => courses.map(c => `<option value="${c.id}">${esc(c.code + ' ' + c.title)}</option>`).join('');
const noCourses = '<div class="card">You are not teaching any courses yet. An admin can assign courses to you.</div>';

// ---------- grades

async function gradesPage(view) {
  const courses = await myCourses();
  if (!courses.length) { view.innerHTML = noCourses; return; }
  view.innerHTML = `<div class="card"><h2>Grades</h2><p class="sub">Type a score from 0 to 100. The letter grade and GPA are worked out for you.</p>
    <div class="toolbar"><label>Course <select data-course>${courseOptions(courses)}</select></label></div>
    <div data-rows></div><div class="buttons end"><button type="button" data-save disabled>Save grades</button></div></div>`;
  const box = view.querySelector('[data-rows]'), select = view.querySelector('[data-course]'), save = view.querySelector('[data-save]');
  let rows = [], shown = select.value;

  const changed = () => [...box.querySelectorAll('input')].filter(i => i.value !== i.defaultValue || i.validity.badInput);
  const update = () => { unsaved = changed().length > 0; save.disabled = !unsaved; };
  const load = () => fill(box, async () => {
    const course = shown = select.value;
    const data = await getJson(`/api/courses/${course}/enrollments`);
    if (course !== select.value) return;
    rows = data;
    box.innerHTML = table(['Student', 'Score', 'Grade', ''], rows.map((r, i) => [esc(r.studentName),
      `<input class="score" type="number" min="0" max="100" step="0.1" value="${r.score ?? ''}" data-row="${i}" aria-label="Score for ${esc(r.studentName)}">`,
      `<span data-letter="${i}">${esc(r.letterGrade ?? '-')}</span>`, `<span class="error" role="alert" data-error="${i}"></span>`]),
      'No students in this course yet. An admin can add them on the Courses page.');
    update();
  });
  box.oninput = update;
  select.onchange = () => { const next = select.value; select.value = shown; leavePage(() => { select.value = next; load(); }); };
  save.onclick = async () => {
    save.disabled = true;
    let ok = 0, failed = 0;
    for (const input of changed()) {
      const i = input.dataset.row, error = box.querySelector(`[data-error="${i}"]`);
      error.textContent = '';
      try {
        if (input.value === '') throw new Error(input.validity.badInput ? 'Enter a number' : 'A saved score can be changed but not cleared');
        if (!input.checkValidity()) throw new Error(input.validationMessage);
        const r = await (await send('PUT', `/api/enrollments/${rows[i].id}/grade`, { score: Number(input.value) })).json();
        input.defaultValue = input.value;
        box.querySelector(`[data-letter="${i}"]`).textContent = r.letterGrade;
        ok++;
      } catch (e) { error.textContent = e.message; failed++; }
    }
    update();
    toast(failed ? `${ok} saved, ${failed} not saved. See the messages in the table.` : `${ok} ${ok === 1 ? 'grade' : 'grades'} saved`, failed > 0);
  };
  await load();
}

// ---------- attendance

const ATTENDANCE = ['PRESENT', 'LATE', 'ABSENT', 'EXCUSED'];

async function attendancePage(view) {
  const courses = await myCourses();
  if (!courses.length) { view.innerHTML = noCourses; return; }
  view.innerHTML = `<div class="card"><h2>Attendance</h2>
    <div class="toolbar"><label>Course <select data-course>${courseOptions(courses)}</select></label>
      <label>Date <input type="date" data-date max="${today()}" value="${today()}"></label></div>
    <p class="sub" data-state></p><div data-rows></div>
    <div class="buttons end"><button type="button" data-save disabled>Save attendance</button></div></div>`;
  const box = view.querySelector('[data-rows]'), state = view.querySelector('[data-state]'), save = view.querySelector('[data-save]');
  const course = view.querySelector('[data-course]'), date = view.querySelector('[data-date]');
  let rows = [], shown = [course.value, date.value], request = 0;

  const load = () => {
    const mine = ++request;
    shown = [course.value, date.value];
    save.disabled = true;
    return fill(box, async () => {
      const [students, marks] = await Promise.all([getJson(`/api/courses/${shown[0]}/enrollments`),
        getJson(`/api/attendance?courseId=${shown[0]}&date=${shown[1]}`)]);
      if (mine !== request) return;
      const byStudent = new Map(marks.map(m => [m.studentId, m]));
      rows = students.map(s => ({ ...s, mark: byStudent.get(s.studentId) }));
      const missing = rows.filter(r => !r.mark).length;
      state.textContent = !rows.length ? '' : missing === rows.length ? 'Not marked yet. Everyone starts as Present: change the others, then save.'
        : missing ? `Already marked, except for ${missing} (shown as Present). Save to include them.` : 'Already marked. Change it and save again to correct it.';
      box.innerHTML = table(['Student', ...ATTENDANCE.map(nice), 'Remarks'], rows.map((r, i) => [esc(r.studentName),
        ...ATTENDANCE.map(a => `<label class="pick"><input type="radio" name="mark${i}" value="${a}" ${(r.mark?.status ?? 'PRESENT') === a ? 'checked' : ''}
          aria-label="${esc(r.studentName)}: ${nice(a)}"></label>`),
        `<input data-remark="${i}" maxlength="255" value="${esc(r.mark?.remarks)}" aria-label="Remarks for ${esc(r.studentName)}">`]),
        'No students in this course yet. An admin can add them on the Courses page.');
      save.disabled = !rows.length;
      unsaved = false;
    });
  };
  box.oninput = () => { unsaved = true; };
  course.onchange = date.onchange = () => {
    const next = [course.value, date.value];
    [course.value, date.value] = shown;
    if (!next[1] || next[1] > today()) { toast('Choose a date that is not in the future', true); return; }
    leavePage(() => { [course.value, date.value] = next; load(); });
  };
  save.onclick = async () => {
    save.disabled = true;
    try {
      await send('POST', '/api/attendance/bulk', { courseId: Number(shown[0]), date: shown[1], records: rows.map((r, i) => ({
        studentId: r.studentId, status: box.querySelector(`[name="mark${i}"]:checked`).value,
        remarks: box.querySelector(`[data-remark="${i}"]`).value.trim() || null })) });
      toast('Attendance saved');
      await load();
    } catch (e) { toast(e.message, true); save.disabled = false; }
  };
  await load();
}

// ---------- assignments and the files students hand in

async function assignmentsPage(view) {
  const courses = await myCourses();
  if (!courses.length) { view.innerHTML = noCourses; return; }
  const edit = (row) => formDialog({
    title: row ? 'Edit assignment' : 'Add assignment',
    fields: [
      { name: 'courseId', label: 'Course', required: true, value: row?.courseId, options: courses.map(c => [c.id, `${c.code} ${c.title}`]) },
      { name: 'title', label: 'Title', required: true, maxlength: 120, value: row?.title },
      { name: 'dueDate', label: 'Due', type: 'datetime-local', required: true, value: row?.dueDate.slice(0, 16) },
      { name: 'maxMarks', label: 'Maximum marks', type: 'number', required: true, min: 1, value: row?.maxMarks ?? 20 },
      { name: 'description', label: 'Instructions', type: 'textarea', maxlength: 2000, value: row?.description }],
    onSave: saver('Assignment', '/api/assignments', row, () => reload())
  });
  const reload = listPage(view, {
    title: 'Assignments', add: { label: 'Add assignment', run: () => edit() },
    filters: [{ name: 'courseId', label: 'All my courses', options: courses.map(c => [c.id, c.code]) }],
    // The endpoint returns all assignments at once, so paging happens here.
    load: async (params) => {
      const mine = new Set(courses.map(c => c.id)), course = params.get('courseId');
      const all = (await getJson('/api/assignments' + (course ? '?courseId=' + course : ''))).filter(a => mine.has(a.courseId));
      const page = Number(params.get('page')), size = Number(params.get('size'));
      return { content: all.slice(page * size, (page + 1) * size), totalPages: Math.ceil(all.length / size), totalElements: all.length };
    },
    empty: 'No assignments yet.',
    columns: [['Course', a => esc(a.courseCode)], ['Title', a => esc(a.title)], ['Due', a => esc(dateTime(a.dueDate))], ['Marks', a => a.maxMarks]],
    actions: [{ label: 'Submissions', run: submissionsDialog }, { label: 'Edit', run: edit },
      deleteButton('Assignment', '/api/assignments', a => a.title, 'This also deletes the files students handed in for it. It cannot be undone.', () => reload())]
  });
}

async function submissionsDialog(assignment) {
  const rows = await getJson(`/api/assignments/${assignment.id}/submissions`);
  const d = openDialog(`Submissions: ${assignment.title}`, table(['Student', 'File', 'Handed in', `Marks (of ${assignment.maxMarks})`, 'Feedback', ''],
    rows.map((s, i) => [esc(s.studentName), `<button type="button" class="link" data-file="${i}">${esc(s.originalFileName)}</button>`,
      esc(dateTime(s.submittedAt)) + (s.late ? ' <span class="badge HIGH">Late</span>' : ''),
      `<input class="score" type="number" min="0" max="${assignment.maxMarks}" step="0.5" value="${s.marks ?? ''}" data-marks="${i}" aria-label="Marks for ${esc(s.studentName)}">`,
      `<input maxlength="1000" value="${esc(s.feedback)}" data-feedback="${i}" aria-label="Feedback for ${esc(s.studentName)}">`,
      `<button type="button" class="small" data-grade="${i}">Save</button>`]), 'Nobody has handed in this assignment yet.') +
    '<p class="error" role="alert"></p>', true);
  d.addEventListener('click', async (e) => {
    const b = e.target.closest('button');
    if (b?.dataset.file) { const s = rows[b.dataset.file]; download(`/api/assignments/submissions/${s.id}/file`, s.originalFileName); }
    if (b?.dataset.grade) {
      const i = b.dataset.grade, marks = d.querySelector(`[data-marks="${i}"]`), error = d.querySelector('p.error');
      error.textContent = '';
      if (marks.value === '' || !marks.checkValidity()) {
        error.textContent = `${rows[i].studentName}: enter marks from 0 to ${assignment.maxMarks}, in steps of 0.5`;
        marks.focus();
        return;
      }
      b.disabled = true;
      try {
        await send('PUT', `/api/assignments/submissions/${rows[i].id}/grade`,
          { marks: Number(marks.value), feedback: d.querySelector(`[data-feedback="${i}"]`).value.trim() || null });
        toast(`Marks saved for ${rows[i].studentName}`);
      } catch (err) { error.textContent = err.message; }
      b.disabled = false;
    }
  });
}

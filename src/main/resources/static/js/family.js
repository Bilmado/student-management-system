// Pages a STUDENT or PARENT sees. Both can look at records; only a student can hand in assignments.

async function recordPage(view) {
  const kids = await getJson('/api/students/mine');
  if (!kids.length) { view.innerHTML = '<div class="card">No student record is linked to this account. Please ask an admin.</div>'; return; }
  const cards = await Promise.all(kids.map(async k => {
    const url = `/api/students/${k.id}`;
    const [gpa, att, history, fees, payments] = await Promise.all([getJson(url + '/gpa'), getJson(url + '/attendance'),
      getJson(url + '/attendance/history'), getJson(url + '/fees'), getJson(url + '/payments')]);
    const feeName = new Map(fees.map(f => [f.id, f.description]));
    return `<div class="card"><h2>${esc(k.fullName)} <span class="sub">${esc(k.studentNumber)}${k.className ? ' &middot; ' + esc(k.className) : ''}</span></h2>
      <div class="tiles">
        <div class="tile"><div class="label">GPA</div><div class="value">${gpa.gradedCourses ? gpa.gpa.toFixed(2) : '-'}</div></div>
        <div class="tile"><div class="label">Attendance</div><div class="value">${att.total ? att.percentage.toFixed(1) + '%' : '-'}</div></div>
        <div class="tile"><div class="label">Fees outstanding</div><div class="value">${money(fees.reduce((s, f) => s + Number(f.balance), 0))}</div></div>
      </div>
      <h3>Grades</h3>
      ${table(['Course', 'Credits', 'Score', 'Grade'], gpa.courses.map(c => [esc(c.courseCode + ' ' + c.courseTitle), c.credits, esc(c.score ?? '-'), esc(c.letterGrade ?? '-')]), 'Not in any courses yet.')}
      <p><button data-card="${k.id}">Download report card (PDF)</button></p>
      <h3>Attendance</h3>
      <p class="sub">Present ${att.present}, late ${att.late}, absent ${att.absent}, excused ${att.excused}</p>
      <details><summary>Show every day (${history.length})</summary><div class="tall">
      ${table(['Date', 'Course', 'Status', 'Remarks'], history.map(h => [day(h.date), esc(h.courseCode),
        h.status === 'ABSENT' ? '<span class="badge HIGH">Absent</span>' : esc(nice(h.status)), esc(h.remarks ?? '')]), 'Nothing marked yet.')}</div></details>
      <h3>Fees</h3>
      ${table(['Fee', 'Amount', 'Paid', 'Balance', 'Due', 'Status'], fees.map(f => [esc(f.description), amount(f.amount), amount(f.amountPaid), amount(f.balance), day(f.dueDate), feeStatus(f)]), 'No fees.')}
      <h3>Payments</h3>
      ${table(['Date', 'For', 'Amount', 'Method', 'Reference'], payments.map(p => [day(p.paymentDate), esc(feeName.get(p.feeId)), amount(p.amount), esc(nice(p.method)), esc(p.reference ?? '-')]), 'No payments yet.')}
    </div>`;
  }));
  view.innerHTML = cards.join('');
  bindReportCards(view);
}

async function studentAssignmentsPage(view) {
  const [me] = await getJson('/api/students/mine');
  if (!me) { view.innerHTML = '<div class="card">No student record is linked to this account. Please ask an admin.</div>'; return; }
  view.innerHTML = '<div class="card"><h2>Assignments</h2><p class="sub">Hand in one file per assignment, up to 10 MB.</p><div data-rows>Loading...</div></div>';
  const box = view.querySelector('[data-rows]');
  let assignments = [], handedIn = new Map();

  const load = () => fill(box, async () => {
    const [all, courses, subs] = await Promise.all([getJson('/api/assignments'),
      getJson(`/api/students/${me.id}/enrollments`), getJson(`/api/students/${me.id}/submissions`)]);
    const mine = new Set(courses.map(c => c.courseId));
    assignments = all.filter(a => mine.has(a.courseId));
    handedIn = new Map(subs.map(s => [s.assignmentId, s]));
    box.innerHTML = assignments.map((a, i) => {
      const s = handedIn.get(a.id), closed = new Date(a.dueDate) < new Date();
      return `<div class="item"><div><strong>${esc(a.title)}</strong> <span class="sub">${esc(a.courseCode)}</span>
        <p>${esc(a.description)}</p>
        <p class="sub">Due ${esc(dateTime(a.dueDate))} &middot; ${a.maxMarks} marks${!s && closed ? ' &middot; <span class="badge HIGH">Overdue</span>' : ''}</p>
        ${s ? `<p>Handed in: <button type="button" class="link" data-file="${i}">${esc(s.originalFileName)}</button> on ${esc(dateTime(s.submittedAt))}${s.late ? ' <span class="badge HIGH">Late</span>' : ''}</p>
          ${s.marks != null ? `<p><strong>Marks: ${s.marks} of ${a.maxMarks}</strong>${s.feedback ? '. ' + esc(s.feedback) : ''}</p>` : ''}` : ''}</div>
        ${s?.marks != null ? '' : `<button type="button" class="${s ? 'plain' : ''}" data-submit="${i}">${s ? 'Replace file' : 'Hand in'}</button>`}</div>`;
    }).join('') || '<p class="sub">No assignments for your courses yet.</p>';
  });

  box.onclick = (e) => {
    const b = e.target.closest('button');
    if (b?.dataset.file) {
      const s = handedIn.get(assignments[b.dataset.file].id);
      download(`/api/assignments/submissions/${s.id}/file`, s.originalFileName);
    }
    if (b?.dataset.submit) {
      const a = assignments[b.dataset.submit];
      const d = formDialog({
        title: `Hand in: ${a.title}`, button: 'Hand in',
        note: handedIn.has(a.id) ? 'This replaces the file you handed in before.' : '',
        fields: [{ name: 'file', label: 'File', type: 'file', required: true, hint: 'PDF, Word, PowerPoint, Excel, text, image, zip, .java or .py',
          accept: '.pdf,.doc,.docx,.txt,.zip,.png,.jpg,.jpeg,.ppt,.pptx,.xls,.xlsx,.java,.py,.md' }],
        onSave: async () => {
          const body = new FormData();
          body.append('file', d.querySelector('[type=file]').files[0]);
          await api(`/api/assignments/${a.id}/submissions`, { method: 'POST', body });
          toast('Assignment handed in');
          await load();
        }
      });
    }
  };
  await load();
}

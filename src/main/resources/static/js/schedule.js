// The weekly timetable (admin) and the exams (admin: every course, teacher: only their own courses).

const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'].map(d => [d, nice(d)]);
const clock = (t) => String(t ?? '').slice(0, 5); // 09:00:00 becomes 09:00
const timeRange = (r) => `<span class="nowrap">${esc(clock(r.startTime))} - ${esc(clock(r.endTime))}</span>`;

/** For endpoints that return the whole list at once: cuts out the page that is shown. */
function onePage(all, params) {
  const page = Number(params.get('page')), size = Number(params.get('size'));
  return { content: all.slice(page * size, (page + 1) * size), totalPages: Math.ceil(all.length / size), totalElements: all.length };
}

/** Checks the two times before saving, so the message appears next to the field. */
const timesThen = (save) => async (values) => {
  if (values.startTime >= values.endTime) {
    const err = new Error('Please correct the times.');
    err.fields = { endTime: 'Must be later than the start time' };
    throw err;
  }
  await save(values);
};

// ---------- timetable

async function timetablePage(view) {
  const [classes, courses, teachers] = await Promise.all([getAll('/api/classes'), getAll('/api/courses'), getAll('/api/teachers')]);
  const courseById = new Map(courses.map(c => [String(c.id), c]));
  const edit = (row) => {
    // Empty means "whoever teaches the course", which is also what the server uses.
    const teacher = row && row.teacherId !== courseById.get(String(row.courseId))?.teacherId ? row.teacherId : '';
    const d = formDialog({
      title: row ? 'Edit lesson' : 'Add lesson', note: 'A lesson repeats every week. The class, the teacher and the room can each have only one lesson at a time.',
      fields: [
        { name: 'courseId', label: 'Course', required: true, value: row?.courseId, options: choose('Choose a course', courses, c => `${c.code} ${c.title}`) },
        { name: 'classId', label: 'Class', required: true, value: row?.classId, options: choose('Choose a class', classes, c => c.name) },
        { name: 'dayOfWeek', label: 'Day', required: true, value: row?.dayOfWeek ?? 'MONDAY', options: DAYS },
        { name: 'teacherId', label: 'Teacher', value: teacher, options: choose("The course's teacher", teachers, t => t.fullName) },
        { name: 'startTime', label: 'Starts', type: 'time', required: true, value: clock(row?.startTime) },
        { name: 'endTime', label: 'Ends', type: 'time', required: true, value: clock(row?.endTime) },
        { name: 'room', label: 'Room', maxlength: 30, value: row?.room, hint: "Leave empty to use the class's own room" }],
      onSave: timesThen(saver('Lesson', '/api/timetable', row, () => reload()))
    });
    // Another course usually means another class and teacher.
    const { courseId, classId, teacherId } = d.querySelector('form').elements;
    courseId.onchange = () => {
      classId.value = courseById.get(courseId.value)?.classId ?? classId.value;
      teacherId.value = '';
    };
  };
  const reload = listPage(view, {
    title: 'Timetable', add: { label: 'Add lesson', run: () => edit() },
    filters: [{ name: 'classId', label: 'All classes', options: classes.map(c => [c.id, c.name]) },
      { name: 'teacherId', label: 'All teachers', options: teachers.map(t => [t.id, t.fullName]) },
      { name: 'day', label: 'All days', options: DAYS }],
    load: async (params) => {
      const is = (name, value) => !params.get(name) || params.get(name) === String(value);
      return onePage((await getJson('/api/timetable')).filter(t =>
        is('classId', t.classId) && is('teacherId', t.teacherId) && is('day', t.dayOfWeek)), params);
    },
    empty: 'No lessons found.',
    columns: [['Day', t => esc(nice(t.dayOfWeek))], ['Time', timeRange], ['Class', t => esc(t.className)],
      ['Course', t => esc(`${t.courseCode} ${t.courseTitle}`)], ['Teacher', t => esc(t.teacherName ?? '-')], ['Room', t => esc(t.room ?? '-')]],
    actions: [{ label: 'Edit', run: edit },
      deleteButton('Lesson', '/api/timetable', t => `${t.courseCode} on ${nice(t.dayOfWeek)} at ${clock(t.startTime)}`,
        'This takes the lesson out of the weekly timetable.', () => reload())]
  });
}

// ---------- exams

async function examsPage(view) {
  const admin = currentUser().role === 'ADMIN';
  const courses = admin ? await getAll('/api/courses') : await myCourses();
  if (!admin && !courses.length) { view.innerHTML = noCourses; return; }
  const edit = (row) => formDialog({
    title: row ? 'Edit exam' : 'Add exam', note: 'A class can sit only one exam at a time, and a room can hold only one.',
    fields: [
      { name: 'courseId', label: 'Course', required: true, value: row?.courseId, options: choose('Choose a course', courses, c => `${c.code} ${c.title}`) },
      { name: 'title', label: 'Title', required: true, maxlength: 120, value: row?.title },
      { name: 'examDate', label: 'Date', type: 'date', required: true, value: row?.examDate },
      { name: 'room', label: 'Room', maxlength: 30, value: row?.room },
      { name: 'startTime', label: 'Starts', type: 'time', required: true, value: clock(row?.startTime) },
      { name: 'endTime', label: 'Ends', type: 'time', required: true, value: clock(row?.endTime) },
      { name: 'maxMarks', label: 'Maximum marks', type: 'number', required: true, min: 1, value: row?.maxMarks ?? 100 }],
    onSave: timesThen(saver('Exam', '/api/exams', row, () => reload()))
  });
  const reload = listPage(view, {
    title: 'Exams', add: { label: 'Add exam', run: () => edit() },
    filters: [{ name: 'courseId', label: admin ? 'All courses' : 'All my courses', options: courses.map(c => [c.id, c.code]) }],
    load: async (params) => {
      const mine = new Set(courses.map(c => c.id)), course = params.get('courseId');
      return onePage((await getJson('/api/exams' + (course ? '?courseId=' + course : ''))).filter(e => admin || mine.has(e.courseId)), params);
    },
    empty: 'No exams yet.',
    columns: [['Date', e => day(e.examDate)], ['Time', timeRange], ['Course', e => esc(e.courseCode)], ['Title', e => esc(e.title)],
      ['Room', e => esc(e.room ?? '-')], ['Marks', e => e.maxMarks]],
    actions: [{ label: 'Edit', run: edit },
      deleteButton('Exam', '/api/exams', e => `${e.courseCode} ${e.title}`, 'This takes the exam off the schedule. It cannot be undone.', () => reload())]
  });
}

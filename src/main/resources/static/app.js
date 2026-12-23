// Starts the page: signs the user in, keeps the JWT in sessionStorage, and shows the tabs for their role.
// The pages themselves are in the js folder.

const PAGES = {
  ADMIN: [['Dashboard', dashboardPage], ['Students', studentsPage], ['Teachers', teachersPage], ['Courses', coursesPage],
    ['Classes', classesPage], ['Timetable', timetablePage], ['Exams', examsPage], ['Accounts', accountsPage], ['Fees', feesPage]],
  TEACHER: [['Dashboard', dashboardPage], ['Grades', gradesPage], ['Attendance', attendancePage], ['Assignments', assignmentsPage],
    ['Exams', examsPage]],
  STUDENT: [['My record', recordPage], ['Timetable and exams', mySchedulePage],
    ['Assignments', studentAssignmentsPage]],
  PARENT: [['My children', recordPage], ['Timetable and exams', mySchedulePage]]
};

const currentUser = () => JSON.parse(sessionStorage.getItem('user') || 'null');

$('login-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  $('login-error').textContent = '';
  try {
    const res = await send('POST', '/api/auth/login', { username: $('username').value, password: $('password').value });
    const data = await res.json();
    sessionStorage.setItem('token', data.token);
    sessionStorage.setItem('user', JSON.stringify(data));
    start();
  } catch (err) { $('login-error').textContent = err.message; }
});

function start() {
  const user = currentUser();
  if (!user) return;
  $('login-view').hidden = true;
  $('who').innerHTML = `${esc(user.fullName)} (${esc(nice(user.role))}) <button id="logout">Sign out</button>`;
  $('logout').onclick = () => leavePage(logout);
  const pages = PAGES[user.role];
  $('tabs').hidden = pages.length < 2;
  $('tabs').innerHTML = pages.map(([name], i) => `<button type="button" data-tab="${i}">${name}</button>`).join('');
  $('tabs').onclick = (e) => { const b = e.target.closest('[data-tab]'); if (b) leavePage(() => showPage(Number(b.dataset.tab))); };
  // After a refresh (F5), stay on the same tab.
  const last = Number(sessionStorage.getItem('tab'));
  showPage(pages[last] ? last : 0);
}

function showPage(index) {
  sessionStorage.setItem('tab', index);
  $('tabs').querySelectorAll('button').forEach((b, i) => {
    if (i === index) b.setAttribute('aria-current', 'page'); else b.removeAttribute('aria-current');
  });
  // Every page gets its own new box, so a slow answer for the previous page cannot overwrite this one.
  const view = document.createElement('div');
  $('view').replaceChildren(view);
  fill(view, () => PAGES[currentUser().role][index][1](view));
}

start();

// Dashboard page (ADMIN and TEACHER): number tiles, charts, at-risk students, CSV downloads.
// Each chart shows one series, so it uses one color (series-1), with tooltips and a table view.

function chartOptions(yMax) {
  const text = css('--text-secondary'), grid = css('--border');
  return {
    responsive: true, maintainAspectRatio: false,
    plugins: { legend: { display: false }, tooltip: { intersect: false, mode: 'index' } },
    scales: {
      x: { ticks: { color: text }, grid: { display: false } },
      y: { beginAtZero: true, max: yMax, ticks: { color: text }, grid: { color: grid } }
    }
  };
}
function drawChart(id, config) {
  Chart.getChart(id)?.destroy(); // the page can be opened more than once
  new Chart($(id), config);
}
function barChart(id, labels, values, yMax) {
  drawChart(id, { type: 'bar',
    data: { labels, datasets: [{ data: values, backgroundColor: css('--series-1'), borderRadius: 4, maxBarThickness: 36 }] },
    options: chartOptions(yMax) });
}

async function dashboardPage(view) {
  view.append($('dashboard-template').content.cloneNode(true));
  if (currentUser().role !== 'ADMIN') view.querySelector('[data-csv="fees.csv"]').remove();
  view.querySelectorAll('[data-csv]').forEach(b => { b.onclick = () => download('/api/reports/' + b.dataset.csv, b.dataset.csv); });

  const [s, dist, trend, gpa, risk, alerts] = await Promise.all([
    getJson('/api/dashboard/summary'), getJson('/api/dashboard/grade-distribution'),
    getJson('/api/dashboard/attendance-trend?days=30'), getJson('/api/dashboard/gpa-by-class'),
    getJson('/api/dashboard/at-risk'), getJson('/api/attendance/alerts')]);
  if (!view.isConnected) return; // another page was opened while loading

  const tiles = [['Students', s.totalStudents], ['Teachers', s.totalTeachers], ['Courses', s.totalCourses],
    ['Classes', s.totalClasses], ['Average GPA', s.averageGpa.toFixed(2)], ['Attendance', s.averageAttendance.toFixed(1) + '%'],
    ['At-risk students', s.atRiskStudents], ['Fees collected', money(s.feesCollected)], ['Fees outstanding', money(s.feesOutstanding)]];
  $('tiles').innerHTML = tiles.map(([l, v]) => `<div class="tile"><div class="label">${l}</div><div class="value">${v}</div></div>`).join('');

  barChart('gradeChart', Object.keys(dist), Object.values(dist));
  $('gradeTable').innerHTML = table(['Grade', 'Count'], Object.entries(dist));

  drawChart('attendanceChart', { type: 'line',
    data: { labels: trend.map(p => p.date), datasets: [{ data: trend.map(p => p.rate), borderColor: css('--series-1'),
      backgroundColor: css('--series-1'), borderWidth: 2, pointRadius: 3, pointHoverRadius: 5, tension: 0.2 }] },
    options: chartOptions(100) });
  $('attendanceTable').innerHTML = table(['Date', 'Rate %', 'Records'], trend.map(p => [p.date, p.rate, p.records]));

  barChart('gpaChart', Object.keys(gpa), Object.values(gpa), 4);
  $('gpaTable').innerHTML = table(['Class', 'Average GPA'], Object.entries(gpa).map(([c, g]) => [esc(c), g]));

  $('riskTable').innerHTML = table(['Student', 'Class', 'GPA', 'Attendance %', 'Risk', 'Reasons', ''],
    risk.map(r => [esc(r.studentName) + ' <span class="sub">' + esc(r.studentNumber) + '</span>', esc(r.className), r.gpa,
      r.attendancePercentage, `<span class="badge ${r.riskLevel}">${r.riskLevel}</span>`, esc(r.reasons.join('; ')),
      `<button class="small" data-card="${r.studentId}">Report card</button>`]));
  $('alertTable').innerHTML = table(['Student', 'Present', 'Late', 'Absent', 'Excused', 'Attendance %'],
    alerts.map(a => [esc(a.studentName), a.present, a.late, a.absent, a.excused, a.percentage]));
  bindReportCards(view);
}

function bindReportCards(box) {
  box.querySelectorAll('[data-card]').forEach(b => {
    b.onclick = () => download('/api/reports/report-card/' + b.dataset.card, `report-card-${b.dataset.card}.pdf`);
  });
}

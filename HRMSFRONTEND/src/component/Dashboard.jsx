import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import './Dashboard.css';

const DB_API = import.meta.env.VITE_API_BASE_URL || '';
const PAYROLL_API = import.meta.env.VITE_PAYROLL_API_BASE_URL || '';
const localToday = new Date();
const today = `${localToday.getFullYear()}-${String(localToday.getMonth() + 1).padStart(2, '0')}-${String(localToday.getDate()).padStart(2, '0')}`;
const currentMonth = new Date().getMonth() + 1;
const currentYear = new Date().getFullYear();

async function request(base, path, options = {}) {
  const token = sessionStorage.getItem('hrmsToken');
  const response = await fetch(`${base}${path}`, {
    ...options,
    headers: {
      ...(options.body ? { 'Content-Type': 'application/json' } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...options.headers,
    },
  });
  const text = await response.text();
  let body = text;
  try { body = text ? JSON.parse(text) : null; } catch { /* Plain-text service response. */ }
  if (!response.ok) {
    const error = new Error(typeof body === 'string' && body ? body : body?.message || body?.error || `Request failed (${response.status})`);
    error.status = response.status;
    throw error;
  }
  return body;
}

function Field({ label, children }) {
  return <label className="console-field"><span>{label}</span>{children}</label>;
}

function Notice({ value, error }) {
  return value ? <div className={`console-notice${error ? ' console-notice--error' : ''}`} role={error ? 'alert' : 'status'}>{value}</div> : null;
}

function Dashboard() {
  const navigate = useNavigate();
  const [page, setPage] = useState('overview');
  const [notice, setNotice] = useState('');
  const [noticeError, setNoticeError] = useState(false);
  const [employees, setEmployees] = useState([]);
  const [directoryError, setDirectoryError] = useState('');
  const [employeeSearch, setEmployeeSearch] = useState('');
  const [employeeRecord, setEmployeeRecord] = useState(null);
  const [employeeForm, setEmployeeForm] = useState({ empId: '', empName: '', designation: '', stack: '', password: '' });
  const [attendanceForm, setAttendanceForm] = useState({ empId: '', attendancedate: today, inTime: '09:00', outTime: '18:00', comment: 'Present' });
  const [monthlyForm, setMonthlyForm] = useState({ empId: '', month: String(currentMonth), year: String(currentYear) });
  const [monthlyAttendance, setMonthlyAttendance] = useState(null);
  const [salaryForm, setSalaryForm] = useState({ employeeId: '', basicSalary: '', hra: '0', otherAllowance: '0', pf: '0', esi: '0' });
  const [salarySearch, setSalarySearch] = useState('');
  const [salaryResult, setSalaryResult] = useState(null);
  const [payrollForm, setPayrollForm] = useState({ employeeId: '', month: String(currentMonth), year: String(currentYear), totalWorkingDays: '22', presentDays: '0' });
  const [payrollHistoryId, setPayrollHistoryId] = useState('');
  const [payrollHistory, setPayrollHistory] = useState(null);
  const [payrollResult, setPayrollResult] = useState(null);
  const [busy, setBusy] = useState(false);

  const employee = useMemo(() => {
    try { return JSON.parse(sessionStorage.getItem('hrmsEmployee') || 'null'); } catch { return null; }
  }, []);

  const showNotice = (message, isError = false) => {
    setNotice(typeof message === 'string' ? message : JSON.stringify(message, null, 2));
    setNoticeError(isError);
  };

  const signOut = useCallback((noticeMessage) => {
    sessionStorage.removeItem('hrmsToken');
    sessionStorage.removeItem('hrmsEmployee');
    navigate('/Login', {
      replace: true,
      ...(typeof noticeMessage === 'string' ? { state: { notice: noticeMessage } } : {}),
    });
  }, [navigate]);

  const loadEmployees = useCallback(async () => {
    try {
      const rows = await request(DB_API, '/api/v1/user/all');
      setEmployees(Array.isArray(rows) ? rows : []);
      setDirectoryError('');
    } catch (error) {
      if (error.status === 401) {
        signOut('Your session expired. Please sign in again.');
        return;
      }
      setEmployees([]);
      setDirectoryError(error.message);
    }
  }, [signOut]);

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const rows = await request(DB_API, '/api/v1/user/all');
        if (!active) return;
        setEmployees(Array.isArray(rows) ? rows : []);
        setDirectoryError('');
      } catch (error) {
        if (!active) return;
        if (error.status === 401) {
          signOut('Your session expired. Please sign in again.');
          return;
        }
        setEmployees([]);
        setDirectoryError(error.message);
      }
    })();
    return () => { active = false; };
  }, [signOut]);

  const run = async (operation) => {
    setBusy(true);
    setNotice('');
    setNoticeError(false);
    try { await operation(); }
    catch (error) {
      if (error.status === 401) {
        signOut('Your session expired. Please sign in again.');
        return;
      }
      showNotice(error.message || 'The service request failed.', true);
    }
    finally { setBusy(false); }
  };

  const findEmployee = () => run(async () => {
    const found = await request(DB_API, `/api/v1/user/findbyid/${encodeURIComponent(employeeSearch)}`);
    setEmployeeRecord(found);
    setEmployeeForm({ empId: found.empId ?? '', empName: found.empName ?? '', designation: found.designation ?? '', stack: found.stack ?? '', password: '' });
    showNotice('Employee record loaded.');
  });

  const saveEmployee = (event) => {
    event.preventDefault();
    run(async () => {
      const isEdit = Boolean(employeeRecord);
      const payload = { ...employeeForm, empId: Number(employeeForm.empId) };
      const result = await request(DB_API, isEdit ? `/api/v1/user/updatebyid/${encodeURIComponent(employeeRecord.empId)}` : '/api/v1/user/addemp', {
        method: isEdit ? 'PUT' : 'POST', body: JSON.stringify(payload),
      });
      setEmployeeRecord(null);
      setEmployeeForm({ empId: '', empName: '', designation: '', stack: '', password: '' });
      await loadEmployees();
      showNotice(result || (isEdit ? 'Employee updated.' : 'Employee created.'));
    });
  };

  const deleteEmployee = () => {
    if (!employeeRecord || !window.confirm(`Delete employee ${employeeRecord.empId}?`)) return;
    run(async () => {
      const result = await request(DB_API, `/api/v1/user/deletebyid/${encodeURIComponent(employeeRecord.empId)}`, { method: 'DELETE' });
      setEmployeeRecord(null);
      setEmployeeSearch('');
      await loadEmployees();
      showNotice(result || 'Employee deleted.');
    });
  };

  const markAttendance = (event) => {
    event.preventDefault();
    run(async () => {
      const result = await request(DB_API, '/api/v1/user/attendance/markattendance', {
        method: 'POST',
        body: JSON.stringify({
          employee: { empId: Number(attendanceForm.empId) },
          attendancedate: attendanceForm.attendancedate,
          inTime: attendanceForm.inTime,
          outTime: attendanceForm.outTime,
          comment: attendanceForm.comment,
        }),
      });
      showNotice(result || 'Attendance saved.');
    });
  };

  const findMonthlyAttendance = (event) => {
    event.preventDefault();
    run(async () => {
      const query = new URLSearchParams({ month: monthlyForm.month, year: monthlyForm.year });
      const result = await request(DB_API, `/api/v1/attendance/employee/${encodeURIComponent(monthlyForm.empId)}/monthly?${query}`);
      setMonthlyAttendance(result);
      showNotice('Monthly attendance loaded.');
    });
  };

  const saveSalaryStructure = (event) => {
    event.preventDefault();
    run(async () => {
      const result = await request(PAYROLL_API, '/api/payroll/structure', {
        method: 'POST',
        body: JSON.stringify({
          employeeId: Number(salaryForm.employeeId), basicSalary: Number(salaryForm.basicSalary),
          hra: Number(salaryForm.hra), otherAllowance: Number(salaryForm.otherAllowance),
          pf: Number(salaryForm.pf), esi: Number(salaryForm.esi),
        }),
      });
      setSalaryResult(result);
      showNotice('Salary structure saved.');
    });
  };

  const findSalaryStructure = (event) => {
    event.preventDefault();
    run(async () => {
      const result = await request(PAYROLL_API, `/api/payroll/structure/${encodeURIComponent(salarySearch)}`);
      setSalaryResult(result);
      showNotice('Salary structure loaded.');
    });
  };

  const calculatePayroll = (fromAttendance) => (event) => {
    event.preventDefault();
    run(async () => {
      const params = new URLSearchParams({
        month: payrollForm.month, year: payrollForm.year, totalWorkingDays: payrollForm.totalWorkingDays,
      });
      const path = fromAttendance
        ? `/api/payroll/calculate-from-attendance?${new URLSearchParams({ ...Object.fromEntries(params), empId: payrollForm.employeeId })}`
        : `/api/payroll/calculate?${new URLSearchParams({ ...Object.fromEntries(params), employeeId: payrollForm.employeeId, presentDays: payrollForm.presentDays })}`;
      const result = await request(PAYROLL_API, path, { method: 'POST' });
      setPayrollResult(result);
      showNotice('Payroll calculated and saved.');
    });
  };

  const loadPayrollHistory = (event) => {
    event.preventDefault();
    run(async () => {
      const result = await request(PAYROLL_API, `/api/payroll/history/${encodeURIComponent(payrollHistoryId)}`);
      setPayrollHistory(Array.isArray(result) ? result : []);
      showNotice('Payroll history loaded.');
    });
  };

  const pages = {
    overview: ['Overview', 'A quick view of your people operations workspace.'],
    employees: ['Employees', 'Create, find, update, and remove employee records.'],
    attendance: ['Attendance', 'Record a workday and review monthly attendance totals.'],
    salary: ['Salary structures', 'Set compensation components and retrieve saved structures.'],
    payroll: ['Payroll', 'Calculate payroll from attendance or entered totals, and review history.'],
  };
  const nav = [
    ['overview', '▦', 'Overview'], ['employees', '♙', 'Employees'], ['attendance', '◷', 'Attendance'],
    ['salary', '▤', 'Salary structures'], ['payroll', '₹', 'Payroll'],
  ];
  const visibleEmployees = employees.filter((item) => `${item.empId} ${item.empName} ${item.designation}`.toLowerCase().includes(employeeSearch.toLowerCase()));

  return (
    <main className="hrms-dashboard hrms-console">
      <aside className="dashboard-sidebar console-sidebar">
        <Link className="dashboard-brand" to="/Dashboard"><span className="dashboard-brand__mark">✳</span><span>peoplework<span>.</span></span></Link>
        <div className="dashboard-sidebar__section">WORKSPACE</div>
        <nav className="dashboard-nav" aria-label="Main navigation">
          {nav.map(([key, icon, label]) => <button key={key} type="button" onClick={() => { setPage(key); setNotice(''); }} className={`dashboard-nav__item${page === key ? ' dashboard-nav__item--active' : ''}`}><span aria-hidden="true">{icon}</span>{label}</button>)}
        </nav>
        <div className="console-sidebar__service"><span>HRMS / MICROSERVICES</span><strong>Gateway · 8030</strong></div>
        <div className="dashboard-sidebar__bottom"><span className="dashboard-sidebar__avatar">{(employee?.empName || 'HR').slice(0, 2).toUpperCase()}</span><div className="dashboard-sidebar__identity"><strong>{employee?.empName || 'HR Admin'}</strong><span>Workspace session</span></div></div>
      </aside>

      <section className="dashboard-main">
        <header className="dashboard-topbar"><div className="dashboard-breadcrumb">Workspace <span>/</span> {pages[page][0]}</div><button type="button" className="dashboard-signout" onClick={signOut}>↪ Sign out</button></header>
        <div className="console-content">
          <div className="console-page-heading"><span className="dashboard-eyebrow">PEOPLE OPERATIONS</span><h1>{pages[page][0]}</h1><p>{pages[page][1]}</p></div>
          <Notice value={notice} error={noticeError} />

          {page === 'overview' && <>
            <div className="console-stat-grid">
              <article className="console-stat"><span>EMPLOYEE DIRECTORY</span><strong>{employees.length || '—'}</strong><small>{employees.length ? 'Active employee records' : 'Directory endpoint needed'}</small></article>
              <article className="console-stat"><span>ATTENDANCE</span><strong>Daily</strong><small>Record and review monthly totals</small></article>
              <article className="console-stat"><span>PAYROLL</span><strong>Monthly</strong><small>Calculate and review payroll history</small></article>
            </div>
            <div className="console-overview-grid">{nav.slice(1).map(([key, icon, title]) => <button type="button" className="console-shortcut" key={key} onClick={() => setPage(key)}><span>{icon}</span><strong>{title}</strong><small>{pages[key][1]}</small><b>Open section →</b></button>)}</div>
          </>}

          {page === 'employees' && <div className="console-columns">
            <section className="console-card"><h2>{employeeRecord ? 'Edit employee' : 'Add employee'}</h2><p>Create an employee account or update the selected record.</p>
              <form className="console-form" onSubmit={saveEmployee}>
                <Field label="Employee ID"><input type="number" min="1" required disabled={Boolean(employeeRecord)} value={employeeForm.empId} onChange={(e) => setEmployeeForm({ ...employeeForm, empId: e.target.value })} /></Field>
                <Field label="Full name"><input required value={employeeForm.empName} onChange={(e) => setEmployeeForm({ ...employeeForm, empName: e.target.value })} /></Field>
                <Field label="Designation"><input required value={employeeForm.designation} onChange={(e) => setEmployeeForm({ ...employeeForm, designation: e.target.value })} /></Field>
                <Field label="Stack / team"><input required value={employeeForm.stack} onChange={(e) => setEmployeeForm({ ...employeeForm, stack: e.target.value })} /></Field>
                {!employeeRecord && <Field label="Initial password"><input type="password" required value={employeeForm.password} onChange={(e) => setEmployeeForm({ ...employeeForm, password: e.target.value })} /></Field>}
                <div className="console-actions"><button className="console-primary" disabled={busy}>{busy ? 'Saving…' : employeeRecord ? 'Save changes' : 'Create employee'}</button>{employeeRecord && <button type="button" className="console-secondary" onClick={() => setEmployeeRecord(null)}>Cancel</button>}</div>
                {employeeRecord && <button type="button" className="console-danger" onClick={deleteEmployee}>Delete this employee</button>}
              </form>
            </section>
            <section className="console-card"><h2>Employee directory</h2><p>Search by employee ID, name, or designation.</p>
              <div className="console-search"><input aria-label="Search employees" placeholder="Search employees" value={employeeSearch} onChange={(e) => setEmployeeSearch(e.target.value)} /><button type="button" className="console-secondary" onClick={loadEmployees}>Refresh</button></div>
              <div className="console-table-wrap"><table className="console-table"><thead><tr><th>ID</th><th>Name</th><th>Designation</th><th>Team / stack</th><th /></tr></thead><tbody>{visibleEmployees.map((item) => <tr key={item.empId}><td>{item.empId}</td><td>{item.empName}</td><td>{item.designation}</td><td>{item.stack}</td><td><button type="button" className="console-link" onClick={() => { setEmployeeSearch(String(item.empId)); setEmployeeRecord(item); setEmployeeForm({ empId: item.empId, empName: item.empName, designation: item.designation, stack: item.stack, password: '' }); }}>Edit</button></td></tr>)}</tbody></table></div>
              {!employees.length && <div className="console-empty">{directoryError ? `Directory listing is not available (${directoryError}). You can still find records by ID.` : 'No employee records to show.'}<div className="console-search"><input type="number" placeholder="Employee ID" value={employeeSearch} onChange={(e) => setEmployeeSearch(e.target.value)} /><button type="button" className="console-primary" disabled={!employeeSearch || busy} onClick={findEmployee}>Find</button></div></div>}
            </section>
          </div>}

          {page === 'attendance' && <div className="console-columns">
            <section className="console-card"><h2>Record attendance</h2><p>Enter the employee, workday, and check-in / check-out times.</p>
              <form className="console-form" onSubmit={markAttendance}>
                <Field label="Employee ID"><input type="number" min="1" required value={attendanceForm.empId} onChange={(e) => setAttendanceForm({ ...attendanceForm, empId: e.target.value })} /></Field>
                <Field label="Attendance date"><input type="date" required value={attendanceForm.attendancedate} onChange={(e) => setAttendanceForm({ ...attendanceForm, attendancedate: e.target.value })} /></Field>
                <Field label="Check-in"><input type="time" required value={attendanceForm.inTime} onChange={(e) => setAttendanceForm({ ...attendanceForm, inTime: e.target.value })} /></Field>
                <Field label="Check-out"><input type="time" value={attendanceForm.outTime} onChange={(e) => setAttendanceForm({ ...attendanceForm, outTime: e.target.value })} /></Field>
                <Field label="Comment"><input value={attendanceForm.comment} onChange={(e) => setAttendanceForm({ ...attendanceForm, comment: e.target.value })} /></Field>
                <button className="console-primary" disabled={busy}>{busy ? 'Saving…' : 'Save attendance'}</button>
              </form>
            </section>
            <section className="console-card"><h2>Monthly attendance</h2><p>View present-day totals for a selected employee and month.</p>
              <form className="console-form" onSubmit={findMonthlyAttendance}>
                <Field label="Employee ID"><input type="number" min="1" required value={monthlyForm.empId} onChange={(e) => setMonthlyForm({ ...monthlyForm, empId: e.target.value })} /></Field>
                <Field label="Month (1–12)"><input type="number" min="1" max="12" required value={monthlyForm.month} onChange={(e) => setMonthlyForm({ ...monthlyForm, month: e.target.value })} /></Field>
                <Field label="Year"><input type="number" min="2000" required value={monthlyForm.year} onChange={(e) => setMonthlyForm({ ...monthlyForm, year: e.target.value })} /></Field>
                <button className="console-primary" disabled={busy}>View attendance</button>
              </form>
              {monthlyAttendance && <div className="console-result"><strong>Monthly total</strong><pre>{JSON.stringify(monthlyAttendance, null, 2)}</pre></div>}
            </section>
          </div>}

          {page === 'salary' && <div className="console-columns">
            <section className="console-card"><h2>Create salary structure</h2><p>Set basic salary, allowances, and deductions in INR.</p>
              <form className="console-form" onSubmit={saveSalaryStructure}>
                <Field label="Employee ID"><input type="number" min="1" required value={salaryForm.employeeId} onChange={(e) => setSalaryForm({ ...salaryForm, employeeId: e.target.value })} /></Field>
                {['basicSalary', 'hra', 'otherAllowance', 'pf', 'esi'].map((field) => <Field key={field} label={`${{ basicSalary: 'Basic salary', hra: 'HRA', otherAllowance: 'Other allowance', pf: 'PF', esi: 'ESI' }[field]} (₹)`}><input type="number" min="0" step="0.01" required value={salaryForm[field]} onChange={(e) => setSalaryForm({ ...salaryForm, [field]: e.target.value })} /></Field>)}
                <button className="console-primary" disabled={busy}>{busy ? 'Saving…' : 'Save structure'}</button>
              </form>
            </section>
            <section className="console-card"><h2>Find salary structure</h2><p>Retrieve the saved compensation breakdown for an employee.</p>
              <form className="console-form" onSubmit={findSalaryStructure}><Field label="Employee ID"><input type="number" min="1" required value={salarySearch} onChange={(e) => setSalarySearch(e.target.value)} /></Field><button className="console-primary" disabled={busy}>View structure</button></form>
              {salaryResult && <div className="console-result"><pre>{JSON.stringify(salaryResult, null, 2)}</pre></div>}
            </section>
          </div>}

          {page === 'payroll' && <>
            <div className="console-callout">Use the actual number of working days for the selected month. The payroll service rejects duplicate payroll periods and negative net pay.</div>
            <div className="console-columns">
              <section className="console-card"><h2>Calculate from attendance</h2><p>Fetch present days from the attendance service automatically.</p>
                <form className="console-form" onSubmit={calculatePayroll(true)}>
                  <Field label="Employee ID"><input type="number" min="1" required value={payrollForm.employeeId} onChange={(e) => setPayrollForm({ ...payrollForm, employeeId: e.target.value })} /></Field>
                  <Field label="Month (1–12)"><input type="number" min="1" max="12" required value={payrollForm.month} onChange={(e) => setPayrollForm({ ...payrollForm, month: e.target.value })} /></Field>
                  <Field label="Year"><input type="number" min="2000" required value={payrollForm.year} onChange={(e) => setPayrollForm({ ...payrollForm, year: e.target.value })} /></Field>
                  <Field label="Total working days"><input type="number" min="1" required value={payrollForm.totalWorkingDays} onChange={(e) => setPayrollForm({ ...payrollForm, totalWorkingDays: e.target.value })} /></Field>
                  <button className="console-primary" disabled={busy}>Calculate payroll</button>
                </form>
              </section>
              <section className="console-card"><h2>Manual calculation</h2><p>Calculate using an explicitly entered present-day count.</p>
                <form className="console-form" onSubmit={calculatePayroll(false)}>
                  <Field label="Employee ID"><input type="number" min="1" required value={payrollForm.employeeId} onChange={(e) => setPayrollForm({ ...payrollForm, employeeId: e.target.value })} /></Field>
                  <Field label="Month (1–12)"><input type="number" min="1" max="12" required value={payrollForm.month} onChange={(e) => setPayrollForm({ ...payrollForm, month: e.target.value })} /></Field>
                  <Field label="Year"><input type="number" min="2000" required value={payrollForm.year} onChange={(e) => setPayrollForm({ ...payrollForm, year: e.target.value })} /></Field>
                  <Field label="Total working days"><input type="number" min="1" required value={payrollForm.totalWorkingDays} onChange={(e) => setPayrollForm({ ...payrollForm, totalWorkingDays: e.target.value })} /></Field>
                  <Field label="Present days"><input type="number" min="0" max={payrollForm.totalWorkingDays} required value={payrollForm.presentDays} onChange={(e) => setPayrollForm({ ...payrollForm, presentDays: e.target.value })} /></Field>
                  <button className="console-primary" disabled={busy}>Calculate manually</button>
                </form>
              </section>
            </div>
            {payrollResult && <section className="console-card console-result-card"><h2>Calculation result</h2><pre>{JSON.stringify(payrollResult, null, 2)}</pre></section>}
            <section className="console-card console-history-card"><h2>Payroll history</h2><p>Retrieve saved payroll records for an employee.</p>
              <form className="console-search" onSubmit={loadPayrollHistory}><input aria-label="Employee ID for payroll history" type="number" min="1" required placeholder="Employee ID" value={payrollHistoryId} onChange={(e) => setPayrollHistoryId(e.target.value)} /><button className="console-primary" disabled={busy}>View history</button></form>
              {payrollHistory && (payrollHistory.length ? <div className="console-table-wrap"><table className="console-table"><thead><tr><th>Period</th><th>Present</th><th>Gross</th><th>Deduction</th><th>Net</th></tr></thead><tbody>{payrollHistory.map((item) => <tr key={item.id}><td>{item.month}/{item.year}</td><td>{item.presentDays}/{item.totalWorkingDays}</td><td>₹{item.grossSalary}</td><td>₹{item.absentDeduction} + PF/ESI</td><td><strong>₹{item.netSalary}</strong></td></tr>)}</tbody></table></div> : <div className="console-empty">No payroll records were found.</div>)}
            </section>
          </>}

          <footer className="dashboard-footer">PEOPLEWORK <span>·</span> HR MANAGEMENT WORKSPACE</footer>
        </div>
      </section>
    </main>
  );
}

export default Dashboard;

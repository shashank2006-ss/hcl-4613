import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import './Login.css';
import './Registration.css';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '';

const EMPTY_FORM = {
  empId: '',
  empName: '',
  designation: '',
  stack: '',
  password: '',
  confirmPassword: '',
};

function Registration() {
  const navigate = useNavigate();
  const [form, setForm] = useState(EMPTY_FORM);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleChange = (event) => {
    setForm((current) => ({ ...current, [event.target.name]: event.target.value }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError('');

    if (form.password !== form.confirmPassword) {
      setError('The passwords do not match.');
      return;
    }

    setLoading(true);
    try {
      const response = await fetch(`${API_BASE_URL}/api/v1/user/register`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          empId: Number(form.empId),
          empName: form.empName.trim(),
          designation: form.designation.trim(),
          stack: form.stack.trim(),
          password: form.password,
        }),
      });
      const message = await response.text();

      // The current backend returns duplicate-ID errors as HTTP 200 text.
      if (!response.ok || !/employee is added successfully/i.test(message)) {
        throw new Error(message || `Registration failed (${response.status})`);
      }

      navigate('/Login', {
        replace: true,
        state: { notice: `Account created. Sign in with admission number ${form.empId}.` },
      });
    } catch (requestError) {
      setError(requestError instanceof TypeError
        ? 'Cannot reach the HRMS API gateway. Start the gateway and its registered services.'
        : requestError.message || 'Could not create your account.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="login-page registration-page">
      <section className="login-showcase" aria-label="HRMS portal">
        <div className="login-showcase__glow login-showcase__glow--one" />
        <div className="login-showcase__glow login-showcase__glow--two" />
        <div className="login-showcase__content">
          <a className="login-brand" href="/" aria-label="HRMS home">
            <span className="login-brand__mark" aria-hidden="true">
              <svg viewBox="0 0 32 32" fill="none">
                <path d="M16 4.5 27.5 11v10L16 27.5 4.5 21V11L16 4.5Z" stroke="currentColor" strokeWidth="2" />
                <path d="M11 19.5v-7l5 3.1 5-3.1v7" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
              </svg>
            </span>
            <span>HRMS<span className="login-brand__dot">.</span></span>
          </a>
          <div className="login-showcase__message">
            <span className="login-eyebrow"><span /> PEOPLE OPERATIONS</span>
            <h1>Your people.<br />Moving forward.</h1>
            <p>Create your employee account to access your HRMS workspace.</p>
            <div className="login-showcase__note">
              <span className="login-showcase__note-icon" aria-hidden="true">✦</span>
              <span>One account for your workday.</span>
            </div>
          </div>
          <div className="login-showcase__footer">A better workday starts here.</div>
        </div>
      </section>

      <section className="login-panel registration-panel">
        <div className="login-panel__inner">
          <div className="login-mobile-brand" aria-hidden="true">HRMS<span>.</span></div>
          <div className="login-heading">
            <span className="login-heading__eyebrow">GET STARTED</span>
            <h2>Create your account</h2>
            <p>Register your employee details, then sign in.</p>
          </div>

          <form className="login-form registration-form" onSubmit={handleSubmit}>
            <div className="login-field">
              <label htmlFor="registration-emp-id">Admission number / Employee ID</label>
              <div className="login-input-wrap">
                <input id="registration-emp-id" name="empId" type="number" min="1" inputMode="numeric" autoComplete="username" placeholder="Enter your employee number" value={form.empId} onChange={handleChange} required />
              </div>
            </div>
            <div className="login-field">
              <label htmlFor="registration-name">Full name</label>
              <div className="login-input-wrap">
                <input id="registration-name" name="empName" type="text" autoComplete="name" placeholder="Enter your full name" value={form.empName} onChange={handleChange} required />
              </div>
            </div>
            <div className="registration-form__split">
              <div className="login-field">
                <label htmlFor="registration-designation">Designation</label>
                <div className="login-input-wrap">
                  <input id="registration-designation" name="designation" type="text" placeholder="e.g. Developer" value={form.designation} onChange={handleChange} required />
                </div>
              </div>
              <div className="login-field">
                <label htmlFor="registration-stack">Team / Stack</label>
                <div className="login-input-wrap">
                  <input id="registration-stack" name="stack" type="text" placeholder="e.g. Engineering" value={form.stack} onChange={handleChange} required />
                </div>
              </div>
            </div>
            <div className="login-field">
              <label htmlFor="registration-password">Create password</label>
              <div className="login-input-wrap">
                <input id="registration-password" name="password" type="password" autoComplete="new-password" placeholder="Create a password" value={form.password} onChange={handleChange} required />
              </div>
            </div>
            <div className="login-field">
              <label htmlFor="registration-confirm-password">Confirm password</label>
              <div className="login-input-wrap">
                <input id="registration-confirm-password" name="confirmPassword" type="password" autoComplete="new-password" placeholder="Enter the password again" value={form.confirmPassword} onChange={handleChange} required />
              </div>
            </div>

            {error && <div className="login-error" role="alert"><span aria-hidden="true">!</span>{error}</div>}

            <button className="login-submit" type="submit" disabled={loading}>
              <span>{loading ? 'Creating account…' : 'Create account'}</span>
              {!loading && <span className="login-submit__arrow" aria-hidden="true">→</span>}
              {loading && <span className="login-spinner" aria-hidden="true" />}
            </button>
          </form>

          <p className="login-help">Already registered? <Link to="/Login">Sign in</Link></p>
          <div className="login-panel__bottom">© {new Date().getFullYear()} HRMS <span>·</span> Secure employee portal</div>
        </div>
      </section>
    </main>
  );
}

export default Registration;

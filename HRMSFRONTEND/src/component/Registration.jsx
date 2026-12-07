import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';

const API_BASE_URL = 'http://localhost:8032';

function Registration() {
  const navigate = useNavigate();
  const [employee, setEmployee] = useState({
    empId: '',
    empName: '',
    designation: '',
    stack: '',
    password: ''
  });

  const [message, setMessage] = useState('');
  const [loading, setLoading] = useState(false);

  const handleChange = (e) => {
    setEmployee({
      ...employee,
      [e.target.name]: e.target.value
    });
  };

  const sendData = async (e) => {
    e.preventDefault();
    setLoading(true);
    setMessage('');

    const employeeData = {
      empId: Number(employee.empId),
      empName: employee.empName,
      designation: employee.designation,
      stack: employee.stack,
      password: employee.password
    };

    try {
      const response = await fetch(`${API_BASE_URL}/v1/user/addemp`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify(employeeData)
      });

      const result = await response.text();

      if (!response.ok) {
        throw new Error(result || `Request failed: ${response.status}`);
      }

      if (result !== 'Employee is added successfully') {
        throw new Error(result || 'Registration failed. Please try again.');
      }

      navigate('/Login', { state: { registered: true } });
    } catch (error) {
      console.error('Registration error:', error);
      setMessage(`Registration failed: ${error.message}`);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="container mt-4">
      <h2>Employee Registration</h2>

      <form onSubmit={sendData}>
        <div className="form-group mb-3">
          <label htmlFor="empId">Employee ID / Admission number</label>
          <input
            type="number"
            className="form-control"
            id="empId"
            name="empId"
            value={employee.empId}
            onChange={handleChange}
            placeholder="Enter employee ID"
            required
          />
        </div>

        <div className="form-group mb-3">
          <label htmlFor="empName">Name</label>
          <input
            type="text"
            className="form-control"
            id="empName"
            name="empName"
            value={employee.empName}
            onChange={handleChange}
            placeholder="Enter name"
            required
          />
        </div>

        <div className="form-group mb-3">
          <label htmlFor="designation">Designation</label>
          <input
            type="text"
            className="form-control"
            id="designation"
            name="designation"
            value={employee.designation}
            onChange={handleChange}
            placeholder="Enter designation"
            required
          />
        </div>

        <div className="form-group mb-3">
          <label htmlFor="stack">Tech Stack</label>
          <input
            type="text"
            className="form-control"
            id="stack"
            name="stack"
            value={employee.stack}
            onChange={handleChange}
            placeholder="Enter tech stack"
            required
          />
        </div>

        <div className="form-group mb-3">
          <label htmlFor="password">Create password</label>
          <input
            type="password"
            className="form-control"
            id="password"
            name="password"
            value={employee.password}
            onChange={handleChange}
            placeholder="Create a password"
            autoComplete="new-password"
            required
          />
        </div>

        <button
          type="submit"
          className="btn btn-primary"
          disabled={loading}
        >
          {loading ? 'Registering...' : 'Register Employee'}
        </button>
      </form>

      {message && <p className="mt-3">{message}</p>}
      <p className="mt-3">Already registered? <Link to="/Login">Sign in</Link></p>
    </div>
  );
}

export default Registration;

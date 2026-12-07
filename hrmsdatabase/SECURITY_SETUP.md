# HRMS local security setup

Set the same JWT secret for `hrmsdatabase` and `hrmspayroll`. It must contain at least 32 UTF-8 bytes. Also set the MySQL credentials used by both database-backed services:

```sh
export JWT_SECRET="replace-with-a-random-secret-at-least-32-bytes-long"
export DB_USERNAME="root"
export DB_PASSWORD="your-mysql-password"
```

Register an employee through the frontend (`POST /api/v1/user/register`). New registrations always receive the `EMPLOYEE` role; the public registration request cannot assign roles. In this practice configuration, every signed-in account can use the employee directory, employee changes, attendance, and payroll features. Keep this configuration limited to local practice.

The role column is retained for future development, but ADMIN is not required for the practice features. Keep the JWT secret private and use a different random secret in each environment. Login tokens expire after eight hours.

The API accepts login credentials in a JSON POST body at `/api/v1/user/login`. Authenticated frontend API calls send `Authorization: Bearer <accessToken>`. All feature APIs require a valid signed-in account, regardless of its role.

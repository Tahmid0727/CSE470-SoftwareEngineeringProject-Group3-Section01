# CSE470-SoftwareEngineeringProject-Group3-Section01
Software Engineering Project for CSE 470, BRACU
## Sprint 2 – User Management

### Implemented Features

1. **Profile Management**
   - Users can view and update their personal information.
   - Users can update their phone number and address.

2. **Account Management**
   - Administrators can create customer and ISP employee accounts.
   - Administrators can search for accounts by name or email.
   - Administrators can activate and deactivate accounts.

3. **Password Management**
   - Users can change their passwords.
   - Passwords are securely stored using BCrypt hashing.

4. **Role-Based Access Control (RBAC)**
   - Access is restricted according to user roles.
   - Only administrators can access account management features.
   - Unauthorized access displays a custom 403 Access Denied page.



### Login Demo (Sprint 1)

A basic login page made using Spring Boot, Spring Security, HTML/CSS and MySQL.

**Demo credentials:**
- Email: `admin@isp.com`
- Password: `admin123`

These credentials are automatically created by Spring Boot when the application starts for the first time.

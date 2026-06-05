# Employee Leave Management System

A comprehensive employee leave management system built with Spring Boot, Thymeleaf, and MySQL.

## Features

- **Three User Roles**: Employee, Manager, Admin
- **Email OTP Authentication**: Secure login with one-time password verification
- **Leave Management**: Apply, approve, reject, and track leave requests
- **Department-based Workflow**: Leave approval by department managers
- **Leave Balance Tracking**: Automatic tracking of leave balances by type
- **Admin Dashboard**: Complete control over employees, departments, and leave types

## Technology Stack

- **Backend**: Java 17, Spring Boot 3.2.0
- **Security**: Spring Security with role-based access
- **Database**: MySQL (H2 for development)
- **Frontend**: Thymeleaf, Bootstrap 5.3.2, Bootstrap Icons
- **Email**: Spring Mail with Gmail SMTP

## Leave Types (Pre-configured)

1. **Casual Leave** - 12 days/year
2. **Sick Leave** - 12 days/year
3. **Privilege Leave** - 15 days/year (carry forward enabled)
4. **Maternity Leave** - 180 days
5. **Paternity Leave** - 15 days

## Prerequisites

- Java 17 or higher
- Maven 3.6+
- MySQL 8.0+ (optional, H2 used by default)

## Quick Start

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd Employee-Leave-Management-System
   ```

2. **Configure Email (Required for OTP)**
   
   Edit `src/main/resources/application.properties`:
   ```properties
   spring.mail.username=your-email@gmail.com
   spring.mail.password=your-app-password
   ```
   
   > Note: For Gmail, create an App Password at https://myaccount.google.com/apppasswords

3. **Run the application**
   ```bash
   mvn spring-boot:run
   ```

4. **Access the application**
   - URL: http://localhost:8080
   - H2 Console: http://localhost:8080/h2-console

## Default Admin Credentials

- **Email**: admin@company.com
- **Password**: Admin@123

> Note: OTP will be sent to the admin email for verification.

## Using MySQL (Production)

1. Create a MySQL database:
   ```sql
   CREATE DATABASE leave_management;
   ```

2. Update `application.properties`:
   ```properties
   # Comment out H2 configuration
   # Uncomment MySQL configuration
   spring.datasource.url=jdbc:mysql://localhost:3306/leave_management?useSSL=false&serverTimezone=UTC
   spring.datasource.username=root
   spring.datasource.password=your_password
   spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQL8Dialect
   ```

## Project Structure

```
src/main/java/com/leavemanagement/
├── config/          # Security & application configuration
├── controller/      # REST & MVC controllers
├── dto/             # Data transfer objects
├── model/           # JPA entities
├── repository/      # Spring Data repositories
└── service/         # Business logic services

src/main/resources/
├── static/          # CSS, JS, images
├── templates/       # Thymeleaf templates
└── application.properties
```

## User Workflows

### Employee
1. Register → Verify OTP → Login
2. View dashboard with leave balances
3. Apply for leave → Wait for manager approval
4. Track leave history

### Manager
1. Login → View team dashboard
2. Review pending leave requests
3. Approve/Reject with comments
4. View team leave overview

### Admin
1. Login → Access admin dashboard
2. Manage employees, departments, leave types
3. View reports and statistics
4. Assign managers to departments

## API Endpoints

### Public
- `GET /` - Home page
- `GET /login` - Login page
- `GET /register` - Registration page
- `POST /verify-otp` - OTP verification

### Employee (`/employee/**`)
- `GET /employee/dashboard` - Employee dashboard
- `GET /employee/apply-leave` - Apply leave form
- `GET /employee/leave-history` - Leave history
- `GET /employee/leave-balance` - Leave balances

### Manager (`/manager/**`)
- `GET /manager/dashboard` - Manager dashboard
- `GET /manager/pending-requests` - Pending approvals
- `POST /manager/approve/{id}` - Approve leave
- `POST /manager/reject/{id}` - Reject leave

### Admin (`/admin/**`)
- `GET /admin/dashboard` - Admin dashboard
- `GET /admin/employees` - Manage employees
- `GET /admin/departments` - Manage departments
- `GET /admin/leave-types` - Manage leave types
- `GET /admin/reports` - View reports

## Contributing

1. Fork the repository
2. Create a feature branch
3. Commit your changes
4. Push to the branch
5. Create a Pull Request

## License

This project is licensed under the MIT License.

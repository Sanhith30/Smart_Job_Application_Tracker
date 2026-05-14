# 🚀 Smart Job Application Tracker (AI-Powered)

[![Java](https://img.shields.io/badge/Java-17%2B-orange?logo=java)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.5-brightgreen?logo=springboot)](https://spring.io/projects/spring-boot)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-blue?logo=mysql)](https://www.mysql.com/)
[![JWT](https://img.shields.io/badge/JWT-Stateless-black?logo=jsonwebtokens)](https://jwt.io/)
[![Anthropic Claude](https://img.shields.io/badge/AI-Claude%203-purple)](https://www.anthropic.com/claude)

A production-grade, full-stack application designed to streamline the job hunting process. This tracker doesn't just log your applications—it uses **AI (Anthropic Claude 3)** to provide real-time, job-specific resume tips to increase your interview success rate.

---

## ✨ Key Features

-   **🔐 Secure Authentication**: Stateless JWT-based security with custom filters and Spring Security 6.
-   **📊 Smart Dashboard**: Real-time stats on your job search progress (Applied, Interviewing, Offers, Rejections).
-   **🤖 AI Resume Feedback**: Integration with Anthropic's Claude API to generate personalized resume advice based on the company and role.
-   **🔍 Advanced Search**: Instant filtering by company name or job role.
-   **💅 Premium UI**: Modern, dark-mode SPA (Single Page Application) with glassmorphism aesthetics and responsive design.
-   **📈 Status Tracking**: Dynamic status updates for each application.

---

## 🛠️ Tech Stack

### Backend
-   **Framework**: Spring Boot 3.2.5 (Java 17)
-   **Security**: Spring Security 6, Stateless JWT Authentication
-   **Persistence**: Spring Data JPA + MySQL 8.0
-   **Validation**: Jakarta Bean Validation (@Valid)
-   **Documentation**: Swagger/OpenAPI 3.0

### Frontend
-   **Structure**: HTML5, Semantic UI
-   **Styling**: CSS3 (Vanilla), Bootstrap 5.3 (Glassmorphism design)
-   **Logic**: Vanilla JavaScript (Modern ES6+)
-   **Communication**: RESTful API via Fetch API

### AI Module
-   **Engine**: Anthropic Claude 3 (Haiku/Sonnet)
-   **Integration**: Spring RestTemplate with custom fallback mechanisms.

---

## 🏗️ Architecture & OOP Principles

This project follows strict **SOLID** and **Clean Architecture** principles:
-   **Layered Architecture**: Clear separation between `Controller`, `Service`, `Repository`, and `DTO` layers.
-   **Dependency Injection**: Constructor-based injection for better testability and immutability.
-   **Single Responsibility**: Logic is isolated (e.g., JWT handling in `JwtService`, business logic in `UserService`).
-   **Global Exception Handling**: Centralized `@RestControllerAdvice` for clean, consistent API error responses.

---

## 🚀 Getting Started

### Prerequisites
-   JDK 17 or higher
-   Maven 3.x
-   MySQL 8.0
-   Anthropic API Key (Optional, for AI features)

### Setup

1.  **Clone the repository**:
    ```bash
    git clone https://github.com/Sanhith30/Smart_Job_Application_Tracker.git
    cd Smart_Job_Application_Tracker
    ```

2.  **Configure Database**:
    Open `src/main/resources/application.properties` and update your MySQL credentials:
    ```properties
    spring.datasource.username=root
    spring.datasource.password=YOUR_PASSWORD
    ```

3.  **Configure AI (Optional)**:
    Add your Anthropic API key in `application.properties`:
    ```properties
    app.ai.anthropic.api-key=your_api_key_here
    ```

4.  **Run the application**:
    ```bash
    mvn spring-boot:run
    ```

5.  **Access the App**:
    Open `http://localhost:8080` in your browser.

---

## 📸 Screenshots & UI

The application features a high-end **Glassmorphism** interface:
-   **Dark Mode**: Reduced eye strain for long job-hunting sessions.
-   **Responsive**: Works seamlessly on mobile, tablet, and desktop.
-   **Dynamic Badges**: Color-coded job statuses for instant visual recognition.

---

## 👨‍💻 Author

**Sanhith**
-   Portfolio: [Your Portfolio Link Here]
-   GitHub: [@Sanhith30](https://github.com/Sanhith30)
-   LinkedIn: [Your LinkedIn Link Here]

---

*This project was developed as a showcase for full-stack Java expertise, production-grade security, and AI integration.*

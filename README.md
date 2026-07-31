# Dental Clinic Billing App

**Author:** Aradya Pundir

A Spring Boot web application for managing dental clinic visit records, generating invoice PDFs, and sending email notifications. The app stores patient visit data in MongoDB, renders a responsive Thymeleaf dashboard, and provides handwritten clinical advice in both English and Hindi.

## Key Features

- Patient checkout registration with billing calculation
- MongoDB-backed patient visit storage
- Search and date filtering in the dashboard
- Invoice PDF generation using Thymeleaf and OpenHTMLToPDF
- Email notifications via SMTP or SendGrid
- Hindi translation of clinical advice
- Downloadable invoice endpoint
- Delete visits through the UI

## Technology Stack

- Java 17
- Spring Boot 3.5
- Spring Data MongoDB
- Thymeleaf
- OpenHTMLToPDF / OpenPDF
- Spring Boot Mail
- Tailwind CSS via CDN for the dashboard UI
- MongoDB

## Project Structure

- `src/main/java/com/chauhan/dental/clinic`
  - `ClinicApplication.java` - Spring Boot entry point and environment property loader
  - `controller/ClinicController.java` - Web controller for dashboard, checkout, API test endpoints, PDF downloads, and deletes
  - `model/PatientVisit.java` - MongoDB document model for patient visits
  - `repository/PatientVisitRepository.java` - MongoDB repository with search support
  - `service/PdfGenerationService.java` - Invoice PDF renderer
  - `service/EmailService.java` - Email sender with SMTP and SendGrid support
  - `service/TranslationService.java` - English-to-Hindi clinical advice translator
- `src/main/resources/templates`
  - `dashboard.html` - Clinic dashboard and checkout form
  - `pdf-template.html` - Invoice template used for PDF generation
- `src/main/resources/application.properties` - Spring Boot configuration defaults
- `pom.xml` - Maven build and dependency configuration

## Prerequisites

- Java 17
- Maven
- MongoDB instance or MongoDB Atlas cluster
- SMTP credentials or SendGrid API key for email delivery (optional but recommended)

## Setup and Run

1. Clone or extract the project.
2. Open the project root in your IDE or terminal.
3. Configure environment variables or add a `.env` file in the project root.

### Recommended environment variables

```env
SPRING_DATA_MONGODB_URI=mongodb://username:password@host:port/database_name
SPRING_MAIL_HOST=smtp.gmail.com
SPRING_MAIL_PORT=587
SPRING_MAIL_USERNAME=your-smtp-username
SPRING_MAIL_PASSWORD=your-smtp-password
SPRING_MAIL_FROM=your-email@example.com
SENDGRID_API_KEY=your-sendgrid-api-key
SENDGRID_FROM_EMAIL=your-sendgrid-from@example.com
SENDGRID_FROM_NAME=Chauhan Dental Clinic
```

> The application reads properties from both system environment variables and a `.env` file.

### Run with Maven

```bash
./mvnw spring-boot:run
```

### Build executable JAR

```bash
./mvnw clean package
java -jar target/clinic-0.0.1-SNAPSHOT.jar
```

## Usage

- Visit `https://dentalbilling.onrender.com` to open the clinic dashboard.
- Enter patient details, total amount, paid amount, optional next appointment date, and clinical advice.
- Submit the form to store the visit, generate the balance amount, translate the advice to Hindi, and send an invoice email.
- Use the dashboard search and date filter to find records.
- Download invoices directly from the `/download-invoice/{id}` endpoint.

## API Endpoints

- `GET /` - Dashboard view
- `POST /checkout` - Register a new patient visit
- `GET /api/test/all` - Return all patient visits as JSON
- `POST /api/test/add` - Add a patient visit via JSON
- `GET /download-invoice/{id}` - Download the invoice PDF for a visit
- `DELETE /visit/{id}` - Delete a visit record

## Notes

- The application uses a default MongoDB connection string and SMTP defaults if environment variables are not set.
- Email is sent asynchronously using `@Async`.
- The SendGrid integration is preferred when `SENDGRID_API_KEY` is configured, otherwise SMTP is used.

## Troubleshooting

- Ensure MongoDB is reachable from the machine running the app.
- If email fails, check SMTP credentials or SendGrid API key.
- Validate that `nextAppointmentDate` is not earlier than today when submitting checkout.

## License

This project does not include a license in `pom.xml`. Add a license file or license metadata if you want to clarify usage rights.



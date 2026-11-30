<!-- Slide 12: Backend API development workflow (activities) -->

# Backend API Development Workflow with IBM BOB/KIRO

Step 1: Analyze Wireframe
- Open wireframe documents referred from slide 5 - slide 10
- Identify data entities (Product, User, Order, etc.)
- List required features (search, filter, add to cart, etc.)

Step 2: Open IBM BOB/KIRO
- Launch IBM BOB or KIRO tool
- Start a new session for backend development

Step 3: Generate API Specification
- Upload wireframe to BOB/KIRO
- Ask: "Generate OpenAPI specification for this e-commerce wireframe"
- Specify entities and operations needed
- Review and save the generated API spec

Step 4: Generate Spring Boot Code
- Provide API spec to BOB/KIRO
- Ask: "Generate Spring Boot application with these APIs"
- Specify: Java version, database type (MySQL/H2), dependencies needed
- Download/copy generated code

Step 5: Setup Project Locally
- Extract/organize generated code
- Open in IDE (IntelliJ, VS Code)
- Review project structure (controllers, services, repositories, entities)

Step 6: Configure Database
- Install PostgreSQL community edition (as per the local OS)
- Update application.properties file
  - Set database connection details
  - Configure port and application name

Step 7: Run Application
- Build project: ./mvn clean install
- Start application: ./mvn spring-boot:run
- Verify application starts without errors

Step 8: Test APIs
- Open an API testing tool like Insomnia or through browser
- Test each endpoint (GET, POST, PUT, DELETE)
- Verify responses match API specification
- Check data is saved in database

Step 9: Git Check-in
- Initialize git: git init (if new project)
- Create feature branch: git checkout -b feature/api-implementation
- Stage files: git add .
- Commit: git commit -m "Implement Spring Boot API for e-commerce"
- Push: git push origin feature/api-implementation
- Create Pull Request with API documentation

Raise any questions through the slack channel: #applied-ai-specialist-capstone-project

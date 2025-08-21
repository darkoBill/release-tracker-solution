package com.neon.releasetracker.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.neon.releasetracker.domain.enums.ReleaseStatus;
import com.neon.releasetracker.dto.request.CreateReleaseRequest;
import com.neon.releasetracker.dto.request.UpdateReleaseRequest;
import com.neon.releasetracker.repository.ReleaseRepository;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ReleaseControllerIntegrationTest {
    
    @LocalServerPort
    private int port;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @Autowired
    private ReleaseRepository releaseRepository;
    
    private static UUID createdReleaseId;
    
    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        RestAssured.basePath = "/api/releases";
    }
    
    @AfterEach
    void tearDown() {
        releaseRepository.deleteAll();
    }
    
    @Test
    @Order(1)
    @DisplayName("POST /api/releases - Should create release successfully")
    void createRelease_ValidRequest_Returns201() throws Exception {
        CreateReleaseRequest request = new CreateReleaseRequest(
            "Release 1.0",
            "First major release",
            ReleaseStatus.CREATED,
            LocalDate.now().plusDays(30)
        );
        
        createdReleaseId = UUID.fromString(
            given()
                .contentType(ContentType.JSON)
                .body(objectMapper.writeValueAsString(request))
            .when()
                .post()
            .then()
                .statusCode(HttpStatus.CREATED.value())
                .header("Location", notNullValue())
                .body("data.name", equalTo("Release 1.0"))
                .body("data.description", equalTo("First major release"))
                .body("data.status", equalTo("CREATED"))
                .body("data.id", notNullValue())
                .extract().jsonPath().getString("data.id")
        );
    }
    
    @Test
    @Order(2)
    @DisplayName("POST /api/releases - Should fail with duplicate name")
    void createRelease_DuplicateName_Returns409() throws Exception {
        CreateReleaseRequest request1 = new CreateReleaseRequest(
            "Release 2.0",
            "Second release",
            ReleaseStatus.CREATED,
            LocalDate.now().plusDays(60)
        );
        
        given()
            .contentType(ContentType.JSON)
            .body(objectMapper.writeValueAsString(request1))
            .post()
            .then()
            .statusCode(HttpStatus.CREATED.value());
        
        CreateReleaseRequest request2 = new CreateReleaseRequest(
            "RELEASE 2.0",
            "Duplicate name with different case",
            ReleaseStatus.IN_DEVELOPMENT,
            LocalDate.now().plusDays(90)
        );
        
        given()
            .contentType(ContentType.JSON)
            .body(objectMapper.writeValueAsString(request2))
        .when()
            .post()
        .then()
            .statusCode(HttpStatus.CONFLICT.value())
            .body("title", equalTo("Duplicate Release Name"))
            .body("detail", containsString("RELEASE 2.0"))
            .body("status", equalTo(409));
    }
    
    @Test
    @Order(3)
    @DisplayName("POST /api/releases - Should fail with validation errors")
    void createRelease_InvalidRequest_Returns400() throws Exception {
        String invalidRequest = """
            {
                "name": "",
                "status": null,
                "releaseDate": null
            }
            """;
        
        given()
            .contentType(ContentType.JSON)
            .body(invalidRequest)
        .when()
            .post()
        .then()
            .statusCode(HttpStatus.BAD_REQUEST.value())
            .body("title", equalTo("Validation Error"))
            .body("properties.errors", notNullValue())
            .body("properties.errors.name", notNullValue())
            .body("properties.errors.status", notNullValue())
            .body("properties.errors.releaseDate", notNullValue());
    }
    
    @Test
    @Order(4)
    @DisplayName("GET /api/releases - Should return paginated releases")
    void getAllReleases_WithPagination_ReturnsPagedResults() throws Exception {
        for (int i = 1; i <= 5; i++) {
            CreateReleaseRequest request = new CreateReleaseRequest(
                "Release " + i,
                "Description " + i,
                ReleaseStatus.CREATED,
                LocalDate.now().plusDays(i * 10)
            );
            
            given()
                .contentType(ContentType.JSON)
                .body(objectMapper.writeValueAsString(request))
                .post();
        }
        
        given()
            .queryParam("page", 0)
            .queryParam("size", 3)
            .queryParam("sort", "name,asc")
        .when()
            .get()
        .then()
            .statusCode(HttpStatus.OK.value())
            .body("data", hasSize(3))
            .body("meta.page", equalTo(0))
            .body("meta.size", equalTo(3))
            .body("meta.total", equalTo(5))
            .body("meta.totalPages", equalTo(2))
            .body("data[0].name", equalTo("Release 1"))
            .body("data[1].name", equalTo("Release 2"))
            .body("data[2].name", equalTo("Release 3"));
    }
    
    @Test
    @Order(5)
    @DisplayName("GET /api/releases - Should filter by status")
    void getAllReleases_FilterByStatus_ReturnsFilteredResults() throws Exception {
        CreateReleaseRequest created = new CreateReleaseRequest(
            "Created Release",
            "Created",
            ReleaseStatus.CREATED,
            LocalDate.now().plusDays(10)
        );
        
        CreateReleaseRequest inDev = new CreateReleaseRequest(
            "Dev Release",
            "In Development",
            ReleaseStatus.IN_DEVELOPMENT,
            LocalDate.now().plusDays(20)
        );
        
        given().contentType(ContentType.JSON).body(objectMapper.writeValueAsString(created)).post();
        given().contentType(ContentType.JSON).body(objectMapper.writeValueAsString(inDev)).post();
        
        given()
            .queryParam("status", "IN_DEVELOPMENT")
        .when()
            .get()
        .then()
            .statusCode(HttpStatus.OK.value())
            .body("data", hasSize(1))
            .body("data[0].name", equalTo("Dev Release"))
            .body("data[0].status", equalTo("IN_DEVELOPMENT"));
    }
    
    @Test
    @Order(6)
    @DisplayName("GET /api/releases - Should filter by date range")
    void getAllReleases_FilterByDateRange_ReturnsFilteredResults() throws Exception {
        LocalDate baseDate = LocalDate.now();
        
        CreateReleaseRequest early = new CreateReleaseRequest(
            "Early Release",
            "Early",
            ReleaseStatus.CREATED,
            baseDate.plusDays(10)
        );
        
        CreateReleaseRequest middle = new CreateReleaseRequest(
            "Middle Release",
            "Middle",
            ReleaseStatus.CREATED,
            baseDate.plusDays(20)
        );
        
        CreateReleaseRequest late = new CreateReleaseRequest(
            "Late Release",
            "Late",
            ReleaseStatus.CREATED,
            baseDate.plusDays(30)
        );
        
        given().contentType(ContentType.JSON).body(objectMapper.writeValueAsString(early)).post();
        given().contentType(ContentType.JSON).body(objectMapper.writeValueAsString(middle)).post();
        given().contentType(ContentType.JSON).body(objectMapper.writeValueAsString(late)).post();
        
        given()
            .queryParam("fromDate", baseDate.plusDays(15).toString())
            .queryParam("toDate", baseDate.plusDays(25).toString())
        .when()
            .get()
        .then()
            .statusCode(HttpStatus.OK.value())
            .body("data", hasSize(1))
            .body("data[0].name", equalTo("Middle Release"));
    }
    
    @Test
    @Order(7)
    @DisplayName("GET /api/releases - Should search by text query")
    void getAllReleases_SearchByQuery_ReturnsMatchingResults() throws Exception {
        CreateReleaseRequest alpha = new CreateReleaseRequest(
            "Alpha Release",
            "This is the alpha version",
            ReleaseStatus.CREATED,
            LocalDate.now().plusDays(10)
        );
        
        CreateReleaseRequest beta = new CreateReleaseRequest(
            "Beta Release",
            "Beta testing phase",
            ReleaseStatus.CREATED,
            LocalDate.now().plusDays(20)
        );
        
        CreateReleaseRequest production = new CreateReleaseRequest(
            "Production Release",
            "Ready for alpha deployment",
            ReleaseStatus.ON_PROD,
            LocalDate.now().plusDays(30)
        );
        
        given().contentType(ContentType.JSON).body(objectMapper.writeValueAsString(alpha)).post();
        given().contentType(ContentType.JSON).body(objectMapper.writeValueAsString(beta)).post();
        given().contentType(ContentType.JSON).body(objectMapper.writeValueAsString(production)).post();
        
        given()
            .queryParam("q", "alpha")
        .when()
            .get()
        .then()
            .statusCode(HttpStatus.OK.value())
            .body("data", hasSize(2))
            .body("data.name", hasItems("Alpha Release", "Production Release"));
    }
    
    @Test
    @Order(8)
    @DisplayName("GET /api/releases/{id} - Should return release by ID")
    void getReleaseById_ExistingId_ReturnsRelease() throws Exception {
        CreateReleaseRequest request = new CreateReleaseRequest(
            "Test Release",
            "Test Description",
            ReleaseStatus.CREATED,
            LocalDate.now().plusDays(15)
        );
        
        String id = given()
            .contentType(ContentType.JSON)
            .body(objectMapper.writeValueAsString(request))
            .post()
            .jsonPath().getString("data.id");
        
        given()
        .when()
            .get("/{id}", id)
        .then()
            .statusCode(HttpStatus.OK.value())
            .body("data.id", equalTo(id))
            .body("data.name", equalTo("Test Release"))
            .body("data.description", equalTo("Test Description"));
    }
    
    @Test
    @Order(9)
    @DisplayName("GET /api/releases/{id} - Should return 404 for non-existing ID")
    void getReleaseById_NonExistingId_Returns404() {
        UUID nonExistingId = UUID.randomUUID();
        
        given()
        .when()
            .get("/{id}", nonExistingId)
        .then()
            .statusCode(HttpStatus.NOT_FOUND.value())
            .body("title", equalTo("Release Not Found"))
            .body("detail", containsString(nonExistingId.toString()));
    }
    
    @Test
    @Order(10)
    @DisplayName("PUT /api/releases/{id} - Should update release successfully")
    void updateRelease_ValidRequest_Returns200() throws Exception {
        CreateReleaseRequest createRequest = new CreateReleaseRequest(
            "Original Name",
            "Original Description",
            ReleaseStatus.CREATED,
            LocalDate.now().plusDays(30)
        );
        
        String id = given()
            .contentType(ContentType.JSON)
            .body(objectMapper.writeValueAsString(createRequest))
            .post()
            .jsonPath().getString("data.id");
        
        UpdateReleaseRequest updateRequest = new UpdateReleaseRequest(
            UUID.fromString(id),
            "Updated Name",
            "Updated Description",
            ReleaseStatus.ON_PROD,
            LocalDate.now().plusDays(45)
        );
        
        given()
            .contentType(ContentType.JSON)
            .body(objectMapper.writeValueAsString(updateRequest))
        .when()
            .put("/{id}", id)
        .then()
            .statusCode(HttpStatus.OK.value())
            .body("data.id", equalTo(id))
            .body("data.name", equalTo("Updated Name"))
            .body("data.description", equalTo("Updated Description"))
            .body("data.status", equalTo("ON_PROD"));
    }
    
    @Test
    @Order(11)
    @DisplayName("PUT /api/releases/{id} - Should fail with ID mismatch")
    void updateRelease_IdMismatch_Returns400() throws Exception {
        CreateReleaseRequest createRequest = new CreateReleaseRequest(
            "Test Release",
            "Test",
            ReleaseStatus.CREATED,
            LocalDate.now().plusDays(30)
        );
        
        String id = given()
            .contentType(ContentType.JSON)
            .body(objectMapper.writeValueAsString(createRequest))
            .post()
            .jsonPath().getString("data.id");
        
        UUID differentId = UUID.randomUUID();
        UpdateReleaseRequest updateRequest = new UpdateReleaseRequest(
            differentId,
            "Updated Name",
            "Updated Description",
            ReleaseStatus.ON_PROD,
            LocalDate.now().plusDays(45)
        );
        
        given()
            .contentType(ContentType.JSON)
            .body(objectMapper.writeValueAsString(updateRequest))
        .when()
            .put("/{id}", id)
        .then()
            .statusCode(HttpStatus.BAD_REQUEST.value())
            .body("title", equalTo("ID Mismatch"))
            .body("detail", containsString(id))
            .body("detail", containsString(differentId.toString()));
    }
    
    @Test
    @Order(12)
    @DisplayName("PUT /api/releases/{id} - Should fail updating non-existing release")
    void updateRelease_NonExistingId_Returns404() throws Exception {
        UUID nonExistingId = UUID.randomUUID();
        UpdateReleaseRequest updateRequest = new UpdateReleaseRequest(
            nonExistingId,
            "Updated Name",
            "Updated Description",
            ReleaseStatus.ON_PROD,
            LocalDate.now().plusDays(45)
        );
        
        given()
            .contentType(ContentType.JSON)
            .body(objectMapper.writeValueAsString(updateRequest))
        .when()
            .put("/{id}", nonExistingId)
        .then()
            .statusCode(HttpStatus.NOT_FOUND.value())
            .body("title", equalTo("Release Not Found"));
    }
    
    @Test
    @Order(13)
    @DisplayName("DELETE /api/releases/{id} - Should delete release successfully")
    void deleteRelease_ExistingId_Returns204() throws Exception {
        CreateReleaseRequest request = new CreateReleaseRequest(
            "To Delete",
            "Will be deleted",
            ReleaseStatus.CREATED,
            LocalDate.now().plusDays(10)
        );
        
        String id = given()
            .contentType(ContentType.JSON)
            .body(objectMapper.writeValueAsString(request))
            .post()
            .jsonPath().getString("data.id");
        
        given()
        .when()
            .delete("/{id}", id)
        .then()
            .statusCode(HttpStatus.NO_CONTENT.value());
        
        given()
        .when()
            .get("/{id}", id)
        .then()
            .statusCode(HttpStatus.NOT_FOUND.value());
    }
    
    @Test
    @Order(14)
    @DisplayName("DELETE /api/releases/{id} - Should be idempotent for non-existing ID")
    void deleteRelease_NonExistingId_Returns204() {
        UUID nonExistingId = UUID.randomUUID();
        
        given()
        .when()
            .delete("/{id}", nonExistingId)
        .then()
            .statusCode(HttpStatus.NO_CONTENT.value());
        
        given()
        .when()
            .delete("/{id}", nonExistingId)
        .then()
            .statusCode(HttpStatus.NO_CONTENT.value());
    }
}
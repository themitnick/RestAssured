package com.rest.assured.ui;

import com.rest.assured.ui.model.User;
import com.rest.assured.ui.model.UserRest;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.filter.log.LogDetail;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import io.restassured.http.Header;
import io.restassured.http.Headers;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@Testcontainers
@ActiveProfiles("test")
public class UsersControllerWithTestContainerITest {

    @Container
    @ServiceConnection
    public static PostgreSQLContainer<?> postgreSQLContainer = new PostgreSQLContainer<>(DockerImageName.parse("postgres:15.2"))
            .withDatabaseName("testdb")
            .withUsername("testuser")
            .withPassword("testpass");

    @LocalServerPort
    private int port;
    public static final String TEST_EMAIL = "doe@gmail.com";
    public static final String TEST_PASSWORD = "password123";
    private String token = "token";
    private String userId = "userId";
    private final RequestLoggingFilter requestLoggingFilter = RequestLoggingFilter.with(LogDetail.HEADERS, LogDetail.BODY);
    private final ResponseLoggingFilter responseLoggingFilter = new ResponseLoggingFilter(LogDetail.BODY);

    @BeforeAll
    public void setUp() {
        assertTrue(postgreSQLContainer.isRunning(), "PostgreSQL container should be running");

        RestAssured.baseURI = "http://localhost";
        RestAssured.port = port;

        RestAssured.filters(requestLoggingFilter, responseLoggingFilter);

        RestAssured.requestSpecification = new RequestSpecBuilder()
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .build();

        RestAssured.responseSpecification = new ResponseSpecBuilder()
                //.expectStatusCode(anyOf(is(200), is(201), is(204))) // Allow 200, 201, or 204 responses
                .expectResponseTime(lessThan(2000L)) // Expect response time to be less than 2 seconds
                //.expectBody("id", notNullValue()) // Expect 'id' field to be present in the response
                .build();
    }

    @Test
    @Order(1)
    void testCreateUSer_WhenProvidedValidUser_ShouldReturnCreated() {
        //Arrange
//        Headers headers = new Headers(
//                new Header("Content-Type", "application/json"),
//                new Header("Accept", "application/json")
//        );

        User user = new User(
                "John",
                "Doe",
                TEST_EMAIL,
                TEST_PASSWORD
        );


        // Act
//        Response response = given()
//                .headers(headers)
//                .body(user)
//        .when()
//                .post("/users")
//        .then()
//                .extract()
//                .response();

        //Other way to write the same test, don't need assert statements here as we are using RestAssured's fluent API to validate the response directly
        given()
                .body(user)
        .when()
                .post("/users")
        .then()
                .statusCode(201)
                .body("email", equalTo(user.getEmail()))
                .body("firstName", equalTo(user.getFirstName()))
                .body("lastName", equalTo(user.getLastName()))
                .body("id", notNullValue())
                .body("id", not(emptyOrNullString()));;

        // Assert
//        assertEquals(201, response.getStatusCode(), "Response status code should be 201 Created");
//        assertEquals(user.getEmail(), response.jsonPath().getString("email"));
//        assertEquals(user.getFirstName(), response.jsonPath().getString("firstName"));
//        assertEquals(user.getLastName(), response.jsonPath().getString("lastName"));
//        assertTrue(response.jsonPath().getString("id") != null && !response.jsonPath().getString("id").isEmpty(), "User ID should not be null or empty");
    }

    @Test
    @Order(2)
    void testLogin_WhenProvidedValidCredentials_ShouldReturnTokenAndUserIdHeader() {
        // Arrange
        Map<String, String> credentials = new HashMap<>();
        credentials.put("email", TEST_EMAIL);
        credentials.put("password", TEST_PASSWORD);

        // Act
        var response = given()
                .body(credentials)
        .when()
                .post("/login");

        this.token = response.header("token");
        this.userId = response.header("userId");

        // Assert
        assertEquals(HttpStatus.OK.value(), response.statusCode(), "Response status code should be 200 OK");
        assertNotNull(userId, "User id should not be null");
        assertNotNull(token, "Token should not be null");

    }

    @Test
    @Order(3)
    void testGetUser_WithValidAuthenticationToken_returnsUserDetails() {
        given() //Arrange
                .pathParam("userId", this.userId)
                .headers("Authorization", "Bearer " + this.token)
                //.auth().oauth2(this.token)
        .when()
                .get("/users/{userId}")
        .then()
                .statusCode(HttpStatus.OK.value())
                .body("id", equalTo(this.userId))
                .body("email", equalTo(TEST_EMAIL))
                .body("firstName", notNullValue())
                .body("lastName", notNullValue());
    }

    @Test
    @Order(4)
    void testGetUser_withMissingAuthHeader_returnsForbidden() {
        given()
                .pathParam("userId", this.userId)
        .when()
                .get("/users/{userId}")
        .then()
                .statusCode(HttpStatus.FORBIDDEN.value());
    }

    @Test
    @Order(5)
    void testGetUsers_WithValidTokenAndQueryParams_returnsUserList() {
        given()
                .headers("Authorization", "Bearer " + this.token)
                .queryParam("page", 1)
                .queryParam("limit", 10)
        .when()
                .get("/users")
        .then()
                .statusCode(HttpStatus.OK.value())
                .body("size()", equalTo(1));
    }



}

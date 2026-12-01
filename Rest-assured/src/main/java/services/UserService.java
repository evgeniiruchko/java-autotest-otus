package services;

import dto.UserShortDto;
import dto.WishlistDto;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

import java.util.List;

import static io.restassured.RestAssured.given;

public class UserService {

    public List<UserShortDto> getAllUsers(String token) {
        return given()
                .spec(requestSpec(token))
                .when()
                .get("/users")
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getList("", UserShortDto.class);
    }

    public List<WishlistDto> getUserWishlistsViaUsersEndpoint(String token, String userId) {
        return given()
                .spec(requestSpec(token))
                .when()
                .get("/users/{userId}/wishlists", userId)
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getList("", WishlistDto.class);
    }

    public List<WishlistDto> getUserWishlistsViaWishlistsEndpoint(String token, String userId) {
        return given()
                .spec(requestSpec(token))
                .when()
                .get("/wishlists/user/{userId}", userId)
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getList("", WishlistDto.class);
    }

    private RequestSpecification requestSpec(String token) {
        return new RequestSpecBuilder()
                .setBaseUri(RestAssured.baseURI)
                .addHeader("Authorization", "Bearer " + token)
                .setContentType(ContentType.JSON)
                .build();
    }
}

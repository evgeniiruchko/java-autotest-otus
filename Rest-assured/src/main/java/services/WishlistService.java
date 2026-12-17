package services;

import dto.WishlistDto;
import dto.WishlistRequestDto;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

import java.util.List;

import static io.restassured.RestAssured.given;

public class WishlistService {

    public WishlistDto createWishList(String token, WishlistRequestDto wishlist) {
        return given()
                .spec(requestSpec(token))
                .body(wishlist)
                .when()
                .post("/wishlists")
                .then()
                .statusCode(200)
                .log().all()
                .extract()
                .as(WishlistDto.class);
    }

    public List<WishlistDto> getCurrentUserWishlists(String token) {
        return given()
                .spec(requestSpec(token))
                .when()
                .get("/wishlists")
                .then()
                .statusCode(200)
                .log().all()
                .extract()
                .jsonPath()
                .getList("", WishlistDto.class);
    }

    public void deleteWishList(String token, String id) {
        given()
                .spec(requestSpec(token))
                .when()
                .delete("/wishlists/{id}", id)
                .then()
                .statusCode(200);
    }

    public WishlistDto getWishListById(String token, String id) {
        return given()
                .spec(requestSpec(token))
                .when()
                .get("/wishlists/{id}", id)
                .then()
                .statusCode(200)
                .log().all()
                .extract()
                .as(WishlistDto.class);
    }

    public WishlistDto editWishListById(String token, String id, WishlistRequestDto updateRequest) {
        return given()
                .spec(requestSpec(token))
                .body(updateRequest)
                .when()
                .put("/wishlists/{id}", id)
                .then()
                .statusCode(200)
                .log().all()
                .extract()
                .as(WishlistDto.class);
    }

    public int getWishListStatusCode(String token, String id) {
        return given()
                .spec(requestSpec(token))
                .when()
                .get("/wishlists/{id}", id)
                .then()
                .extract()
                .statusCode();
    }

    private RequestSpecification requestSpec(String token) {
        return new RequestSpecBuilder()
                .setBaseUri(RestAssured.baseURI)
                .addHeader("Authorization", "Bearer " + token)
                .setContentType(ContentType.JSON)
                .build();
    }
}

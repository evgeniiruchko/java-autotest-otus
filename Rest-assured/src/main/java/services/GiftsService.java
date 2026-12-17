package services;

import dto.GiftDto;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

import java.util.Collection;
import java.util.List;

import static io.restassured.RestAssured.given;

public class GiftsService {

    public GiftDto createGift(String token, String wishlistId, GiftDto gift) {
        return given()
                .spec(requestSpec(token))
                .body(gift)
                .when()
                .post("/gifts/wishlist/{wishListId}", wishlistId)
                .then()
                .statusCode(200)
                .log().all()
                .extract()
                .as(GiftDto.class);
    }

    public GiftDto getGiftById(String token, String giftId) {
        return given()
                .spec(requestSpec(token))
                .when()
                .get("/gifts/{id}", giftId)
                .then()
                .statusCode(200)
                .log().all()
                .extract()
                .as(GiftDto.class);
    }

    public List<GiftDto> getAllGiftsInWishlist(String token, String wishlistId) {
        return given()
                .spec(requestSpec(token))
                .when()
                .get("/gifts/wishlist/{wishListId}", wishlistId)
                .then()
                .statusCode(200)
                .log().all()
                .extract()
                .jsonPath()
                .getList("", GiftDto.class);
    }

    public GiftDto updateGift(String token, String giftId, GiftDto gift) {
        return given()
                .spec(requestSpec(token))
                .body(gift)
                .when()
                .put("/gifts/{id}", giftId)
                .then()
                .statusCode(200)
                .log().all()
                .extract()
                .as(GiftDto.class);
    }

    public GiftDto changeStatusGift(String token, String giftId) {
        return given()
                .spec(requestSpec(token))
                .when()
                .put("/gifts/{id}/reserve", giftId)
                .then()
                .statusCode(200)
                .log().all()
                .extract()
                .as(GiftDto.class);
    }

    public void deleteGift(String token, String giftId) {
        given()
                .spec(requestSpec(token))
                .when()
                .delete("/gifts/{id}", giftId)
                .then()
                .statusCode(200);
    }

    public void deleteGifts(String token, Collection<String> giftIds) {
        if (giftIds == null || giftIds.isEmpty()) {
            return;
        }

        giftIds.forEach(id -> deleteGift(token, id));
    }

    private RequestSpecification requestSpec(String token) {
        return new RequestSpecBuilder()
                .setBaseUri(RestAssured.baseURI)
                .addHeader("Authorization", "Bearer " + token)
                .setContentType(ContentType.JSON)
                .build();
    }
}

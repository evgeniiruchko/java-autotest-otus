package otus;

import dto.UserDto;
import dto.WishlistDto;
import dto.WishlistRequestDto;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import services.AuthService;
import services.WishlistService;

import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

public class WishlistTest {

    private final AuthService authService = new AuthService();
    private final WishlistService wishlistService = new WishlistService();

    private UserDto user;
    private String token;
    private String createdWishlistId;

    @BeforeAll
    public static void setUp() {
        RestAssured.baseURI = System.getProperty("api.url");
    }

    @BeforeEach
    public void login() {
        user = new UserDto(System.getProperty("username"), System.getProperty("password"));
        token = authService.login(user);

        assertThat(token).isNotBlank();
    }

    @AfterEach
    public void deleteCreatedWishlist() {
        if (createdWishlistId != null) {
            wishlistService.deleteWishList(token, createdWishlistId);
        }
    }

    /**
     * Тест создаёт вишлист, проверяет, что созданный вишлист соответствует ожидаемому,
     * далее получает этот вишлист по id, т.о. проверяет, что он существует у текущего пользователя
     */
    @Test
    public void createAndFindWishlistTest() {
        WishlistRequestDto request = createWishListBody("Список " + UUID.randomUUID(), "Создан в автотесте");
        WishlistDto created = createWishList(request);

        assertThat(created.getId()).isNotBlank();
        assertThat(created.getTitle()).isEqualTo(request.getTitle());
        assertThat(created.getDescription()).isEqualTo(request.getDescription());
        assertThat(created.getOwner()).isNotNull();
        assertThat(created.getOwner().getUsername()).isEqualTo(user.getUsername());

        WishlistDto found = wishlistService.getWishListById(token, created.getId());

        assertThat(found.getId()).isEqualTo(created.getId());
        assertThat(found.getTitle()).isEqualTo(request.getTitle());
        assertThat(found.getDescription()).isEqualTo(request.getDescription());
        assertThat(found.getOwner().getUsername()).isEqualTo(user.getUsername());
    }

    /**
     * Тест создаёт вишлист, проверяет, что созданный вишлист соответствует ожидаемому,
     * далее обновляет заголовок и описание этого вишлиста и проверяет, что поля соответствуют ожиданию.
     * И напоследок получает этот вишлист с сервера и проверяет, что на сервере данные обновлены
     */
    @Test
    public void createAndUpdateWishlistTest() {
        WishlistRequestDto request = createWishListBody("Список " + UUID.randomUUID(), "Создан в автотесте");
        WishlistDto created = createWishList(request);

        WishlistDto wishlist = wishlistService.getWishListById(token, created.getId());
        assertThat(wishlist.getId()).isEqualTo(created.getId());
        assertThat(wishlist.getTitle()).isEqualTo(request.getTitle());
        assertThat(wishlist.getDescription()).isEqualTo(request.getDescription());

        WishlistRequestDto updateRequest = createWishListBody("Обновлённый список " + UUID.randomUUID(), "Описание после редактирования");

        WishlistDto editWishList = wishlistService.editWishListById(token, created.getId(), updateRequest);
        assertThat(editWishList.getId()).isEqualTo(created.getId());
        assertThat(editWishList.getTitle()).isEqualTo(updateRequest.getTitle());
        assertThat(editWishList.getDescription()).isEqualTo(updateRequest.getDescription());

        WishlistDto getAfterUpdate = wishlistService.getWishListById(token, created.getId());

        assertThat(getAfterUpdate.getTitle()).isEqualTo(updateRequest.getTitle());
        assertThat(getAfterUpdate.getDescription()).isEqualTo(updateRequest.getDescription());
    }

    /**
     * Тест создаёт вишлист и удаляет его. После этого проверяет, что он больше не доступен на сервере
     */
    @Test
    public void deleteWishlistTest() {
        WishlistRequestDto request = createWishListBody("Список " + UUID.randomUUID(), "Создан в автотесте");
        WishlistDto created = createWishList(request);

        WishlistDto wishlist = wishlistService.getWishListById(token, created.getId());
        assertThat(wishlist.getId()).isEqualTo(created.getId());
        assertThat(wishlist.getTitle()).isEqualTo(request.getTitle());
        assertThat(wishlist.getDescription()).isEqualTo(request.getDescription());

        wishlistService.deleteWishList(token, created.getId());
        createdWishlistId = null;

        int statusCode = wishlistService.getWishListStatusCode(token, created.getId());
        assertThat(statusCode)
                .as("Удалённый список не должен быть доступен")
                .isEqualTo(401);

        assertThat(wishlistService.getCurrentUserWishlists(token))
                .noneMatch(w -> created.getId().equals(w.getId()));
    }

    /**
     * Тест проверяет, что вишлист нельзя создать без авторизации
     */
    @Test
    public void createWishlistWithoutAuthorizationTest() {
        WishlistRequestDto request = createWishListBody("Список " + UUID.randomUUID(), "Создан в автотесте");

        given()
                .contentType(ContentType.JSON)
                .body(request)
                .when()
                .post("/wishlists")
                .then()
                .statusCode(403);
    }

    /**
     * @param title
     * Тест запускается в 3 экземплярах с разным невалижным title. Пытается создать вишлист, и проверяет, что сервер вернёт 403 код
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    public void createWishlistWithoutTitleTest(String title) {
        WishlistRequestDto request = createWishListBody(title, "Описание без названия");

        given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body(request)
                .when()
                .post("/wishlists")
                .then()
                .statusCode(403);
    }

    /**
     * @param title
     * Тест запускается в 3 экземплярах с разным невалижным title. Пытается обновить вишлист, и проверяет, что сервер вернёт 403 код
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    public void editWishlistWithoutTitleTest(String title) {
        WishlistRequestDto request = createWishListBody("Список " + UUID.randomUUID(), "Создан в автотесте");
        WishlistDto created = createWishList(request);

        WishlistRequestDto updateRequest = createWishListBody(title, "Описание без названия");
        given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body(updateRequest)
                .when()
                .put("/wishlists/{id}", created.getId())
                .then()
                .statusCode(403);
    }

    private WishlistDto createWishList(WishlistRequestDto request) {
        WishlistDto created = wishlistService.createWishList(token, request);
        createdWishlistId = created.getId();
        return created;
    }

    private WishlistRequestDto createWishListBody(String title, String description) {
        return WishlistRequestDto.builder()
                .title(title)
                .description(description)
                .build();
    }
}

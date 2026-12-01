package otus;

import dto.GiftDto;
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
import services.GiftsService;
import services.WishlistService;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

public class GiftsTests {

    private final AuthService authService = new AuthService();
    private final WishlistService wishlistService = new WishlistService();
    private final GiftsService giftsService = new GiftsService();

    private UserDto user;
    private String token;
    private String wishlistId;
    private final List<String> createdGiftIdList = new ArrayList<>();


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
    public void deleteCreatedData() {
        giftsService.deleteGifts(token, createdGiftIdList);

        if (wishlistId != null) {
            wishlistService.deleteWishList(token, wishlistId);
        }

        createdGiftIdList.clear();
        wishlistId = null;
    }

    /**
     * Тест создаёт список желаний и добавляет в него подарки с разными ценами,
     * затем проверяет, что созданные подарки есть среди подарков списка,
     * и выбирает самый дорогой и самый дешёвый подарок через Stream API.
     */
    @Test
    public void findMostAndLeastExpensiveGiftTest() {
        WishlistDto wishlist = createWishList(
                createWishListBody("Список " + UUID.randomUUID(), "Создан в автотесте")
        );

        GiftDto middle = createGift(wishlist.getId(), createGiftBody("Средний подарок", "500.00"));
        GiftDto cheap = createGift(wishlist.getId(), createGiftBody("Дешёвый подарок", "100.00"));
        GiftDto expensive = createGift(wishlist.getId(), createGiftBody("Дорогой подарок", "1000.00"));

        List<GiftDto> gifts = giftsService.getAllGiftsInWishlist(token, wishlist.getId());

        assertThat(gifts)
                .extracting(giftDto -> giftDto.getId())
                .contains(middle.getId(), cheap.getId(), expensive.getId());

        GiftDto mostExpensive = gifts.stream()
                .max(Comparator.comparing(giftDto -> giftDto.getPrice()))
                .orElseThrow();

        GiftDto cheapest = gifts.stream()
                .min(Comparator.comparing(giftDto -> giftDto.getPrice()))
                .orElseThrow();

        assertThat(mostExpensive.getId()).isEqualTo(expensive.getId());
        assertThat(mostExpensive.getPrice()).isEqualByComparingTo(expensive.getPrice());
        assertThat(cheapest.getId()).isEqualTo(cheap.getId());
        assertThat(cheapest.getPrice()).isEqualByComparingTo(cheap.getPrice());
    }

    /**
     * Тест создаёт список желаний и добавляет в него подарок.
     * Затем изменяет подарок и проверяет, что изменения применились
     */
    @Test
    public void createAndUpdateGiftTest() {
        WishlistDto wishlist = createWishList(
                createWishListBody("Список " + UUID.randomUUID(), "Создан в автотесте")
        );

        GiftDto created = createGift(wishlist.getId(), createGiftBody("Подарок", "500.00"));

        GiftDto gift = giftsService.getGiftById(token, created.getId());
        assertThat(gift.getId()).isEqualTo(created.getId());
        assertThat(gift.getName()).isEqualTo(created.getName());
        assertThat(gift.getPrice()).isEqualByComparingTo(created.getPrice());

        GiftDto updatedRequest = createGiftBody("Обновлённый подарок", "999.00");

        GiftDto editGift = giftsService.updateGift(token, created.getId(), updatedRequest);
        assertThat(editGift.getId()).isEqualTo(created.getId());
        assertThat(editGift.getName()).isEqualTo(updatedRequest.getName());
        assertThat(editGift.getPrice()).isEqualByComparingTo(updatedRequest.getPrice());

        GiftDto giftAfterUpdate = giftsService.getGiftById(token, created.getId());
        assertThat(giftAfterUpdate.getId()).isEqualTo(created.getId());
        assertThat(giftAfterUpdate.getName()).isEqualTo(updatedRequest.getName());
        assertThat(giftAfterUpdate.getPrice()).isEqualByComparingTo(updatedRequest.getPrice());
    }

    /**
     * Тест проверяет, что подарок нельзя создать без названия
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    public void createGiftWithoutNameTest(String name) {
        WishlistDto wishlist = createWishList(
                createWishListBody("Список " + UUID.randomUUID(), "Создан в автотесте")
        );

        GiftDto request = GiftDto.builder()
                .name(name)
                .description("Подарок создан в автотесте")
                .price(new BigDecimal("100.00"))
                .build();

        given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body(request)
                .when()
                .post("/gifts/wishlist/{wishListId}", wishlist.getId())
                .then()
                .statusCode(403);
    }

    /**
     * Тест проверяет, что подарок нельзя создать без цены
     */
    @Test
    public void createGiftWithoutPriceTest() {
        WishlistDto wishlist = createWishList(
                createWishListBody("Список " + UUID.randomUUID(), "Создан в автотесте")
        );

        GiftDto request = GiftDto.builder()
                .name("Подарок без цены")
                .description("Подарок создан в автотесте")
                .build();

        given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body(request)
                .when()
                .post("/gifts/wishlist/{wishListId}", wishlist.getId())
                .then()
                .statusCode(403);
    }

    /**
     * Тест проверяет, что подарок нельзя создать в несуществующем списке желаний
     */
    @Test
    public void createGiftInNonexistentWishlistTest() {
        GiftDto request = createGiftBody("Подарок", "100.00");
        String nonexistentWishlistId = UUID.randomUUID().toString();

        given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body(request)
                .when()
                .post("/gifts/wishlist/{wishListId}", nonexistentWishlistId)
                .then()
                .statusCode(401);
    }

    /**
     * Тест получает текущий статус подарка.
     * Затем меняет статус и проверяет, что он сменился. Потом снова меняет и проверяет
     */
    @Test
    public void reserveGiftTest() {
        String secondGiftId = System.getProperty("second.gift.id");

        assertThat(secondGiftId)
                .as("Не передан id подарка второй учётной записи")
                .isNotBlank();

        GiftDto gift = giftsService.getGiftById(token, secondGiftId);
        boolean initialReserved = gift.isReserved(); // Мы не знаем в каком статусе изначально подарок

        GiftDto changeStatusGift = giftsService.changeStatusGift(token, secondGiftId);
        assertThat(changeStatusGift.getId()).isEqualTo(secondGiftId);
        assertThat(changeStatusGift.isReserved())
                .as("Статус резерва должен переключиться на противоположный")
                .isEqualTo(!initialReserved);

        GiftDto changeStatusGiftBack = giftsService.changeStatusGift(token, secondGiftId);
        assertThat(changeStatusGiftBack.isReserved())
                .as("Статус резерва должен переключиться на противоположный")
                .isEqualTo(initialReserved);
    }

    private WishlistDto createWishList(WishlistRequestDto request) {
        WishlistDto created = wishlistService.createWishList(token, request);
        wishlistId = created.getId();
        return created;
    }

    private GiftDto createGift(String wishlistId, GiftDto request) {
        GiftDto created = giftsService.createGift(token, wishlistId, request);
        createdGiftIdList.add(created.getId());
        return created;
    }

    private WishlistRequestDto createWishListBody(String title, String description) {
        return WishlistRequestDto.builder()
                .title(title)
                .description(description)
                .build();
    }

    private GiftDto createGiftBody(String name, String price) {
        return GiftDto.builder()
                .name(name)
                .description("Подарок создан в автотесте")
                .storeUrl("https://gifts.ru/")
                .price(new BigDecimal(price))
                .build();
    }
}

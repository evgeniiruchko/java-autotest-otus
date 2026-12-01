package otus;

import dto.UserDto;
import dto.UserShortDto;
import dto.WishlistDto;
import io.restassured.RestAssured;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import services.AuthService;
import services.UserService;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

public class UsersTests {

    private final AuthService authService = new AuthService();
    private final UserService userService = new UserService();

    private UserDto user;
    private String token;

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

    /**
     * Тест находит вторую учётную запись в списке пользователей по имени,
     * получает её списки желаний двумя способами и проверяет, что ответы совпадают.
     */
    @Test
    public void findSecondUserAndGetWishlistsTest() {
        String secondUsername = System.getProperty("second.username");

        assertThat(secondUsername)
                .as("Не передано имя второй учётной записи")
                .isNotBlank();

        List<UserShortDto> users = userService.getAllUsers(token);

        UserShortDto secondUser = users.stream()
                .filter(user -> secondUsername.equals(user.getUsername()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Вторая учётная запись не найдена: " + secondUsername));

        List<WishlistDto> wishlistsViaUsers = userService.getUserWishlistsViaUsersEndpoint(token, secondUser.getId());
        List<WishlistDto> wishlistsViaWishlists = userService.getUserWishlistsViaWishlistsEndpoint(token, secondUser.getId());

        assertThat(wishlistsViaUsers)
                .as("Вторая учётная запись должна иметь хотя бы один список желаний")
                .isNotEmpty()
                .allMatch(wishlist -> secondUser.getId().equals(wishlist.getOwner().getId()));

        assertThat(wishlistsViaWishlists)
                .as("Вторая учётная запись должна иметь хотя бы один список желаний")
                .isNotEmpty()
                .allMatch(wishlist -> secondUser.getId().equals(wishlist.getOwner().getId()));

        assertThat(wishlistsViaUsers)
                .extracting(wishlistDto -> wishlistDto.getId())
                .containsExactlyInAnyOrderElementsOf(
                        wishlistsViaWishlists.stream()
                                .map(wishlistDto -> wishlistDto.getId())
                                .toList()
                );
    }

    /**
     * Тест проверяет, что для несуществующего пользователя оба endpoint'а
     * возвращают пустой список
     */
    @Test
    public void getWishlistsOfNonexistentUserTest() {
        String nonexistentUserId = UUID.randomUUID().toString();

        assertThat(userService.getUserWishlistsViaUsersEndpoint(token, nonexistentUserId))
                .as("Для несуществующего пользователя список желаний должен быть пустым")
                .isEmpty();

        assertThat(userService.getUserWishlistsViaWishlistsEndpoint(token, nonexistentUserId))
                .as("Для несуществующего пользователя список желаний должен быть пустым")
                .isEmpty();
    }
}

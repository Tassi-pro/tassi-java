package pro.tassi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pro.tassi.TestSupport.map;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pro.tassi.exception.InvalidParametersException;
import pro.tassi.service.Rates;

class HelpersTest {
  @Test
  void convertsAmountsWithoutFloatingPointErrors() {
    assertEquals(1135, Amount.toCents("11.35"));
    assertEquals("11.35", Amount.fromCents(1135));
    assertEquals("988.65", Amount.normalize(988.65));
    assertEquals("1000.00", Amount.normalize(1000));
    assertEquals("1000.00", Amount.normalize(new BigDecimal("1000.0")));
    assertEquals("11.35", Amount.normalize("11.35"));
    assertNull(Amount.normalize(null));
    assertEquals(-5, Amount.toCents("-0.05"));
  }

  @Test
  void comparesAmounts() {
    assertTrue(Amount.equals("11.3", "11.30"));
    assertFalse(Amount.equals("11.3", "11.31"));
  }

  @Test
  void rejectsMoreThanTwoDecimals() {
    IllegalArgumentException e =
        assertThrows(IllegalArgumentException.class, () -> Amount.toCents("1.005"));
    assertTrue(e.getMessage().contains("2 decimals"));
    assertThrows(IllegalArgumentException.class, () -> Amount.toCents("abc"));
  }

  @Test
  void derivesStableKeysForAnOrder() {
    assertEquals("order-1042-confirm", IdempotencyKey.forOrder("1042", "confirm"));
    assertEquals("order-1042-create-2", IdempotencyKey.forOrder("#1042", "create", 2));
  }

  @Test
  void generatesARandomKey() {
    assertNotEquals(IdempotencyKey.random(), IdempotencyKey.random());
    assertTrue(IdempotencyKey.random().matches("[0-9a-f]{32}"));
  }

  @Test
  void rejectsAKeyTooLongForTheApi() {
    char[] chars = new char[256];
    java.util.Arrays.fill(chars, 'x');
    assertThrows(InvalidParametersException.class, () -> IdempotencyKey.check(new String(chars)));
    assertThrows(InvalidParametersException.class, () -> IdempotencyKey.check(""));
    assertThrows(InvalidParametersException.class, () -> IdempotencyKey.check(null));
  }

  @ParameterizedTest
  @ValueSource(strings = {"a\r\nX-Evil: 1", "bad\nkey", "with space", "caf\u00e9", "tab\tkey"})
  void rejectsAKeyThatIsNotPrintableAscii(String key) {
    assertThrows(InvalidParametersException.class, () -> IdempotencyKey.check(key));
  }

  @Test
  void acceptsPrintableAsciiKeys() {
    assertEquals("order-1042_create.2", IdempotencyKey.check("order-1042_create.2"));
    assertEquals("~!@#", IdempotencyKey.check("~!@#"));
    assertEquals(32, IdempotencyKey.check(IdempotencyKey.random()).length());
  }

  @Test
  void theRatesCacheKeyRoundsTheWeightAndIgnoresCase() {
    java.util.Map<String, Object> a =
        map(
            "pickup_point_id", 109,
            "destination", map("country_code", "bj", "city", "Cotonou"),
            "package", map("weight", 1.24));
    java.util.Map<String, Object> b =
        map(
            "pickup_point_id", 109,
            "destination", map("country_code", "BJ", "city", "COTONOU"),
            "package", map("weight", 1.2));
    java.util.Map<String, Object> heavier =
        map(
            "pickup_point_id", 109,
            "destination", map("country_code", "BJ", "city", "COTONOU"),
            "package", map("weight", 1.4));

    assertEquals(Rates.cacheKey(a), Rates.cacheKey(b));
    assertNotEquals(Rates.cacheKey(a), Rates.cacheKey(heavier));
    assertTrue(Rates.cacheKey(a).startsWith("tassi_rates_"));
  }
}

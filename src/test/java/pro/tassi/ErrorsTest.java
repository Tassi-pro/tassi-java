package pro.tassi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pro.tassi.exception.ApiException;
import pro.tassi.exception.AuthenticationException;
import pro.tassi.exception.ConflictException;
import pro.tassi.exception.IdempotencyException;
import pro.tassi.exception.InvalidParametersException;
import pro.tassi.exception.InvalidRequestException;
import pro.tassi.exception.NetworkException;
import pro.tassi.exception.NotFoundException;
import pro.tassi.exception.PermissionException;
import pro.tassi.exception.RateLimitException;
import pro.tassi.exception.ServerException;
import pro.tassi.exception.SignatureVerificationException;
import pro.tassi.exception.TassiException;
import pro.tassi.exception.UnprocessableEntityException;

class ErrorsTest {
  @Test
  void readsASimpleMessage() {
    ApiException e =
        ApiException.fromResponse(404, "{\"message\":\"Shipment not found\",\"errors\":{}}", false);

    assertInstanceOf(NotFoundException.class, e);
    assertEquals(Arrays.asList("Shipment not found"), e.getMessages());
    assertEquals("Shipment not found", e.getMessage());
  }

  @Test
  void readsAListOfMessages() {
    ApiException e =
        ApiException.fromResponse(
            422, "{\"message\":[\"Name missing\",null,42,[\"nested\"]]}", false);

    assertInstanceOf(UnprocessableEntityException.class, e);
    assertEquals(Arrays.asList("Name missing", "42"), e.getMessages());
    assertEquals("Name missing; 42", e.getMessage());
  }

  @Test
  void addsTheErrorDetailsWhichCarryTheRealReason() {
    // Real sandbox answer for an international parcel without HS code.
    String body =
        "{\"message\":\"Package invalid\",\"errors\":{"
            + "\"base\":[\"every item must carry an HS code for international shipments\"],"
            + "\"weight\":[\"must be positive\"]},\"model\":\"Package\"}";

    ApiException e = ApiException.fromResponse(400, body, false);

    assertEquals(
        "Package invalid: every item must carry an HS code for international shipments; weight: must be positive",
        e.getMessage());
    assertEquals("Package", e.getModel());
    assertEquals(body, e.getResponseBody());
    assertTrue(e.getErrors().has("weight"));
  }

  @Test
  void handlesABodyThatIsNotJson() {
    ApiException e = ApiException.fromResponse(502, "<html>Bad gateway</html>", false);

    assertInstanceOf(ServerException.class, e);
    assertEquals("HTTP error 502 returned by the Tassi API", e.getMessage());
    assertEquals("<html>Bad gateway</html>", e.getResponseBody());
  }

  @ParameterizedTest
  @CsvSource({
    "400,false,InvalidRequestException",
    "401,false,AuthenticationException",
    "403,false,PermissionException",
    "404,false,NotFoundException",
    "409,false,ConflictException",
    "409,true,IdempotencyException",
    "422,false,UnprocessableEntityException",
    "429,false,RateLimitException",
    "503,false,ServerException",
    "418,false,ApiException"
  })
  void mapsEachStatusToItsClassLikeThePhpLibrary(int status, boolean withKey, String className) {
    ApiException e = ApiException.fromResponse(status, "{}", withKey);

    assertEquals(className, e.getClass().getSimpleName());
    assertEquals(status, e.getStatusCode());
  }

  @Test
  void anIdempotencyExceptionIsATemporaryConflict() {
    ApiException e = ApiException.fromResponse(409, "{}", true);

    assertInstanceOf(ConflictException.class, e);
    assertInstanceOf(IdempotencyException.class, e);
    assertTrue(e.isTemporary());
    assertFalse(ApiException.fromResponse(409, "{}", false).isTemporary());
    assertTrue(ApiException.fromResponse(429, "{}", false).isTemporary());
    assertFalse(ApiException.fromResponse(404, "{}", false).isTemporary());
  }

  @Test
  void everyExceptionExtendsTassiException() {
    assertTrue(TassiException.class.isAssignableFrom(ApiException.class));
    assertTrue(TassiException.class.isAssignableFrom(NetworkException.class));
    assertTrue(TassiException.class.isAssignableFrom(InvalidParametersException.class));
    assertTrue(TassiException.class.isAssignableFrom(SignatureVerificationException.class));
    assertTrue(RuntimeException.class.isAssignableFrom(TassiException.class));
    for (Class<?> c :
        Arrays.asList(
            InvalidRequestException.class,
            AuthenticationException.class,
            PermissionException.class,
            NotFoundException.class,
            ConflictException.class,
            UnprocessableEntityException.class,
            RateLimitException.class,
            ServerException.class)) {
      assertTrue(ApiException.class.isAssignableFrom(c));
    }
  }

  @Test
  void invalidParametersHoldsEveryProblem() {
    InvalidParametersException e = new InvalidParametersException(Arrays.asList("A.", "B."));

    assertEquals(Arrays.asList("A.", "B."), e.getProblems());
    assertEquals("A. B.", e.getMessage());
  }
}

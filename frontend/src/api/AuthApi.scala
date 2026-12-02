package muajam.frontend.api

import muajam.shared.api.ApiRoutes
import muajam.shared.dto.{AuthCodeRequest, AuthLoginRequest, AuthUserResponse}

object AuthApi {
  def requestCode(
      email: String,
      onSuccess: () => Unit,
      onError: String => Unit
  ): Unit =
    Http.sendJson(
      ApiRoutes.authRequestCode,
      AuthCodeRequest(email),
      onSuccess,
      onError
    )

  def login(
      email: String,
      code: String,
      onSuccess: AuthUserResponse => Unit,
      onError: String => Unit
  ): Unit =
    Http.sendJsonFor(
      ApiRoutes.authLogin,
      AuthLoginRequest(email, code),
      onSuccess,
      onError,
      onUnauthorized =
        () => onError("Неверный или истёкший код. Запросите новый.")
    )

  def logout(
      onSuccess: () => Unit,
      onError: String => Unit
  ): Unit =
    Http.postEmpty(ApiRoutes.authLogout, onSuccess, onError)

  def me(
      onSuccess: AuthUserResponse => Unit,
      onError: String => Unit
  ): Unit =
    Http.getJson[AuthUserResponse](
      ApiRoutes.authMe,
      onSuccess,
      onNotFound = () => onError("Не авторизован"),
      onError = onError
    )
}

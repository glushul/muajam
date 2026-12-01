package muajam.frontend.api

import muajam.shared.ApiRoutes
import muajam.shared.dto.{
  AuthCodeRequest,
  AuthLoginRequest,
  AuthUserResponse
}

object AuthApi {
  def requestCode(
      email: String,
      onSuccess: () => Unit,
      onError: String => Unit
  ): Unit =
    Http.sendJson[AuthCodeRequest](
      ApiRoutes.authRequestCode,
      "POST",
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
    Http.sendJsonFor[AuthLoginRequest, AuthUserResponse](
      ApiRoutes.authLogin,
      "POST",
      AuthLoginRequest(email, code),
      onSuccess,
      onError,
      onUnauthorized = () =>
        onError("Неверный или истёкший код. Запросите новый.")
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

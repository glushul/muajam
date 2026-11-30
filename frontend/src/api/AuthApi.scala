package muajam.frontend.api

import muajam.shared.ApiRoutes
import muajam.shared.dto.{AuthCodeRequest, AuthLoginRequest}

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
      onSuccess: () => Unit,
      onError: String => Unit
  ): Unit =
    Http.sendJson[AuthLoginRequest](
      ApiRoutes.authLogin,
      "POST",
      AuthLoginRequest(email, code),
      onSuccess,
      onError
    )
}

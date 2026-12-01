package muajam.frontend.utils

import muajam.frontend.{App, Route}
import muajam.frontend.api.AuthApi
import muajam.shared.dto.AuthUserResponse

object AuthState {
  private var user: Option[AuthUserResponse] = None
  private var loaded = false

  def current: Option[AuthUserResponse] = user

  def load(): Unit =
    if (!loaded) {
      loaded = true
      AuthApi.me(
        value => {
          user = Some(value)
          App.refreshHeader()
        },
        _ => App.refreshHeader()
      )
    }

  def set(value: AuthUserResponse): Unit = {
    user = Some(value)
    loaded = true
    App.refreshHeader()
  }

  def clear(): Unit = {
    user = None
    loaded = true
    App.refreshHeader()
  }

  def logout(): Unit =
    AuthApi.logout(
      () => {
        clear()
        Route.navigate(Route.AuthPage)
      },
      _ => {
        clear()
        Route.navigate(Route.AuthPage)
      }
    )

  def handleUnauthorized(): Unit = {
    if (user.nonEmpty) {
      user = None
      App.refreshHeader()
    }
    if (Route.current != Route.AuthPage) Route.navigate(Route.AuthPage)
  }
}

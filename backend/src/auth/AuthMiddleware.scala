package muajam.backend.auth

import zio.*
import zio.http.*
import scalasql.Sc

import muajam.backend.db.User

final case class CurrentUser(id: Int, name: String, email: String)

object CurrentUser {
  def from(user: User[Sc]): CurrentUser =
    CurrentUser(user.id, user.name, user.email)
}

object AuthMiddleware {

  val authenticated: HandlerAspect[SessionService, Unit] =
    HandlerAspect.interceptIncomingHandler[SessionService, Unit](
      Handler.fromFunctionZIO[Request] { req =>
        ZIO
          .serviceWithZIO[SessionService](_.currentUser(req))
          .tapError(error =>
            ZIO.logErrorCause(
              "Не удалось проверить сессию",
              Cause.fail(error)
            )
          )
          .mapError(_ =>
            Response.status(Status.InternalServerError)
          )
          .flatMap {
            case Some(user) =>
              RequestStore
                .set(CurrentUser.from(user))
                .as((req, ()))
            case None =>
              ZIO.fail(Response.status(Status.Unauthorized))
          }
      }
    )
}

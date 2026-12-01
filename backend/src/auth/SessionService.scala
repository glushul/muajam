package muajam.backend.auth

import java.nio.charset.StandardCharsets
import java.security.{MessageDigest, SecureRandom}
import java.time.LocalDateTime
import java.util.Base64

import scalasql.*
import scalasql.dbzio.*
import scalasql.dialects.PostgresDialect.*
import zio.*
import zio.http.{Cookie, Request}

import muajam.backend.Config
import muajam.backend.db.*
import muajam.backend.db.DbService.*
import muajam.backend.http.Cookies

trait SessionService {
  def currentUser(req: Request): IO[Throwable, Option[User[Sc]]]
  def createCookie(
      userId: Int,
      userAgent: Option[String]
  ): IO[Throwable, Cookie.Response]
  def logout(req: Request): IO[Throwable, Cookie.Response]
}

object SessionService {
  private val random = new SecureRandom()

  private def ttl: java.time.Duration =
    java.time.Duration.ofDays(Config.Session.ttlDays)

  private def newToken(): String = {
    val bytes = new Array[Byte](32)
    random.nextBytes(bytes)
    Base64.getUrlEncoder.withoutPadding.encodeToString(bytes)
  }

  private def hashToken(token: String): String =
    MessageDigest
      .getInstance("SHA-256")
      .digest(token.getBytes(StandardCharsets.UTF_8))
      .map(byte => f"$byte%02x")
      .mkString

  val live: ZLayer[ZDbClient, Nothing, SessionService] =
    ZLayer.fromZIO(
      ZIO.service[ZDbClient].map(new Live(_))
    )

  private final class Live(db: ZDbClient) extends SessionService {

    private def tx[A](
        effect: ZIO[ZDbApi, DbException, A]
    ): IO[Throwable, A] =
      withDb(effect).provideEnvironment(ZEnvironment(db))

    private def token(req: Request): Option[String] =
      req
        .cookie(Config.Session.cookieName)
        .map(_.content)
        .filter(_.nonEmpty)

    private def create(
        userId: Int,
        userAgent: Option[String]
    ): IO[Throwable, String] = {
      val token = newToken()
      val now = LocalDateTime.now()

      tx {
        run(
          Session.insert.values(
            Session(
              token_hash = hashToken(token),
              user_id = userId,
              created_at = now,
              expires_at = now.plus(ttl),
              user_agent = userAgent
            )
          )
        ).unit
      } *> cleanupExpired.ignore.as(token)
    }

    private def validate(
        token: String
    ): IO[Throwable, Option[User[Sc]]] = {
      val now = LocalDateTime.now()

      tx {
        for {
          session <- run(
            Session.select.filter(_.token_hash `=` hashToken(token))
          ).map(_.headOption)
          user <- session match {
            case Some(value) if value.expires_at.isAfter(now) =>
              for {
                _ <- run(
                  Session
                    .update(_.token_hash `=` value.token_hash)
                    .set(_.expires_at := now.plus(ttl))
                )
                user <- run(
                  User.select.filter(_.id `=` value.user_id)
                ).map(_.headOption)
              } yield user
            case Some(value) =>
              run(
                Session.delete(_.token_hash `=` value.token_hash)
              ).as(None)
            case None => ZIO.succeed(None)
          }
        } yield user
      }
    }

    private def delete(token: String): IO[Throwable, Unit] =
      tx {
        run(
          Session.delete(_.token_hash `=` hashToken(token))
        ).unit
      }

    private def cleanupExpired: IO[Throwable, Unit] =
      tx {
        run(
          Session.delete(_.expires_at `<` LocalDateTime.now())
        ).unit
      }

    def currentUser(req: Request): IO[Throwable, Option[User[Sc]]] =
      token(req) match {
        case None        => ZIO.none
        case Some(value) => validate(value)
      }

    def createCookie(
        userId: Int,
        userAgent: Option[String]
    ): IO[Throwable, Cookie.Response] =
      create(userId, userAgent).map(Cookies.session)

    def logout(req: Request): IO[Throwable, Cookie.Response] =
      token(req) match {
        case None        => ZIO.succeed(Cookies.clear)
        case Some(value) =>
          delete(value)
            .catchAll(err =>
              ZIO.logErrorCause("Не удалось удалить сессию", Cause.fail(err))
            )
            .as(Cookies.clear)
      }
  }
}

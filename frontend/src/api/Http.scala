package muajam.frontend.api

import org.scalajs.dom
import scalajs.js
import zio.json.*

object Http {
  def getJson[A: JsonDecoder](
      url: String,
      onSuccess: A => Unit,
      onNotFound: () => Unit,
      onError: String => Unit,
      onUnauthorized: () => Unit = () => ()
  ): Unit =
    dom
      .fetch(url)
      .`then`[Unit] { response =>
        if (response.status == 401) {
          onUnauthorized()
        } else if (response.status == 404) {
          onNotFound()
        } else if (!response.ok) {
          readError(response, onError)
        } else {
          response.text().`then`[Unit] { body =>
            body.fromJson[A] match {
              case Left(error) =>
                onError(s"Ошибка разбора ответа: $error")
              case Right(value) =>
                onSuccess(value)
            }
          }
        }
        ()
      }
      .`catch` { (error: Any) =>
        onError(s"Ошибка запроса: ${error.toString}")
        ()
      }

  def sendJson[A: JsonEncoder](
      url: String,
      body: A,
      onSuccess: () => Unit,
      onError: String => Unit,
      onUnauthorized: () => Unit = () => ()
  ): Unit =
    fetchWithBody(url, body)
      .`then`[Unit] { response =>
        handleUnitResponse(response, onSuccess, onError, onUnauthorized)
        ()
      }
      .`catch` { (error: Any) =>
        onError(s"Ошибка запроса: ${error.toString}")
        ()
      }

  def sendJsonFor[A: JsonEncoder, B: JsonDecoder](
      url: String,
      body: A,
      onSuccess: B => Unit,
      onError: String => Unit,
      onUnauthorized: () => Unit = () => ()
  ): Unit =
    fetchWithBody(url, body)
      .`then`[Unit] { response =>
        if (response.status == 401) {
          onUnauthorized()
        } else if (!response.ok) {
          readError(response, onError)
        } else {
          response.text().`then`[Unit] { text =>
            text.fromJson[B] match {
              case Left(error) =>
                onError(s"Ошибка разбора ответа: $error")
              case Right(value) =>
                onSuccess(value)
            }
          }
        }
        ()
      }
      .`catch` { (error: Any) =>
        onError(s"Ошибка запроса: ${error.toString}")
        ()
      }

  def postEmpty(
      url: String,
      onSuccess: () => Unit,
      onError: String => Unit,
      onUnauthorized: () => Unit = () => ()
  ): Unit =
    dom
      .fetch(
        url,
        js.Dynamic
          .literal(method = "POST")
          .asInstanceOf[dom.RequestInit]
      )
      .`then`[Unit] { response =>
        handleUnitResponse(response, onSuccess, onError, onUnauthorized)
        ()
      }
      .`catch` { (error: Any) =>
        onError(s"Ошибка запроса: ${error.toString}")
        ()
      }

  private def fetchWithBody[A: JsonEncoder](
      url: String,
      body: A
  ): js.Promise[dom.Response] = {
    val init =
      js.Dynamic
        .literal(
          method = "POST",
          headers = js.Dynamic.literal(`Content-Type` = "application/json"),
          body = body.toJson
        )
        .asInstanceOf[dom.RequestInit]

    dom.fetch(url, init)
  }

  private def handleUnitResponse(
      response: dom.Response,
      onSuccess: () => Unit,
      onError: String => Unit,
      onUnauthorized: () => Unit
  ): Unit =
    if (response.status == 401) {
      onUnauthorized()
    } else if (!response.ok) {
      readError(response, onError)
    } else {
      onSuccess()
    }

  private def readError(
      response: dom.Response,
      onError: String => Unit
  ): Unit = {
    response
      .text()
      .`then`[Unit] { body =>
        val details = body.trim
        val suffix =
          if (
            details.nonEmpty && details.length <= 200 && !details.startsWith(
              "<"
            )
          )
            s": $details"
          else ""
        onError(s"Ошибка ${response.status}$suffix")
      }
      .`catch` { (_: Any) =>
        onError(s"Ошибка ${response.status}")
        ()
      }
    ()
  }
}

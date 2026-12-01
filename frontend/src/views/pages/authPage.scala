package muajam.frontend.views.pages

import org.scalajs.dom
import org.scalajs.dom.document
import scalatags.JsDom.all.*
import muajam.frontend.api.AuthApi
import muajam.frontend.Route
import muajam.frontend.utils.AuthState
import muajam.frontend.views.components.formField

private val emailPattern = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$".r

def authPage(target: dom.HTMLElement): Unit = {
  if (AuthState.current.nonEmpty) {
    Route.navigate(Route.ModulesPage)
    return
  }

  document.title = "Вход — Муаджам"
  target.innerHTML = ""

  val emailInput = input(
    `type` := "email",
    id := "auth-email",
    cls := "text-input",
    attr("name") := "email",
    attr("autocomplete") := "email",
    attr("inputmode") := "email",
    attr("placeholder") := "you@example.com"
  ).render

  val codeInput = input(
    `type` := "text",
    id := "auth-code",
    cls := "text-input",
    attr("name") := "code",
    attr("autocomplete") := "one-time-code",
    attr("inputmode") := "numeric",
    attr("placeholder") := "123456"
  ).render

  val message = p(
    cls := "auth-message",
    attr("role") := "status",
    attr("hidden") := "true"
  ).render

  val requestButton = button(
    `type` := "button",
    cls := "btn btn-ghost"
  )("Получить код").render

  val loginButton = button(
    `type` := "button",
    cls := "btn btn-primary"
  )("Войти").render

  val codeStep = div(
    cls := "auth-code-step",
    attr("hidden") := "true"
  )(
    formField("Код из письма")(codeInput)
  ).render

  def showCodeStep(): Unit =
    if (codeStep.hasAttribute("hidden")) {
      codeStep.removeAttribute("hidden")
      codeInput.focus()
    }

  def showMessage(text: String, kind: String): Unit = {
    message.textContent = text
    message.className = s"auth-message $kind"
    message.removeAttribute("hidden")
  }

  def hideMessage(): Unit =
    message.setAttribute("hidden", "true")

  def isEmailValid(value: String): Boolean =
    emailPattern.matches(value)

  def focusWithError(element: dom.HTMLElement, text: String): Unit = {
    showMessage(text, "error")
    element.focus()
  }

  def requestCode(): Unit = {
    val email = emailInput.value.trim

    if (!isEmailValid(email))
      focusWithError(
        emailInput,
        "Введите корректный email, например you@example.com."
      )
    else {
      hideMessage()
      showCodeStep()
      requestButton.disabled = true
      requestButton.textContent = "Отправляем…"

      AuthApi.requestCode(
        email,
        onSuccess = () => {
          requestButton.disabled = false
          requestButton.textContent = "Получить код"
          showMessage(
            s"Код отправлен на $email. Проверьте почту.",
            "success"
          )
          codeInput.focus()
        },
        onError = error => {
          requestButton.disabled = false
          requestButton.textContent = "Получить код"
          showMessage(error, "error")
        }
      )
    }
  }

  def login(): Unit = {
    val email = emailInput.value.trim
    val code = codeInput.value.trim.replaceAll("\\s+", "")

    if (!isEmailValid(email))
      focusWithError(
        emailInput,
        "Введите корректный email, например you@example.com."
      )
    else if (code.isEmpty)
      focusWithError(codeInput, "Введите код из письма.")
    else {
      hideMessage()
      loginButton.disabled = true
      loginButton.textContent = "Проверяем…"

      AuthApi.login(
        email,
        code,
        onSuccess = user => {
          loginButton.disabled = false
          loginButton.textContent = "Войти"
          AuthState.set(user)
          Route.navigate(Route.ModulesPage)
        },
        onError = error => {
          loginButton.disabled = false
          loginButton.textContent = "Войти"
          showMessage(error, "error")
        }
      )
    }
  }

  def onEnter(element: dom.HTMLElement, action: () => Unit): Unit =
    element.addEventListener(
      "keydown",
      (event: dom.Event) => {
        val key = event.asInstanceOf[dom.KeyboardEvent].key
        if (key == "Enter") {
          event.preventDefault()
          action()
        }
      }
    )

  requestButton.addEventListener("click", (_: dom.Event) => requestCode())
  loginButton.addEventListener("click", (_: dom.Event) => login())
  onEnter(emailInput, () => requestCode())
  onEnter(codeInput, () => login())

  target.appendChild(
    div(cls := "auth-card")(
      h2("Вход"),
      div(cls := "auth-form")(
        formField("Email")(emailInput),
        codeStep,
        message,
        div(cls := "auth-actions")(requestButton, loginButton)
      )
    ).render
  )
}

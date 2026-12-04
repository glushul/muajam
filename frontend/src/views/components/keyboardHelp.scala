package muajam.frontend.views.components

import org.scalajs.dom
import org.scalajs.dom.document
import scalatags.JsDom.TypedTag
import scalatags.JsDom.all.*

private enum KeyboardLanguage(val image: String, val alt: String) {
  case English
      extends KeyboardLanguage(
        "/images/arabic-english.png",
        "Арабско-английская раскладка клавиатуры"
      )
  case Russian
      extends KeyboardLanguage(
        "/images/arabic-russian.png",
        "Арабско-русская раскладка клавиатуры"
      )
}

def keyboardHelp(): TypedTag[dom.HTMLDivElement] = {
  val image = img(
    cls := "keyboard-help-image",
    src := KeyboardLanguage.English.image,
    alt := KeyboardLanguage.English.alt,
    attr("loading") := "lazy"
  ).render

  val englishButton = button(
    `type` := "button",
    cls := "segmented-switch-btn active",
    attr("aria-pressed") := "true"
  )("EN").render

  val russianButton = button(
    `type` := "button",
    cls := "segmented-switch-btn",
    attr("aria-pressed") := "false"
  )("RUS").render

  val closeButton = button(
    `type` := "button",
    cls := "keyboard-help-close",
    attr("aria-label") := "Свернуть подсказку"
  )("×").render

  val panel = div(
    id := "keyboard-help-panel",
    cls := "keyboard-help-panel",
    attr("role") := "region",
    attr("aria-label") := "Раскладка арабской клавиатуры"
  )(
    div(cls := "keyboard-help-header")(
      span(cls := "keyboard-help-title")("Клавиатура"),
      closeButton
    ),
    div(cls := "keyboard-help-body")(image),
    div(cls := "keyboard-help-footer")(
      span(cls := "keyboard-help-caption")("Перевод клавиш:"),
      div(
        cls := "segmented-switch",
        attr("role") := "group",
        attr("aria-label") := "Язык подсказок"
      )(englishButton, russianButton)
    )
  ).render

  val trigger = button(
    `type` := "button",
    cls := "keyboard-help-trigger",
    attr("aria-controls") := "keyboard-help-panel",
    attr("aria-expanded") := "false"
  )(
    span("Клавиатура")
  ).render

  def applyLanguage(language: KeyboardLanguage): Unit = {
    image.src = language.image
    image.alt = language.alt
    Seq(
      KeyboardLanguage.English -> englishButton,
      KeyboardLanguage.Russian -> russianButton
    ).foreach { case (item, element) =>
      val active = item == language
      element.classList.toggle("active", active)
      element.setAttribute("aria-pressed", active.toString)
    }
  }

  def isOpen: Boolean = panel.classList.contains("is-open")

  def open(): Unit = {
    panel.classList.add("is-open")
    trigger.classList.add("is-active")
    trigger.setAttribute("aria-expanded", "true")
  }

  def close(): Unit = {
    panel.classList.remove("is-open")
    trigger.classList.remove("is-active")
    trigger.setAttribute("aria-expanded", "false")
    trigger.focus()
  }

  trigger.addEventListener(
    "click",
    (_: dom.Event) => if (isOpen) close() else open()
  )
  closeButton.addEventListener("click", (_: dom.Event) => close())
  englishButton.addEventListener(
    "click",
    (_: dom.Event) => applyLanguage(KeyboardLanguage.English)
  )
  russianButton.addEventListener(
    "click",
    (_: dom.Event) => applyLanguage(KeyboardLanguage.Russian)
  )
  document.addEventListener(
    "keydown",
    (event: dom.KeyboardEvent) =>
      if (event.key == "Escape" && isOpen) close()
  )

  applyLanguage(KeyboardLanguage.English)

  div(cls := "keyboard-help")(trigger, panel)
}

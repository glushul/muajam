package muajam.frontend.widgets

import muajam.frontend.utils.HarakatPrefs
import muajam.shared.utils.ArabicText
import org.scalajs.dom
import scalatags.JsDom.TypedTag
import scalatags.JsDom.all.*

def harakatToggle(): TypedTag[dom.HTMLDivElement] = {
  val withoutHarakat = HarakatPrefs.withoutHarakat

  val withButton = button(
    `type` := "button",
    cls :=
      (if (withoutHarakat) "segmented-switch-btn"
       else "segmented-switch-btn active"),
    attr("aria-pressed") := (!withoutHarakat).toString,
    attr("aria-label") := "Показывать слова с огласовками"
  )("Огласовки").render

  val withoutButton = button(
    `type` := "button",
    cls :=
      (if (withoutHarakat) "segmented-switch-btn active"
       else "segmented-switch-btn"),
    attr("aria-pressed") := withoutHarakat.toString,
    attr("aria-label") := "Показывать слова без огласовок"
  )("Без").render

  def updateButtons(without: Boolean): Unit = {
    val withActive = !without
    withButton.classList.toggle("active", withActive)
    withButton.setAttribute("aria-pressed", withActive.toString)
    withoutButton.classList.toggle("active", without)
    withoutButton.setAttribute("aria-pressed", without.toString)
  }

  def apply(without: Boolean): Unit = {
    HarakatPrefs.setWithoutHarakat(without)
    updateButtons(without)
    if (!HarakatPrefs.notifyChanged()) applyHarakatPreference()
  }

  withButton.addEventListener(
    "click",
    (_: dom.Event) => if (HarakatPrefs.withoutHarakat) apply(false)
  )
  withoutButton.addEventListener(
    "click",
    (_: dom.Event) => if (!HarakatPrefs.withoutHarakat) apply(true)
  )

  div(
    cls := "harakat-toggle segmented-switch",
    attr("role") := "group",
    attr("aria-label") := "Огласовки"
  )(withButton, withoutButton)
}

def applyHarakatPreference(): Unit = {
  val withoutHarakat = HarakatPrefs.withoutHarakat

  dom.document.querySelectorAll("[data-arabic]").foreach {
    case element: dom.HTMLElement =>
      val original = element.getAttribute("data-arabic")
      element.textContent =
        if (withoutHarakat) ArabicText.stripHarakat(original)
        else original
    case _ => ()
  }
}

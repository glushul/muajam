package muajam.frontend.utils

import muajam.shared.dto.WordResponse
import org.scalajs.dom

object HarakatPrefs {
  private val StorageKey = "muajam.withoutHarakat"
  private val CookieName = "muajam_without_harakat"
  private val CookieMaxAge = 31536000

  private var changeListener: Option[() => Boolean] = None

  private def cookieValue: Option[String] =
    dom.document.cookie
      .split(";")
      .iterator
      .map(_.trim)
      .collectFirst {
        case part if part.startsWith(CookieName + "=") =>
          part.drop(CookieName.length + 1)
      }

  def withoutHarakat: Boolean =
    cookieValue.contains("true") ||
      dom.window.localStorage.getItem(StorageKey) == "true"

  def setWithoutHarakat(value: Boolean): Unit = {
    dom.window.localStorage.setItem(StorageKey, value.toString)
    dom.document.cookie =
      s"$CookieName=$value; path=/; max-age=$CookieMaxAge; SameSite=Lax"
  }

  def migrateToCookie(): Unit =
    if (
      cookieValue.isEmpty &&
      dom.window.localStorage.getItem(StorageKey) == "true"
    )
      setWithoutHarakat(true)

  def setChangeListener(listener: Option[() => Boolean]): Unit =
    changeListener = listener

  def notifyChanged(): Boolean =
    changeListener.exists(_.apply())

  def of(word: WordResponse): String =
    if (withoutHarakat) word.withoutHarakat else word.arabic

  def pluralOf(word: WordResponse): Option[String] =
    if (withoutHarakat) word.pluralWithoutHarakat else word.plural
}

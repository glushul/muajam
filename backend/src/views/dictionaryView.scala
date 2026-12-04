package muajam.backend.views

import muajam.shared.dto.WordResponse
import muajam.shared.utils.ArabicText
import scalatags.Text.all.*

private val russianLetters: Seq[String] =
  "А Б В Г Д Е Ё Ж З И Й К Л М Н О П Р С Т У Ф Х Ц Ч Ш Щ Ъ Ы Ь Э Ю Я"
    .split(' ')
    .toSeq

private val arabicLetters: Seq[String] =
  "ا ب ت ث ج ح خ د ذ ر ز س ش ص ض ط ظ ع غ ف ق ك ل م ن ه و ي"
    .split(' ')
    .toSeq

def dictionaryView(
    words: Seq[WordResponse],
    query: String,
    selectedLetter: Option[String],
    withoutHarakat: Boolean
): Frag =
  if (words.isEmpty) {
    div(cls := "dictionary")(
      div(cls := "dictionary-header")(
        h2("Словарь"),
        span(cls := "badge")(wordsLabel(0))
      ),
      p(cls := "muted")("Словарь пока пуст.")
    )
  } else {
    val needle = ArabicText.stripHarakat(query.trim)
    val selectedIsRussian =
      selectedLetter.exists(russianLetters.contains)

    def matches(word: WordResponse): Boolean = {
      val letterMatches =
        selectedLetter.forall { letter =>
          if (selectedIsRussian)
            word.russian.trim.headOption
              .map(_.toUpper.toString)
              .contains(letter)
          else
            word.arabic.trim.headOption
              .map(_.toString)
              .contains(letter)
        }

      val searchText = ArabicText.stripHarakat(
        (Seq(word.russian, word.arabic, word.withoutHarakat) ++
          word.plural.toSeq ++ word.pluralWithoutHarakat.toSeq)
          .mkString(" ")
      )

      letterMatches && (needle.isEmpty || searchText.contains(needle))
    }

    val visible = words.filter(matches)
    val filtered = selectedLetter.nonEmpty || needle.nonEmpty

    val badgeText =
      if (filtered) s"${visible.length} из ${words.length}"
      else wordsLabel(words.length)

    div(cls := "dictionary")(
      div(cls := "dictionary-header")(
        h2("Словарь"),
        span(cls := "badge")(badgeText)
      ),
      form(
        cls := "dictionary-toolbar",
        method := "get",
        action := "/dictionary"
      )(
        input(
          `type` := "search",
          cls := "dictionary-search",
          attr("name") := "q",
          placeholder := "Поиск по слову или переводу…",
          value := query
        ),
        selectedLetter
          .map { letter =>
            input(
              `type` := "hidden",
              attr("name") := "letter",
              value := letter
            )
          }
          .getOrElse(frag()),
        div(cls := "letter-buttons")(
          russianLetters.map(letterLink(_, query, selectedLetter))*
        ),
        div(cls := "letter-buttons")(
          arabicLetters.map(letterLink(_, query, selectedLetter))*
        )
      ),
      ul(cls := "dictionary-list")(
        visible.map(item(_, withoutHarakat))*
      ),
      if (visible.isEmpty)
        p(cls := "muted dictionary-empty")("Ничего не найдено.")
      else frag()
    )
  }

private def item(
    word: WordResponse,
    withoutHarakat: Boolean
): Frag =
  li(cls := "dictionary-item")(
    span(cls := "dictionary-arabic-group")(
      word.plural
        .map { plural =>
          val shownPlural =
            if (withoutHarakat)
              word.pluralWithoutHarakat.getOrElse(plural)
            else plural
          span(
            cls := "dictionary-plural",
            attr("data-arabic") := plural
          )(shownPlural)
        }
        .getOrElse(frag()),
      span(
        cls := "dictionary-arabic",
        attr("data-arabic") := word.arabic
      )(if (withoutHarakat) word.withoutHarakat else word.arabic)
    ),
    span(cls := "dictionary-translation")(word.russian),
    a(
      href := s"/modules/${word.moduleId}/edit?word=${word.id}",
      cls := "dictionary-edit",
      title := "Редактировать слово",
      attr("aria-label") := "Редактировать слово"
    )("✎")
  )

private def letterLink(
    letter: String,
    query: String,
    selectedLetter: Option[String]
): Frag = {
  val isActive = selectedLetter.contains(letter)
  val hrefValue =
    dictionaryHref(
      query,
      if (isActive) None else Some(letter)
    )

  a(
    href := hrefValue,
    cls := (if (isActive) "letter-btn active" else "letter-btn"),
    attr("aria-pressed") := isActive.toString
  )(letter)
}

private def dictionaryHref(
    query: String,
    letter: Option[String]
): String = {
  val params =
    Seq(
      Option.when(query.nonEmpty)(("q", query)),
      letter.map(value => ("letter", value))
    ).flatten

  if (params.isEmpty) "/dictionary"
  else
    "/dictionary?" + params
      .map { case (key, value) =>
        s"$key=${encode(value)}"
      }
      .mkString("&")
}

private def encode(value: String): String =
  java.net.URLEncoder.encode(
    value,
    java.nio.charset.StandardCharsets.UTF_8
  )

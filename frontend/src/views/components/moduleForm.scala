package muajam.frontend.views.components

import org.scalajs.dom
import scalatags.JsDom.all.*
import muajam.frontend.Route
import muajam.frontend.utils.wordsLabel
import muajam.shared.dto.{
  ModuleRequest,
  ModuleResponse,
  WordRequest,
  WordResponse
}

private final case class WordForm(
    id: Option[Int] = None,
    arabic: String = "",
    russian: String = "",
    plural: String = ""
)

private final case class ModuleFormState(
    id: Option[Int] = None,
    name: String,
    words: Vector[WordForm]
)

def wordsToText(words: Vector[WordForm]): String =
  words
    .filter(word => word.arabic.trim.nonEmpty || word.russian.trim.nonEmpty)
    .map { word =>
      val plural = word.plural.trim
      val firstLine =
        if (plural.nonEmpty) s"$plural - ${word.arabic.trim}"
        else word.arabic.trim

      s"$firstLine\n${word.russian.trim}"
    }
    .mkString("\n\n")

def textToWords(
    text: String,
    previous: Vector[WordForm]
): Vector[WordForm] = {
  val idsByArabic =
    scala.collection.mutable.Map.empty[
      String,
      scala.collection.mutable.Queue[Int]
    ]

  previous.foreach {
    case WordForm(Some(id), arabic, _, _) =>
      idsByArabic
        .getOrElseUpdate(arabic.trim, scala.collection.mutable.Queue.empty)
        .enqueue(id)
    case _ => ()
  }

  text.linesIterator
    .map(_.trim)
    .filter(_.nonEmpty)
    .grouped(2)
    .collect { case Seq(arabicLine, russian) =>
      val (arabic, plural) =
        arabicLine.split(" - ", 2) match {
          case Array(arabic, plural) =>
            (arabic.trim, Some(plural.trim).filter(_.nonEmpty))
          case _ => (arabicLine, None)
        }

      val id = idsByArabic
        .get(arabic)
        .flatMap(queue => if (queue.nonEmpty) Some(queue.dequeue()) else None)

      WordForm(
        id = id,
        arabic = arabic,
        russian = russian,
        plural = plural.getOrElse("")
      )
    }
    .toVector
}

def moduleForm(
    target: dom.HTMLElement,
    module: Option[ModuleResponse],
    onCancel: () => Unit,
    onSave: (ModuleRequest, String => Unit) => Unit,
    focusWordId: Option[Int] = None
): Unit = {
  val backHref = module.fold(Route.ModulesPage.href)(value =>
    Route.ModulePage(value.id).href
  )
  val backLabel = if (module.isDefined) "← К модулю" else "← Все модули"

  var state = initialState(module)
  var textMode = false
  var textDraft = wordsToText(state.words)

  def filledWords: Int =
    state.words.count { word =>
      List(word.arabic, word.russian, word.plural).exists(_.trim.nonEmpty)
    }

  def showError(message: String): Unit =
    target.querySelector(".module-form-error") match {
      case null    => ()
      case element =>
        element.textContent = message
        element.removeAttribute("hidden")
    }

  def clearError(): Unit =
    target.querySelector(".module-form-error") match {
      case null    => ()
      case element =>
        element.setAttribute("hidden", "true")
    }

  def updateCount(): Unit =
    target.querySelector(".module-editor-header .badge") match {
      case null  => ()
      case badge => badge.textContent = wordsLabel(filledWords)
    }

  def focusLastArabicInput(): Unit = {
    val cards = target.querySelectorAll(".word-card-edit")
    if (cards.length > 0) {
      cards(cards.length - 1)
        .asInstanceOf[dom.HTMLElement]
        .querySelector(".word-input-arabic")
        .asInstanceOf[dom.HTMLInputElement]
        .focus()
    }
  }

  def buildWordGrid(): dom.HTMLElement = {
    val grid = div(cls := "word-grid").render

    state.words.zipWithIndex.foreach { case (word, index) =>
      val arabicInput = input(
        `type` := "text",
        cls := "text-input word-input word-input-arabic",
        dir := "rtl",
        value := word.arabic
      ).render

      val russianInput = input(
        `type` := "text",
        cls := "text-input word-input",
        value := word.russian
      ).render

      val pluralInput = input(
        `type` := "text",
        cls := "text-input word-input word-input-arabic",
        dir := "rtl",
        value := word.plural
      ).render

      def updateWord(transform: WordForm => WordForm): Unit = {
        state = state.copy(
          words = state.words.updated(index, transform(state.words(index)))
        )
        clearError()
        updateCount()
      }

      arabicInput.addEventListener(
        "input",
        (_: dom.Event) => updateWord(_.copy(arabic = arabicInput.value))
      )
      russianInput.addEventListener(
        "input",
        (_: dom.Event) => updateWord(_.copy(russian = russianInput.value))
      )
      pluralInput.addEventListener(
        "input",
        (_: dom.Event) => updateWord(_.copy(plural = pluralInput.value))
      )

      val deleteButton = button(
        `type` := "button",
        cls := "btn btn-danger-ghost btn-sm word-delete"
      )("Удалить").render

      deleteButton.addEventListener(
        "click",
        (_: dom.Event) => {
          state = state.copy(words = state.words.patch(index, Nil, 1))
          render()
        }
      )

      val card = div(cls := "word-card word-card-edit")(
        formField("Арабское слово")(arabicInput),
        formField("Перевод")(russianInput),
        formField("Мн. ч.")(pluralInput),
        div(cls := "word-card-actions")(deleteButton)
      ).render

      word.id.foreach(id => card.setAttribute("data-word-id", id.toString))
      grid.appendChild(card)
    }

    val addTile = button(
      `type` := "button",
      cls := "add-word-card"
    )(
      span(cls := "add-word-icon")("+"),
      span("Добавить слово")
    ).render

    addTile.addEventListener(
      "click",
      (_: dom.Event) => {
        state = state.copy(words = state.words :+ WordForm())
        render()
        focusLastArabicInput()
      }
    )

    grid.appendChild(addTile)
    grid
  }

  def buildTextView(): dom.HTMLElement = {
    val box = textarea(
      cls := "module-text-view",
      placeholder := "Здесь будут слова построчно",
      spellcheck := "false",
      dir := "rtl"
    )().render

    box.value = textDraft
    box.addEventListener(
      "input",
      (_: dom.Event) => textDraft = box.value
    )
    box
  }

  def render(): Unit = {
    target.innerHTML = ""

    val nameInput = input(
      `type` := "text",
      id := "module-name",
      cls := "text-input module-name-input",
      placeholder := "Название модуля",
      attr("aria-label") := "Название модуля",
      value := state.name
    ).render

    nameInput.addEventListener(
      "input",
      (_: dom.Event) => {
        state = state.copy(name = nameInput.value)
        clearError()
      }
    )

    val toggleButton = button(
      `type` := "button",
      cls := "btn btn-ghost btn-sm",
      attr("aria-pressed") := textMode.toString
    )(if (textMode) "Карточки" else "Текст").render

    toggleButton.addEventListener(
      "click",
      (_: dom.Event) => {
        if (textMode) {
          state = state.copy(
            words = textToWords(textDraft, state.words)
          )
        } else {
          textDraft = wordsToText(state.words)
        }

        textMode = !textMode
        render()
      }
    )

    val cancelButton = button(
      `type` := "button",
      cls := "btn btn-ghost"
    )("Отмена").render

    cancelButton.addEventListener(
      "click",
      (_: dom.Event) => onCancel()
    )

    val errorBox = p(cls := "error module-form-error")().render
    errorBox.setAttribute("hidden", "true")

    val wordSection: dom.HTMLElement =
      if (textMode) buildTextView()
      else buildWordGrid()

    val formElement =
      form(cls := "module-detail module-editor")(
        a(
          href := backHref,
          cls := "back-link",
          onclick := { (event: dom.Event) =>
            event.preventDefault()
            onCancel()
          }
        )(backLabel),
        div(cls := "module-editor-header")(
          div(cls := "module-editor-heading")(
            nameInput
          ),
          div(cls := "module-editor-meta")(
            span(cls := "badge")(wordsLabel(filledWords)),
            toggleButton
          )
        ),
        errorBox,
        wordSection,
        div(cls := "module-editor-actions")(
          cancelButton,
          button(
            `type` := "submit",
            cls := "btn btn-primary"
          )("Сохранить")
        )
      ).render

    formElement.addEventListener(
      "submit",
      (event: dom.Event) => {
        event.preventDefault()

        if (state.name.trim.isEmpty) {
          showError("Введите название модуля")
        } else {
          if (textMode) {
            state = state.copy(
              words = textToWords(textDraft, state.words)
            )
          }

          onSave(toRequest(state), showError)
        }
      }
    )

    target.appendChild(formElement)
  }

  render()

  focusWordId.foreach { id =>
    Option(target.querySelector(s".word-card-edit[data-word-id='$id']"))
      .foreach {
        case card: dom.HTMLElement =>
          card.scrollIntoView()
          card.querySelector(".word-input-arabic") match {
            case input: dom.HTMLInputElement => input.focus()
            case _                           => ()
          }
        case _ => ()
      }
  }
}

private def initialState(module: Option[ModuleResponse]): ModuleFormState =
  module match {
    case None =>
      ModuleFormState(name = "", words = Vector(WordForm()))
    case Some(value) =>
      val words = value.words.map(wordToForm).toVector
      ModuleFormState(
        id = Some(value.id),
        name = value.name,
        words = if (words.isEmpty) Vector(WordForm()) else words
      )
  }

private def wordToForm(word: WordResponse): WordForm =
  WordForm(
    id = Some(word.id),
    arabic = word.arabic,
    russian = word.russian,
    plural = word.plural.getOrElse("")
  )

private def toRequest(state: ModuleFormState): ModuleRequest =
  ModuleRequest(
    id = state.id,
    name = state.name,
    words = state.words.toList
      .filter(word =>
        List(word.arabic, word.russian, word.plural).exists(_.trim.nonEmpty)
      )
      .map { word =>
        WordRequest(
          id = word.id,
          arabic = word.arabic,
          russian = word.russian,
          plural = Option(word.plural.trim).filter(_.nonEmpty)
        )
      }
  )

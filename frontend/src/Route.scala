package muajam.frontend

import org.scalajs.dom

object Route {

  sealed trait ClientRoute {
    def path: String
    final def href: String = "#" + path
  }

  case object ModulesPage extends ClientRoute {
    val path = "/"
  }

  final case class ModulePage(id: Int) extends ClientRoute {
    val path = s"/modules/$id"
  }

  final case class StudyModulePage(id: Int) extends ClientRoute {
    val path = s"/modules/$id/study"
  }

  case object NewModulePage extends ClientRoute {
    val path = "/modules/new"
  }

  final case class EditModulePage(
      id: Int,
      wordId: Option[Int] = None
  ) extends ClientRoute {
    def path =
      s"/modules/$id/edit" + wordId.fold("")(wid => s"?word=$wid")
  }

  case object DictionaryPage extends ClientRoute {
    val path = "/dictionary"
  }

  case object GrammarPage extends ClientRoute {
    val path = "/grammar"
  }

  case object NotFound extends ClientRoute {
    val path = "/not-found"
  }

  case object AuthPage extends ClientRoute {
    val path = "/auth"
  }

  def parse(hash: String): ClientRoute = {
    val rawPath = hash.stripPrefix("#")
    val (path, query) = rawPath.split("\\?", 2) match {
      case Array(p, q) => (p, q)
      case _           => (rawPath, "")
    }
    val segments = path.split("/").iterator.filter(_.nonEmpty).toList
    val queryParams = parseQuery(query)

    segments match {
      case Nil =>
        ModulesPage
      case List("modules", "new") =>
        NewModulePage
      case List("modules", id) =>
        parseId(id)(ModulePage.apply)
      case List("modules", id, "study") =>
        parseId(id)(StudyModulePage.apply)
      case List("modules", id, "edit") =>
        parseId(id)(value =>
          EditModulePage(
            value,
            queryParams.get("word").flatMap(_.toIntOption)
          )
        )
      case List("dictionary") =>
        DictionaryPage
      case List("grammar") =>
        GrammarPage
      case List("auth") =>
        AuthPage
      case _ =>
        NotFound
    }
  }

  def current: ClientRoute = parse(dom.window.location.hash)

  def navigate(page: ClientRoute): Unit =
    dom.window.location.hash = page.href

  def onChange(handler: ClientRoute => Unit): Unit =
    dom.window.addEventListener(
      "hashchange",
      (_: dom.Event) => handler(current)
    )

  private def parseId(raw: String)(build: Int => ClientRoute): ClientRoute =
    raw.toIntOption.fold[ClientRoute](NotFound)(build)

  private def parseQuery(query: String): Map[String, String] =
    query
      .split("&")
      .iterator
      .filter(_.nonEmpty)
      .flatMap { part =>
        part.split("=", 2) match {
          case Array(key, value) => Some(key -> value)
          case Array(key)        => Some(key -> "")
          case _                 => None
        }
      }
      .toMap
}

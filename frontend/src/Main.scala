package muajam.frontend

import org.scalajs.dom
import org.scalajs.dom.document

object Main {
  def main(args: Array[String]): Unit = {
    if (document.getElementById("app") != null)
      Ssr.start()
    else
      dom.console.error("Не найден элемент #app")
  }
}

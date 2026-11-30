package muajam.backend.mailer

import jakarta.mail.*
import jakarta.mail.internet.{InternetAddress, MimeMessage}
import scalatags.Text.Frag
import zio.*
import muajam.backend.MailConfig

case class Mail(
    to: Seq[String],
    subject: String,
    body: Frag,
    from: Option[String] = None
)

trait MailService {
  def send(mail: Mail): IO[Throwable, Unit]
}

object MailService {

  def live(config: MailConfig): ZLayer[Any, Nothing, MailService] =
    ZLayer.fromZIO {
      ZIO.succeed(new MailServiceLive(config))
    }

  private final class MailServiceLive(config: MailConfig) extends MailService {

    private val session: Session = {
      val props = java.util.Properties()
      props.put("mail.smtp.host", config.host)
      props.put("mail.smtp.port", config.port.toString)
      props.put("mail.smtp.auth", config.user.nonEmpty.toString)
      props.put("mail.smtp.starttls.enable", config.starttls.toString)
      props.put("mail.smtp.ssl.enable", config.ssl.toString)
      props.put("mail.smtp.connectiontimeout", "10000")
      props.put("mail.smtp.timeout", "10000")
      props.put("mail.smtp.writetimeout", "10000")
      Session.getInstance(props)
    }

    def send(mail: Mail): IO[Throwable, Unit] =
      ZIO.attemptBlocking {
        val message = new MimeMessage(session)
        message.setFrom(
          new InternetAddress(
            mail.from.getOrElse(config.from),
            config.fromName,
            "UTF-8"
          )
        )
        val recipients: Array[Address] =
          mail.to.map(to => InternetAddress(to): Address).toArray
        message.setRecipients(Message.RecipientType.TO, recipients)
        message.setSubject(mail.subject, "UTF-8")
        message.setContent(
          templates.layout(mail.body).render,
          "text/html; charset=UTF-8"
        )

        Transport.send(message, config.user, config.password)
      }
  }
}

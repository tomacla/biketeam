package info.tomacla.biketeam.service.mail;

import info.tomacla.biketeam.common.file.ImageDescriptor;
import info.tomacla.biketeam.domain.team.Team;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Service
public class MailSenderService {

    protected static final Logger log = LoggerFactory.getLogger(MailSenderService.class);

    @Autowired
    private JavaMailSender emailSender;

    @Value("${spring.mail.username:undefined}")
    private String username;

    @Value("${no.reply.email}")
    private String fromEmail;

    @Value("${site.name}")
    private String siteName;

    // destinataires en copie cachee par message ; le SMTP de production en accepte 50, expediteur compris
    @Value("${mail.max-recipients:40}")
    private int maxRecipients;

    public void sendDirectly(Team team, Set<String> tos, String subject, String message, ImageDescriptor embedImage) {
        tos.forEach(to -> this.send(team, Set.of(to), null, null, subject, message, embedImage));
    }

    /**
     * Envoi en copie cachee, par lots : au-dela d'une limite par message, le serveur SMTP refuse les
     * destinataires en trop ("451 Too many recipients") et personne ne recoit rien.
     * Un lot en echec n'empeche pas les suivants de partir.
     */
    public void sendHiddenly(Team team, Set<String> tos, String subject, String message, ImageDescriptor embedImage) {

        final List<String> recipients = List.copyOf(tos);
        final int batchSize = Math.max(1, maxRecipients);

        int batches = 0;
        int failures = 0;
        RuntimeException firstFailure = null;

        for (int from = 0; from < recipients.size(); from += batchSize) {
            final List<String> batch = recipients.subList(from, Math.min(from + batchSize, recipients.size()));
            batches++;
            try {
                this.send(team, null, null, Set.copyOf(batch), subject, message, embedImage);
            } catch (RuntimeException e) {
                failures++;
                if (firstFailure == null) {
                    firstFailure = e;
                }
            }
        }

        if (firstFailure != null) {
            throw new RuntimeException("Unable to send email [" + subject + "] : " + failures + " of " + batches + " batches failed", firstFailure);
        }

    }

    private void send(Team team, Set<String> tos, Set<String> ccs, Set<String> bccs, String subject, String message, ImageDescriptor embedImage) {

        if (!isSmtpConfigured()) {
            return;
        }

        try {

            log.info("Sending mail to {}, cc {}, bcc {} recipient(s) : [{}]", tos, ccs, bccs == null ? 0 : bccs.size(), subject);

            MimeMessage mimeMessage = emailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true);

            mimeMessage.setFrom(new InternetAddress(fromEmail, siteName));

            if (tos != null && !tos.isEmpty()) {
                helper.setTo(Arrays.copyOf(tos.toArray(), tos.size(), String[].class));
            } else {
                helper.setTo(fromEmail);
            }

            if (ccs != null) {
                helper.setCc(Arrays.copyOf(ccs.toArray(), ccs.size(), String[].class));
            }

            if (bccs != null) {
                helper.setBcc(Arrays.copyOf(bccs.toArray(), bccs.size(), String[].class));
            }

            if(team != null) {
                helper.setSubject(subject + " - " + team.getName());
            } else {
                helper.setSubject(subject);
            }
            helper.setText(message, true);

            if (embedImage != null) {
                helper.addInline("Image", embedImage.getPath().toFile());
            }

            emailSender.send(mimeMessage);

        } catch (MessagingException | UnsupportedEncodingException e) {
            log.error("Error while sending email : " + e.getMessage(), e);
            throw new RuntimeException("Unable to send email", e);
        }

    }

    public boolean isSmtpConfigured() {
        return emailSender != null && !this.username.equals("undefined");
    }

}
